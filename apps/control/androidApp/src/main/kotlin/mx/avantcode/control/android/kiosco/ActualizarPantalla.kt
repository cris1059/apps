package mx.avantcode.control.android.kiosco

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import mx.avantcode.control.android.comun.BotonPrincipal
import mx.avantcode.control.android.comun.PantallaFormulario
import mx.avantcode.control.kiosco.ACTUALIZAR_ABRIR_PLAY
import mx.avantcode.control.kiosco.ACTUALIZAR_TITULO

/** La versión instalada es menor que la mínima de `/app-config`: solo queda actualizar. */
@Composable
fun ActualizarPantalla(mensaje: String) {
    val enlaces = LocalUriHandler.current
    val paquete = LocalContext.current.packageName.removeSuffix(".local")
    PantallaFormulario(titulo = ACTUALIZAR_TITULO, subtitulo = null) {
        Text(mensaje, style = MaterialTheme.typography.bodyLarge)
        // Sin Google Play (o sin navegador) `openUri` lanza: no debe tumbar la pantalla.
        BotonPrincipal(
            ACTUALIZAR_ABRIR_PLAY,
            { runCatching { enlaces.openUri("https://play.google.com/store/apps/details?id=$paquete") } },
        )
    }
}
