package mx.avantcode.control.android.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.avantcode.control.android.jornada.HoyContenido
import mx.avantcode.control.android.avisos.AvisosContenido
import mx.avantcode.control.android.registros.RegistrosContenido
import mx.avantcode.control.avisos.DestinoAviso
import mx.avantcode.control.ui.AvisosViewModel
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay
import mx.avantcode.control.sesion.Perfil
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import mx.avantcode.control.jornada.BuzonEnlaces
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC

private enum class Pestana(val titulo: String, val icono: ImageVector) {
    HOY("Hoy", Icons.Filled.Home),
    REGISTROS("Registros", Icons.Filled.DateRange),
    AVISOS("Avisos", Icons.Filled.Notifications),
    PERFIL("Perfil", Icons.Filled.Person),
}

/** Vista de empleado (Plan Maestro §3): Hoy · Registros · Avisos · Perfil. */
@Composable
fun InicioPantalla(perfil: Perfil, alCambiarContrasena: () -> Unit) {
    var pestana by rememberSaveable { mutableStateOf(Pestana.HOY) }
    // Llegó el QR del kiosco por enlace: a la pestaña Hoy, que es la que marca.
    val qrPendiente by koinInject<BuzonEnlaces>().qr.collectAsStateWithLifecycle()
    LaunchedEffect(qrPendiente) { if (qrPendiente != null) pestana = Pestana.HOY }
    // Avisos vive aquí: la pestaña muestra cuántos no ha leído. Sin push todavía (SP-05): se recarga
    // al volver a la app, al abrir la pestaña y cada 2 minutos.
    val avisos: AvisosViewModel = koinViewModel(key = "avisos-${perfil.usuario.id}")
    val estadoAvisos by avisos.ui.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        avisos.cargar()
        onPauseOrDispose { }
    }
    LaunchedEffect(pestana) { if (pestana == Pestana.AVISOS) avisos.cargar() }
    val ciclo by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    LaunchedEffect(ciclo.isAtLeast(Lifecycle.State.RESUMED)) {
        while (ciclo.isAtLeast(Lifecycle.State.RESUMED)) {
            delay(120_000)
            avisos.cargar()
        }
    }
    Scaffold(
        bottomBar = {
            NavigationBar {
                Pestana.entries.forEach { p ->
                    NavigationBarItem(
                        selected = p == pestana,
                        onClick = { pestana = p },
                        icon = {
                            val insignia = estadoAvisos.insignia
                            if (p == Pestana.AVISOS && insignia != null) {
                                BadgedBox(badge = { Badge { Text(insignia) } }) { Icon(p.icono, contentDescription = "$insignia sin leer") }
                            } else {
                                Icon(p.icono, contentDescription = null)
                            }
                        },
                        label = { Text(p.titulo) },
                    )
                }
            }
        },
    ) { margen ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(margen)
                .verticalScroll(rememberScrollState())
                .padding(EspaciadoAC.xl.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp),
        ) {
            when (pestana) {
                // Un ViewModel por persona: si cierra sesión y entra otra, no ve el día de la anterior.
                Pestana.HOY -> HoyContenido(
                    nombre = perfil.usuario.nombre.substringBefore(' '),
                    vm = koinViewModel(key = "hoy-${perfil.usuario.id}"),
                )
                Pestana.REGISTROS -> RegistrosContenido(koinViewModel(key = "registros-${perfil.usuario.id}"))
                Pestana.AVISOS -> AvisosContenido(avisos) { destino ->
                    pestana = if (destino == DestinoAviso.Registros) Pestana.REGISTROS else Pestana.HOY
                }
                Pestana.PERFIL -> PerfilContenido(perfil, alCambiarContrasena)
            }
        }
    }
}

@Composable
internal fun Titulo(texto: String) = Text(texto, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
