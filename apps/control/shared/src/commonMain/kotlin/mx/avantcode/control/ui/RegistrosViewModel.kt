package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import mx.avantcode.control.jornada.Correccion
import mx.avantcode.control.jornada.CuerpoCorreccion
import mx.avantcode.control.jornada.HORA_INICIAL_CORRECCION
import mx.avantcode.control.jornada.JornadaApi
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.MisRegistros
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.ZONA_EMPRESA
import mx.avantcode.control.jornada.duracion
import mx.avantcode.control.jornada.textoCompartirPeriodo
import mx.avantcode.control.jornada.textoRango
import mx.avantcode.control.jornada.validarRango
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.sesion.mensajeDe
import mx.avantcode.core.common.Resultado
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** Formulario «Pedir una corrección». */
data class FormCorreccion(
    /** El marcaje que se corrige; `null` si olvidó marcar. */
    val idOriginal: Int? = null,
    val tipo: TipoMarcaje = TipoMarcaje.ENTRADA,
    /** «AAAA-MM-DD» */
    val fecha: String,
    /** «HH:mm»: el del marcaje que se corrige o [HORA_INICIAL_CORRECCION]; lo que muestra el selector es lo que se envía. */
    val hora: String = HORA_INICIAL_CORRECCION,
    val motivo: String = "",
    val error: String? = null,
    val enviando: Boolean = false,
    /** Fechas permitidas: el último mes (el servidor rechaza las más antiguas). */
    val fechaMinima: String,
    val fechaMaxima: String,
) {
    val titulo: String get() = if (idOriginal != null) "Corregir este registro" else "Pedir una corrección"
}

data class RegistrosUi(
    val desde: String,
    val hasta: String,
    val datos: MisRegistros? = null,
    val correcciones: List<Correccion> = emptyList(),
    val errorCarga: String? = null,
    /** La recarga falló con datos ya en pantalla: se muestra sobre ellos hasta que una recarga salga bien. */
    val errorRecarga: String? = null,
    val recargando: Boolean = false,
    /** Confirmación tras enviar una corrección. */
    val aviso: TextoConTono? = null,
    val formulario: FormCorreccion? = null,
    /** El periodo llega hasta hoy: no hay «siguiente». */
    val enHoy: Boolean = true,
    /** El rango lo eligió la persona (C8), no son los 14 días de las flechas. */
    val rangoLibre: Boolean = false,
    /** Por qué no se aplicó el rango elegido (p. ej. más de 62 días); se muestra en la hoja del selector. */
    val errorRango: String? = null,
) {
    val cargando: Boolean get() = datos == null && errorCarga == null
    val rango: String get() = textoRango(desde, hasta)
    val minutosTotales: Int get() = datos?.jornadas?.sumOf { it.resumen.minutosTrabajados } ?: 0
    /** Cifra «Jornadas» del periodo (A4); `null` mientras no hay datos. */
    val cifraJornadas: String? get() = datos?.jornadas?.size?.toString()
    /** Cifra «Horas trabajadas» del periodo (A4). */
    val cifraHoras: String? get() = datos?.let { duracion(minutosTotales) }
    val resumenPeriodo: String?
        get() = datos?.jornadas?.size?.let { n -> "$n ${if (n == 1) "jornada" else "jornadas"} · ${duracion(minutosTotales)} trabajadas" }

    /** Texto para compartir el periodo (D5); `null` sin datos o sin jornadas (no se muestra el botón). */
    fun textoParaCompartir(de24: Boolean): String? =
        datos?.jornadas?.takeIf { it.isNotEmpty() }?.let { textoCompartirPeriodo(desde, hasta, it, de24) }
}

/**
 * Registros: las jornadas de la persona por periodos de 14 días y sus correcciones.
 * Si olvidó marcar o marcó mal, pide una corrección; la resuelve quien administra.
 */
