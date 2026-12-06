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
import mx.avantcode.control.ui.PinViewModel
import mx.avantcode.core.designsystem.EspaciadoAC

/** PIN del kiosco: con su número de empleado y este PIN marca en la tableta de la sucursal. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PinHoja(vm: PinViewModel, alCerrar: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val cerrar = {
        vm.reiniciar()
        alCerrar()
    }
    // TODO(material3): pasar a rememberBottomSheetState cuando se estabilice; hoy solo marca deprecación.
    @Suppress("DEPRECATION")
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = cerrar, sheetState = hoja) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = EspaciadoAC.xl.dp)
                .padding(bottom = EspaciadoAC.xl.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp),
        ) {
            Text("PIN del kiosco", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            val listo = ui.listo
            if (listo != null) {
                Aviso(
                    TextoConTono(
                        if (listo.isNotEmpty()) "Listo. En el kiosco escribe tu número de empleado ($listo) y tu PIN nuevo."
                        else "Listo. Tu PIN nuevo ya funciona en el kiosco.",
                        Tono.OK,
                    ),
                )
                BotonPrincipal("Cerrar", cerrar)
                return@Column
            }
            Text(
                "Con tu número de empleado y este PIN marcas en la tableta de tu sucursal. Son 4 a 6 números, ni repetidos ni seguidos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Campo(ui.pin, vm::cambiarPin, "PIN nuevo", secreto = true, teclado = KeyboardType.NumberPassword)
            Campo(ui.confirmacion, vm::cambiarConfirmacion, "Confirma el PIN", secreto = true, teclado = KeyboardType.NumberPassword)
            Campo(ui.contrasena, vm::cambiarContrasena, "Tu contraseña", secreto = true, accion = ImeAction.Done, alAccion = vm::guardar)
            MensajeError(ui.error)
            BotonPrincipal("Guardar PIN", vm::guardar, cargando = ui.enviando)
        }
    }
}
