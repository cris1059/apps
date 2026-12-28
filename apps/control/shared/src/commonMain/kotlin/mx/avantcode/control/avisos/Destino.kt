package mx.avantcode.control.avisos

/** Avisos de gestión que abren «Por resolver» en la pestaña Equipo (F5). */
private val TIPOS_POR_RESOLVER = setOf("correccion", "marcaje_en_revision")

/** Avisos de gestión que abren «Equipo hoy» (marcaje fuera de zona o con GPS falso). */
private val TIPOS_EQUIPO_HOY = setOf("fuera_de_zona", "ubicacion_simulada")

/**
 * Ruta del panel → pestaña de la app; lo que la app no tiene se abre en el navegador.
 * Para quien [gestiona] (D7), los avisos de gestión por [tipo] abren la pestaña Equipo (F5);
 * las horas extra (`horas_extra`) siguen en la web.
 */
fun destinoDe(enlace: String?, urlPanel: String, tipo: String? = null, gestiona: Boolean = false): DestinoAviso? {
    if (gestiona) {
        when (tipo) {
            in TIPOS_POR_RESOLVER -> return DestinoAviso.PorResolver
            in TIPOS_EQUIPO_HOY -> return DestinoAviso.EquipoHoy
        }
    }
    val ruta = enlace?.trim()?.takeIf { it.startsWith("/") } ?: return null
    return when (ruta.substringBefore('?').trimEnd('/')) {
        "/panel/mis-registros" -> DestinoAviso.Registros
        "/panel/marcar" -> DestinoAviso.Hoy
        else -> DestinoAviso.Web(urlPanel.trimEnd('/') + ruta)
    }
}
