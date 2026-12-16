package mx.avantcode.control.android.comun

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import mx.avantcode.control.android.tema.LimaPresionado
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import mx.avantcode.control.android.tema.colorAC
import mx.avantcode.control.android.tema.tweenAC
import mx.avantcode.core.designsystem.AlturasAC
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.MovimientoAC
import mx.avantcode.core.designsystem.OpacidadesAC
import mx.avantcode.core.designsystem.RadiosAC

/**
 * Aspecto de un [BotonAC]: principal (negro), secundario (con borde), tenue (teclas del kiosco)
 * o texto (sin fondo ni borde, como los botones de un diálogo).
 */
enum class VarianteBoton { Principal, Secundario, Tenue, Texto }

/**
 * Botón de la app (A2). Mientras se presiona, el fondo pasa a lima y el texto a negro, con escala 0.97 y resorte;
 * al soltar regresa en ~200 ms. Sin ripple. Deshabilitado: `OpacidadesAC.deshabilitado`, salvo [cargando]
 * (no atiende toques pero no se atenúa, para que se vea su progreso).
 * [modifier] debe traer el alto mínimo (48 dp como mínimo; por omisión `AlturasAC.boton`).
 */
@Composable
fun BotonAC(
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    variante: VarianteBoton = VarianteBoton.Principal,
    habilitado: Boolean = true,
    cargando: Boolean = false,
    forma: RoundedCornerShape = RoundedCornerShape(RadiosAC.pastilla.dp),
    /** Color del texto en reposo (por ejemplo, el de error en «Cerrar sesión»); al presionar siempre es negro sobre lima. */
    colorTextoReposo: Color = Color.Unspecified,
    contenido: @Composable RowScope.() -> Unit,
) {
    val fuente = remember { MutableInteractionSource() }
    val presionado by fuente.collectIsPressedAsState()
    val activo = habilitado && !cargando
    val lima = colorAC(ColoresAC.lima)
    val sobreLima = colorAC(ColoresAC.negro)
    val texto = colorAC(ColoresAC.texto)
    val (fondoBase, textoBase) = when (variante) {
        VarianteBoton.Principal -> colorAC(ColoresAC.negro) to colorAC(ColoresAC.blanco)
        VarianteBoton.Secundario -> Color.Transparent to texto
        VarianteBoton.Tenue -> texto.copy(alpha = OpacidadesAC.botonTenue) to texto
        VarianteBoton.Texto -> Color.Transparent to texto
    }.let { (f, t) -> f to colorTextoReposo.takeOrElse { t } }
    val ms = if (presionado) MovimientoAC.rapida else MovimientoAC.normal
    val fondo by animateColorAsState(if (presionado && activo) lima else fondoBase, tweenAC(ms), label = "fondo")
    val colorTexto by animateColorAsState(if (presionado && activo) sobreLima else textoBase, tweenAC(ms), label = "texto")
    // Con «reducir movimiento» no hay escala; el color sí cambia.
    val reducido = movimientoReducido()
    val escala by animateFloatAsState(
        if (presionado && activo && !reducido) MovimientoAC.escalaPresionado else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "escala",
    )
    val borde = if (variante == VarianteBoton.Secundario) {
        Modifier.border(BorderStroke(1.dp, if (presionado && activo) lima else colorAC(ColoresAC.gris300)), forma)
    } else Modifier
    Row(
        modifier
            .heightIn(min = AlturasAC.tactilAndroid.dp)
            .scale(escala)
            .alpha(if (habilitado || cargando) 1f else OpacidadesAC.deshabilitado)
            .clip(forma)
            .background(fondo, forma)
            .then(borde)
            .clickable(interactionSource = fuente, indication = null, enabled = activo, role = Role.Button, onClick = alPulsar)
            .padding(horizontal = EspaciadoAC.l.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides colorTexto) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(color = colorTexto)) { contenido() }
        }
    }
}

/**
 * Enlace de texto (D9): al presionar, una pastilla lima suave detrás del texto, sin cambiar su tamaño ni su escala.
 * Mide al menos 48 dp de alto. [color] del texto en reposo (por omisión el del tema).
 */
@Composable
fun Enlace(
    texto: String,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    estilo: TextStyle = MaterialTheme.typography.labelLarge,
    color: Color = Color.Unspecified,
    alineacion: TextAlign = TextAlign.Center,
    habilitado: Boolean = true,
) {
    val fuente = remember { MutableInteractionSource() }
    val presionado by fuente.collectIsPressedAsState()
    val fondo by animateColorAsState(
        if (presionado && habilitado) LimaPresionado else Color.Transparent,
        tweenAC(if (presionado) MovimientoAC.rapida else MovimientoAC.normal),
        label = "enlace",
    )
    val forma = RoundedCornerShape(RadiosAC.pastilla.dp)
    Box(
        modifier
            .heightIn(min = AlturasAC.tactilAndroid.dp)
            .clip(forma)
            .background(fondo, forma)
            .clickable(interactionSource = fuente, indication = null, enabled = habilitado, role = Role.Button, onClick = alPulsar)
            .padding(horizontal = EspaciadoAC.m.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            texto,
            style = estilo,
            color = if (presionado && habilitado) colorAC(ColoresAC.negro) else color,
            textAlign = alineacion,
            modifier = Modifier.alpha(if (habilitado) 1f else OpacidadesAC.deshabilitado),
        )
    }
}

/** Botón de ícono redondo de 48 dp con el patrón lima al presionar (D9). [descripcion] la lee TalkBack. */
@Composable
fun BotonIconoAC(
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    contenido: @Composable () -> Unit,
) {
    val fuente = remember { MutableInteractionSource() }
    val presionado by fuente.collectIsPressedAsState()
    val activo = presionado && habilitado
    val fondo by animateColorAsState(
        if (activo) colorAC(ColoresAC.lima) else Color.Transparent,
        tweenAC(if (presionado) MovimientoAC.rapida else MovimientoAC.normal),
        label = "icono",
    )
    // Con «reducir movimiento» no hay escala; el color sí cambia.
    val reducido = movimientoReducido()
    val escala by animateFloatAsState(
        if (activo && !reducido) MovimientoAC.escalaPresionado else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "escalaIcono",
    )
    Box(
        modifier
            .size(AlturasAC.tactilAndroid.dp)
            .scale(escala)
            .alpha(if (habilitado) 1f else OpacidadesAC.deshabilitado)
            .clip(CircleShape)
            .background(fondo, CircleShape)
            .clickable(interactionSource = fuente, indication = null, enabled = habilitado, role = Role.Button, onClick = alPulsar),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides if (activo) colorAC(ColoresAC.negro) else LocalContentColor.current) { contenido() }
    }
}

/**
 * Fila de lista que se toca (D9): fondo lima muy suave mientras se presiona, sin escala, como el resaltado de las
 * listas nativas. Va antes del `padding` de la fila para que el fondo la cubra entera.
 */
@Composable
fun Modifier.filaPresionable(alPulsar: () -> Unit, habilitada: Boolean = true): Modifier {
    val fuente = remember { MutableInteractionSource() }
    val presionado by fuente.collectIsPressedAsState()
    val fondo by animateColorAsState(
        if (presionado && habilitada) LimaPresionado else Color.Transparent,
        tweenAC(if (presionado) MovimientoAC.rapida else MovimientoAC.normal),
        label = "fila",
    )
    return this
        .background(fondo)
        .clickable(interactionSource = fuente, indication = null, enabled = habilitada, role = Role.Button, onClick = alPulsar)
}
