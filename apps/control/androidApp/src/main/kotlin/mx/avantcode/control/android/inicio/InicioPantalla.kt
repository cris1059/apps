package mx.avantcode.control.android.inicio

import mx.avantcode.control.ui.ActividadesViewModel
import mx.avantcode.control.ui.RegistrosViewModel
import androidx.compose.ui.res.painterResource
import mx.avantcode.control.android.R
import mx.avantcode.control.android.equipo.EquipoContenido
import mx.avantcode.control.android.equipo.SeccionEquipo
import mx.avantcode.control.equipo.PESTANA_EQUIPO
import mx.avantcode.control.equipo.etiquetaPestanaEquipo
import mx.avantcode.control.ui.EquipoHoyViewModel
import mx.avantcode.control.ui.PorResolverViewModel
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
import mx.avantcode.control.android.comun.entradaPantalla
import mx.avantcode.control.android.tema.colorAC
import mx.avantcode.core.designsystem.ColoresAC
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

private enum class Pestana(val titulo: String, val icono: ImageVector?) {
    HOY(PESTANA_HOY, Icons.Filled.Home),
    REGISTROS(PESTANA_REGISTROS, Icons.Filled.DateRange),
    // Solo para quien gestiona la jornada (D7). Ícono propio: `material-icons-core` no trae «personas».
    EQUIPO(PESTANA_EQUIPO, null),
    AVISOS(PESTANA_AVISOS, Icons.Filled.Notifications),
    PERFIL(PESTANA_PERFIL, Icons.Filled.Person),
}

/**
 * Vista de empleado (Plan Maestro §3): Hoy · Registros · Avisos · Perfil.
 * Quien gestiona la jornada (dueño, administrador, RH o supervisor) ve además «Equipo» (D7).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioPantalla(perfil: Perfil, alCambiarContrasena: () -> Unit) {
    var pestana by rememberSaveable { mutableStateOf(Pestana.HOY) }
    val gestiona = perfil.usuario.gestiona
    val pestanas = remember(gestiona) { Pestana.entries.filter { gestiona || it != Pestana.EQUIPO } }
    var seccionEquipo by rememberSaveable { mutableStateOf(SeccionEquipo.POR_RESOLVER) }
    // Por resolver vive aquí (como Avisos): la pestaña muestra cuántos pendientes hay. Solo se crea para quien gestiona.
    val porResolver: PorResolverViewModel? = if (gestiona) koinViewModel(key = "por-resolver-${perfil.usuario.id}") else null
    val pendientes = porResolver?.ui?.collectAsStateWithLifecycle()?.value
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
        porResolver?.cargar()
        onPauseOrDispose { }
    }
    LaunchedEffect(pestana) { if (pestana == Pestana.AVISOS) avisos.cargar() }
    // Si la sesión ya no gestiona (o cambió de persona), no se queda en una pestaña que no existe.
    LaunchedEffect(gestiona) { if (!gestiona && pestana == Pestana.EQUIPO) pestana = Pestana.HOY }
    val ciclo by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    LaunchedEffect(ciclo.isAtLeast(Lifecycle.State.RESUMED)) {
        while (ciclo.isAtLeast(Lifecycle.State.RESUMED)) {
            delay(120_000)
            avisos.cargar()
            porResolver?.cargar()
        }
    }
    Scaffold(
        bottomBar = {
            NavigationBar {
                pestanas.forEach { p ->
                    NavigationBarItem(
                        selected = p == pestana,
                        onClick = { pestana = p },
                        icon = {
                            val insignia = when (p) {
                                Pestana.AVISOS -> estadoAvisos.insignia
                                Pestana.EQUIPO -> pendientes?.insignia
                                else -> null
                            }
                            val icono: @Composable () -> Unit = {
                                if (p.icono != null) Icon(p.icono, contentDescription = null)
                                else Icon(painterResource(R.drawable.ic_equipo), contentDescription = null)
                            }
                            if (insignia != null) {
                                BadgedBox(badge = {
                                    // Insignia negra con texto blanco, no roja (A4).
                                    Badge(Modifier.clearAndSetSemantics { }, containerColor = colorAC(ColoresAC.negro), contentColor = colorAC(ColoresAC.blanco)) { Text(insignia) }
                                }) { icono() }
                            } else {
                                icono()
                            }
                        },
                        // Una sola etiqueta para el lector: «Avisos, 3 sin leer» o «Equipo, 2 por resolver».
                        label = {
                            val descripcion = when (p) {
                                Pestana.AVISOS -> etiquetaPestanaAvisos(estadoAvisos.insignia)
                                Pestana.EQUIPO -> etiquetaPestanaEquipo(pendientes?.total ?: 0)
                                else -> p.titulo
                            }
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
        val actividades: ActividadesViewModel = koinViewModel(key = "actividades-${perfil.usuario.id}")
        val equipoHoy: EquipoHoyViewModel? = if (gestiona) koinViewModel(key = "equipo-hoy-${perfil.usuario.id}") else null
        val alcance = rememberCoroutineScope()
        titular.SaveableStateProvider(pestana.name) {
            val desplazamiento = rememberScrollState()
            // Jalar para recargar en Hoy, Registros y Avisos. El indicador sigue solo al gesto,
            // no a las recargas automáticas (al volver a la app, cada minuto…).
            var refrescando by remember { mutableStateOf(false) }
            val recargar: (suspend () -> Unit)? = when (pestana) {
                Pestana.HOY -> { { hoy.recargar(); actividades.recargar() } }
                Pestana.REGISTROS -> registros::recargar
                Pestana.AVISOS -> avisos::recargar
                Pestana.EQUIPO -> when (seccionEquipo) {
                    SeccionEquipo.POR_RESOLVER -> porResolver?.let { it::recargar }
                    SeccionEquipo.EQUIPO_HOY -> equipoHoy?.let { it::recargar }
                }
                Pestana.PERFIL -> null
            }
            val contenido: @Composable () -> Unit = {
                Column(
                    Modifier
                        .fillMaxSize()
                        .entradaPantalla(pestana.name)
                        .verticalScroll(desplazamiento)
                        .padding(EspaciadoAC.xl.dp),
                    verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp),
                ) {
                    when (pestana) {
                        Pestana.HOY -> HoyContenido(nombre = perfil.usuario.nombre.substringBefore(' '), vm = hoy, empresa = perfil.empresa.nombre, actividades = actividades) { rechazado ->
                            // «Pedir corrección» de un rechazado: abre la hoja de Registros con ese marcaje.
                            registros.abrirCorreccion(rechazado)
                            pestana = Pestana.REGISTROS
                        }
                        Pestana.REGISTROS -> RegistrosContenido(registros)
                        Pestana.AVISOS -> AvisosContenido(avisos) { destino ->
                            pestana = when (destino) {
                                DestinoAviso.Registros -> Pestana.REGISTROS
                                // Avisos de gestión (F5): a la pestaña Equipo, en la sección que toca.
                                DestinoAviso.PorResolver -> if (gestiona) Pestana.EQUIPO.also { seccionEquipo = SeccionEquipo.POR_RESOLVER } else Pestana.HOY
                                DestinoAviso.EquipoHoy -> if (gestiona) Pestana.EQUIPO.also { seccionEquipo = SeccionEquipo.EQUIPO_HOY } else Pestana.HOY
                                else -> Pestana.HOY
                            }
                        }
                        Pestana.EQUIPO -> if (porResolver != null && equipoHoy != null) {
                            EquipoContenido(porResolver, equipoHoy, seccionEquipo) { seccionEquipo = it }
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
