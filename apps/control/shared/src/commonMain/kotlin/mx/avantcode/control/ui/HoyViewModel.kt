package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.avantcode.control.jornada.BuzonEnlaces
import mx.avantcode.control.jornada.CuerpoMarcar
import mx.avantcode.control.jornada.FalloUbicacion
import mx.avantcode.control.jornada.HOY_ACEPTA_AVISO_PRIMERO
import mx.avantcode.control.jornada.HOY_SIN_JORNADA
import mx.avantcode.control.jornada.HOY_SIN_JORNADA_DUENO
import mx.avantcode.control.jornada.HOY_SIN_PERMISO_UBICACION
import mx.avantcode.control.jornada.Hoy
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.JornadaApi
import mx.avantcode.control.jornada.MetodoMarcaje
import mx.avantcode.control.jornada.OpcionesUbicacion
import mx.avantcode.control.jornada.ProveedorUbicacion
import mx.avantcode.control.jornada.ResultadoUbicacion
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.claveDelQR
import mx.avantcode.control.jornada.estadoJornada
import mx.avantcode.control.jornada.horaEn
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.sesion.mensajeDe
import mx.avantcode.core.common.AppError
import mx.avantcode.core.common.Resultado
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

enum class PasoMarcaje(val texto: String) {
    UBICANDO("Obteniendo tu ubicación…"),
    GUARDANDO("Guardando…"),
}

data class HoyUi(
    val datos: Hoy? = null,
    /** Error al cargar sin datos previos (con datos, una recarga fallida no tapa la pantalla). */
    val errorCarga: String? = null,
    /** Jalar para recargar en curso (la pantalla muestra su indicador). */
    val recargando: Boolean = false,
    /** Una recarga manual falló con datos en pantalla: se muestra encima de ellos y se limpia al recargar bien. */
    val errorRecarga: String? = null,
    /** El [aviso] es «sin permiso de ubicación»: la pantalla ofrece abrir los ajustes. */
    val permisoNegado: Boolean = false,
    /** La persona es dueña de la empresa (la web le explica distinto que no registra jornada). */
    val esDueno: Boolean = false,
    val marcando: TipoMarcaje? = null,
    val paso: PasoMarcaje? = null,
    /** Resultado del último marcaje o error a mostrar. */
    val aviso: TextoConTono? = null,
    val aceptandoAviso: Boolean = false,
    /** Clave del QR del kiosco leída y aún sin usar (vence en ~1 minuto). */
    val qr: String? = null,
    /** Hora del servidor menos la del teléfono, en ms. */
    val desfaseMs: Long = 0,
    /** Hora del teléfono (ms) cuando llegaron [datos]. */
    val cargadoEnMs: Long = 0,
) {
    val cargando: Boolean get() = datos == null && errorCarga == null

    /** Por qué la persona no ve botones de marcaje cuando [Hoy.registraJornada] es falso. */
    val textoSinJornada: String get() = if (esDueno) HOY_SIN_JORNADA_DUENO else HOY_SIN_JORNADA

    /** Marcajes del día con el más reciente arriba, como la web. */
    val registrosRecientesPrimero: List<Marcaje>
        get() = datos?.let { d -> d.marcajes.ifEmpty { d.hoy } }.orEmpty().reversed()

    /** Cambia el [aviso] (o lo quita) y apaga [permisoNegado]. */
    fun conAviso(nuevo: TextoConTono?): HoyUi = copy(aviso = nuevo, permisoNegado = false)

    /** Botones de marcaje. «Solo kiosco»: salen hasta leer el QR (el servidor también lo exige). */
    val botones: List<TipoMarcaje>
        get() {
            val d = datos ?: return emptyList()
            if (!d.registraJornada || !d.aceptoUbicacion) return emptyList()
            if (d.metodoMarcaje == MetodoMarcaje.KIOSCO && qr == null) return emptyList()
            return d.siguientes
        }

    fun esPrincipal(tipo: TipoMarcaje): Boolean =
        tipo == TipoMarcaje.ENTRADA || tipo == TipoMarcaje.SALIDA || datos?.siguientes?.size == 1

    val puedeEscanearQR: Boolean
        get() {
            val d = datos ?: return false
            return d.registraJornada && d.aceptoUbicacion && d.siguientes.isNotEmpty() && qr == null &&
                d.metodoMarcaje != MetodoMarcaje.APP && d.hayKiosco
        }

    /** Nota para quien solo puede marcar en el kiosco. */
    val notaKiosco: String?
        get() {
            val d = datos ?: return null
            if (!d.aceptoUbicacion || d.metodoMarcaje != MetodoMarcaje.KIOSCO || qr != null || d.siguientes.isEmpty()) return null
            return if (d.hayKiosco) {
                "Tu empresa te pide marcar en el kiosco de tu sucursal: escanea su QR o usa tu número y tu PIN en la tableta."
            } else {
                "Tu empresa te pide marcar en el kiosco, pero aún no hay uno activo. Avísale a quien administra."
            }
        }

    private fun corriendo(): Boolean = datos?.resumen?.let { it.abierta && !it.enDescanso } == true

    fun estado(ahoraMs: Long, de24: Boolean = true): TextoConTono? = datos?.let {
        estadoJornada(it, if (corriendo()) ((ahoraMs - cargadoEnMs) / 60_000).toInt() else 0, de24)
    }

    fun horaServidor(ahoraMs: Long): String = datos?.let { horaEn(it.zona, ahoraMs + desfaseMs) }.orEmpty()

    /** Tiempo trabajado, al segundo, mientras la jornada corre. */
    fun segundosTrabajados(ahoraMs: Long): Long {
        val d = datos ?: return 0
        d.terminada?.let { return it.minutos * 60L }
        val base = (d.resumen?.minutosTrabajados ?: 0) * 60L
        return if (corriendo()) base + (ahoraMs - cargadoEnMs).coerceAtLeast(0) / 1000 else base
    }
}

