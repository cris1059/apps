package mx.avantcode.control.android.jornada

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.Tono
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.OpacidadesAC
import mx.avantcode.core.designsystem.RadiosAC

/* Etiquetas y mensajes con tono (éxito, aviso, error, información): Hoy, Registros y Avisos. */

internal fun colores(tono: Tono): Pair<Color, Color> = when (tono) {
    Tono.OK -> Color(ColoresAC.exito).copy(alpha = OpacidadesAC.fondoExito) to Color(ColoresAC.exitoTexto)
    Tono.AVISO -> Color(ColoresAC.aviso).copy(alpha = OpacidadesAC.fondoAviso) to Color(ColoresAC.avisoTexto)
    Tono.ERROR -> Color(ColoresAC.error).copy(alpha = OpacidadesAC.fondoError) to Color(ColoresAC.errorTexto)
    Tono.INFO -> Color(ColoresAC.gris150) to Color(ColoresAC.texto2)
}

@Composable
internal fun Etiqueta(t: TextoConTono) {
    val (fondo, texto) = colores(t.tono)
    Surface(color = fondo, shape = RoundedCornerShape(RadiosAC.pastilla.dp)) {
        Text(
            t.texto,
            color = texto,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = EspaciadoAC.m.dp, vertical = EspaciadoAC.xs.dp),
        )
    }
}

/** Resultado de marcar o error; TalkBack lo anuncia. */
@Composable
internal fun Aviso(t: TextoConTono) {
    val (fondo, texto) = colores(t.tono)
    Surface(color = fondo, shape = RoundedCornerShape(RadiosAC.medio.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            t.texto,
            color = texto,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(EspaciadoAC.m.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
internal fun Nota(texto: String) = Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

