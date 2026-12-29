package mx.avantcode.control.android.comun

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import mx.avantcode.core.designsystem.SombrasAC
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import mx.avantcode.control.BOTON_REINTENTAR
import mx.avantcode.control.ROTULO_AVISO_PRIVACIDAD
import mx.avantcode.control.ROTULO_TERMINOS
import mx.avantcode.control.URL_AVISO_PRIVACIDAD
import mx.avantcode.control.URL_TERMINOS
import androidx.compose.ui.platform.LocalUriHandler
import mx.avantcode.control.android.R
import mx.avantcode.control.sesion.PANEL_ETIQUETA
import mx.avantcode.control.sesion.PANEL_FRASE
import mx.avantcode.control.sesion.PANEL_FRASE_TENUE
import mx.avantcode.control.sesion.etiquetaOjo
import mx.avantcode.core.designsystem.AlturasAC
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.OpacidadesAC
import mx.avantcode.core.designsystem.RadiosAC

/**
 * Contenedor de los formularios de sesión: con scroll y respetando teclado y bordes.
 * Con [panel] (Entrar) arriba va el bloque oscuro de marca, como `AccesoLayout` de la web, y el formulario
 * se monta sobre él con esquinas superiores redondeadas. Sin panel, solo la marca clara arriba.
 */
@Composable
fun PantallaFormulario(titulo: String, subtitulo: String?, panel: Boolean = false, contenido: @Composable ColumnScope.() -> Unit) {
    val blanco = Color(ColoresAC.blanco.toInt())
    val solape = EspaciadoAC.xl.dp
    // Sobre el panel oscuro, la hora y la batería van en claro; al salir se regresa como estaba.
    if (panel) {
        val ventana = LocalActivity.current?.window
        val vista = LocalView.current
        DisposableEffect(ventana) {
            val control = ventana?.let { WindowCompat.getInsetsController(it, vista) }
            val antes = control?.isAppearanceLightStatusBars
            control?.isAppearanceLightStatusBars = false
            onDispose { if (antes != null) control.isAppearanceLightStatusBars = antes }
        }
    }
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.imePadding().verticalScroll(rememberScrollState())) {
            if (panel) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color(ColoresAC.negro2.toInt()), Color(ColoresAC.marco.toInt()))))
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                        .padding(start = EspaciadoAC.xl.dp, end = EspaciadoAC.xl.dp, top = EspaciadoAC.xl.dp, bottom = EspaciadoAC.xl.dp + solape),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(Modifier.fillMaxWidth().widthIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp)) {
                        Marca(claro = true)
                        Row(
                            Modifier
                                .background(blanco.copy(alpha = OpacidadesAC.vidrioOscuro), RoundedCornerShape(RadiosAC.pastilla.dp))
                                .padding(horizontal = EspaciadoAC.m.dp, vertical = EspaciadoAC.s.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(8.dp).background(Color(ColoresAC.lima.toInt()), CircleShape))
                            Spacer(Modifier.width(EspaciadoAC.s.dp))
                            Text(PANEL_ETIQUETA, style = MaterialTheme.typography.labelMedium, color = blanco)
                        }
                        Text(
                            buildAnnotatedString {
                                append(PANEL_FRASE)
                                append("\n")
                                withStyle(SpanStyle(color = blanco.copy(alpha = OpacidadesAC.textoTenueOscuro))) { append(PANEL_FRASE_TENUE) }
                            },
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = blanco,
                        )
                    }
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = if (panel) RoundedCornerShape(topStart = RadiosAC.grande.dp, topEnd = RadiosAC.grande.dp) else RoundedCornerShape(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    // Sube el formulario sobre el panel; el panel ya reservó ese espacio abajo.
                    .layout { medida, restricciones ->
                        val colocable = medida.measure(restricciones)
                        val subida = if (panel) solape.roundToPx() else 0
                        layout(colocable.width, colocable.height - subida) { colocable.place(0, -subida) }
                    },
            ) {
                Column(
                    Modifier
                        .then(if (panel) Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                              else Modifier.safeDrawingPadding())
                        .padding(horizontal = EspaciadoAC.xl.dp, vertical = EspaciadoAC.xxl.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(Modifier.widthIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp)) {
                        if (!panel) Marca()
                        Text(titulo, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                        if (subtitulo != null) Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        contenido()
                    }
                }
            }
        }
    }
}

