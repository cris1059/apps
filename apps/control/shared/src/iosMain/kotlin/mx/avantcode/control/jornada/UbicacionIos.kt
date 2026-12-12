package mx.avantcode.control.jornada

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLLocationAccuracyBest
import platform.Foundation.NSError
import platform.darwin.NSObject

/**
 * GPS con Core Location. La app Swift pide antes el permiso «Al usar la app»
 * (`requestWhenInUseAuthorization`) y declara `NSLocationWhenInUseUsageDescription`.
 * Pendiente de compilar y probar: requiere Xcode (ver SP-03).
 */
@OptIn(ExperimentalForeignApi::class)
class UbicacionIos : ProveedorUbicacion {

    override suspend fun actual(opciones: OpcionesUbicacion): ResultadoUbicacion = withContext(Dispatchers.Main) {
        val gestor = CLLocationManager()
        val estado = gestor.authorizationStatus
        if (estado != kCLAuthorizationStatusAuthorizedWhenInUse && estado != kCLAuthorizationStatusAuthorizedAlways) {
            return@withContext ResultadoUbicacion.Fallo(FalloUbicacion.SIN_PERMISO)
        }
        if (!CLLocationManager.locationServicesEnabled()) return@withContext ResultadoUbicacion.Fallo(FalloUbicacion.APAGADA)

        val canal = Channel<LecturaUbicacion>(Channel.UNLIMITED)
        val delegado = Delegado(canal)
        gestor.delegate = delegado
        gestor.desiredAccuracy = kCLLocationAccuracyBest
        try {
            gestor.startUpdatingLocation()
            mejorLectura(canal, opciones)?.let { ResultadoUbicacion.Lista(it) } ?: ResultadoUbicacion.Fallo(FalloUbicacion.TARDO)
        } finally {
            gestor.stopUpdatingLocation()
            gestor.delegate = null
            canal.close()
        }
    }

    private class Delegado(private val canal: Channel<LecturaUbicacion>) : NSObject(), CLLocationManagerDelegateProtocol {
        @ObjCSignatureOverride
        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            didUpdateLocations.filterIsInstance<CLLocation>().forEach { l ->
                val (lat, lng) = l.coordinate.useContents { latitude to longitude }
                // horizontalAccuracy < 0 = lectura inválida
                // iOS 15+: el sistema avisa si la ubicación la simula un programa (B3). El mínimo de la app es iOS 17.
                val simulada = l.sourceInformation?.isSimulatedBySoftware == true
                if (l.horizontalAccuracy >= 0) canal.trySend(LecturaUbicacion(lat, lng, l.horizontalAccuracy, simulada))
            }
        }

        @ObjCSignatureOverride
        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            // kCLErrorLocationUnknown es temporal: se sigue esperando hasta el máximo.
        }
    }
}
