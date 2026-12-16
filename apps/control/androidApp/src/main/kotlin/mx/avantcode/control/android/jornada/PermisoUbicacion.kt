package mx.avantcode.control.android.jornada

import mx.avantcode.control.sesion.EstadoPermiso
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

private val PERMISOS = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

fun tieneUbicacion(contexto: Context) = PERMISOS.any { contexto.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

private const val PREFS_PERMISOS = "control.permisos"
private const val CLAVE_UBICACION_PEDIDA = "ubicacion_pedida"

/** Recuerda que ya se pidió la ubicación: así Perfil distingue «negada» de «aún no se pide». */
internal fun marcarUbicacionPedida(contexto: Context) =
    contexto.getSharedPreferences(PREFS_PERMISOS, Context.MODE_PRIVATE).edit().putBoolean(CLAVE_UBICACION_PEDIDA, true).apply()

/** Estado de la ubicación para Perfil › Permisos (C7). */
fun estadoUbicacion(contexto: Context): EstadoPermiso {
    val fina = contexto.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val gruesa = contexto.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    return when {
        fina -> EstadoPermiso.PERMITIDO
        gruesa -> EstadoPermiso.APROXIMADO
        contexto.getSharedPreferences(PREFS_PERMISOS, Context.MODE_PRIVATE).getBoolean(CLAVE_UBICACION_PEDIDA, false) -> EstadoPermiso.NEGADO
        else -> EstadoPermiso.SIN_PREGUNTAR
    }
}

/**
 * Corre una acción solo con permiso de ubicación: si falta, lo pide primero y, al concederlo, la corre.
 * «Aproximada» también vale (el servidor guarda esa ubicación como aproximada).
 */
class PermisoUbicacion internal constructor(private val pedir: ((() -> Unit)) -> Unit) {
    fun conUbicacion(accion: () -> Unit) = pedir(accion)
}

@Composable
fun rememberPermisoUbicacion(alNegar: () -> Unit): PermisoUbicacion {
    val contexto = LocalContext.current
    val alNegarActual by rememberUpdatedState(alNegar)
    val pendiente = remember { arrayOfNulls<() -> Unit>(1) }
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        val accion = pendiente[0]
        pendiente[0] = null
        if (r.values.any { it }) accion?.invoke() else alNegarActual()
    }
    return remember(lanzador) {
        PermisoUbicacion { accion ->
            if (tieneUbicacion(contexto)) {
                accion()
            } else {
                pendiente[0] = accion
                marcarUbicacionPedida(contexto)
                lanzador.launch(PERMISOS)
            }
        }
    }
}
