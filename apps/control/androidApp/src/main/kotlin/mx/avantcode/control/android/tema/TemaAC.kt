package mx.avantcode.control.android.tema

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import mx.avantcode.core.designsystem.ColoresAC

private fun c(argb: Long) = Color(argb.toInt())

/** Material 3 con los tokens de AvantCode. Modo oscuro llega con el diseño de SP-02. */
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
        ),
        content = contenido,
    )
}
