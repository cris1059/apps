package mx.avantcode.core.auth

/**
 * Almacén cifrado de secretos (tokens, llave de kiosco).
 * iOS: Keychain · Android: Android Keystore (AES-256-GCM) + SharedPreferences.
 */
interface AlmacenSeguro {
    fun leer(clave: String): String?
    fun guardar(clave: String, valor: String)
    fun borrar(clave: String)
}

/** Implementación en memoria para pruebas y previews. */
class AlmacenEnMemoria : AlmacenSeguro {
    private val datos = mutableMapOf<String, String>()
    override fun leer(clave: String) = datos[clave]
    override fun guardar(clave: String, valor: String) { datos[clave] = valor }
    override fun borrar(clave: String) { datos.remove(clave) }
}
