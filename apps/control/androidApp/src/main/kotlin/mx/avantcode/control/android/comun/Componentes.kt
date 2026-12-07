package mx.avantcode.control.android.comun

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import mx.avantcode.control.BOTON_REINTENTAR
import mx.avantcode.control.android.R
import mx.avantcode.control.sesion.MARCA_CONTROL
import mx.avantcode.control.sesion.MOSTRAR_CONTRASENA
import mx.avantcode.control.sesion.OCULTAR_CONTRASENA
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC

/** Contenedor de los formularios de sesión: centrado, con scroll y respetando teclado y bordes. */
@Composable
fun PantallaFormulario(titulo: String, subtitulo: String?, contenido: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = EspaciadoAC.xl.dp, vertical = EspaciadoAC.xxl.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp)) {
                Text(MARCA_CONTROL, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(titulo, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                if (subtitulo != null) Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                contenido()
            }
        }
    }
}

/**
 * Campo de una línea con la API de estado de Compose (`TextFieldState`).
 * El ViewModel sigue siendo la fuente de verdad: lo que escribe la persona sube con [alCambiar],
 * y si el ViewModel cambia [valor] (p. ej. lo limpia tras un error) el campo se actualiza.
 * [tipoContenido] le dice al autocompletado qué es (correo, contraseña, código) para que el gestor de contraseñas lo rellene.
 * Un campo [secreto] lleva el botón del ojo para mostrar u ocultar lo escrito.
 */
@Composable
fun Campo(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    secreto: Boolean = false,
    teclado: KeyboardType = KeyboardType.Text,
    accion: ImeAction = ImeAction.Next,
    alAccion: () -> Unit = {},
    ayuda: String? = null,
    esError: Boolean = false,
    autocompletar: Boolean = true,
    mayusculas: Boolean = false,
    tipoContenido: ContentType? = null,
) {
    val estado = rememberTextFieldState(valor)
    val alCambiarActual by rememberUpdatedState(alCambiar)
    // Textos enviados al ViewModel cuyo eco aún no llega. El eco de cualquiera de ellos se ignora:
    // si llega tarde («a» cuando ya se escribió «ad») no debe borrar lo escrito.
    val pendientes = remember { ArrayDeque<String>() }
    // Texto que puso el ViewModel (abajo): no se le devuelve, borraría su mensaje de error.
    val puesto = remember { arrayOf<String?>(null) }
    LaunchedEffect(estado) {
        snapshotFlow { estado.text.toString() }.drop(1).collect {
            if (it == puesto[0]) {
                puesto[0] = null
            } else {
                pendientes.addLast(it)
                alCambiarActual(it)
            }
        }
    }
    LaunchedEffect(valor) {
        val i = pendientes.indexOf(valor)
        if (i >= 0) {
            repeat(i + 1) { pendientes.removeFirst() } // eco de lo escrito
        } else if (valor != estado.text.toString()) {
            pendientes.clear()
            puesto[0] = valor
            estado.setTextAndPlaceCursorAtEnd(valor)
        }
    }
    val opciones = KeyboardOptions(
        // Un secreto usa el teclado de contraseña, salvo que pida otro (el PIN pide `NumberPassword`).
        keyboardType = if (secreto && teclado == KeyboardType.Text) KeyboardType.Password else teclado,
        imeAction = accion,
        autoCorrectEnabled = autocompletar && !secreto,
        capitalization = if (mayusculas) KeyboardCapitalization.Characters else KeyboardCapitalization.None,
    )
    val alAccionTeclado = KeyboardActionHandler { if (accion == ImeAction.Next) it() else alAccion() }
    val forma = RoundedCornerShape(RadiosAC.medio.dp)
    val textoAyuda: (@Composable () -> Unit)? = ayuda?.let { { Text(it) } }
    val modificador = modifier.fillMaxWidth().let { m -> tipoContenido?.let { t -> m.semantics { contentType = t } } ?: m }

    if (secreto) {
        var visible by rememberSaveable { mutableStateOf(false) }
        OutlinedSecureTextField(
            state = estado,
            label = { Text(etiqueta) },
            isError = esError,
            supportingText = textoAyuda,
            keyboardOptions = opciones,
            onKeyboardAction = alAccionTeclado,
            textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        painterResource(if (visible) R.drawable.ic_ojo_tachado else R.drawable.ic_ojo),
                        contentDescription = if (visible) OCULTAR_CONTRASENA else MOSTRAR_CONTRASENA,
                    )
                }
            },
            shape = forma,
            modifier = modificador,
        )
    } else {
        OutlinedTextField(
            state = estado,
            label = { Text(etiqueta) },
            lineLimits = TextFieldLineLimits.SingleLine,
            isError = esError,
            supportingText = textoAyuda,
            keyboardOptions = opciones,
            onKeyboardAction = alAccionTeclado,
            shape = forma,
            modifier = modificador,
        )
    }
}

@Composable
fun BotonPrincipal(texto: String, alPulsar: () -> Unit, habilitado: Boolean = true, cargando: Boolean = false) {
    Button(
        onClick = alPulsar,
        enabled = habilitado && !cargando,
        shape = RoundedCornerShape(RadiosAC.pastilla.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
    ) {
        if (cargando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
        else Text(texto, fontWeight = FontWeight.SemiBold)
    }
}

/** Título de una pestaña o pantalla; TalkBack lo anuncia como encabezado. */
@Composable
fun Titulo(texto: String, modifier: Modifier = Modifier) = Text(
    texto,
    style = MaterialTheme.typography.headlineMedium,
    fontWeight = FontWeight.Bold,
    modifier = modifier.semantics { heading() },
)

/** «Reintentar» tras un error de carga: ancho completo y al menos 48 dp de alto. */
@Composable
fun BotonReintentar(alPulsar: () -> Unit) =
    OutlinedButton(onClick = alPulsar, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(BOTON_REINTENTAR) }

@Composable
fun BotonTexto(texto: String, alPulsar: () -> Unit) = TextButton(onClick = alPulsar, modifier = Modifier.fillMaxWidth()) { Text(texto) }

/** Mensaje de error; TalkBack lo anuncia al aparecer. */
@Composable
fun MensajeError(texto: String?) {
    if (texto == null) return
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(RadiosAC.medio.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            texto,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(EspaciadoAC.m.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
fun Cargando() = Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
    Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(MARCA_CONTROL, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        CircularProgressIndicator(Modifier.padding(top = EspaciadoAC.l.dp).size(24.dp), strokeWidth = 2.dp)
    }
}
