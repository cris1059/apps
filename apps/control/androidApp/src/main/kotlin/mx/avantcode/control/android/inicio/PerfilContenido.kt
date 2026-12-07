package mx.avantcode.control.android.inicio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.control.android.comun.MensajeError
import mx.avantcode.control.android.comun.Titulo
import mx.avantcode.control.android.BuildConfig
import mx.avantcode.control.android.jornada.Aviso
import mx.avantcode.control.android.seguridad.Biometria
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.sesion.AYUDA_BIOMETRIA
import mx.avantcode.control.sesion.BOTON_CERRAR_SESION
import mx.avantcode.control.sesion.ETIQUETA_BIOMETRIA
import mx.avantcode.control.sesion.ETIQUETA_CORREO
import mx.avantcode.control.sesion.ETIQUETA_EMPRESA
import mx.avantcode.control.sesion.ETIQUETA_NOMBRE
import mx.avantcode.control.sesion.ETIQUETA_NUMERO_EMPLEADO
import mx.avantcode.control.sesion.ETIQUETA_PUESTO
import mx.avantcode.control.sesion.ETIQUETA_ROL
import mx.avantcode.control.sesion.FILA_CAMBIAR_CONTRASENA
import mx.avantcode.control.sesion.FILA_PIN_KIOSCO
import mx.avantcode.control.sesion.Perfil
import mx.avantcode.control.sesion.TEXTO_SIN_BIOMETRIA
import mx.avantcode.control.sesion.TITULO_ACTIVAR_BIOMETRIA
import mx.avantcode.control.sesion.TITULO_PERFIL
import mx.avantcode.control.sesion.nombreRol
import mx.avantcode.control.ui.PerfilViewModel
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun PerfilContenido(perfil: Perfil, alCambiarContrasena: () -> Unit, vm: PerfilViewModel = koinViewModel()) {
    val biometria by vm.biometriaActiva.collectAsStateWithLifecycle()
    val aviso by vm.aviso.collectAsStateWithLifecycle()
    // Al salir de Perfil (otra pestaña o al abrir el formulario) el aviso ya se vio.
    DisposableEffect(Unit) { onDispose { vm.descartarAviso() } }
    val actividad = LocalContext.current as FragmentActivity
    val u = perfil.usuario
    var pin by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Titulo(TITULO_PERFIL)
    aviso?.let { Aviso(TextoConTono(it, Tono.OK)) }
    Tarjeta {
        Dato(ETIQUETA_NOMBRE, u.nombre)
        u.correo?.let { Dato(ETIQUETA_CORREO, it) }
        Dato(ETIQUETA_ROL, nombreRol(u.rol))
        u.puesto?.let { Dato(ETIQUETA_PUESTO, it) }
        u.numeroEmpleado?.let { Dato(ETIQUETA_NUMERO_EMPLEADO, it) }
        Dato(ETIQUETA_EMPRESA, perfil.empresa.nombre)
    }
    Tarjeta {
        Fila(FILA_CAMBIAR_CONTRASENA, alPulsar = alCambiarContrasena)
        HorizontalDivider()
        if (u.registraJornada) {
            Fila(FILA_PIN_KIOSCO, alPulsar = { pin = true })
            HorizontalDivider()
        }
        if (Biometria.disponible(actividad)) {
            // Toda la fila enciende o apaga (TalkBack dice qué enciende); el Switch solo muestra el estado.
            val cambiar = { activar: Boolean ->
                error = null
                // Para activarla se confirma primero que funciona en este equipo.
                if (activar) Biometria.pedir(actividad, TITULO_ACTIVAR_BIOMETRIA, alExito = { vm.cambiarBiometria(true) }, alFallo = { error = it })
                else vm.cambiarBiometria(false)
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(value = biometria, role = Role.Switch, onValueChange = cambiar)
                    .padding(vertical = EspaciadoAC.s.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(ETIQUETA_BIOMETRIA)
                    Text(AYUDA_BIOMETRIA, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = biometria, onCheckedChange = null)
            }
        } else {
            Text(
                TEXTO_SIN_BIOMETRIA,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = EspaciadoAC.s.dp),
            )
        }
    }
    MensajeError(error)
    if (pin) {
        PinHoja(
            koinViewModel(key = "pin-${u.id}"),
            sinContrasena = u.conContrasena == false,
            alCrearContrasena = { pin = false; alCambiarContrasena() },
            alCerrar = { pin = false },
        )
    }
    OutlinedButton(onClick = vm::cerrarSesion, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(BOTON_CERRAR_SESION) }
    Text(
        "Versión ${BuildConfig.VERSION_NAME} · ${BuildConfig.AMBIENTE}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun Tarjeta(contenido: @Composable () -> Unit) = Surface(
    shape = RoundedCornerShape(RadiosAC.grande.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier = Modifier.fillMaxWidth(),
) {
    Column(Modifier.padding(horizontal = EspaciadoAC.l.dp, vertical = EspaciadoAC.s.dp)) { contenido() }
}

@Composable
internal fun Dato(etiqueta: String, valor: String) = Column(
    Modifier.padding(vertical = EspaciadoAC.s.dp).semantics(mergeDescendants = true) {},
) {
    Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(valor, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun Fila(texto: String, alPulsar: () -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .clickable(role = Role.Button, onClick = alPulsar)
        .padding(vertical = EspaciadoAC.m.dp),
    verticalAlignment = Alignment.CenterVertically,
) { Text(texto) }
