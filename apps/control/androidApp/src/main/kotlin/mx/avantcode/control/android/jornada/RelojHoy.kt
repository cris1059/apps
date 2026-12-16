package mx.avantcode.control.android.jornada

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import mx.avantcode.control.android.comun.movimientoReducido
import mx.avantcode.control.android.tema.CurvaAC
import mx.avantcode.control.android.tema.FamiliaInterTight
import mx.avantcode.control.android.tema.colorAC
import mx.avantcode.control.jornada.EstiloReloj
import mx.avantcode.control.jornada.PartesHora
import mx.avantcode.control.jornada.ProgresoJornada
import mx.avantcode.control.jornada.partesHora
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RelojAC
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Reloj de la tarjeta principal de Hoy (SP-06B, D8 y D10): la hora del servidor «HH:mm:ss» en el formato del sistema,
 * con el [estilo] que eligió la persona en Perfil y, si hay [progreso], la barra de jornada debajo.
 * TalkBack lee una sola etiqueta («Hora: 9:41 a. m.»), sin anunciar cada minuto.
 */
@Composable
fun RelojHoy(
    horaServidor: String,
    de24: Boolean,
    estilo: EstiloReloj,
    progreso: ProgresoJornada?,
    modifier: Modifier = Modifier,
) {
    val partes = partesHora(horaServidor, de24)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (partes == null) {
            // Aún sin hora del servidor: se reserva el alto para que la tarjeta no salte.
            Spacer(Modifier.height(tamanoReloj(RelojAC.tamano).let { with(LocalDensity.current) { it.toDp() } }))
        } else {
            Box(Modifier.clearAndSetSemantics { contentDescription = partes.accesible }) {
                when (estilo) {
                    EstiloReloj.CARATULA -> RelojCaratula(partes)
                    EstiloReloj.MATRIZ -> RelojMatriz(partes)
                    EstiloReloj.FLIP -> RelojFlip(partes)
                    EstiloReloj.TINTA -> RelojTinta(partes)
                    EstiloReloj.CONTRASTE -> RelojContraste(partes)
                    EstiloReloj.ANILLO -> RelojAnillo(partes)
                    EstiloReloj.RODILLO -> RelojRodillo(partes)
                }
            }
        }
        progreso?.let {
            Spacer(Modifier.height(EspaciadoAC.m.dp))
            BarraJornada(it)
        }
    }
}

/** Tamaño de la hora: crece con la escala de fuente del sistema, con tope (no se escala dos veces). */
@Composable
private fun tamanoReloj(base: Int): TextUnit {
    val densidad = LocalDensity.current
    val dp = min(base * densidad.fontScale, RelojAC.tamanoMaximo.toFloat())
    return with(densidad) { dp.dp.toSp() }
}

@Composable
private fun estiloHora(base: Int, peso: FontWeight) = TextStyle(
    fontFamily = FamiliaInterTight,
    fontWeight = peso,
    fontSize = tamanoReloj(base),
    lineHeight = tamanoReloj(base),
    letterSpacing = (-0.04).em,
    fontFeatureSettings = "tnum",
    color = colorAC(ColoresAC.texto),
)

@Composable
private fun Sufijo(partes: PartesHora) {
    partes.sufijo?.let {
        Spacer(Modifier.width(EspaciadoAC.xs.dp))
        Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** «Contraste»: horas en negrita, minutos ligeros y los dos puntos tenues. */
@Composable
private fun RelojContraste(partes: PartesHora) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(partes.horas, style = estiloHora(RelojAC.tamano, FontWeight.W700), modifier = Modifier.alignByBaseline())
        Text(
            ":",
            style = estiloHora(RelojAC.tamano, FontWeight.W300)
                .copy(color = colorAC(ColoresAC.lima).copy(alpha = RelojAC.opacidadSeparador)),
            modifier = Modifier.alignByBaseline(),
        )
        Text(partes.minutos, style = estiloHora(RelojAC.tamano, FontWeight.W300), modifier = Modifier.alignByBaseline())
        Row(Modifier.alignByBaseline()) { Sufijo(partes) }
    }
}

