package mx.avantcode.control.android.comun

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mx.avantcode.control.android.inicio.Tarjeta
import mx.avantcode.control.android.tema.colorAC
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.MovimientoAC
import mx.avantcode.core.designsystem.OpacidadesAC

/**
 * Brillo que recorre un esqueleto de carga (E3): una franja clara en diagonal, una pasada cada 1.2 s.
 * Con «reducir movimiento» el bloque queda fijo, sin brillo.
 */
@Composable
private fun Modifier.brilloEsqueleto(): Modifier {
    if (movimientoReducido()) return this
    val avance by rememberInfiniteTransition(label = "brillo").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(MovimientoAC.brilloEsqueleto, easing = LinearEasing), RepeatMode.Restart),
        label = "brillo",
    )
    val franja = colorAC(ColoresAC.blanco).copy(alpha = OpacidadesAC.brilloEsqueleto)
    return drawWithContent {
        drawContent()
        val ancho = size.width.coerceAtLeast(1f)
        val x = -ancho + avance * 3f * ancho
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, franja, Color.Transparent),
                start = Offset(x, 0f),
                end = Offset(x + ancho, size.height),
            ),
        )
    }
}

/** Bloque gris de un esqueleto. */
@Composable
fun BloqueEsqueleto(modifier: Modifier = Modifier, forma: androidx.compose.ui.graphics.Shape = RoundedCornerShape(6.dp)) {
    Column(
        modifier
            .clip(forma)
            .background(colorAC(ColoresAC.texto).copy(alpha = OpacidadesAC.esqueleto))
            .brilloEsqueleto(),
    ) {}
}

/** Una fila fantasma: círculo y dos líneas de texto. */
@Composable
private fun FilaEsqueleto() = androidx.compose.foundation.layout.Row(
    Modifier.fillMaxWidth().padding(vertical = EspaciadoAC.m.dp),
    horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
) {
    BloqueEsqueleto(Modifier.size(36.dp), CircleShape)
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
        BloqueEsqueleto(Modifier.fillMaxWidth(0.55f).height(14.dp))
        BloqueEsqueleto(Modifier.fillMaxWidth().height(12.dp))
    }
}

/**
 * Lista de carga (E3): [filas] filas fantasma en una tarjeta. [descripcion] es lo que anuncia el lector de
 * pantalla (el texto de «cargando» de cada pantalla); los bloques en sí no se leen.
 */
@Composable
fun EsqueletoLista(descripcion: String, filas: Int = 3, modifier: Modifier = Modifier) {
    Column(
        modifier.semantics(mergeDescendants = true) {
            contentDescription = descripcion
            liveRegion = LiveRegionMode.Polite
        },
    ) {
        Tarjeta {
            repeat(filas) { i ->
                if (i > 0) HorizontalDivider()
                FilaEsqueleto()
            }
        }
    }
}
