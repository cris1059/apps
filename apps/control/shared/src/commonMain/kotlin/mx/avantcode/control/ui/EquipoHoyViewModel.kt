package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.avantcode.control.equipo.EquipoApi
import mx.avantcode.control.equipo.EquipoDia
import mx.avantcode.control.equipo.FiltroEquipo
import mx.avantcode.control.equipo.PersonaEquipo
import mx.avantcode.control.equipo.filtrar
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.sesion.mensajeDe
import mx.avantcode.core.common.Resultado

data class EquipoHoyUi(
    val datos: EquipoDia? = null,
    val filtro: FiltroEquipo = FiltroEquipo.TODOS,
    val errorCarga: String? = null,
    val errorRecarga: String? = null,
    val recargando: Boolean = false,
) {
    val cargando: Boolean get() = datos == null && errorCarga == null
    /** Las personas del filtro elegido, en el orden del servidor (por nombre). */
    val personas: List<PersonaEquipo> get() = datos?.let { filtrar(it.personas, filtro) } ?: emptyList()
    val sinPersonas: Boolean get() = datos?.personas?.isEmpty() == true
}

/**
 * «Equipo hoy» (D7: F4): quién trabaja, descansa, salió o no ha llegado, con retardos y fuera de zona.
 * La plataforma lo recarga al abrirlo y cada minuto mientras está a la vista, como la web.
 */
class EquipoHoyViewModel internal constructor(
    private val api: EquipoApi,
    private val sesion: SesionControl,
    /** Panel web (`…/panel`), para «Más en la web» (F6). */
    val urlPanel: String,
) : ViewModel() {
    private val _ui = MutableStateFlow(EquipoHoyUi())
    val ui: StateFlow<EquipoHoyUi> = _ui.asStateFlow()

    private var carga: Job? = null

    init {
        cargar()
    }

    fun cargar() {
        lanzarCarga()
    }

    suspend fun recargar() {
        lanzarCarga().join()
    }

    fun reintentar() {
        _ui.update { it.copy(errorCarga = null, errorRecarga = null) }
        cargar()
    }

    fun elegirFiltro(filtro: FiltroEquipo) {
        _ui.update { it.copy(filtro = filtro) }
    }

    /** Lo que abre «Abrir el panel». */
    val enlacePanel: String get() = urlPanel.trimEnd('/') + "/panel"

    private fun lanzarCarga(): Job {
        carga?.takeIf { it.isActive }?.let { return it }
        _ui.update { it.copy(recargando = true) }
        val trabajo = viewModelScope.launch {
            try {
                when (val r = api.equipoHoy()) {
                    is Resultado.Exito -> _ui.update { it.copy(datos = r.valor, errorCarga = null, errorRecarga = null) }
                    is Resultado.Fallo -> {
                        sesion.manejarVencida(r.error)
                        val texto = mensajeDe(r.error)
                        _ui.update { if (it.datos == null) it.copy(errorCarga = texto) else it.copy(errorRecarga = texto) }
                    }
                }
            } finally {
                _ui.update { it.copy(recargando = false) }
            }
        }
        carga = trabajo
        return trabajo
    }
}
