package mx.avantcode.control.android.tema

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import mx.avantcode.control.android.R
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.MovimientoAC
import mx.avantcode.core.designsystem.OpacidadesAC
import mx.avantcode.core.designsystem.OpacidadesInsigniaAC
import mx.avantcode.core.designsystem.InsigniasAC

private fun c(argb: Long) = Color(argb.toInt())

/** Color de un token ARGB de `core:designsystem`. */
internal fun colorAC(argb: Long) = Color(argb.toInt())

/** `--ac-ease` de la web: `cubic-bezier(.22,.61,.36,1)` (A1). */
val CurvaAC = CubicBezierEasing(MovimientoAC.curvaX1, MovimientoAC.curvaY1, MovimientoAC.curvaX2, MovimientoAC.curvaY2)

/** Animación de [ms] milisegundos con la curva de la marca. */
fun <T> tweenAC(ms: Int): TweenSpec<T> = tween(ms, easing = CurvaAC)

/** Fondo y texto de una insignia (A1). */
data class ColoresInsignia(val fondo: Color, val texto: Color)

object InsigniaTono {
    val exito = ColoresInsignia(colorAC(InsigniasAC.exitoFondo), colorAC(InsigniasAC.exitoTexto))
    val aviso = ColoresInsignia(colorAC(InsigniasAC.avisoFondo), colorAC(InsigniasAC.avisoTexto))
    val error = ColoresInsignia(colorAC(InsigniasAC.errorFondo), colorAC(InsigniasAC.errorTexto))
    val info = ColoresInsignia(colorAC(InsigniasAC.infoFondo), colorAC(InsigniasAC.infoTexto))
    val neutra = ColoresInsignia(colorAC(ColoresAC.negro).copy(alpha = OpacidadesInsigniaAC.neutraFondo), colorAC(InsigniasAC.neutraTexto))
}

/** Lima al 20 % para lo no leído (A1). */
val LimaNoLeido: Color get() = colorAC(ColoresAC.lima).copy(alpha = OpacidadesAC.limaNoLeido)
val LimaPresionado: Color get() = colorAC(ColoresAC.lima).copy(alpha = OpacidadesAC.limaPresionado)

/** Texto sobre fondo oscuro: blanco al .62 y al .36 (A1). */
val TextoOscuroSecundario: Color get() = colorAC(ColoresAC.blanco).copy(alpha = OpacidadesAC.textoOscuroSecundario)
val TextoOscuroTerciario: Color get() = colorAC(ColoresAC.blanco).copy(alpha = OpacidadesAC.textoOscuroTerciario)

/** Inter: cuerpo, etiquetas y botones. */
val FamiliaInter = FontFamily(
    Font(R.font.inter_regular, FontWeight.W400),
    Font(R.font.inter_medium, FontWeight.W500),
    Font(R.font.inter_semibold, FontWeight.W600),
    Font(R.font.inter_bold, FontWeight.W700),
)

/** Inter Tight: títulos y la marca. */
val FamiliaInterTight = FontFamily(
    Font(R.font.inter_tight_light, FontWeight.W300),
    Font(R.font.inter_tight_medium, FontWeight.W500),
    Font(R.font.inter_tight_semibold, FontWeight.W600),
    Font(R.font.inter_tight_bold, FontWeight.W700),
)

/**
 * Tipografía de la web: display, headline y title en Inter Tight (tracking ligeramente negativo en los grandes);
 * body y label en Inter. Parte de la escala de Material, así que los tamaños siguen la letra del sistema.
 */
private val TipografiaAC: Typography = Typography().let { base ->
    fun titulo(e: TextStyle, tracking: Float = 0f) =
        e.copy(fontFamily = FamiliaInterTight, letterSpacing = tracking.em)
    fun texto(e: TextStyle) = e.copy(fontFamily = FamiliaInter)
    base.copy(
        displayLarge = titulo(base.displayLarge, -0.02f),
        displayMedium = titulo(base.displayMedium, -0.02f),
        displaySmall = titulo(base.displaySmall, -0.02f),
        headlineLarge = titulo(base.headlineLarge, -0.02f),
        headlineMedium = titulo(base.headlineMedium, -0.02f),
        headlineSmall = titulo(base.headlineSmall, -0.01f),
        titleLarge = titulo(base.titleLarge, -0.01f),
        titleMedium = base.titleMedium.copy(fontFamily = FamiliaInterTight),
        titleSmall = base.titleSmall.copy(fontFamily = FamiliaInterTight),
        bodyLarge = texto(base.bodyLarge),
        bodyMedium = texto(base.bodyMedium),
        bodySmall = texto(base.bodySmall),
        labelLarge = texto(base.labelLarge),
        labelMedium = texto(base.labelMedium),
        labelSmall = texto(base.labelSmall),
    )
}

/** Material 3 con los tokens de AvantCode. Solo tema claro en la beta (decisión P11): no sigue el modo oscuro del sistema. */
@Composable
fun TemaAC(contenido: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = c(ColoresAC.negro),
            onPrimary = c(ColoresAC.blanco),
            // Lima solo como fondo (indicador de la pestaña activa); como texto sobre claro no se lee.
            secondary = c(ColoresAC.negro),
            onSecondary = c(ColoresAC.blanco),
            secondaryContainer = c(ColoresAC.lima),
            onSecondaryContainer = c(ColoresAC.negro),
            // Sin el tinte morado de Material: barras y tarjetas en blanco/gris de la marca.
            surfaceContainerLowest = c(ColoresAC.blanco),
            surfaceContainerLow = c(ColoresAC.gris50),
            surfaceContainer = c(ColoresAC.blanco),
            surfaceContainerHigh = c(ColoresAC.gris50),
            surfaceContainerHighest = c(ColoresAC.gris150),
            background = c(ColoresAC.gris100),
            onBackground = c(ColoresAC.texto),
            surface = c(ColoresAC.blanco),
            onSurface = c(ColoresAC.texto),
            onSurfaceVariant = c(ColoresAC.texto3),
            outline = c(ColoresAC.gris300),
            error = c(ColoresAC.error),
            onError = c(ColoresAC.blanco),
            errorContainer = c(ColoresAC.errorFondo),
            onErrorContainer = c(ColoresAC.error),
        ),
        typography = TipografiaAC,
        content = contenido,
    )
}
