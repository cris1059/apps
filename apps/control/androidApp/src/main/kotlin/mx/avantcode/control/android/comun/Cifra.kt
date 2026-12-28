package mx.avantcode.control.android.comun

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Cifra de la web (`Cifra.jsx`, A4): etiqueta de 13 en gris, valor de 28 SemiBold con números tabulares y detalle opcional de 12.5.
 * El lector de pantalla la lee como un solo elemento.
 */
@Composable
fun Cifra(etiqueta: String, valor: String, modifier: Modifier = Modifier, detalle: String? = null) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            valor,
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
        )
        if (detalle != null) Text(detalle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
