package mx.avantcode.control.jornada

private val FORMATO_CLAVE = Regex("""^\d+\.\d+\.[\w-]{16}$""")

/**
 * Del texto del QR del kiosco a su clave `id.ventana.firma` (port de `claveDelQR` de la web).
 * El kiosco muestra un enlace `https://control.avantcode.mx/panel/marcar?k=…`; también se acepta la clave sola.
 * Devuelve null si no es un QR de un kiosco de AvantCode Control.
 */
fun claveDelQR(texto: String?): String? {
    val t = texto?.trim().orEmpty()
    if (t.isEmpty()) return null
    if (t.startsWith("http://", ignoreCase = true) || t.startsWith("https://", ignoreCase = true)) {
        val consulta = t.substringAfter('?', "").substringBefore('#')
        val k = consulta.split('&')
            .map { it.substringBefore('=') to it.substringAfter('=', "") }
            .firstOrNull { it.first == "k" }
            ?.second
            ?.let(::decodificarUrl)
        if (k != null) return k.takeIf { FORMATO_CLAVE.matches(it) }
    }
    return t.takeIf { FORMATO_CLAVE.matches(it) }
}

/** La clave solo usa [A-Za-z0-9._-]; basta con decodificar los %XX (y + como espacio). */
private fun decodificarUrl(v: String): String = buildString {
    var i = 0
    while (i < v.length) {
        val c = v[i]
        when {
            c == '%' && i + 2 < v.length -> {
                val n = v.substring(i + 1, i + 3).toIntOrNull(16)
                if (n != null) { append(n.toChar()); i += 3; continue } else append(c)
            }
            c == '+' -> append(' ')
            else -> append(c)
        }
        i++
    }
}
