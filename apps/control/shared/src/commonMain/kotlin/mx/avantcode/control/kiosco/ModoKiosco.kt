package mx.avantcode.control.kiosco

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import mx.avantcode.core.auth.AlmacenSeguro
import mx.avantcode.core.network.ProveedorToken

/**
 * Si este equipo es un kiosco. La llave vive en el almacén seguro (Keystore / Keychain):
 * con ella el equipo marca a nombre de la sucursal, así que nunca va a Preferencias.
 *
 * ```
 * APAGADO ──«Usar este equipo como kiosco»──► ACTIVANDO ──código──► ACTIVO
 *    ▲                                            │                   │
 *    └──────────────── cancelar ◄─────────────────┘   KIOSCO_INACTIVO ┘ (vuelve a ACTIVANDO)
 * ```
 */
class ModoKiosco(private val almacen: AlmacenSeguro) : ProveedorToken {
    enum class Estado { APAGADO, ACTIVANDO, ACTIVO }

    private val _estado = MutableStateFlow(if (almacen.leer(CLAVE) != null) Estado.ACTIVO else Estado.APAGADO)
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    override suspend fun tokenActual(): String? = almacen.leer(CLAVE)

    /** Desde Entrar: abre la pantalla para escribir el código de activación. */
    fun empezarActivacion() {
        if (_estado.value == Estado.APAGADO) _estado.value = Estado.ACTIVANDO
    }

    fun cancelarActivacion() {
        if (_estado.value == Estado.ACTIVANDO) _estado.value = Estado.APAGADO
    }

    internal fun activar(llave: String) {
        almacen.guardar(CLAVE, llave)
        _estado.value = Estado.ACTIVO
    }

    /** El servidor ya no reconoce la llave: se olvida y se pide un código nuevo. */
    internal fun desactivado() {
        almacen.borrar(CLAVE)
        _estado.value = Estado.ACTIVANDO
    }

    /** Quien administra saca el equipo del modo kiosco: se borra la llave. */
    fun salir() {
        almacen.borrar(CLAVE)
        _estado.value = Estado.APAGADO
    }

    companion object {
        const val CLAVE = "control.kiosco"
    }
}
