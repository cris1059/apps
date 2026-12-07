package mx.avantcode.control.android.sesion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.control.android.comun.BotonPrincipal
import mx.avantcode.control.android.comun.BotonTexto
import mx.avantcode.control.android.comun.Campo
import mx.avantcode.control.android.comun.MensajeError
import mx.avantcode.control.android.comun.PantallaFormulario
import mx.avantcode.control.sesion.AYUDA_CODIGO_RESPALDO
import mx.avantcode.control.sesion.BOTON_USAR_APP
import mx.avantcode.control.sesion.BOTON_USAR_RESPALDO
import mx.avantcode.control.sesion.BOTON_VERIFICAR
import mx.avantcode.control.sesion.BOTON_VOLVER
import mx.avantcode.control.sesion.ETIQUETA_CODIGO
import mx.avantcode.control.sesion.ETIQUETA_CODIGO_RESPALDO
import mx.avantcode.control.sesion.SUBTITULO_DOS_PASOS
import mx.avantcode.control.sesion.TITULO_DOS_PASOS
import mx.avantcode.control.ui.DosPasosViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Código de la app autenticadora (6 dígitos, teclado numérico) o código de respaldo
 * (`ABCD-EF23`, letras y números): el botón cambia el teclado.
 */
@Composable
fun DosPasosPantalla(vm: DosPasosViewModel = koinViewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var respaldo by rememberSaveable { mutableStateOf(false) }
    val foco = remember { FocusRequester() }
    // Al cambiar de modo se vuelve a enfocar: así el teclado nuevo aparece de inmediato.
    LaunchedEffect(respaldo) { foco.requestFocus() }
    PantallaFormulario(titulo = TITULO_DOS_PASOS, subtitulo = SUBTITULO_DOS_PASOS) {
        // `key` recrea el campo para que el sistema tome el teclado nuevo.
        key(respaldo) {
            Campo(
                ui.codigo, vm::cambiarCodigo, if (respaldo) ETIQUETA_CODIGO_RESPALDO else ETIQUETA_CODIGO,
                modifier = Modifier.focusRequester(foco),
                teclado = if (respaldo) KeyboardType.Ascii else KeyboardType.Number,
                accion = ImeAction.Done, alAccion = vm::verificar, autocompletar = false,
                mayusculas = respaldo,
                ayuda = if (respaldo) AYUDA_CODIGO_RESPALDO else null,
                tipoContenido = if (respaldo) null else ContentType.SmsOtpCode,
            )
        }
        MensajeError(ui.error)
        BotonPrincipal(BOTON_VERIFICAR, vm::verificar, habilitado = ui.puedeEnviar, cargando = ui.enviando)
        BotonTexto(if (respaldo) BOTON_USAR_APP else BOTON_USAR_RESPALDO) {
            vm.cambiarCodigo("")
            respaldo = !respaldo
        }
        BotonTexto(BOTON_VOLVER, vm::cancelar)
    }
}
