package mx.avantcode.control.sesion

/**
 * Copia de `problemaContrasena()` (backend/utils/claves.js) para avisar mientras se escribe.
 * El servidor sigue siendo quien decide (`CONTRASENA_DEBIL`); si cambia allá, actualizar aquí y en las pruebas.
 */
object ReglasContrasena {
    private val letra = Regex("[A-Za-zÁÉÍÓÚÑáéíóúñ]")
    private val digito = Regex("\\d")
    private val repetida = Regex("^(.)\\1+$")
    private val obvias = listOf("12345678", "password", "contraseña", "qwerty123", "avantcode1")

    /** Devuelve el problema (mismo texto que el servidor) o `null` si la contraseña sirve. */
    fun problema(nueva: String, correo: String? = null, nombre: String? = null): String? {
        if (nueva.length < 8) return "Usa al menos 8 caracteres."
        if (nueva.length > 128) return "Usa como máximo 128 caracteres."
        if (!letra.containsMatchIn(nueva) || !digito.containsMatchIn(nueva)) return "Combina letras y números."
        val minus = nueva.lowercase()
        val usuario = correo.orEmpty().substringBefore('@').lowercase()
        if (usuario.length >= 4 && usuario in minus) return "No uses tu correo en la contraseña."
        val primerNombre = nombre.orEmpty().substringBefore(' ').lowercase()
        if (primerNombre.length >= 4 && primerNombre in minus) return "No uses tu nombre en la contraseña."
        if (repetida.matches(nueva) || obvias.any { it in minus }) return "Esa contraseña es muy fácil de adivinar."
        return null
    }
}
