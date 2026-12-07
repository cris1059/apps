package mx.avantcode.control.android.sesion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.control.android.comun.BotonPrincipal
import mx.avantcode.control.android.comun.BotonTexto
import mx.avantcode.control.android.comun.Campo
import mx.avantcode.control.android.comun.MensajeError
import mx.avantcode.control.android.comun.PantallaFormulario
import mx.avantcode.control.sesion.AYUDA_CONTRASENA_NUEVA
import mx.avantcode.control.sesion.BOTON_CANCELAR
import mx.avantcode.control.sesion.BOTON_GUARDAR_CONTRASENA
import mx.avantcode.control.sesion.BOTON_SALIR
import mx.avantcode.control.sesion.ERROR_NO_COINCIDE
import mx.avantcode.control.sesion.ETIQUETA_CONTRASENA_ACTUAL
import mx.avantcode.control.sesion.ETIQUETA_CONTRASENA_CONFIRMAR
import mx.avantcode.control.sesion.ETIQUETA_CONTRASENA_NUEVA
import mx.avantcode.control.sesion.subtituloContrasena
import mx.avantcode.control.sesion.tituloContrasena
import mx.avantcode.control.ui.ContrasenaViewModel

/**
 * Primer acceso (obligatorio, sin «Cancelar») o cambio desde Perfil.
 * [alTerminar] se llama al guardar (con el aviso para Perfil) o al cancelar (`null`) en el modo cambio.
 */
@Composable
fun ContrasenaPantalla(vm: ContrasenaViewModel, alTerminar: ((aviso: String?) -> Unit)? = null, alCerrarSesion: (() -> Unit)? = null) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(ui.guardada) { if (ui.guardada) alTerminar?.invoke(ui.aviso) }

    PantallaFormulario(
        titulo = tituloContrasena(ui.primerAcceso, ui.pideActual),
        subtitulo = subtituloContrasena(ui.primerAcceso, ui.pideActual),
    ) {
        if (ui.pideActual) Campo(ui.actual, vm::cambiarActual, ETIQUETA_CONTRASENA_ACTUAL, secreto = true, tipoContenido = ContentType.Password)
        Campo(
            ui.nueva, vm::cambiarNueva, ETIQUETA_CONTRASENA_NUEVA, secreto = true, tipoContenido = ContentType.NewPassword,
            ayuda = ui.problema ?: AYUDA_CONTRASENA_NUEVA, esError = ui.problema != null,
        )
        Campo(
            ui.confirmar, vm::cambiarConfirmar, ETIQUETA_CONTRASENA_CONFIRMAR, secreto = true, tipoContenido = ContentType.NewPassword,
            accion = ImeAction.Done, alAccion = vm::guardar,
            ayuda = if (ui.noCoinciden) ERROR_NO_COINCIDE else null, esError = ui.noCoinciden,
        )
        MensajeError(ui.error)
        BotonPrincipal(BOTON_GUARDAR_CONTRASENA, vm::guardar, habilitado = ui.puedeEnviar, cargando = ui.enviando)
        if (ui.primerAcceso) alCerrarSesion?.let { BotonTexto(BOTON_SALIR, it) } else alTerminar?.let { BotonTexto(BOTON_CANCELAR, { it(null) }) }
    }
}
