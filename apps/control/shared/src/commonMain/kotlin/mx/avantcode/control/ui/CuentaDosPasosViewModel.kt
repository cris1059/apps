package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.avantcode.control.sesion.AuthApi
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.sesion.mensajeDe
import mx.avantcode.core.common.Resultado

/** Paso de la hoja de dos pasos en Perfil. */
enum class PasoDosPasos {
    /** Pidiendo el secreto al servidor. */
    CARGANDO,

    /** QR + clave + campo del código (activar). */
    ESCANEAR,

    /** Activada: se muestran los códigos de respaldo una sola vez. */
    RESPALDO,

    /** Contraseña + código (desactivar). */
    DESACTIVAR,

    /** No se pudo iniciar (sin red, ya activa…): `error` dice por qué. */
    ERROR,

    /** Terminó (desactivada, o el usuario cerró tras guardar los códigos). */
    LISTO,
}

data class CuentaDosPasosUi(
    val paso: PasoDosPasos = PasoDosPasos.CARGANDO,
    /** Clave TOTP (para escribirla a mano) y enlace `otpauth://` (para el QR). */
    val secreto: String = "",
    val enlace: String = "",
    val codigo: String = "",
    val contrasena: String = "",
    /** `false` si entra solo desde Mi AvantCode: desactivar pide solo el código. */
    val pideContrasena: Boolean = true,
    val codigos: List<String> = emptyList(),
    val enviando: Boolean = false,
    val error: String? = null,
) {
    val puedeConfirmar: Boolean get() = !enviando && codigo.length == 6
    val puedeDesactivar: Boolean get() = !enviando && codigo.length == 6 && (!pideContrasena || contrasena.isNotEmpty())
}

/**
 * Verificación en dos pasos desde Perfil (`/api/cuenta/dos-pasos/iniciar|confirmar|desactivar`), como `ActivarDosPasos`
 * de la web. Al activarla o desactivarla actualiza el perfil de la sesión para que la fila cambie de estado.
 * (El de entrar, con el desafío del login, es [DosPasosViewModel].)
 */
class CuentaDosPasosViewModel internal constructor(private val api: AuthApi, private val sesion: SesionControl) : ViewModel() {
    private val _ui = MutableStateFlow(CuentaDosPasosUi())
    val ui: StateFlow<CuentaDosPasosUi> = _ui.asStateFlow()

    /** Abre la hoja para activar: pide el secreto. */
    fun empezarActivar() {
        _ui.value = CuentaDosPasosUi(paso = PasoDosPasos.CARGANDO)
        viewModelScope.launch {
            when (val r = api.iniciarDosPasos()) {
                is Resultado.Exito -> _ui.update { it.copy(paso = PasoDosPasos.ESCANEAR, secreto = r.valor.secreto, enlace = r.valor.enlace) }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    _ui.update { it.copy(paso = PasoDosPasos.ERROR, error = mensajeDe(r.error)) }
                }
            }
        }
    }

    /** Abre la hoja para desactivar. */
    fun empezarDesactivar() {
        val conContrasena = (sesion.estado.value as? EstadoControl.Activa)?.perfil?.usuario?.conContrasena != false
        _ui.value = CuentaDosPasosUi(paso = PasoDosPasos.DESACTIVAR, pideContrasena = conContrasena)
    }

    fun cambiarCodigo(v: String) = _ui.update { it.copy(codigo = v.filter(Char::isDigit).take(6), error = null) }
    fun cambiarContrasena(v: String) = _ui.update { it.copy(contrasena = v, error = null) }

    fun confirmar() {
        val s = _ui.value
        if (s.paso != PasoDosPasos.ESCANEAR || !s.puedeConfirmar) return
        _ui.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            when (val r = api.confirmarDosPasos(s.codigo)) {
                is Resultado.Exito -> {
                    sesion.marcarDosPasos(true)
                    _ui.update { it.copy(paso = PasoDosPasos.RESPALDO, codigos = r.valor.codigos, codigo = "", enviando = false) }
                }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    _ui.update { it.copy(enviando = false, codigo = "", error = mensajeDe(r.error)) }
                }
            }
        }
    }

    fun desactivar() {
        val s = _ui.value
        if (s.paso != PasoDosPasos.DESACTIVAR || !s.puedeDesactivar) return
        _ui.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            when (val r = api.desactivarDosPasos(s.contrasena.takeIf { s.pideContrasena }, s.codigo)) {
                is Resultado.Exito -> {
                    sesion.marcarDosPasos(false)
                    _ui.value = CuentaDosPasosUi(paso = PasoDosPasos.LISTO)
                }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    _ui.update { it.copy(enviando = false, codigo = "", contrasena = "", error = mensajeDe(r.error)) }
                }
            }
        }
    }

    /** «Ya los guardé» o cerrar la hoja: olvida el secreto y los códigos. */
    fun terminar() {
        _ui.value = CuentaDosPasosUi(paso = PasoDosPasos.LISTO)
    }
}
