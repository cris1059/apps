package mx.avantcode.control.android.inicio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.control.android.BuildConfig
import mx.avantcode.control.android.seguridad.Biometria
import mx.avantcode.control.sesion.Perfil
import mx.avantcode.control.ui.PerfilViewModel
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun PerfilContenido(perfil: Perfil, alCambiarContrasena: () -> Unit, vm: PerfilViewModel = koinViewModel()) {
    val biometria by vm.biometriaActiva.collectAsStateWithLifecycle()
    val actividad = LocalContext.current as FragmentActivity
    val u = perfil.usuario
    var pin by rememberSaveable { mutableStateOf(false) }

    Titulo("Perfil")
    Tarjeta {
        Dato("Nombre", u.nombre)
        u.correo?.let { Dato("Correo", it) }
        u.puesto?.let { Dato("Puesto", it) }
        u.numeroEmpleado?.let { Dato("Número de empleado", it) }
        Dato("Empresa", perfil.empresa.nombre)
    }
    Tarjeta {
        Fila("Cambiar contraseña", alPulsar = alCambiarContrasena)
        HorizontalDivider()
        if (u.registraJornada) {
            Fila("PIN del kiosco", alPulsar = { pin = true })
            HorizontalDivider()
        }
        if (Biometria.disponible(actividad)) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = EspaciadoAC.s.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Desbloquear con huella o rostro")
                    Text("Se pide al volver a abrir la app.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = biometria,
                    onCheckedChange = { activar ->
                        // Para activarla se confirma primero que funciona en este equipo.
                        if (activar) Biometria.pedir(actividad, "Activar desbloqueo", alExito = { vm.cambiarBiometria(true) })
                        else vm.cambiarBiometria(false)
                    },
                )
            }
        } else {
            Text(
                "Este equipo no tiene huella, rostro ni PIN configurados.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = EspaciadoAC.s.dp),
            )
        }
    }
    if (pin) PinHoja(koinViewModel(key = "pin-${u.id}"), alCerrar = { pin = false })
    OutlinedButton(onClick = vm::cerrarSesion, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión") }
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
internal fun Dato(etiqueta: String, valor: String) = Column(Modifier.padding(vertical = EspaciadoAC.s.dp)) {
    Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(valor, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun Fila(texto: String, alPulsar: () -> Unit) = Text(
    texto,
    modifier = Modifier
        .fillMaxWidth()
        .clickable(role = Role.Button, onClick = alPulsar)
        .padding(vertical = EspaciadoAC.m.dp),
)
