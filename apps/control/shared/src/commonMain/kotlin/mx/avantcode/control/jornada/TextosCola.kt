package mx.avantcode.control.jornada

/*
  Textos de los marcajes sin conexión (C2/C3, decisión P7) que ven las dos plataformas.
  El marcaje se guarda en el teléfono, se envía solo al volver la señal y queda «en revisión».
*/

/** Se guardó en la cola porque no había red. */
fun textoGuardadoSinConexion(tipo: TipoMarcaje, hora: String) =
    "Sin conexión: tu registro (${tipo.texto}, $hora) quedó guardado en este teléfono. " +
        "Se enviará solo cuando vuelva la señal y quedará en revisión."

/** Nota bajo los registros de Hoy mientras hay marcajes en la cola. */
fun notaPendientes(n: Int): String? = when {
    n <= 0 -> null
    n == 1 -> "1 registro pendiente de enviar. Se enviará solo cuando vuelva la conexión; no cierres sesión."
    else -> "$n registros pendientes de enviar. Se enviarán solos cuando vuelva la conexión; no cierres sesión."
}

/** Se enviaron varios marcajes de la cola (con uno solo se muestra el mensaje del servidor). */
fun textoEnviadosSinConexion(n: Int) =
    "Se enviaron $n registros hechos sin conexión. Quedan en revisión: tu administrador los verá."

/** El QR del kiosco cambia cada 30 s: sin red no se guarda para después. */
const val HOY_QR_SIN_CONEXION =
    "Sin conexión no se puede marcar con el QR del kiosco: el código cambia cada 30 segundos. " +
        "Cuando vuelva la señal, escanéalo de nuevo, o marca con tu ubicación."

/**
 * El servidor no aceptó un marcaje de la cola: ya no se reintenta y la persona debe pedir una corrección.
 * La app decide el texto por [codigo]; el del servidor ([mensaje]) es el respaldo.
 */
fun textoRechazoSinConexion(tipo: TipoMarcaje, hora: String, codigo: String?, mensaje: String?): String {
    val motivo = when (codigo) {
        "MARCAJE_POSTERIOR" -> "ya había un registro tuyo después de esa hora."
        "SIN_CONEXION_VENCIDO" -> "pasó demasiado tiempo sin conexión para enviarlo."
        "HORA_INVALIDA" -> "la hora del teléfono no era válida. Revisa que la hora de tu celular sea automática."
        "ORDEN" -> "no seguía el orden de tus registros (entrada, descansos y salida)."
        "JORNADA_TERMINADA" -> "tu jornada de ese día ya estaba terminada."
        else -> mensaje ?: "el servidor no lo aceptó."
    }
    return "No se guardó tu registro sin conexión (${tipo.texto}, $hora): $motivo Pide una corrección en Registros con la hora correcta."
}

// ---------- Cerrar sesión con marcajes sin enviar ----------

const val SALIDA_TITULO = "Marcajes sin enviar"
const val SALIDA_CONFIRMAR = "Cerrar sesión de todos modos"
const val SALIDA_CANCELAR = "Cancelar"

/* Confirmación de siempre al cerrar sesión (E7), cuando no hay marcajes sin enviar. */
const val SALIDA_SIMPLE_TITULO = "¿Cerrar sesión?"
const val SALIDA_SIMPLE_TEXTO = "Para volver a entrar necesitarás tu correo y tu contraseña."
const val SALIDA_SIMPLE_CONFIRMAR = "Cerrar sesión"

/** «Tienes 2 marcajes sin enviar. Si cierras sesión ahora, podrían no registrarse.» */
fun textoSalidaConPendientes(n: Int): String =
    if (n == 1) "Tienes 1 marcaje sin enviar. Si cierras sesión ahora, podría no registrarse."
    else "Tienes $n marcajes sin enviar. Si cierras sesión ahora, podrían no registrarse."
