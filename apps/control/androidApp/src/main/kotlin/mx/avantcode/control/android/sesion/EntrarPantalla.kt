package mx.avantcode.control.android.sesion

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.control.android.comun.BotonPrincipal
import mx.avantcode.control.android.comun.BotonTexto
import mx.avantcode.control.android.comun.Campo
import mx.avantcode.control.android.comun.MensajeError
import mx.avantcode.control.android.comun.PantallaFormulario
import mx.avantcode.control.kiosco.ModoKiosco
import mx.avantcode.control.ui.EntrarViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun EntrarPantalla(aviso: String?, vm: EntrarViewModel = koinViewModel(), kiosco: ModoKiosco = koinInject()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    PantallaFormulario(titulo = "Inicia sesión", subtitulo = "Con el correo y la contraseña que te dio tu empresa.") {
        MensajeError(ui.error ?: aviso)
        Campo(ui.correo, vm::cambiarCorreo, "Correo", teclado = KeyboardType.Email, autocompletar = false)
        Campo(ui.contrasena, vm::cambiarContrasena, "Contraseña", secreto = true, accion = ImeAction.Go, alAccion = vm::entrar)
        BotonPrincipal("Entrar", vm::entrar, habilitado = ui.puedeEnviar, cargando = ui.enviando)
        Text(
            "¿Olvidaste tu contraseña? Pídele al administrador de tu empresa que te envíe una temporal.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Tableta de la sucursal: se activa con el código de «Kioscos y dispositivos».
        BotonTexto("Usar este equipo como kiosco", kiosco::empezarActivacion)
    }
}
