package mx.avantcode.academy.android.tema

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
            secondary = c(ColoresAC.lima),
            onSecondary = c(ColoresAC.negro),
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
