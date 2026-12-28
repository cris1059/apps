package mx.avantcode.control.android.jornada

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.avantcode.control.android.comun.BotonAC
import mx.avantcode.control.android.comun.VarianteBoton
import mx.avantcode.control.android.inicio.Dato
import mx.avantcode.control.jornada.DETALLE_ABRIR_MAPAS
import mx.avantcode.control.jornada.DETALLE_LISTO
import mx.avantcode.control.jornada.Lugar
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.detalleUbicacion
import mx.avantcode.control.jornada.notasMarcaje
import mx.avantcode.control.jornada.subtituloDetalleMarcaje
import mx.avantcode.control.jornada.tituloDetalleMarcaje
import mx.avantcode.control.jornada.uriGeo
import mx.avantcode.core.designsystem.AlturasAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.MapaAC
import mx.avantcode.core.designsystem.RadiosAC

/**
 * Detalle de un marcaje en una hoja (C3), como `VerUbicacion.jsx`: el mapa con el punto y la geocerca,
 * lugar, estado, distancia, coordenadas con precisión y notas; «Abrir en Mapas» y «Listo» fijos abajo.
 * [lugar] es el de Hoy: da la geocerca cuando el marcaje no la trae.
 * [deOtraPersona]: lo abre quien administra desde Equipo (P27).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaDetalleMarcaje(m: Marcaje, lugar: Lugar?, alCerrar: () -> Unit, deOtraPersona: Boolean = false) {
    val contexto = LocalContext.current
    val de24 = DateFormat.is24HourFormat(contexto)
    val d = detalleUbicacion(m, lugar, deOtraPersona)
    // TODO(material3): pasar a rememberBottomSheetState cuando se estabilice; hoy solo marca deprecación.
    @Suppress("DEPRECATION")
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = alCerrar, sheetState = hoja, shape = RoundedCornerShape(topStart = RadiosAC.hoja.dp, topEnd = RadiosAC.hoja.dp)) {
        Column(Modifier.navigationBarsPadding()) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = EspaciadoAC.xl.dp),
                verticalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
            ) {
                Column {
                    Text(tituloDetalleMarcaje(m, de24), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                    Text(subtituloDetalleMarcaje(m), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val lat = d.latitud
                val lng = d.longitud
                if (lat != null && lng != null) {
                    MapaUbicacion(PuntoMapa(lat, lng, colorPuntoMarcaje(m.estado)), d.circulos, d.etiquetaMapa, MapaAC.altoDetalle)
                } else {
                    Nota(d.sinMapa)
                }
                d.notaAproximada?.let { Aviso(TextoConTono(it, Tono.AVISO)) }
                Column {
                    d.datos.forEach { Dato(it.etiqueta, it.valor) }
                }
                notasMarcaje(m, de24).forEach { Nota(it) }
            }
            // Botones fijos abajo, fuera del scroll.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = EspaciadoAC.xl.dp, vertical = EspaciadoAC.m.dp),
                horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
            ) {
                val lat = d.latitud
                val lng = d.longitud
                if (lat != null && lng != null) {
                    BotonAC(
                        alPulsar = {
                            val intento = Intent(Intent.ACTION_VIEW, Uri.parse(uriGeo(lat, lng, m.lugar)))
                            try {
                                contexto.startActivity(intento)
                            } catch (_: ActivityNotFoundException) {
                                // Sin app de mapas: el navegador con OpenStreetMap.
                                contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/?mlat=$lat&mlon=$lng#map=17/$lat/$lng")))
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp),
                        variante = VarianteBoton.Secundario,
                    ) { Text(DETALLE_ABRIR_MAPAS, fontWeight = FontWeight.SemiBold) }
                }
                BotonAC(alCerrar, Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp)) { Text(DETALLE_LISTO, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}
