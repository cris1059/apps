package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.avantcode.control.actividades.Actividad
import mx.avantcode.control.actividades.ActividadesApi
import mx.avantcode.control.actividades.EstadoActividad
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.sesion.mensajeDe
import mx.avantcode.core.common.Resultado

/** Un estado con sus actividades, para «Ver todas» (la web las agrupa en cuatro columnas). */
data class GrupoActividades(val estado: EstadoActividad, val actividades: List<Actividad>)

data class ActividadesUi(
    /** `null` mientras no ha llegado la primera respuesta. */
    val actividades: List<Actividad>? = null,
    /** La que se está avanzando (su botón se deshabilita). */
    val cambiando: Int? = null,
    /** Error de carga o al avanzar; se muestra en la tarjeta hasta la siguiente acción. */
    val error: String? = null,
) {
    /** La tarjeta de Hoy solo ocupa espacio si la persona tiene actividades (D4). */
    val mostrarEnHoy: Boolean get() = !actividades.isNullOrEmpty()
    /**
     * Las que aún le tocan o esperan revisión: primero las que tiene que hacer y, entre ellas, las de fecha
     * límite más próxima (las sin fecha al final; el servidor las pone primero). Las «en revisión» al último.
     */
    val abiertas: List<Actividad>
        get() = actividades.orEmpty()
            .filter { it.estadoActividad != EstadoActividad.COMPLETADA }
            .sortedWith(compareBy({ it.estadoActividad == EstadoActividad.EN_REVISION }, { it.fechaLimite == null }, { it.fechaLimite }))
    /** Las que se ven en la tarjeta de Hoy; el resto, en «Ver todas». */
    val enHoy: List<Actividad> get() = abiertas.take(MAXIMO_EN_HOY)
    val hayMas: Boolean get() = actividades.orEmpty().size > enHoy.size
    /** Los cuatro estados con sus actividades, sin los vacíos. */
    val grupos: List<GrupoActividades>
        get() = EstadoActividad.entries
            .map { e -> GrupoActividades(e, actividades.orEmpty().filter { it.estadoActividad == e }) }
            .filter { it.actividades.isNotEmpty() }

    companion object {
        const val MAXIMO_EN_HOY = 3
    }
}

/**
 * «Mis actividades» (C5, D4): tarjeta en Hoy con las abiertas y «Ver todas» en una hoja.
 * La persona las avanza Pendiente → En progreso → En revisión; quien se la asignó la completa.
 */
class ActividadesViewModel internal constructor(
    private val api: ActividadesApi,
    private val sesion: SesionControl,
) : ViewModel() {
    private val _ui = MutableStateFlow(ActividadesUi())
    val ui: StateFlow<ActividadesUi> = _ui.asStateFlow()

    private var carga: Job? = null

    init {
        cargar()
    }

    fun cargar() {
        if (carga?.isActive == true) return
        carga = viewModelScope.launch {
            when (val r = api.mias()) {
                is Resultado.Exito -> _ui.update { it.copy(actividades = r.valor, error = null) }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    // Sin datos todavía, la tarjeta no se muestra: un error aquí no debe tapar Hoy.
                    _ui.update { if (it.actividades == null) it else it.copy(error = mensajeDe(r.error)) }
                }
            }
        }
    }

    suspend fun recargar() {
        cargar()
        carga?.join()
    }

    /** «Empezar» o «Enviar a revisión». Si ya no se puede avanzar desde la app, no pide nada al servidor. */
    fun avanzar(id: Int) {
        val s = _ui.value
        if (s.cambiando != null) return
        val a = s.actividades?.firstOrNull { it.id == id } ?: return
        val siguiente = a.siguiente ?: run {
            _ui.update { it.copy(error = TRANSICION_INVALIDA) }
            return
        }
        _ui.update { it.copy(cambiando = id, error = null) }
        viewModelScope.launch {
            when (val r = api.cambiarEstado(id, siguiente)) {
                is Resultado.Exito -> _ui.update { u ->
                    u.copy(cambiando = null, actividades = u.actividades?.map { if (it.id == id) r.valor else it })
                }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    // Quizá alguien más la cambió: se recarga y después se muestra el porqué.
                    cargar()
                    carga?.join()
                    _ui.update { it.copy(cambiando = null, error = mensajeDe(r.error)) }
                }
            }
        }
    }

    fun descartarError() = _ui.update { it.copy(error = null) }

    private companion object {
        const val TRANSICION_INVALIDA = "Pásala a «En revisión»: quien te la asignó la da por completada."
    }
}
