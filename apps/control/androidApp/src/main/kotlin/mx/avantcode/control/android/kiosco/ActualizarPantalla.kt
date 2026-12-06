package mx.avantcode.control.android.kiosco

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import mx.avantcode.control.android.comun.BotonPrincipal
import mx.avantcode.control.android.comun.PantallaFormulario

/** La versión instalada es menor que la mínima de `/app-config`: solo queda actualizar. */
@Composable
fun ActualizarPantalla(mensaje: String) {
    val enlaces = LocalUriHandler.current
    val paquete = LocalContext.current.packageName.removeSuffix(".local")
    PantallaFormulario(titulo = "Actualiza la app", subtitulo = null) {
        Text(mensaje, style = MaterialTheme.typography.bodyLarge)
        BotonPrincipal("Abrir Google Play", { enlaces.openUri("https://play.google.com/store/apps/details?id=$paquete") })
    }
}
