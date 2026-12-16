package mx.avantcode.control.android.comun

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import mx.avantcode.control.android.tema.CurvaAC
import mx.avantcode.core.designsystem.MovimientoAC
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.dp

/** `true` si la escala de animaciones del sistema está en 0 («reducir movimiento»). */
@Composable
fun movimientoReducido(): Boolean {
    val contexto = LocalContext.current
    return remember(contexto) {
        Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * Entrada de una pantalla de pestaña (A5): fundido y 10 dp de desplazamiento en 300 ms con la curva de la marca,
 * solo la primera vez que aparece ([clave] identifica la pantalla; se recuerda aunque se cambie de pestaña).
 */
@Composable
fun Modifier.entradaPantalla(clave: String): Modifier {
    val reducido = movimientoReducido()
    var yaEntro by rememberSaveable(clave) { androidx.compose.runtime.mutableStateOf(false) }
    val avance = remember(clave) { Animatable(if (yaEntro || reducido) 1f else 0f) }
    val desplazamiento = with(LocalDensity.current) { MovimientoAC.desplazamientoEntrada.dp.toPx() }
    LaunchedEffect(clave) {
        if (!yaEntro && !reducido) avance.animateTo(1f, tween(MovimientoAC.entrada, easing = CurvaAC))
        yaEntro = true
    }
    return graphicsLayer {
        alpha = avance.value
        translationY = (1f - avance.value) * desplazamiento
    }
}
