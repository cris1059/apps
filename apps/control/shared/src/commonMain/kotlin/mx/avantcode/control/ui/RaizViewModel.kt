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
import mx.avantcode.control.jornada.ColaMarcajes
import mx.avantcode.control.push.RegistroPush
import mx.avantcode.control.red.MonitorRed
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.core.storage.Preferencias

/**
 * Raíz de la navegación: cada plataforma muestra la pantalla que corresponde a [estado].
 * Vive lo que la app: con sesión activa registra el token push ([registroPush]) y, cuando vuelve la red ([red]),
 * envía la cola de marcajes sin conexión ([cola]).
 */
class RaizViewModel internal constructor(
    private val sesion: SesionControl,
    private val preferencias: Preferencias,
    private val revisarVersion: RevisarVersion? = null,
    private val registroPush: RegistroPush? = null,
    private val cola: ColaMarcajes? = null,
    private val red: MonitorRed? = null,
) : ViewModel() {
    val estado: StateFlow<EstadoControl> = sesion.estado

    /** Mensaje de «actualiza la app» si esta versión es menor que la mínima del servidor (`/app-config`). */
    private val _actualizar = MutableStateFlow<String?>(null)
    val actualizar: StateFlow<String?> = _actualizar.asStateFlow()

    init {
        // Sin sesión (la cerró, venció o la cerró el bloqueo), el desbloqueo con huella se apaga:
        // la siguiente persona que entre lo activa de nuevo si quiere. Si no, se bloquearía recién entrando.
        sesion.estado.onEach {
            if (it is EstadoControl.SinSesion) preferencias.biometriaActiva = false
            if (it is EstadoControl.Activa) registroPush?.let { push -> viewModelScope.launch { push.registrar(it.perfil.usuario.id) } }
        }.launchIn(viewModelScope)
        red?.conectado?.onEach { conectado -> if (conectado) enviarCola() }?.launchIn(viewModelScope)
        if (sesion.estado.value is EstadoControl.Iniciando) viewModelScope.launch { sesion.restaurar() }
        revisarVersion?.let { revisar -> viewModelScope.launch { _actualizar.value = revisar() } }
    }

    fun cerrarSesion() = sesion.cerrarSesion()

    private fun enviarCola() {
        val c = cola ?: return
        val id = sesion.idUsuario ?: return
        if (c.de(id).isNotEmpty()) viewModelScope.launch { c.enviar(id) }
    }
}
