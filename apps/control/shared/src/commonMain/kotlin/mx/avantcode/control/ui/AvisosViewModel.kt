package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.avantcode.control.avisos.Aviso
import mx.avantcode.control.avisos.AvisosApi
import mx.avantcode.control.avisos.DestinoAviso
import mx.avantcode.control.avisos.GrupoAvisos
import mx.avantcode.control.avisos.agruparAvisos
import mx.avantcode.control.avisos.textoAviso
import mx.avantcode.control.avisos.PreferenciasAvisos
import mx.avantcode.control.avisos.destinoDe
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.ZONA_EMPRESA
import mx.avantcode.control.jornada.haceCuanto
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.sesion.mensajeDe
import mx.avantcode.core.common.Resultado
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

data class AvisosUi(
    val avisos: List<Aviso>? = null,
    val noLeidos: Int = 0,
    val errorCarga: String? = null,
    /** La recarga falló con avisos ya en pantalla: se muestra encima y se limpia al recargar bien. */
    val errorRecarga: String? = null,
    val recargando: Boolean = false,
    /** Dueño o administrador: puede encender y apagar los avisos automáticos de la empresa. */
    val esAdministrador: Boolean = false,
    val preferencias: PreferenciasAvisos? = null,
    /** Tipo de aviso que se está guardando. */
    val guardando: String? = null,
    val aviso: TextoConTono? = null,
) {
    val cargando: Boolean get() = avisos == null && errorCarga == null
    val insignia: String? get() = when {
        noLeidos <= 0 -> null
        noLeidos > 99 -> "99+"
        else -> noLeidos.toString()
    }
}

/**
 * Avisos: la campana del panel en la app. También da el número de no leídos para la pestaña.
 * Sin push todavía (backend C4–C5): se recarga al abrir la app y cada pocos minutos.
 */
@OptIn(ExperimentalTime::class)
class AvisosViewModel internal constructor(
    private val api: AvisosApi,
    private val sesion: SesionControl,
    private val urlPanel: String,
    private val ahoraMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {
    private val _ui = MutableStateFlow(
        AvisosUi(esAdministrador = (sesion.estado.value as? EstadoControl.Activa)?.perfil?.usuario?.esAdministrador == true),
    )
    val ui: StateFlow<AvisosUi> = _ui.asStateFlow()

    init {
        cargar()
    }

    private var carga: Job? = null

    fun cargar() {
        lanzarCarga()
    }

    /** Para jalar para recargar: regresa cuando termina la carga (la plataforma muestra su indicador mientras). */
    suspend fun recargar() {
        lanzarCarga().join()
    }

    private fun lanzarCarga(): Job {
        carga?.takeIf { it.isActive }?.let { return it }
        _ui.update { it.copy(recargando = true, aviso = null) }
        val trabajo = viewModelScope.launch {
            try {
                when (val r = api.lista()) {
                    is Resultado.Exito -> _ui.update {
                        it.copy(avisos = r.valor.avisos, noLeidos = r.valor.noLeidos, errorCarga = null, errorRecarga = null)
                    }
                    is Resultado.Fallo -> {
                        sesion.manejarVencida(r.error)
                        val texto = mensajeDe(r.error)
                        _ui.update { if (it.avisos == null) it.copy(errorCarga = texto) else it.copy(errorRecarga = texto) }
                    }
                }
                if (_ui.value.esAdministrador && _ui.value.preferencias == null) {
                    (api.preferencias() as? Resultado.Exito)?.let { p -> _ui.update { it.copy(preferencias = p.valor) } }
                }
            } finally {
                _ui.update { it.copy(recargando = false) }
            }
        }
        carga = trabajo
        return trabajo
    }

    fun reintentar() {
        _ui.update { it.copy(errorCarga = null, errorRecarga = null) }
        cargar()
    }

    fun hace(aviso: Aviso): String = haceCuanto(aviso.creadoEn, ahoraMs())

    /** Avisos en «Hoy» y «Anteriores» (E5). */
    fun grupos(avisos: List<Aviso>): List<GrupoAvisos> = agruparAvisos(avisos, ahoraMs())

    /** Texto del aviso con fechas y horas en formato local (E12); [de24]: formato de hora del teléfono. */
    fun texto(aviso: Aviso, de24: Boolean): String =
        textoAviso(aviso.texto, de24, Instant.fromEpochMilliseconds(ahoraMs()).toLocalDateTime(TimeZone.of(ZONA_EMPRESA)).year)

    /** Gestiona la jornada del equipo (D7): sus avisos de gestión abren la pestaña Equipo (F5). */
    private val gestiona: Boolean = (sesion.estado.value as? EstadoControl.Activa)?.perfil?.usuario?.gestiona == true

    fun destino(aviso: Aviso): DestinoAviso? = destinoDe(aviso.enlace, urlPanel, aviso.tipo, gestiona)

    /** Al tocarlo: queda leído (aquí y en el servidor). La plataforma navega a [destino]. */
    fun abrir(aviso: Aviso) {
        if (aviso.leido) return
        _ui.update { s ->
            s.copy(
                avisos = s.avisos?.map { if (it.id == aviso.id) it.copy(leido = true) else it },
                noLeidos = (s.noLeidos - 1).coerceAtLeast(0),
            )
        }
        viewModelScope.launch { api.marcarLeidos(listOf(aviso.id)) }
    }

    /** Deslizar o acción del lector (E4): queda leído sin navegar. */
    fun marcarLeido(aviso: Aviso) = abrir(aviso)

    fun marcarTodos() {
        if (_ui.value.noLeidos == 0) return
        val antes = _ui.value
        _ui.update { s -> s.copy(avisos = s.avisos?.map { it.copy(leido = true) }, noLeidos = 0) }
        viewModelScope.launch {
            val r = api.marcarTodos()
            if (r is Resultado.Fallo) {
                sesion.manejarVencida(r.error)
                _ui.update { it.copy(avisos = antes.avisos, noLeidos = antes.noLeidos, aviso = TextoConTono(mensajeDe(r.error), Tono.ERROR)) }
            }
        }
    }

    /** Enciende o apaga un aviso automático para toda la empresa. */
    fun cambiarPreferencia(tipo: String, activo: Boolean) {
        val p = _ui.value.preferencias ?: return
        if (_ui.value.guardando != null) return
        _ui.update { s -> s.copy(guardando = tipo, aviso = null, preferencias = p.copy(tipos = p.tipos.map { if (it.id == tipo) it.copy(activo = activo) else it })) }
        viewModelScope.launch {
            when (val r = api.cambiarPreferencia(tipo, activo)) {
                is Resultado.Exito -> _ui.update { it.copy(guardando = null, preferencias = p.copy(canales = r.valor.canales, tipos = r.valor.tipos)) }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    _ui.update { it.copy(guardando = null, preferencias = p, aviso = TextoConTono(mensajeDe(r.error), Tono.ERROR)) }
                }
            }
        }
    }

    fun descartarAviso() = _ui.update { it.copy(aviso = null) }
}
