package mx.avantcode.control.android.seguridad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import mx.avantcode.control.android.comun.BotonPrincipal
import mx.avantcode.control.android.comun.BotonTexto
import mx.avantcode.control.android.comun.MensajeError
import mx.avantcode.control.sesion.BOTON_CERRAR_SESION
import mx.avantcode.control.sesion.BOTON_DESBLOQUEAR
import mx.avantcode.control.sesion.TEXTO_BLOQUEO
import mx.avantcode.control.sesion.TITULO_DESBLOQUEAR
import mx.avantcode.control.sesion.saludoBloqueo
import mx.avantcode.core.designsystem.EspaciadoAC

/** Se muestra al volver a la app si la persona activó la biometría en Perfil. */
@Composable
fun BloqueoPantalla(nombre: String, alDesbloquear: () -> Unit, alCerrarSesion: () -> Unit) {
    val actividad = LocalContext.current as FragmentActivity
    var error by remember { mutableStateOf<String?>(null) }
    val pedir = { Biometria.pedir(actividad, TITULO_DESBLOQUEAR, alExito = alDesbloquear, alFallo = { error = it }) }
    // Se pide al volver a primer plano: si se pide con la app detenida, Android ignora el diálogo.
    // Una sola vez automática; después, con el botón (evita reabrirlo en bucle si la persona lo cancela).
    var pedidoAutomatico by rememberSaveable { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!pedidoAutomatico) {
            pedidoAutomatico = true
            pedir()
        }
    }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        // Con letra grande el contenido crece más que la pantalla: se desplaza y, si cabe, queda centrado.
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(EspaciadoAC.xl.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(48.dp))
            Text(saludoBloqueo(nombre), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(TEXTO_BLOQUEO, color = MaterialTheme.colorScheme.onSurfaceVariant)
            MensajeError(error)
            BotonPrincipal(BOTON_DESBLOQUEAR, { error = null; pedir() })
            BotonTexto(BOTON_CERRAR_SESION, alCerrarSesion)
        }
    }
}
