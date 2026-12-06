package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.Perfil
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.core.storage.Preferencias

class PerfilViewModel(
    private val sesion: SesionControl,
    private val preferencias: Preferencias,
) : ViewModel() {
    val perfil: StateFlow<Perfil?> = sesion.estado
        .map { (it as? EstadoControl.Activa)?.perfil }
        .stateIn(viewModelScope, SharingStarted.Eagerly, (sesion.estado.value as? EstadoControl.Activa)?.perfil)

    private val _biometria = MutableStateFlow(preferencias.biometriaActiva)
    val biometriaActiva: StateFlow<Boolean> = _biometria.asStateFlow()

    init {
        // Este ViewModel vive con la actividad: al cambiar la sesión se vuelve a leer la preferencia.
        sesion.estado.onEach { _biometria.value = preferencias.biometriaActiva }.launchIn(viewModelScope)
    }

    /** La plataforma confirma antes con huella/rostro que el equipo puede usarla. */
    fun cambiarBiometria(activa: Boolean) {
        preferencias.biometriaActiva = activa
        _biometria.value = activa
    }

    fun cerrarSesion() {
        preferencias.biometriaActiva = false
        sesion.cerrarSesion()
    }
}
