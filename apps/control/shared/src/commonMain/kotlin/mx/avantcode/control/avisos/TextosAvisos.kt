package mx.avantcode.control.avisos

/* Textos de la pestaña Avisos y de las pestañas de Inicio (Android e iOS). */

const val PESTANA_HOY = "Hoy"
const val PESTANA_REGISTROS = "Registros"
const val PESTANA_AVISOS = "Avisos"
const val PESTANA_PERFIL = "Perfil"

const val AVISOS_TITULO = "Avisos"
const val AVISOS_MARCAR_TODOS = "Marcar todo como leído"
const val AVISOS_CARGANDO = "Cargando…"
const val AVISOS_VACIO_TITULO = "No tienes avisos"
const val AVISOS_VACIO_TEXTO = "Aquí verás cuando se resuelva una corrección, si olvidaste marcar y otros avisos de tu empresa."
const val AVISOS_AUTOMATICOS_TITULO = "Avisos automáticos de la empresa"
const val AVISOS_CANALES_CON_CORREO = "Llegan aquí y por correo."
const val AVISOS_CANALES_SIN_CORREO = "Llegan aquí, en la app."
const val AVISO_LEIDO = "Leído"
const val AVISO_NO_LEIDO = "No leído"
const val AVISO_POR_CORREO = "También llegó por correo"
/** Deslizar un aviso no leído (E4) y su acción del lector de pantalla. */
const val AVISO_MARCAR_LEIDO = "Marcar como leído"

/** Acción visible de un aviso (B3): «Ver» si abre una pestaña de la app, «Abrir en la web» si va al panel; `null` si no lleva a ningún lado. */
fun accionAviso(destino: DestinoAviso?): String? = when (destino) {
    null -> null
    is DestinoAviso.Web -> "Abrir en la web"
    else -> "Ver"
}

/** Etiqueta de la pestaña Avisos para el lector de pantalla: «Avisos, 3 sin leer». */
fun etiquetaPestanaAvisos(insignia: String?): String =
    if (insignia == null) PESTANA_AVISOS else "$PESTANA_AVISOS, $insignia sin leer"
