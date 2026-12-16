package mx.avantcode.control.android.comun

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mx.avantcode.control.android.tema.CurvaAC
import mx.avantcode.control.android.tema.colorAC
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.MovimientoAC
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Destello al marcar (A3): un check animado (~420 ms) sobre un círculo lima y unas chispas lima que salen del
 * centro de [contenido] (< 600 ms). No intercepta toques ni se repite: se anima solo cuando [disparos] sube
 * (con `reproducirAlEntrar`, también si ya viene mayor que 0 al componerse, como el paso «Listo» del kiosco).
 * Con «reducir movimiento» solo se muestra el check fijo. La háptica de éxito ya la da cada pantalla.
 * Es decorativo: el resultado lo anuncia el aviso con `liveRegion`.
 */
@Composable
fun ConDestello(
    disparos: Int,
    modifier: Modifier = Modifier,
    reproducirAlEntrar: Boolean = false,
    contenido: @Composable () -> Unit,
) {
    val reducido = movimientoReducido()
    var visto by remember { mutableIntStateOf(if (reproducirAlEntrar) 0 else disparos) }
    val trazo = remember { Animatable(0f) }
    val chispas = remember { Animatable(0f) }
    val opacidad = remember { Animatable(0f) }
    LaunchedEffect(disparos) {
        if (disparos < visto) visto = disparos
        if (disparos > visto) {
            visto = disparos
            opacidad.snapTo(1f)
            trazo.snapTo(0f)
            chispas.snapTo(0f)
            if (reducido) {
                trazo.snapTo(1f)
                delay(MovimientoAC.permanenciaCheck.toLong())
            } else {
                coroutineScope {
                    launch { chispas.animateTo(1f, tween(MovimientoAC.duracionDestello, easing = CurvaAC)) }
                    launch { trazo.animateTo(1f, tween(MovimientoAC.duracionCheck, easing = CurvaAC)) }
                }
                delay((MovimientoAC.permanenciaCheck - MovimientoAC.duracionDestello).coerceAtLeast(0).toLong())
            }
            opacidad.animateTo(0f, tween(if (reducido) 0 else MovimientoAC.normal))
        }
    }
    val lima = colorAC(ColoresAC.lima)
    val negro = colorAC(ColoresAC.negro)
    Box(
        modifier.drawWithContent {
            drawContent()
            val a = opacidad.value
            if (a <= 0f) return@drawWithContent
            val dp = density
            val centro = Offset(size.width / 2, size.height / 2)
            val t = trazo.value
            // Chispas: rayos cortos que salen del centro y se desvanecen.
            if (!reducido) {
                val p = chispas.value
                val n = MovimientoAC.chispas
                for (i in 0 until n) {
                    val ang = 2 * PI * i / n + PI / 12
                    val dir = Offset(cos(ang).toFloat(), sin(ang).toFloat())
                    val r0 = (34 + 34 * p) * dp
                    val largo = (12 * (1f - p * 0.6f)) * dp
                    drawLine(
                        lima.copy(alpha = (1f - p) * a), centro + dir * r0, centro + dir * (r0 + largo),
                        strokeWidth = 4 * dp, cap = StrokeCap.Round,
                    )
                }
            }
            // Check sobre un círculo lima.
            val radio = 26 * dp * (if (reducido) 1f else 0.6f + 0.4f * min(1f, t * 3f))
            drawCircle(lima.copy(alpha = a), radio, centro)
            val camino = Path().apply {
                moveTo(centro.x - 9 * dp, centro.y + 0.5f * dp)
                lineTo(centro.x - 3 * dp, centro.y + 7 * dp)
                lineTo(centro.x + 9 * dp, centro.y - 7 * dp)
            }
            val medida = PathMeasure().apply { setPath(camino, false) }
            val parcial = Path()
            medida.getSegment(0f, medida.length * t, parcial, true)
            drawPath(parcial, negro.copy(alpha = a), style = Stroke(4 * dp, cap = StrokeCap.Round, join = StrokeJoin.Round))
        },
    ) { contenido() }
}