/**
 * Pantalla Hoy: el día de la persona y sus marcajes con GPS o con el QR del kiosco.
 * La plataforma pide el permiso de ubicación antes de [marcar] / [alLeerQR]; aquí se usa [ProveedorUbicacion].
 */
@OptIn(ExperimentalTime::class)
class HoyViewModel internal constructor(
    private val api: JornadaApi,
    private val sesion: SesionControl,
    private val ubicacion: ProveedorUbicacion,
    private val buzon: BuzonEnlaces,
    private val ahoraMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {
    private val _ui = MutableStateFlow(
        HoyUi(esDueno = (sesion.estado.value as? EstadoControl.Activa)?.perfil?.usuario?.rol == "dueno"),
    )
    val ui: StateFlow<HoyUi> = _ui.asStateFlow()

    /** Enlace del kiosco que llegó de fuera (la pantalla pide el permiso y llama [usarEnlace]). */
    val enlacePendiente: StateFlow<String?> = buzon.qr

    private var cargando = false
    private var trabajoCarga: Job? = null

    init {
        cargar()
    }

    /** Carga o recarga el día (al entrar, al volver a la app y cada minuto). */
    fun cargar() {
        if (cargando) return
        cargando = true
        trabajoCarga = viewModelScope.launch {
            when (val r = api.hoy()) {
                is Resultado.Exito -> {
                    val local = ahoraMs()
                    val servidor = runCatching { Instant.parse(r.valor.ahora).toEpochMilliseconds() }.getOrNull()
                    _ui.update {
                        it.copy(
                            datos = r.valor,
                            errorCarga = null,
                            errorRecarga = null,
                            desfaseMs = servidor?.let { s -> s - local } ?: 0,
                            cargadoEnMs = local,
                        )
                    }
                }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    _ui.update {
                        when {
                            it.datos == null -> it.copy(errorCarga = mensajeDe(r.error))
                            // Solo una recarga que pidió la persona avisa del fallo; las automáticas son silenciosas.
                            it.recargando -> it.copy(errorRecarga = mensajeDe(r.error))
                            else -> it
                        }
                    }
                }
            }
            cargando = false
        }
    }

    /**
     * Jalar para recargar: regresa cuando termina la carga (SKIE la expone como `async`).
     * Si falla con datos en pantalla, deja [HoyUi.errorRecarga].
     */
    suspend fun recargar() {
        _ui.update { it.copy(recargando = true, errorRecarga = null) }
        cargar()
        trabajoCarga?.join()
        _ui.update { it.copy(recargando = false) }
    }

    fun reintentar() {
        _ui.update { it.copy(errorCarga = null) }
        cargar()
    }

    fun aceptarAvisoUbicacion() {
        if (_ui.value.aceptandoAviso) return
        _ui.update { it.conAviso(null).copy(aceptandoAviso = true) }
        viewModelScope.launch {
            when (val r = api.aceptarAvisoUbicacion()) {
                is Resultado.Exito -> _ui.update { s -> s.copy(aceptandoAviso = false, datos = s.datos?.copy(aceptoUbicacion = true)) }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    _ui.update { it.conAviso(TextoConTono(mensajeDe(r.error), Tono.ERROR)).copy(aceptandoAviso = false) }
                }
            }
            cargar()
        }
    }

    fun marcar(tipo: TipoMarcaje) = marcarCon(tipo, _ui.value.qr)

    /** Texto leído por la cámara. Si solo hay una opción (o es la entrada) marca de una vez; si no, la persona elige. */
    fun alLeerQR(texto: String?) {
        val clave = claveDelQR(texto)
        if (clave == null) {
            _ui.update {
                it.conAviso(TextoConTono("Ese código no es de un kiosco de AvantCode Control. Apunta al QR que muestra la tableta de tu sucursal.", Tono.ERROR))
            }
            return
        }
        if (!avisoAceptado()) return
        usarClave(clave)
    }

    /** Toma el enlace del kiosco que abrió la app. Sin aceptar el aviso de ubicación se queda pendiente. */
    fun usarEnlace() {
        if (_ui.value.datos == null || !avisoAceptado()) return
        buzon.tomarQR()?.let(::usarClave)
    }

    /** Antes de aceptar el aviso de ubicación nada marca: la pantalla ya lo muestra y aquí se explica por qué. */
    private fun avisoAceptado(): Boolean {
        if (_ui.value.datos?.aceptoUbicacion != false) return true
        _ui.update { it.conAviso(TextoConTono(HOY_ACEPTA_AVISO_PRIMERO, Tono.INFO)) }
        return false
    }

    fun cancelarQR() = _ui.update { it.conAviso(null).copy(qr = null) }

    fun descartarAviso() = _ui.update { it.conAviso(null) }

    /** Un error de la plataforma (lector de QR no disponible…). */
    fun mostrarError(mensaje: String) = _ui.update { it.conAviso(TextoConTono(mensaje, Tono.ERROR)) }

    /** La persona negó el permiso de ubicación: mensaje con acceso a los ajustes ([HoyUi.permisoNegado]). */
    fun permisoUbicacionNegado() = _ui.update { it.conAviso(TextoConTono(HOY_SIN_PERMISO_UBICACION, Tono.ERROR)).copy(permisoNegado = true) }

    private fun usarClave(clave: String) {
        val s = _ui.value.datos?.siguientes.orEmpty()
        _ui.update { it.copy(qr = clave) }
        when {
            TipoMarcaje.ENTRADA in s -> marcarCon(TipoMarcaje.ENTRADA, clave)
            s.size == 1 -> marcarCon(s.single(), clave)
            s.isEmpty() -> _ui.update { it.conAviso(TextoConTono("Por hoy no tienes nada que registrar.", Tono.INFO)).copy(qr = null) }
            else -> _ui.update { it.conAviso(TextoConTono("Código del kiosco leído: elige qué registrar.", Tono.INFO)) }
        }
    }

    private fun marcarCon(tipo: TipoMarcaje, codigo: String?) {
        if (_ui.value.marcando != null) return
        _ui.update { it.conAviso(null).copy(marcando = tipo, paso = PasoMarcaje.UBICANDO) }
        viewModelScope.launch {
            val lectura = when (val u = ubicacion.actual(if (codigo != null) OpcionesUbicacion.RAPIDA else OpcionesUbicacion.NORMAL)) {
                is ResultadoUbicacion.Lista -> u.lectura
                is ResultadoUbicacion.Fallo -> {
                    terminar(TextoConTono(u.motivo.mensaje, Tono.ERROR), permisoNegado = u.motivo == FalloUbicacion.SIN_PERMISO)
                    return@launch
                }
            }
            _ui.update { it.copy(paso = PasoMarcaje.GUARDANDO) }
            val cuerpo = CuerpoMarcar(
                tipo = tipo,
                latitud = lectura.latitud,
                longitud = lectura.longitud,
                precision = lectura.precision,
                horaDispositivo = Clock.System.now().toString(),
                qr = codigo,
            )
            when (val r = api.marcar(cuerpo)) {
                is Resultado.Exito -> {
                    val tono = if (r.valor.ubicacion.fueraDeZona) Tono.AVISO else Tono.OK
                    _ui.update { s ->
                        s.copy(
                            qr = if (codigo != null) null else s.qr,
                            datos = s.datos?.copy(siguientes = r.valor.siguientes),
                        )
                    }
                    terminar(TextoConTono(r.valor.mensaje, tono))
                    cargar()
                }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    val codigoError = (r.error as? AppError.Servidor)?.codigo
                    if (codigoError == "QR") _ui.update { it.copy(qr = null) }
                    terminar(TextoConTono(mensajeDe(r.error), Tono.ERROR))
                    if (codigoError in RECARGAN) cargar()
                }
            }
        }
    }

    private fun terminar(aviso: TextoConTono, permisoNegado: Boolean = false) =
        _ui.update { it.conAviso(aviso).copy(marcando = null, paso = null, permisoNegado = permisoNegado) }

    private companion object {
        /** Con estos códigos lo que muestra la pantalla ya no es cierto: se recarga el día. */
        val RECARGAN = setOf("ORDEN", "JORNADA_TERMINADA", "AVISO_UBICACION", "SIN_REGISTRO", "SOLO_KIOSCO", "SOLO_APP")
    }
}