@OptIn(ExperimentalTime::class)
class RegistrosViewModel internal constructor(
    private val api: JornadaApi,
    private val sesion: SesionControl,
    private val hoy: () -> LocalDate = { Clock.System.todayIn(TimeZone.of(ZONA_EMPRESA)) },
) : ViewModel() {
    private val _ui = MutableStateFlow(periodo(hoy()))
    val ui: StateFlow<RegistrosUi> = _ui.asStateFlow()

    private var carga: Job? = null

    init {
        cargar()
    }

    /** Lanza la carga y regresa cuando termina (para «jalar para recargar»). */
    suspend fun recargar() {
        cargar()
        carga?.join()
    }

    fun cargar() {
        val s = _ui.value
        if (s.recargando) return
        _ui.update { it.copy(recargando = true) }
        carga = viewModelScope.launch {
            val registros = async { api.misRegistros(s.desde, s.hasta) }
            val correcciones = async { api.misCorrecciones() }
            val r = registros.await()
            val c = correcciones.await()
            _ui.update { u ->
                // Si mientras tanto cambió el periodo, esta respuesta ya no aplica.
                if (u.desde != s.desde || u.hasta != s.hasta) return@update u.copy(recargando = false)
                var n = u.copy(recargando = false)
                when (r) {
                    // La más reciente arriba, como la web.
                    is Resultado.Exito -> n = n.copy(
                        datos = r.valor.copy(jornadas = r.valor.jornadas.sortedByDescending { it.fecha }),
                        errorCarga = null,
                        errorRecarga = null,
                    )
                    is Resultado.Fallo ->
                        n = if (n.datos == null) n.copy(errorCarga = mensajeDe(r.error)) else n.copy(errorRecarga = mensajeDe(r.error))
                }
                if (c is Resultado.Exito) n = n.copy(correcciones = c.valor)
                n
            }
            (r as? Resultado.Fallo)?.let { sesion.manejarVencida(it.error) }
            if (_ui.value.desde != s.desde || _ui.value.hasta != s.hasta) cargar()
        }
    }

    fun reintentar() {
        _ui.update { it.copy(errorCarga = null) }
        cargar()
    }

    /** Los 14 días anteriores. */
    fun anterior() = mover(-DIAS)

    fun siguiente() {
        if (!_ui.value.enHoy) mover(DIAS)
    }

    private fun mover(dias: Int) {
        val hasta = LocalDate.parse(_ui.value.hasta).plus(DatePeriod(days = dias))
        val tope = hoy()
        // Si hay una carga en curso, al terminar ve que cambió el periodo y carga el nuevo.
        _ui.update { periodo(if (hasta > tope) tope else hasta).copy(correcciones = it.correcciones, recargando = it.recargando) }
        cargar()
    }

    // ---------- Rango libre (C8) ----------

    /** Límites del selector: hasta hoy y, hacia atrás, un año. */
    val fechaMaximaRango: String get() = hoy().toString()
    val fechaMinimaRango: String get() = hoy().minus(DatePeriod(days = 365)).toString()

    /**
     * Aplica el rango elegido («AAAA-MM-DD»). Si no es válido, deja el mensaje en `errorRango`,
     * no cambia el periodo y regresa `false` (la hoja sigue abierta).
     */
    fun elegirRango(desde: String, hasta: String): Boolean {
        val error = validarRango(desde, hasta, hoy())
        if (error != null) {
            _ui.update { it.copy(errorRango = error) }
            return false
        }
        val (a, b) = if (desde <= hasta) desde to hasta else hasta to desde
        _ui.update {
            RegistrosUi(desde = a, hasta = b, enHoy = LocalDate.parse(b) >= hoy(), rangoLibre = true)
                .copy(correcciones = it.correcciones, recargando = it.recargando)
        }
        cargar()
        return true
    }

    fun descartarErrorRango() = _ui.update { it.copy(errorRango = null) }

    /** Regresa a los últimos 14 días. */
    fun volverAlPeriodo() {
        _ui.update { periodo(hoy()).copy(correcciones = it.correcciones, recargando = it.recargando) }
        cargar()
    }

    private fun periodo(hasta: LocalDate) = RegistrosUi(
        desde = hasta.minus(DatePeriod(days = DIAS - 1)).toString(),
        hasta = hasta.toString(),
        enHoy = hasta >= hoy(),
    )

    // ---------- Corrección ----------

    /** Abre el formulario: vacío («olvidé marcar») o con un marcaje para corregirlo. */
    fun abrirCorreccion(marcaje: Marcaje? = null) {
        val h = hoy()
        _ui.update {
            it.copy(
                aviso = null,
                formulario = FormCorreccion(
                    idOriginal = marcaje?.id,
                    tipo = marcaje?.tipo ?: TipoMarcaje.ENTRADA,
                    fecha = marcaje?.fechaLocal ?: h.toString(),
                    hora = marcaje?.horaLocal ?: HORA_INICIAL_CORRECCION,
                    fechaMinima = h.minus(DatePeriod(days = 31)).toString(),
                    fechaMaxima = h.toString(),
                ),
            )
        }
    }

    /** Mientras se envía no se cierra: la respuesta (o su error) debe llegar al formulario. */
    fun cerrarCorreccion() = _ui.update { if (it.formulario?.enviando == true) it else it.copy(formulario = null) }

    fun cambiarTipo(tipo: TipoMarcaje) = editar { it.copy(tipo = tipo) }
    fun cambiarFecha(fecha: String) = editar { it.copy(fecha = fecha) }
    fun cambiarHora(hora: String) = editar { it.copy(hora = hora) }
    fun cambiarMotivo(motivo: String) = editar { it.copy(motivo = motivo.take(500)) }

    private fun editar(cambio: (FormCorreccion) -> FormCorreccion) =
        _ui.update { s -> s.formulario?.let { s.copy(formulario = cambio(it).copy(error = null)) } ?: s }

    fun enviarCorreccion() {
        val f = _ui.value.formulario ?: return
        if (f.enviando) return
        val error = when {
            !HORA.matches(f.hora) -> "Escribe la hora correcta."
            f.motivo.trim().length < 5 -> "Explica en pocas palabras qué pasó."
            f.fecha < f.fechaMinima || f.fecha > f.fechaMaxima -> "Solo se corrigen registros del último mes."
            else -> null
        }
        if (error != null) {
            _ui.update { s -> s.copy(formulario = s.formulario?.copy(error = error)) }
            return
        }
        _ui.update { it.copy(formulario = f.copy(enviando = true, error = null)) }
        viewModelScope.launch {
            val r = api.pedirCorreccion(CuerpoCorreccion(f.tipo, f.fecha, f.hora, f.motivo.trim(), f.idOriginal))
            when (r) {
                is Resultado.Exito -> {
                    _ui.update {
                        it.copy(
                            formulario = null,
                            aviso = TextoConTono("Enviamos tu corrección. Tu administrador la revisa y te avisamos aquí.", Tono.OK),
                        )
                    }
                    cargar()
                }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    _ui.update { s -> s.copy(formulario = s.formulario?.copy(enviando = false, error = mensajeDe(r.error))) }
                }
            }
        }
    }

    fun descartarAviso() = _ui.update { it.copy(aviso = null) }

    private companion object {
        const val DIAS = 14
        val HORA = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
    }
}
