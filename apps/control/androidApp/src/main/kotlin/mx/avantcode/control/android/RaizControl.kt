package mx.avantcode.control.android

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.control.android.comun.Cargando
import mx.avantcode.control.android.inicio.InicioPantalla
import mx.avantcode.control.android.kiosco.ActualizarPantalla
import mx.avantcode.control.android.kiosco.KioscoPantalla
import mx.avantcode.control.android.seguridad.Biometria
import mx.avantcode.control.android.seguridad.BloqueoPantalla
import mx.avantcode.control.android.sesion.ContrasenaPantalla
import mx.avantcode.control.android.sesion.DosPasosPantalla
import mx.avantcode.control.android.sesion.EntrarPantalla
import mx.avantcode.control.kiosco.ModoKiosco
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.ui.ContrasenaViewModel
import mx.avantcode.control.ui.KioscoViewModel
import mx.avantcode.control.ui.PerfilViewModel
import mx.avantcode.control.ui.RaizViewModel
import org.koin.compose.viewmodel.koinViewModel

/** Navegación por estado de sesión: no hay back stack entre login y app, igual que en iOS. */
@Composable
fun RaizControl(vm: RaizViewModel = koinViewModel(), kiosco: KioscoViewModel = koinViewModel()) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val actualizar by vm.actualizar.collectAsStateWithLifecycle()
    val modo by kiosco.modoEstado.collectAsStateWithLifecycle()
    // El modo kiosco va primero (como en la web, el kiosco no está sujeto a la versión mínima y no usa sesión de persona);
    // luego la versión mínima (app-config).
    if (modo != ModoKiosco.Estado.APAGADO) return KioscoPantalla(kiosco, modo)
    actualizar?.let { return ActualizarPantalla(it) }
    Crossfade(targetState = estado::class, label = "sesion") { _ ->
        when (val e = estado) {
            EstadoControl.Iniciando -> Cargando()
            is EstadoControl.SinSesion -> EntrarPantalla(aviso = e.aviso)
            is EstadoControl.Desafio2FA -> DosPasosPantalla()
            is EstadoControl.DebeCrearContrasena ->
                ContrasenaPantalla(vm = koinViewModel(key = "primer-acceso"), alCerrarSesion = vm::cerrarSesion)
            is EstadoControl.Activa -> SesionActiva(e, alCerrarSesion = vm::cerrarSesion)
        }
    }
}

@Composable
private fun SesionActiva(e: EstadoControl.Activa, alCerrarSesion: () -> Unit, perfilVm: PerfilViewModel = koinViewModel()) {
    // Bloqueo biométrico: al abrir en frío y cada vez que la app pasa a segundo plano.
    // Si el equipo ya no tiene huella, rostro ni PIN, no se bloquea (no habría cómo desbloquear) y se apaga.
    val contexto = LocalContext.current
    fun debeBloquear(): Boolean {
        if (!perfilVm.biometriaActiva.value) return false
        if (Biometria.disponible(contexto)) return true
        perfilVm.cambiarBiometria(false)
        return false
    }
    var bloqueada by rememberSaveable { mutableStateOf(debeBloquear()) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { if (debeBloquear()) bloqueada = true }

    // Cada apertura del formulario usa un ViewModel nuevo (sin datos de la vez anterior).
    var cambio by rememberSaveable { mutableIntStateOf(0) }
    var cambiando by rememberSaveable { mutableStateOf(false) }
    // Inicio sale de la composición mientras se cambia la contraseña: así conserva la pestaña (Perfil) al volver.
    val titular = rememberSaveableStateHolder()

    when {
        bloqueada -> BloqueoPantalla(e.perfil.usuario.nombre, alDesbloquear = { bloqueada = false }, alCerrarSesion = alCerrarSesion)
        cambiando -> {
            BackHandler { cambiando = false }
            ContrasenaPantalla(
                vm = koinViewModel<ContrasenaViewModel>(key = "cambio-$cambio"),
                alTerminar = { aviso ->
                    aviso?.let(perfilVm::mostrarAviso)
                    cambiando = false
                },
            )
        }
        else -> titular.SaveableStateProvider("inicio-${e.perfil.usuario.id}") {
            InicioPantalla(e.perfil, alCambiarContrasena = { cambio++; cambiando = true })
        }
    }
}
