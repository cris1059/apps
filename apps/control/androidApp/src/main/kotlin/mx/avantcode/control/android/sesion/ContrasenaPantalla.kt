package mx.avantcode.control.android.sesion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.control.android.comun.BotonPrincipal
import mx.avantcode.control.android.comun.BotonTexto
import mx.avantcode.control.android.comun.Campo
import mx.avantcode.control.android.comun.MensajeError
import mx.avantcode.control.android.comun.PantallaFormulario
import mx.avantcode.control.ui.ContrasenaViewModel

/**
 * Primer acceso (obligatorio, sin «Cancelar») o cambio desde Perfil.
 * [alTerminar] se llama al guardar o cancelar en el modo cambio.
 */
@Composable
fun ContrasenaPantalla(vm: ContrasenaViewModel, alTerminar: (() -> Unit)? = null, alCerrarSesion: (() -> Unit)? = null) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(ui.guardada) { if (ui.guardada) alTerminar?.invoke() }

    PantallaFormulario(
        titulo = if (ui.primerAcceso) "Crea tu contraseña" else "Cambiar contraseña",
        subtitulo = if (ui.primerAcceso) "Entraste con una contraseña temporal. Crea la tuya para continuar." else "Se cerrará tu sesión en los demás equipos.",
    ) {
        MensajeError(ui.error)
        if (ui.pideActual) Campo(ui.actual, vm::cambiarActual, "Contraseña actual", secreto = true)
        Campo(
            ui.nueva, vm::cambiarNueva, "Nueva contraseña", secreto = true,
            ayuda = ui.problema ?: "Al menos 8 caracteres, con letras y números.", esError = ui.problema != null,
        )
        Campo(
            ui.confirmar, vm::cambiarConfirmar, "Confirma la contraseña", secreto = true, accion = ImeAction.Done, alAccion = vm::guardar,
            ayuda = if (ui.noCoinciden) "No coincide con la nueva contraseña." else null, esError = ui.noCoinciden,
        )
        BotonPrincipal("Guardar contraseña", vm::guardar, habilitado = ui.puedeEnviar, cargando = ui.enviando)
        if (ui.primerAcceso) alCerrarSesion?.let { BotonTexto("Salir", it) } else alTerminar?.let { BotonTexto("Cancelar", it) }
    }
}
