package mx.avantcode.control.android.comun

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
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
                Text("AvantCode Control", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(titulo, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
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
        keyboardType = if (secreto) KeyboardType.Password else teclado,
        imeAction = accion,
        autoCorrectEnabled = autocompletar && !secreto,
    )
    val alAccionTeclado = KeyboardActionHandler { if (accion == ImeAction.Next) it() else alAccion() }
    val forma = RoundedCornerShape(RadiosAC.medio.dp)
    val textoAyuda: (@Composable () -> Unit)? = ayuda?.let { { Text(it) } }

    if (secreto) {
        OutlinedSecureTextField(
            state = estado,
            label = { Text(etiqueta) },
            isError = esError,
            supportingText = textoAyuda,
            keyboardOptions = opciones,
            onKeyboardAction = alAccionTeclado,
            shape = forma,
            modifier = modifier.fillMaxWidth(),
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
            modifier = modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun BotonPrincipal(texto: String, alPulsar: () -> Unit, habilitado: Boolean = true, cargando: Boolean = false) {
    Button(
        onClick = alPulsar,
        enabled = habilitado && !cargando,
        shape = RoundedCornerShape(RadiosAC.pastilla.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) {
        if (cargando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
        else Text(texto, fontWeight = FontWeight.SemiBold)
    }
}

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
        Text("AvantCode Control", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        CircularProgressIndicator(Modifier.padding(top = EspaciadoAC.l.dp).size(24.dp), strokeWidth = 2.dp)
    }
}
