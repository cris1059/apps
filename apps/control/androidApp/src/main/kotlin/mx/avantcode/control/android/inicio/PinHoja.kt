package mx.avantcode.control.android.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.control.android.comun.BotonPrincipal
import mx.avantcode.control.android.comun.Campo
import mx.avantcode.control.android.comun.MensajeError
import mx.avantcode.control.android.jornada.Aviso
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.sesion.BOTON_CERRAR
import mx.avantcode.control.sesion.BOTON_CREAR_CONTRASENA
import mx.avantcode.control.sesion.BOTON_GUARDAR_PIN
import mx.avantcode.control.sesion.ETIQUETA_PIN_CONFIRMAR
import mx.avantcode.control.sesion.ETIQUETA_PIN_CONTRASENA
import mx.avantcode.control.sesion.ETIQUETA_PIN_NUEVO
import mx.avantcode.control.sesion.TEXTO_PIN
import mx.avantcode.control.sesion.TEXTO_PIN_SIN_CONTRASENA
import mx.avantcode.control.sesion.TITULO_PIN
import mx.avantcode.control.sesion.TITULO_PIN_SIN_CONTRASENA
import mx.avantcode.control.sesion.textoPinListo
import mx.avantcode.control.ui.PinViewModel
import mx.avantcode.core.designsystem.EspaciadoAC

/**
 * PIN del kiosco: con su número de empleado y este PIN marca en la tableta de la sucursal.
 * Quien entra solo desde Mi AvantCode (`sinContrasena`) primero crea una contraseña.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PinHoja(vm: PinViewModel, sinContrasena: Boolean, alCrearContrasena: () -> Unit, alCerrar: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val cerrar = {
        vm.reiniciar()
        alCerrar()
    }
    // TODO(material3): pasar a rememberBottomSheetState cuando se estabilice; hoy solo marca deprecación.
    @Suppress("DEPRECATION")
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = cerrar, sheetState = hoja, shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = mx.avantcode.core.designsystem.RadiosAC.hoja.dp, topEnd = mx.avantcode.core.designsystem.RadiosAC.hoja.dp)) {
        // El botón queda fijo abajo, siempre visible sobre el teclado; el formulario se desplaza arriba.
        Column(
            Modifier
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = EspaciadoAC.xl.dp)
                .padding(bottom = EspaciadoAC.xl.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp),
        ) {
            val listo = ui.listo
            if (sinContrasena) {
                Text(TITULO_PIN_SIN_CONTRASENA, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                Text(TEXTO_PIN_SIN_CONTRASENA, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                BotonPrincipal(BOTON_CREAR_CONTRASENA, alCrearContrasena)
                return@Column
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp),
            ) {
                Text(TITULO_PIN, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                if (listo != null) {
                    Aviso(TextoConTono(textoPinListo(listo), Tono.OK))
                } else {
                    Text(TEXTO_PIN, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Campo(ui.pin, vm::cambiarPin, ETIQUETA_PIN_NUEVO, secreto = true, teclado = KeyboardType.NumberPassword)
                    Campo(ui.confirmacion, vm::cambiarConfirmacion, ETIQUETA_PIN_CONFIRMAR, secreto = true, teclado = KeyboardType.NumberPassword)
                    Campo(ui.contrasena, vm::cambiarContrasena, ETIQUETA_PIN_CONTRASENA, secreto = true, accion = ImeAction.Done, alAccion = vm::guardar)
                }
            }
            if (listo != null) {
                BotonPrincipal(BOTON_CERRAR, cerrar)
            } else {
                MensajeError(ui.error)
                BotonPrincipal(BOTON_GUARDAR_PIN, vm::guardar, cargando = ui.enviando)
            }
        }
    }
}
