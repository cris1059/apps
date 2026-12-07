package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.ReglasContrasena
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.sesion.TEXTO_CONTRASENA_CAMBIADA
import mx.avantcode.control.sesion.TEXTO_CONTRASENA_CREADA
import mx.avantcode.control.sesion.mensajeDe

data class ContrasenaUi(
    /** `true` en el primer acceso (contraseña temporal): no se pide la actual. */
    val primerAcceso: Boolean,
    /** Se pide la actual solo al cambiarla y si la persona ya tenía una (no si entra solo desde Mi AvantCode). */
    val pideActual: Boolean,
    val actual: String = "",
    val nueva: String = "",
    val confirmar: String = "",
    /** Problema de la nueva según las reglas del servidor; `null` si cumple o si aún está vacía. */
    val problema: String? = null,
    val enviando: Boolean = false,
    val error: String? = null,
    val guardada: Boolean = false,
) {
    val noCoinciden: Boolean get() = confirmar.isNotEmpty() && confirmar != nueva

    /** Aviso para Perfil tras guardar desde ahí; en el primer acceso no hay (se entra directo). */
    val aviso: String?
        get() = when {
            !guardada || primerAcceso -> null
            pideActual -> TEXTO_CONTRASENA_CAMBIADA
            else -> TEXTO_CONTRASENA_CREADA
        }
    val puedeEnviar: Boolean
        get() = !enviando && nueva.isNotEmpty() && problema == null && nueva == confirmar && (!pideActual || actual.isNotEmpty())
}

/** Crear la contraseña (primer acceso) o cambiarla (Perfil): mismas reglas, mismo formulario. */
class ContrasenaViewModel(private val sesion: SesionControl) : ViewModel() {
    private val perfil = when (val e = sesion.estado.value) {
        is EstadoControl.DebeCrearContrasena -> e.perfil
        is EstadoControl.Activa -> e.perfil
        else -> null
    }
    private val primerAcceso = sesion.estado.value is EstadoControl.DebeCrearContrasena

    private val _ui = MutableStateFlow(
        ContrasenaUi(primerAcceso = primerAcceso, pideActual = !primerAcceso && perfil?.usuario?.conContrasena != false),
    )
    val ui: StateFlow<ContrasenaUi> = _ui.asStateFlow()

    fun cambiarActual(v: String) = _ui.update { it.copy(actual = v, error = null) }

    fun cambiarNueva(v: String) = _ui.update {
        it.copy(
            nueva = v,
            problema = if (v.isEmpty()) null else ReglasContrasena.problema(v, perfil?.usuario?.correo, perfil?.usuario?.nombre),
            error = null,
        )
    }

    fun cambiarConfirmar(v: String) = _ui.update { it.copy(confirmar = v, error = null) }

    fun guardar() {
        val actual = _ui.value
        if (!actual.puedeEnviar) return
        _ui.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            val error = if (actual.primerAcceso) {
                sesion.crearContrasena(actual.nueva)
            } else {
                sesion.cambiarContrasena(actual.actual.takeIf { actual.pideActual }, actual.nueva)
            }
            _ui.update {
                if (error == null) it.copy(enviando = false, guardada = true, actual = "", nueva = "", confirmar = "")
                else it.copy(enviando = false, error = mensajeDe(error))
            }
        }
    }
}
