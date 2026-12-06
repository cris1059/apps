package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.avantcode.control.sesion.AuthApi
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.sesion.mensajeDe
import mx.avantcode.core.common.Resultado

data class PinUi(
    val pin: String = "",
    val confirmacion: String = "",
    val contrasena: String = "",
    val error: String? = null,
    val enviando: Boolean = false,
    /** Listo: el número de empleado con el que se identifica en el kiosco. */
    val listo: String? = null,
)

/** PIN del kiosco (`POST /api/cuenta/pin`): con su número de empleado y este PIN marca en la tableta. */
class PinViewModel internal constructor(private val api: AuthApi, private val sesion: SesionControl) : ViewModel() {
    private val _ui = MutableStateFlow(PinUi())
    val ui: StateFlow<PinUi> = _ui.asStateFlow()

    fun cambiarPin(v: String) = _ui.update { it.copy(pin = v.filter(Char::isDigit).take(6), error = null) }
    fun cambiarConfirmacion(v: String) = _ui.update { it.copy(confirmacion = v.filter(Char::isDigit).take(6), error = null) }
    fun cambiarContrasena(v: String) = _ui.update { it.copy(contrasena = v, error = null) }
    fun reiniciar() = _ui.update { PinUi() }

    fun guardar() {
        val s = _ui.value
        if (s.enviando) return
        val error = errorDePin(s.pin) ?: when {
            s.confirmacion != s.pin -> "Los PIN no coinciden."
            s.contrasena.isEmpty() -> "Escribe tu contraseña."
            else -> null
        }
        if (error != null) return _ui.update { it.copy(error = error) }
        _ui.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            when (val r = api.cambiarPin(s.pin, s.contrasena)) {
                is Resultado.Exito -> _ui.update { PinUi(listo = r.valor.numeroEmpleado.orEmpty()) }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    _ui.update { it.copy(enviando = false, contrasena = "", error = mensajeDe(r.error)) }
                }
            }
        }
    }
}

/** Mismas reglas que el servidor: 4 a 6 números, ni repetidos ni seguidos. */
fun errorDePin(pin: String): String? = when {
    !Regex("^\\d{4,6}$").matches(pin) -> "El PIN son 4 a 6 números."
    pin.all { it == pin[0] } || "0123456789".contains(pin) || "9876543210".contains(pin) -> "Elige un PIN menos obvio (no repetido ni seguido)."
    else -> null
}