/** «Anillo de segundos»: la hora dentro de un anillo lima que avanza a saltos de un segundo (decorativo). */
@Composable
private fun RelojAnillo(partes: PartesHora) {
    val segundos = partes.segundos.toIntOrNull() ?: 0
    val escala = min(LocalDensity.current.fontScale, RelojAC.tamanoMaximo.toFloat() / RelojAC.tamano)
    val lima = colorAC(ColoresAC.lima)
    val negro = colorAC(ColoresAC.negro)
    Box(Modifier.size((RelojAC.diametroAnillo * escala).dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size((RelojAC.diametroAnillo * escala).dp)) {
            val grosor = RelojAC.grosorAnillo.dp.toPx()
            val radio = (size.minDimension - RelojAC.puntaAnillo.dp.toPx()) / 2
            val esquina = Offset(center.x - radio, center.y - radio)
            val area = Size(radio * 2, radio * 2)
            drawArc(negro.copy(alpha = RelojAC.opacidadPista), 0f, 360f, false, esquina, area, style = Stroke(grosor))
            val barrido = 360f * segundos / 60f
            drawArc(lima, -90f, barrido, false, esquina, area, style = Stroke(grosor, cap = StrokeCap.Round))
            // Punta: punto negro con centro lima para que se vea sobre la tarjeta clara.
            val angulo = Math.toRadians((barrido - 90f).toDouble())
            val punta = Offset(center.x + radio * cos(angulo).toFloat(), center.y + radio * sin(angulo).toFloat())
            drawCircle(negro, RelojAC.puntaAnillo.dp.toPx() / 2, punta)
            drawCircle(lima, RelojAC.puntaAnillo.dp.toPx() / 4, punta)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${partes.horas}:${partes.minutos}", style = estiloHora(RelojAC.tamanoEnAnillo, FontWeight.W600))
            partes.sufijo?.let {
                Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** «Rodillo»: el dígito que cambia sube con fundido. Solo cambia con el minuto (no hay segundos a la vista). */
@Composable
private fun RelojRodillo(partes: PartesHora) {
    val estilo = estiloHora(RelojAC.tamano, FontWeight.W500)
    val reducido = movimientoReducido()
    Row(verticalAlignment = Alignment.Bottom) {
        Row(Modifier.alignByBaseline()) {
            partes.horas.forEachIndexed { i, c -> Digito(c, estilo, reducido, "h$i") }
            Text(":", style = estilo.copy(color = colorAC(ColoresAC.lima).copy(alpha = RelojAC.opacidadSeparador)))
            partes.minutos.forEachIndexed { i, c -> Digito(c, estilo, reducido, "m$i") }
        }
        Row(Modifier.alignByBaseline()) { Sufijo(partes) }
    }
}

/** Un dígito con su propia animación: los que no cambian no se vuelven a animar. */
@Composable
private fun Digito(c: Char, estilo: TextStyle, reducido: Boolean, clave: String) {
    if (reducido) {
        Text(c.toString(), style = estilo)
        return
    }
    AnimatedContent(
        targetState = c,
        transitionSpec = {
            (slideInVertically(tween(RelojAC.rodillo, easing = CurvaAC)) { it } + fadeIn(tween(RelojAC.rodillo))) togetherWith
                (slideOutVertically(tween(RelojAC.rodillo, easing = CurvaAC)) { -it } + fadeOut(tween(RelojAC.rodillo)))
        },
        label = "digito-$clave",
    ) { Text(it.toString(), style = estilo) }
}

/** Barra de jornada: avance lima frente al turno, con «3 h 20 min de 9 h» y valor para TalkBack. */
@Composable
private fun BarraJornada(p: ProgresoJornada) {
    val forma = RoundedCornerShape(RelojAC.grosorBarra.dp)
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = p.accesible
            progressBarRangeInfo = ProgressBarRangeInfo(p.fraccion, 0f..1f)
        },
        verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.fillMaxWidth().height(RelojAC.grosorBarra.dp)
                .background(colorAC(ColoresAC.negro).copy(alpha = RelojAC.opacidadPista), forma),
        ) {
            if (p.fraccion > 0f) {
                Box(Modifier.fillMaxWidth(p.fraccion).fillMaxHeight().background(colorAC(ColoresAC.lima), forma))
            }
        }
        Text(p.texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
