package mx.avantcode.control.android.tema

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

private fun c(argb: Long) = Color(argb.toInt())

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
