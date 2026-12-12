package mx.avantcode.control.red

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * ¿Hay red? Lo da cada plataforma (Android: `ConnectivityManager`; iOS: `NWPathMonitor`).
 * Sirve para enviar la cola de marcajes sin conexión en cuanto vuelve la señal. Es solo una pista:
 * lo que decide si un marcaje llegó es la respuesta del servidor.
 */
interface MonitorRed {
    val conectado: StateFlow<Boolean>
}

/** Para pruebas: siempre conectado, o lo que diga [conectado]. */
class RedFija(inicial: Boolean = true) : MonitorRed {
    override val conectado = MutableStateFlow(inicial)
}
