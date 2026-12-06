package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import mx.avantcode.control.config.RevisarVersion
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.core.storage.Preferencias

/** Raíz de la navegación: cada plataforma muestra la pantalla que corresponde a [estado]. */
class RaizViewModel internal constructor(
    private val sesion: SesionControl,
    private val preferencias: Preferencias,
    private val revisarVersion: RevisarVersion? = null,
) : ViewModel() {
    val estado: StateFlow<EstadoControl> = sesion.estado

    /** Mensaje de «actualiza la app» si esta versión es menor que la mínima del servidor (`/app-config`). */
    private val _actualizar = MutableStateFlow<String?>(null)
    val actualizar: StateFlow<String?> = _actualizar.asStateFlow()

    init {
        // Sin sesión (la cerró, venció o la cerró el bloqueo), el desbloqueo con huella se apaga:
        // la siguiente persona que entre lo activa de nuevo si quiere. Si no, se bloquearía recién entrando.
        sesion.estado.onEach { if (it is EstadoControl.SinSesion) preferencias.biometriaActiva = false }.launchIn(viewModelScope)
        if (sesion.estado.value is EstadoControl.Iniciando) viewModelScope.launch { sesion.restaurar() }
        revisarVersion?.let { revisar -> viewModelScope.launch { _actualizar.value = revisar() } }
    }

    fun cerrarSesion() = sesion.cerrarSesion()
}
