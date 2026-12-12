package mx.avantcode.control.android.inicio

import mx.avantcode.control.ui.RegistrosViewModel
import mx.avantcode.control.ui.HoyViewModel
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import mx.avantcode.control.avisos.PESTANA_AVISOS
import mx.avantcode.control.avisos.PESTANA_HOY
import mx.avantcode.control.avisos.PESTANA_PERFIL
import mx.avantcode.control.avisos.PESTANA_REGISTROS
import mx.avantcode.control.avisos.etiquetaPestanaAvisos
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
    HOY(PESTANA_HOY, Icons.Filled.Home),
    REGISTROS(PESTANA_REGISTROS, Icons.Filled.DateRange),
    AVISOS(PESTANA_AVISOS, Icons.Filled.Notifications),
    PERFIL(PESTANA_PERFIL, Icons.Filled.Person),
}

/** Vista de empleado (Plan Maestro §3): Hoy · Registros · Avisos · Perfil. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioPantalla(perfil: Perfil, alCambiarContrasena: () -> Unit) {
    var pestana by rememberSaveable { mutableStateOf(Pestana.HOY) }
    // Atrás desde otra pestaña regresa a Hoy; en Hoy sale de la app.
    BackHandler(enabled = pestana != Pestana.HOY) { pestana = Pestana.HOY }
    // Cada pestaña guarda su propio desplazamiento al cambiar de una a otra.
    val titular = rememberSaveableStateHolder()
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
                                BadgedBox(badge = { Badge(Modifier.clearAndSetSemantics { }) { Text(insignia) } }) { Icon(p.icono, contentDescription = null) }
                            } else {
                                Icon(p.icono, contentDescription = null)
                            }
                        },
                        // Una sola etiqueta para el lector: «Avisos, 3 sin leer».
                        label = {
                            val descripcion = if (p == Pestana.AVISOS) etiquetaPestanaAvisos(estadoAvisos.insignia) else p.titulo
                            Text(p.titulo, Modifier.clearAndSetSemantics { contentDescription = descripcion })
                        },
                    )
                }
            }
        },
    ) { margen ->
        // Un ViewModel por persona: si cierra sesión y entra otra, no ve el día de la anterior.
        val hoy: HoyViewModel = koinViewModel(key = "hoy-${perfil.usuario.id}")
        val registros: RegistrosViewModel = koinViewModel(key = "registros-${perfil.usuario.id}")
        val alcance = rememberCoroutineScope()
        titular.SaveableStateProvider(pestana.name) {
            val desplazamiento = rememberScrollState()
            // Jalar para recargar en Hoy, Registros y Avisos. El indicador sigue solo al gesto,
            // no a las recargas automáticas (al volver a la app, cada minuto…).
            var refrescando by remember { mutableStateOf(false) }
            val recargar: (suspend () -> Unit)? = when (pestana) {
                Pestana.HOY -> hoy::recargar
                Pestana.REGISTROS -> registros::recargar
                Pestana.AVISOS -> avisos::recargar
                Pestana.PERFIL -> null
            }
            val contenido: @Composable () -> Unit = {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(desplazamiento)
                        .padding(EspaciadoAC.xl.dp),
                    verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp),
                ) {
                    when (pestana) {
                        Pestana.HOY -> HoyContenido(nombre = perfil.usuario.nombre.substringBefore(' '), vm = hoy) { rechazado ->
                            // «Pedir corrección» de un rechazado: abre la hoja de Registros con ese marcaje.
                            registros.abrirCorreccion(rechazado)
                            pestana = Pestana.REGISTROS
                        }
                        Pestana.REGISTROS -> RegistrosContenido(registros)
                        Pestana.AVISOS -> AvisosContenido(avisos) { destino ->
                            pestana = if (destino == DestinoAviso.Registros) Pestana.REGISTROS else Pestana.HOY
                        }
                        Pestana.PERFIL -> PerfilContenido(perfil, alCambiarContrasena)
                    }
                }
            }
            Box(Modifier.fillMaxSize().padding(margen)) {
                if (recargar != null) {
                    PullToRefreshBox(
                        isRefreshing = refrescando,
                        onRefresh = {
                            alcance.launch {
                                refrescando = true
                                try { recargar() } finally { refrescando = false }
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    ) { contenido() }
                } else {
                    contenido()
                }
            }
        }
    }
}
