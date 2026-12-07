package mx.avantcode.control.android.comun

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import mx.avantcode.control.android.R
import mx.avantcode.control.android.tema.FamiliaInterTight
import mx.avantcode.control.sesion.MARCA_CONTROL
import mx.avantcode.control.sesion.MARCA_PRODUCTO
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.MarcaAC

/**
 * Marca: círculo oficial + «ΛVΛNT» (peso 600) y el producto (peso 300), como `Marca.jsx` de la web.
 * [claro] es la variante sobre fondo oscuro: texto blanco y aro blanco en el logo. El lector de pantalla
 * oye un solo elemento con el nombre completo de la app.
 */
@Composable
fun Marca(modifier: Modifier = Modifier, claro: Boolean = false, tamano: Dp = 30.dp) {
    val colorTexto = if (claro) Color(ColoresAC.blanco.toInt()) else MaterialTheme.colorScheme.onSurface
    val logo = Modifier.size(tamano).clip(CircleShape)
    Row(
        modifier.clearAndSetSemantics {
            contentDescription = MARCA_CONTROL
            role = Role.Image
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painterResource(R.drawable.logo_avantcode),
            contentDescription = null,
            modifier = if (claro) logo.border(2.dp, Color(ColoresAC.blanco.toInt()), CircleShape) else logo,
        )
        Spacer(Modifier.width(EspaciadoAC.s.dp))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight(MarcaAC.pesoPrefijo))) { append(MarcaAC.prefijo) }
                withStyle(SpanStyle(fontWeight = FontWeight(MarcaAC.pesoProducto))) { append(MARCA_PRODUCTO) }
            },
            color = colorTexto,
            fontFamily = FamiliaInterTight,
            fontSize = (tamano.value * 0.6f).sp,
            letterSpacing = MarcaAC.espaciadoEm.em,
        )
    }
}
