package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.ZONA_EMPRESA
import mx.avantcode.control.kiosco.EstadoKiosco
import mx.avantcode.control.kiosco.KIOSCO_CARGANDO
import mx.avantcode.control.kiosco.KIOSCO_ETIQUETA_NUMERO
import mx.avantcode.control.kiosco.KIOSCO_ETIQUETA_PIN
import mx.avantcode.control.kiosco.KioscoApi
import mx.avantcode.control.kiosco.ModoKiosco
import mx.avantcode.control.sesion.mensajeDe
import mx.avantcode.core.common.AppError
import mx.avantcode.core.common.Resultado
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

enum class PasoKiosco { NUMERO, PIN, ELEGIR, LISTO }

data class KioscoUi(
    // Activación
    val codigo: String = "",
    val activando: Boolean = false,
    // Pantalla del kiosco
    val estado: EstadoKiosco? = null,
    /** Hora del servidor menos la del equipo, para mostrar la hora correcta aunque el reloj del equipo esté mal. */
    val desfaseMs: Long = 0,
    /** Enlace del QR: la cámara normal abre la app (o el panel) en «marcar». */
    val qr: String? = null,
    /** El QR no se pudo renovar y ya venció: se oculta y la pantalla avisa que no hay conexión. */
    val qrCaducado: Boolean = false,
    val paso: PasoKiosco = PasoKiosco.NUMERO,
    val numero: String = "",
    val pin: String = "",
    val persona: String? = null,
    val siguientes: List<TipoMarcaje> = emptyList(),
    val mensaje: TextoConTono? = null,
    val ocupado: Boolean = false,
    /** Marcajes que confirmó el servidor desde que se abrió el kiosco; el destello (A3) se anima cuando sube. */
    val marcajesConfirmados: Int = 0,
) {
    /**
     * El código tal como se escribió (el campo no se reescribe mientras el teclado compone: se perderían letras);
     * se normaliza solo para validar y enviar, como el servidor (`normalizarCodigo`).
     */
    val codigoNormalizado: String get() = codigo.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }
    val puedeActivar: Boolean get() = codigoNormalizado.length == 8 && !activando
    val puedeEntrar: Boolean get() = pin.length >= 4 && !ocupado
    val lugar: String get() = estado?.let { listOfNotNull(it.empresa.nombre, it.sucursal.nombre, it.kiosco.nombre).joinToString(" · ") } ?: KIOSCO_CARGANDO
    /** Lo que se ve en el recuadro: el número, o un punto por cada dígito del PIN. */
    val pantalla: String get() = if (paso == PasoKiosco.PIN) "•".repeat(pin.length) else numero
    val etiqueta: String get() = if (paso == PasoKiosco.PIN) KIOSCO_ETIQUETA_PIN else KIOSCO_ETIQUETA_NUMERO
}

/**
 * El kiosco de la sucursal (igual que `control.avantcode.mx/kiosco`): activar con un código y luego,
 * para cada persona, número de empleado → PIN → qué marcar → listo. La plataforma llama a
 * [cargarEstado] cada 25 s (QR nuevo) y a [hora] cada segundo.
 */
