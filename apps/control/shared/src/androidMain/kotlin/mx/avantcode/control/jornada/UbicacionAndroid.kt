package mx.avantcode.control.jornada

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import kotlinx.coroutines.channels.Channel

/**
 * GPS con `LocationManager` del sistema (sin Google Play Services: funciona también en equipos sin ellos).
 * Con permiso «aproximado» solo usa la red y la precisión queda en ~2 km: el servidor lo guarda como
 * ubicación aproximada (más de 1 km).
 */
class UbicacionAndroid(private val contexto: Context) : ProveedorUbicacion {

    override suspend fun actual(opciones: OpcionesUbicacion): ResultadoUbicacion {
        val fino = tiene(Manifest.permission.ACCESS_FINE_LOCATION)
        val grueso = tiene(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (!fino && !grueso) return ResultadoUbicacion.Fallo(FalloUbicacion.SIN_PERMISO)

        val lm = contexto.getSystemService(LocationManager::class.java)
            ?: return ResultadoUbicacion.Fallo(FalloUbicacion.APAGADA)
        val proveedores = buildList {
            if (fino && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) add(LocationManager.GPS_PROVIDER)
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) add(LocationManager.NETWORK_PROVIDER)
        }
        if (proveedores.isEmpty()) return ResultadoUbicacion.Fallo(FalloUbicacion.APAGADA)

        val canal = Channel<LecturaUbicacion>(Channel.UNLIMITED)
        val oyente = LocationListener { l ->
            canal.trySend(LecturaUbicacion(l.latitude, l.longitude, if (l.hasAccuracy()) l.accuracy.toDouble() else null, simulada(l)))
        }
        return try {
            proveedores.forEach { lm.requestLocationUpdates(it, 0L, 0f, oyente, Looper.getMainLooper()) }
            mejorLectura(canal, opciones)?.let { ResultadoUbicacion.Lista(it) }
                ?: ResultadoUbicacion.Fallo(FalloUbicacion.TARDO)
        } catch (_: SecurityException) {
            ResultadoUbicacion.Fallo(FalloUbicacion.SIN_PERMISO)
        } finally {
            lm.removeUpdates(oyente)
            canal.close()
        }
    }

    /** Ubicación de una app de GPS falso (B3): el servidor lo marca en el panel. */
    private fun simulada(l: Location): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) l.isMock else @Suppress("DEPRECATION") l.isFromMockProvider

    private fun tiene(permiso: String) = contexto.checkSelfPermission(permiso) == PackageManager.PERMISSION_GRANTED
}
