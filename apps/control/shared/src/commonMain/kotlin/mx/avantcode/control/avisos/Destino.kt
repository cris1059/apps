package mx.avantcode.control.avisos

/** Ruta del panel → pestaña de la app; lo que la app no tiene se abre en el navegador. */
fun destinoDe(enlace: String?, urlPanel: String): DestinoAviso? {
    val ruta = enlace?.trim()?.takeIf { it.startsWith("/") } ?: return null
    return when (ruta.substringBefore('?').trimEnd('/')) {
        "/panel/mis-registros" -> DestinoAviso.Registros
        "/panel/marcar" -> DestinoAviso.Hoy
        else -> DestinoAviso.Web(urlPanel.trimEnd('/') + ruta)
    }
}
