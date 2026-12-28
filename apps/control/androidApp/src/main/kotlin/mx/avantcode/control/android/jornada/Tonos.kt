package mx.avantcode.control.android.jornada

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import mx.avantcode.control.android.tema.ColoresInsignia
import mx.avantcode.control.android.tema.InsigniaTono
import mx.avantcode.core.designsystem.InsigniasAC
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
import mx.avantcode.core.designsystem.RadiosAC

/* Etiquetas y mensajes con tono (éxito, aviso, error, información): Hoy, Registros y Avisos. */

internal fun colores(tono: Tono): Pair<Color, Color> = when (tono) {
    Tono.OK -> Color(ColoresAC.exitoFondo) to Color(ColoresAC.exito)
    Tono.AVISO -> Color(ColoresAC.avisoFondo) to Color(ColoresAC.aviso)
    Tono.ERROR -> Color(ColoresAC.errorFondo) to Color(ColoresAC.error)
    Tono.INFO -> InsigniaTono.info.let { it.fondo to it.texto }
    Tono.NEUTRO -> Color(ColoresAC.gris150) to Color(ColoresAC.texto2)
}

private fun insignia(tono: Tono): ColoresInsignia = when (tono) {
    Tono.OK -> InsigniaTono.exito
    Tono.AVISO -> InsigniaTono.aviso
    Tono.ERROR -> InsigniaTono.error
    Tono.INFO -> InsigniaTono.info
    Tono.NEUTRO -> InsigniaTono.neutra
}

/** Insignia de la web (A4): píldora con un punto de 6 del color del texto, relleno 4×10 y texto de 12 SemiBold. */
@Composable
internal fun Etiqueta(t: TextoConTono) {
    val c = insignia(t.tono)
    Row(
        Modifier
            .background(c.fondo, RoundedCornerShape(RadiosAC.pastilla.dp))
            .padding(horizontal = InsigniasAC.relleno.dp, vertical = EspaciadoAC.xs.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(InsigniasAC.tamanoPunto.dp).background(c.texto.copy(alpha = InsigniasAC.opacidadPunto), CircleShape))
        Text(
            t.texto,
            color = c.texto,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = InsigniasAC.tamanoTexto.sp, fontWeight = FontWeight.SemiBold),
            textAlign = TextAlign.Start,
        )
    }
}

/** Resultado de marcar o error; TalkBack lo anuncia. */
@Composable
internal fun Aviso(t: TextoConTono) {
    val (fondo, texto) = colores(t.tono)
    Surface(color = fondo, shape = RoundedCornerShape(RadiosAC.chico.dp), modifier = Modifier.fillMaxWidth()) {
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

