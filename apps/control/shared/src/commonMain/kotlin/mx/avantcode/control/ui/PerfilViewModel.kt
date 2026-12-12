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
import kotlinx.coroutines.launch
import mx.avantcode.control.jornada.ColaMarcajes
import mx.avantcode.control.jornada.SALIDA_CANCELAR
import mx.avantcode.control.jornada.SALIDA_CONFIRMAR
import mx.avantcode.control.jornada.SALIDA_TITULO
import mx.avantcode.control.jornada.textoSalidaConPendientes
import mx.avantcode.control.red.MonitorRed
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.Perfil
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.core.storage.Preferencias

/** La confirmación al cerrar sesión con marcajes sin enviar (los textos son iguales en las dos plataformas). */
data class ConfirmacionSalida(
    val pendientes: Int,
    val titulo: String = SALIDA_TITULO,
    val texto: String = textoSalidaConPendientes(pendientes),
    val confirmar: String = SALIDA_CONFIRMAR,
    val cancelar: String = SALIDA_CANCELAR,
)

class PerfilViewModel constructor(
    private val sesion: SesionControl,
    private val preferencias: Preferencias,
    private val cola: ColaMarcajes? = null,
    private val red: MonitorRed? = null,
) : ViewModel() {
    val perfil: StateFlow<Perfil?> = sesion.estado
        .map { (it as? EstadoControl.Activa)?.perfil }
        .stateIn(viewModelScope, SharingStarted.Eagerly, (sesion.estado.value as? EstadoControl.Activa)?.perfil)

    private val _aviso = MutableStateFlow<String?>(null)

    /** Resultado de algo hecho fuera de Perfil (contraseña cambiada) que se muestra al volver. */
    val aviso: StateFlow<String?> = _aviso.asStateFlow()

    private val _biometria = MutableStateFlow(preferencias.biometriaActiva)
    val biometriaActiva: StateFlow<Boolean> = _biometria.asStateFlow()

    init {
        // Este ViewModel vive con la actividad: al cambiar la sesión se vuelve a leer la preferencia.
        sesion.estado.onEach {
            _biometria.value = preferencias.biometriaActiva
            if (it !is EstadoControl.Activa) {
                _aviso.value = null
                _confirmacion.value = null
            }
        }.launchIn(viewModelScope)
    }

    fun mostrarAviso(texto: String) {
        _aviso.value = texto
    }

    /** Al salir de Perfil: el aviso ya se vio. */
    fun descartarAviso() {
        _aviso.value = null
    }

    /** La plataforma confirma antes con huella/rostro que el equipo puede usarla. */
    fun cambiarBiometria(activa: Boolean) {
        preferencias.biometriaActiva = activa
        _biometria.value = activa
    }

    private val _confirmacion = MutableStateFlow<ConfirmacionSalida?>(null)

    /** No nulo: la pantalla pregunta si de verdad quiere salir con marcajes sin enviar. */
    val confirmacionSalida: StateFlow<ConfirmacionSalida?> = _confirmacion.asStateFlow()

    private val _comprobando = MutableStateFlow(false)

    /** Se está enviando la cola antes de salir (la pantalla puede desactivar el botón). */
    val comprobandoSalida: StateFlow<Boolean> = _comprobando.asStateFlow()

    /**
     * Lo que hace «Cerrar sesión». Sin marcajes pendientes sale de una vez; con pendientes intenta enviarlos (si hay red)
     * y, si siguen sin enviarse, deja una [confirmacionSalida] para que la persona decida.
     */
    fun pedirCerrarSesion() {
        if (_comprobando.value) return
        val id = sesion.idUsuario
        if (cola == null || id == null || cola.de(id).isEmpty()) return cerrarSesion()
        _comprobando.value = true
        viewModelScope.launch {
            try {
                if (red?.conectado?.value != false) cola.enviar(id)
                val quedan = cola.de(id).size
                if (quedan == 0) cerrarSesion() else _confirmacion.value = ConfirmacionSalida(quedan)
            } finally {
                _comprobando.value = false
            }
        }
    }

    /** «Cerrar sesión de todos modos». */
    fun confirmarSalida() {
        _confirmacion.value = null
        cerrarSesion()
    }

    fun cancelarSalida() {
        _confirmacion.value = null
    }

    fun cerrarSesion() {
        preferencias.biometriaActiva = false
        sesion.cerrarSesion()
    }
}