@OptIn(ExperimentalTime::class)
class KioscoViewModel internal constructor(
    private val api: KioscoApi,
    private val modo: ModoKiosco,
    private val urlPanel: String,
    private val ahoraMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {
    private val _ui = MutableStateFlow(KioscoUi())
    val ui: StateFlow<KioscoUi> = _ui.asStateFlow()
    val modoEstado: StateFlow<ModoKiosco.Estado> = modo.estado

    private var inactividad: Job? = null
    private var entrando: Job? = null
    private var cargando: Job? = null
    private var qrCaduca: Job? = null

    /** 2 con TalkBack/VoiceOver activo: se necesita más tiempo para escuchar y pulsar. */
    private var factorEspera = 1L

    /** La plataforma avisa si hay un lector de pantalla activo: los tiempos de inactividad se duplican. */
    fun lectorDePantalla(activo: Boolean) {
        factorEspera = if (activo) 2L else 1L
    }

    // ── Activación ───────────────────────────────────────────────

    fun cambiarCodigo(v: String) = _ui.update { it.copy(codigo = v.take(12), mensaje = null) }

    fun cancelarActivacion() {
        _ui.value = KioscoUi()
        modo.cancelarActivacion()
    }

    fun activar() {
        val s = _ui.value
        if (!s.puedeActivar) return
        _ui.update { it.copy(activando = true, mensaje = null) }
        viewModelScope.launch {
            when (val r = api.activar(s.codigoNormalizado)) {
                is Resultado.Exito -> {
                    modo.activar(r.valor.llave)
                    _ui.value = KioscoUi()
                    cargarEstado()
                }
                is Resultado.Fallo -> _ui.update { it.copy(activando = false, mensaje = TextoConTono(mensajeDe(r.error), Tono.ERROR)) }
            }
        }
    }

    /** Sacar el equipo del modo kiosco (se borra la llave; para volver hace falta otro código). */
    fun salirDelModo() {
        inactividad?.cancel()
        entrando?.cancel()
        cargando?.cancel()
        qrCaduca?.cancel()
        _ui.value = KioscoUi()
        modo.salir()
    }

    // ── Pantalla del kiosco ──────────────────────────────────────

    @OptIn(ExperimentalTime::class)
    fun cargarEstado() {
        if (modo.estado.value != ModoKiosco.Estado.ACTIVO) return
        // Si ya hay una consulta en curso no se encadena otra (sin red tardaría en responder y se acumularían).
        if (cargando?.isActive == true) return
        cargando = viewModelScope.launch {
            when (val r = api.estado()) {
                is Resultado.Exito -> {
                    val e = r.valor
                    val servidor = runCatching { Instant.parse(e.ahora).toEpochMilliseconds() }.getOrNull()
                    _ui.update {
                        it.copy(
                            estado = e,
                            desfaseMs = servidor?.let { s -> s - ahoraMs() } ?: it.desfaseMs,
                            qr = "$urlPanel/panel/marcar?k=${e.qr.encodeURLParameter()}",
                            qrCaducado = false,
                        )
                    }
                    // El QR vale ~1 minuto (2 ventanas): si no se renueva a tiempo, se oculta.
                    qrCaduca?.cancel()
                    qrCaduca = viewModelScope.launch {
                        delay(e.qrCadaMs * 2)
                        _ui.update { it.copy(qr = null, qrCaducado = true) }
                    }
                }
                // Sin red se queda el último estado: la hora sigue y el QR se renueva al volver la conexión.
                is Resultado.Fallo -> revisarInactivo(r.error)
            }
        }
    }

    /** «14:05:09» en la zona de la sucursal, con la hora del servidor. */
    @OptIn(ExperimentalTime::class)
    fun hora(): String {
        val s = _ui.value
        val zona = runCatching { TimeZone.of(s.estado?.sucursal?.zona ?: ZONA_EMPRESA) }.getOrDefault(TimeZone.of(ZONA_EMPRESA))
        val t = Instant.fromEpochMilliseconds(ahoraMs() + s.desfaseMs).toLocalDateTime(zona)
        fun dd(n: Int) = n.toString().padStart(2, '0')
        return "${dd(t.hour)}:${dd(t.minute)}:${dd(t.second)}"
    }

    fun digito(d: Char) {
        if (!d.isDigit()) return
        when (_ui.value.paso) {
            PasoKiosco.NUMERO -> _ui.update { it.copy(numero = (it.numero + d).take(20), mensaje = null) }
            PasoKiosco.PIN -> _ui.update { it.copy(pin = (it.pin + d).take(6), mensaje = null) }
            else -> return
        }
        vigilar()
    }

    fun borrar() {
        when (_ui.value.paso) {
            PasoKiosco.NUMERO -> _ui.update { it.copy(numero = it.numero.dropLast(1)) }
            PasoKiosco.PIN -> _ui.update { it.copy(pin = it.pin.dropLast(1)) }
            else -> return
        }
        vigilar()
    }

    fun continuar() {
        if (_ui.value.paso != PasoKiosco.NUMERO || _ui.value.numero.isEmpty()) return
        _ui.update { it.copy(paso = PasoKiosco.PIN, mensaje = null) }
        vigilar()
    }

    /** «Volver», «No soy yo», «Listo» y la inactividad: al inicio, sin número ni PIN en memoria. */
    fun reiniciar() {
        inactividad?.cancel()
        // Si «Entrar» estaba en curso, su respuesta ya no cuenta: no puede dejar credenciales ni pasos de otra persona.
        entrando?.cancel()
        _ui.update { it.copy(paso = PasoKiosco.NUMERO, numero = "", pin = "", persona = null, siguientes = emptyList(), mensaje = null, ocupado = false) }
    }

    fun entrar() {
        val s = _ui.value
        if (s.paso != PasoKiosco.PIN || !s.puedeEntrar) return
        _ui.update { it.copy(ocupado = true, mensaje = null) }
        entrando = viewModelScope.launch {
            when (val r = api.identificar(s.numero, s.pin)) {
                is Resultado.Exito -> _ui.update {
                    it.copy(ocupado = false, paso = PasoKiosco.ELEGIR, persona = r.valor.persona.nombre, siguientes = r.valor.siguientes)
                }
                is Resultado.Fallo -> {
                    _ui.update { it.copy(ocupado = false, pin = "", mensaje = TextoConTono(mensajeDe(r.error), Tono.ERROR)) }
                    revisarInactivo(r.error)
                }
            }
            vigilar()
        }
    }

    fun marcar(tipo: TipoMarcaje) {
        val s = _ui.value
        if (s.paso != PasoKiosco.ELEGIR || s.ocupado) return
        _ui.update { it.copy(ocupado = true) }
        viewModelScope.launch {
            var confirmado = false
            val mensaje = when (val r = api.marcar(s.numero, s.pin, tipo)) {
                is Resultado.Exito -> { confirmado = true; TextoConTono(r.valor.mensaje, Tono.OK) }
                is Resultado.Fallo -> TextoConTono(mensajeDe(r.error), Tono.ERROR).also { revisarInactivo(r.error) }
            }
            // El PIN ya no hace falta: se borra en cuanto se marca.
            _ui.update {
                it.copy(
                    ocupado = false, paso = PasoKiosco.LISTO, pin = "", mensaje = mensaje,
                    marcajesConfirmados = it.marcajesConfirmados + if (confirmado) 1 else 0,
                )
            }
            vigilar()
        }
    }

    /** Sin actividad: 30 s y vuelve al inicio; tras marcar, 5 s. */
    private fun vigilar() {
        inactividad?.cancel()
        val s = _ui.value
        if (s.paso == PasoKiosco.NUMERO && s.numero.isEmpty()) return
        val espera = (if (s.paso == PasoKiosco.LISTO) LISTO_MS else INACTIVO_MS) * factorEspera
        inactividad = viewModelScope.launch {
            delay(espera)
            // Un marcaje en curso no se corta: al terminar, `vigilar()` arranca la cuenta otra vez.
            val u = _ui.value
            if (u.ocupado && u.paso == PasoKiosco.ELEGIR) return@launch
            reiniciar()
        }
    }

    private fun revisarInactivo(error: AppError) {
        if (error is AppError.NoAutorizado && error.codigo == "KIOSCO_INACTIVO") {
            inactividad?.cancel()
            entrando?.cancel()
            qrCaduca?.cancel()
            modo.desactivado()
            _ui.value = KioscoUi(mensaje = TextoConTono(mensajeDe(error), Tono.ERROR))
        }
    }

    internal companion object {
        const val INACTIVO_MS = 30_000L
        const val LISTO_MS = 5_000L
    }
}