/** Lo que oye TalkBack por cada carácter de un secreto oculto. */
private const val PUNTO_OCULTO = "•"

/**
 * Campo de una línea con la API de estado de Compose (`TextFieldState`).
 * El ViewModel sigue siendo la fuente de verdad: lo que escribe la persona sube con [alCambiar],
 * y si el ViewModel cambia [valor] (p. ej. lo limpia tras un error) el campo se actualiza.
 * [tipoContenido] le dice al autocompletado qué es (correo, contraseña, código) para que el gestor de contraseñas lo rellene.
 * Un campo [secreto] lleva el botón del ojo para mostrar u ocultar lo escrito. Mientras está oculto, TalkBack
 * recibe puntos: Compose solo tapa lo que dibuja y le manda el texto real, que se leería en voz alta.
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
    val forma = RoundedCornerShape(RadiosAC.campo.dp)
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
                BotonIconoAC(alPulsar = { visible = !visible }) {
                    Icon(
                        painterResource(if (visible) R.drawable.ic_ojo_tachado else R.drawable.ic_ojo),
                        contentDescription = etiquetaOjo(visible, esPin = teclado == KeyboardType.NumberPassword),
                    )
                }
            },
            shape = forma,
            // Un punto por carácter, para que la posición del cursor siga coincidiendo. El autocompletado no usa este texto.
            modifier = if (visible) modificador else modificador.semantics { editableText = AnnotatedString(PUNTO_OCULTO.repeat(estado.text.length)) },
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

/** Sombra suave de la tarjeta de la web (A1), aproximada con la elevación de Compose. */
fun Modifier.sombraTarjeta(forma: Shape = RoundedCornerShape(RadiosAC.grande.dp)): Modifier = shadow(
    elevation = SombrasAC.elevacionAndroid.dp,
    shape = forma,
    ambientColor = Color(SombrasAC.color.toInt()).copy(alpha = SombrasAC.cortaOpacidad),
    spotColor = Color(SombrasAC.color.toInt()).copy(alpha = SombrasAC.largaOpacidad + SombrasAC.cortaOpacidad),
)

/** Borde fino de la tarjeta de la web: `rgba(20,20,20,.045)`. */
fun bordeTarjeta(): BorderStroke = BorderStroke(1.dp, Color(SombrasAC.color.toInt()).copy(alpha = SombrasAC.bordeOpacidad))

@Composable
fun BotonPrincipal(texto: String, alPulsar: () -> Unit, habilitado: Boolean = true, cargando: Boolean = false) {
    BotonAC(alPulsar, Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp), habilitado = habilitado, cargando = cargando) {
        if (cargando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = LocalContentColor.current)
        else Text(texto, fontWeight = FontWeight.SemiBold)
    }
}

/** Estado vacío centrado con aire vertical (A4). */
@Composable
fun Vacio(titulo: String, texto: String? = null) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = EspaciadoAC.xxl.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp),
    ) {
        Text(titulo, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        if (texto != null) Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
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
    BotonAC(alPulsar, Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp), variante = VarianteBoton.Secundario) { Text(BOTON_REINTENTAR) }

@Composable
fun BotonTexto(texto: String, alPulsar: () -> Unit) = Enlace(texto, alPulsar, Modifier.fillMaxWidth())

/** Pie discreto con el aviso de privacidad y los términos (Entrar y Perfil). Cada enlace mide al menos 48 dp. */
@Composable
fun EnlacesLegales() {
    val navegador = LocalUriHandler.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
        for ((rotulo, url) in listOf(ROTULO_AVISO_PRIVACIDAD to URL_AVISO_PRIVACIDAD, ROTULO_TERMINOS to URL_TERMINOS)) {
            Enlace(
                rotulo,
                { navegador.openUri(url) },
                Modifier.weight(1f),
                estilo = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Mensaje de error; TalkBack lo anuncia al aparecer. */
@Composable
fun MensajeError(texto: String?) {
    if (texto == null) return
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(RadiosAC.chico.dp), modifier = Modifier.fillMaxWidth()) {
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
        Marca(tamano = 40.dp)
        CircularProgressIndicator(Modifier.padding(top = EspaciadoAC.l.dp).size(24.dp), strokeWidth = 2.dp)
    }
}
