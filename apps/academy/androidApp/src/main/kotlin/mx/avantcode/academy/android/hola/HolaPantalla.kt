package mx.avantcode.academy.android.hola

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.academy.hola.HolaUiState
import mx.avantcode.academy.hola.HolaViewModel
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC

@Composable
fun HolaPantalla(nombreApp: String, viewModel: HolaViewModel) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    HolaContenido(nombreApp, estado, alReintentar = viewModel::consultar)
}

@Composable
private fun HolaContenido(nombreApp: String, estado: HolaUiState, alReintentar: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(EspaciadoAC.xl.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp)) {
            Text(nombreApp, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
            Text("Ambiente: ${estado.ambiente}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.size(EspaciadoAC.s.dp))
            Surface(shape = RoundedCornerShape(RadiosAC.grande.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(EspaciadoAC.xl.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
                    when (estado) {
                        is HolaUiState.Cargando -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.size(EspaciadoAC.m.dp))
                            Text("Conectando con el servidor…")
                        }
                        is HolaUiState.Conectado -> {
                            Indicador(Color(ColoresAC.exito.toInt()), "Conectado")
                            Text(estado.servicio, style = MaterialTheme.typography.titleMedium)
                            Text("Hora del servidor: ${estado.fechaServidor}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        is HolaUiState.Error -> {
                            Indicador(MaterialTheme.colorScheme.error, "Sin conexión")
                            Text(estado.mensaje, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (estado !is HolaUiState.Cargando) {
                Button(onClick = alReintentar) { Text("Volver a probar") }
            }
        }
    }
}

@Composable
private fun Indicador(color: Color, texto: String) = Row(verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(10.dp).background(color, CircleShape))
    Spacer(Modifier.size(EspaciadoAC.s.dp))
    Text(texto, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
}
