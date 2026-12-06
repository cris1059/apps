package mx.avantcode.control.android.sesion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import mx.avantcode.control.ui.DosPasosViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DosPasosPantalla(vm: DosPasosViewModel = koinViewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { foco.requestFocus() }
    PantallaFormulario(
        titulo = "Verificación en dos pasos",
        subtitulo = "Escribe el código de 6 dígitos de tu app autenticadora, o uno de tus códigos de respaldo.",
    ) {
        MensajeError(ui.error)
        Campo(
            ui.codigo, vm::cambiarCodigo, "Código",
            modifier = Modifier.focusRequester(foco),
            teclado = KeyboardType.NumberPassword, accion = ImeAction.Done, alAccion = vm::verificar, autocompletar = false,
        )
        BotonPrincipal("Verificar", vm::verificar, habilitado = ui.puedeEnviar, cargando = ui.enviando)
        BotonTexto("Volver", vm::cancelar)
    }
}
