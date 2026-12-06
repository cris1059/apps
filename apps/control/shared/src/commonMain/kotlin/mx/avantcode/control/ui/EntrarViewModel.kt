package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.sesion.mensajeDe

data class EntrarUi(
    val correo: String = "",
    val contrasena: String = "",
    val enviando: Boolean = false,
    val error: String? = null,
) {
    val puedeEnviar: Boolean get() = !enviando && correo.contains('@') && contrasena.isNotEmpty()
}

class EntrarViewModel(private val sesion: SesionControl) : ViewModel() {
    private val _ui = MutableStateFlow(EntrarUi())
    val ui: StateFlow<EntrarUi> = _ui.asStateFlow()

    // Sin trim aquí: el campo no debe cambiar mientras se escribe. SesionControl normaliza al enviar.
    fun cambiarCorreo(v: String) = _ui.update { it.copy(correo = v, error = null) }
    fun cambiarContrasena(v: String) = _ui.update { it.copy(contrasena = v, error = null) }

    fun entrar() {
        val actual = _ui.value
        if (!actual.puedeEnviar) return
        _ui.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            val error = sesion.entrar(actual.correo, actual.contrasena)
            // Con éxito la navegación cambia sola (SesionControl.estado); se borra la contraseña del formulario.
            _ui.update { if (error == null) EntrarUi(correo = it.correo) else it.copy(enviando = false, error = mensajeDe(error)) }
        }
    }
}
