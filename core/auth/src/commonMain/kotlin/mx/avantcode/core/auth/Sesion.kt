package mx.avantcode.core.auth

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import mx.avantcode.core.network.ProveedorToken

/**
 * Estado base de sesión. Control lo extiende en SP-02 con su máquina de estados
 * (2FA, contraseña temporal, aviso de ubicación).
 */
sealed interface EstadoSesion {
    data object SinSesion : EstadoSesion
    data class Activa(val token: String) : EstadoSesion
}

/**
 * Guarda el token en [AlmacenSeguro] y lo expone como [ProveedorToken] para el cliente HTTP.
 * Una instancia por app (Control y Academy usan claves distintas).
 */
class AlmacenSesion(
    private val almacen: AlmacenSeguro,
    private val clave: String = "token_sesion",
) : ProveedorToken {
    private val _estado = MutableStateFlow(almacen.leer(clave)?.let { EstadoSesion.Activa(it) } ?: EstadoSesion.SinSesion)
    val estado: StateFlow<EstadoSesion> = _estado.asStateFlow()

    /** El token guardado, sin pasar por ninguna renovación. */
    val token: String? get() = (estado.value as? EstadoSesion.Activa)?.token

    override suspend fun tokenActual(): String? = token

    fun iniciar(token: String) {
        almacen.guardar(clave, token)
        _estado.value = EstadoSesion.Activa(token)
    }

    fun cerrar() {
        almacen.borrar(clave)
        _estado.value = EstadoSesion.SinSesion
    }
}
