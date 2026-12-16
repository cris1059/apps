package mx.avantcode.control.android.sesion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import mx.avantcode.control.android.comun.BotonAC
import mx.avantcode.control.android.comun.VarianteBoton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.control.android.comun.BotonPrincipal
import mx.avantcode.control.android.comun.BotonTexto
import mx.avantcode.control.android.comun.Campo
import mx.avantcode.control.android.comun.EnlacesLegales
import mx.avantcode.control.android.comun.MensajeError
import mx.avantcode.control.android.comun.PantallaFormulario
import mx.avantcode.control.kiosco.ModoKiosco
import mx.avantcode.control.sesion.BOTON_ENTRAR
import mx.avantcode.control.sesion.BOTON_ESCRIBIR_CONTACTO
import mx.avantcode.control.sesion.BOTON_OLVIDE
import mx.avantcode.control.sesion.BOTON_USAR_KIOSCO
import mx.avantcode.control.sesion.BOTON_VOLVER_ENTRAR
import mx.avantcode.control.sesion.CORREO_CONTACTO
import mx.avantcode.control.sesion.ETIQUETA_CONTRASENA
import mx.avantcode.control.sesion.ETIQUETA_CORREO
import mx.avantcode.control.sesion.SUBTITULO_ENTRAR
import mx.avantcode.control.sesion.TEXTO_OLVIDE_DUENO
import mx.avantcode.control.sesion.TEXTO_OLVIDE_EQUIPO
import mx.avantcode.control.sesion.TITULO_ENTRAR
import mx.avantcode.control.sesion.TITULO_OLVIDE
import mx.avantcode.control.ui.EntrarViewModel
import mx.avantcode.core.designsystem.AlturasAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC
import androidx.compose.foundation.shape.RoundedCornerShape
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun EntrarPantalla(aviso: String?, vm: EntrarViewModel = koinViewModel(), kiosco: ModoKiosco = koinInject()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var olvide by rememberSaveable { mutableStateOf(false) }
    PantallaFormulario(titulo = TITULO_ENTRAR, subtitulo = SUBTITULO_ENTRAR, panel = true) {
        Campo(
            ui.correo, vm::cambiarCorreo, ETIQUETA_CORREO,
            teclado = KeyboardType.Email, autocompletar = false, tipoContenido = ContentType.Username + ContentType.EmailAddress,
        )
        Campo(
            ui.contrasena, vm::cambiarContrasena, ETIQUETA_CONTRASENA,
            secreto = true, accion = ImeAction.Go, alAccion = vm::entrar, tipoContenido = ContentType.Password,
        )
        // El error va junto al botón que lo provoca, igual en Android e iOS.
        MensajeError(ui.error ?: aviso)
        BotonPrincipal(BOTON_ENTRAR, vm::entrar, habilitado = ui.puedeEnviar, cargando = ui.enviando)
        BotonTexto(BOTON_OLVIDE) { olvide = true }
        // Tableta de la sucursal: se activa con el código de «Kioscos y dispositivos».
        BotonTexto(BOTON_USAR_KIOSCO, kiosco::empezarActivacion)
        EnlacesLegales()
    }
    if (olvide) HojaOlvide(alCerrar = { olvide = false })
}

/** «¿Olvidaste tu contraseña?»: los dos casos de la web (equipo o dueño). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaOlvide(alCerrar: () -> Unit) {
    @Suppress("DEPRECATION")
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val navegador = LocalUriHandler.current
    ModalBottomSheet(onDismissRequest = alCerrar, sheetState = hoja, shape = RoundedCornerShape(topStart = RadiosAC.hoja.dp, topEnd = RadiosAC.hoja.dp)) {
        Column(
            Modifier.padding(horizontal = EspaciadoAC.xl.dp).padding(bottom = EspaciadoAC.xl.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp),
        ) {
            Text(TITULO_OLVIDE, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
            Text(TEXTO_OLVIDE_EQUIPO, style = MaterialTheme.typography.bodyLarge)
            Text(TEXTO_OLVIDE_DUENO, style = MaterialTheme.typography.bodyLarge)
            BotonAC(
                { navegador.openUri("mailto:$CORREO_CONTACTO") },
                Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp),
                variante = VarianteBoton.Secundario,
            ) { Text(BOTON_ESCRIBIR_CONTACTO) }
            BotonPrincipal(BOTON_VOLVER_ENTRAR, alCerrar)
        }
    }
}
