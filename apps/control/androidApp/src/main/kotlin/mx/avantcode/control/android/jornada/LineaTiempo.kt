package mx.avantcode.control.android.jornada

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import mx.avantcode.control.android.comun.filaPresionable
import mx.avantcode.control.jornada.DETALLE_VER
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.descripcionMarcaje
import mx.avantcode.control.jornada.detalleMarcaje
import mx.avantcode.control.jornada.formatoHora
import mx.avantcode.control.jornada.etiquetaEstadoMarcaje
import mx.avantcode.core.designsystem.EspaciadoAC

/**
 * Línea de tiempo del día (B1), como `.jr-linea` de la web: hora a la izquierda, un punto con conector,
 * tipo y detalle (lugar y notas) en dos líneas, e insignia a la derecha. Lo más reciente va arriba.
 * Cada fila es un solo elemento para TalkBack. Con [alTocar], tocar una fila abre su detalle (C3).
 */
@Composable
internal fun LineaTiempo(marcajes: List<Marcaje>, alTocar: ((Marcaje) -> Unit)? = null) {
    val de24 = DateFormat.is24HourFormat(LocalContext.current)
    val linea = MaterialTheme.colorScheme.outlineVariant
    Column {
        marcajes.forEachIndexed { i, m ->
            val hora = formatoHora(m.horaLocal, de24)
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                    .then(if (alTocar != null) Modifier.filaPresionable({ alTocar(m) }) else Modifier)
                    .clearAndSetSemantics {
                        contentDescription = descripcionMarcaje(m, hora, de24)
                        if (alTocar != null) onClick(DETALLE_VER) { alTocar(m); true }
                    },
                horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
            ) {
                Text(
                    hora,
                    fontWeight = FontWeight.SemiBold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.widthIn(min = 56.dp).padding(vertical = EspaciadoAC.s.dp),
                )
                // Punto y conector: la línea une cada registro con el siguiente (no pasa del último).
                Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.width(1.dp).height(EspaciadoAC.s.dp + 6.dp).background(if (i == 0) linea.copy(alpha = 0f) else linea))
                    Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.onSurface, CircleShape))
                    Box(Modifier.width(1.dp).weight(1f).background(if (i == marcajes.lastIndex) linea.copy(alpha = 0f) else linea))
                }
                Column(Modifier.weight(1f).padding(vertical = EspaciadoAC.s.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
                    Text(m.tipo.texto, fontWeight = FontWeight.Medium)
                    val detalle = detalleMarcaje(m, de24)
                    if (detalle.isNotEmpty()) {
                        Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                etiquetaEstadoMarcaje(m)?.let {
                    Box(Modifier.padding(vertical = EspaciadoAC.s.dp)) { Etiqueta(it) }
                }
            }
        }
        Spacer(Modifier.height(EspaciadoAC.xs.dp))
    }
}
