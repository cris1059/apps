package mx.avantcode.core.common

/**
 * Errores comunes a las dos apps. Cada app agrega los suyos a partir de [Servidor.codigo]
 * (ej. Control: `SOLO_KIOSCO`, `AVISO_UBICACION`).
 *
 * La UI decide el texto que muestra; [Servidor.mensaje] (el `error` del API) es solo respaldo.
 */
sealed interface AppError {
    /** Sin conexión, DNS o tiempo de espera agotado. */
    data object SinConexion : AppError

    /**
     * 401. Puede ser sesión vencida (`SESION_VENCIDA`, `SIN_SESION`) o un rechazo del login
     * (`DATOS_INCORRECTOS`, `CODIGO_INCORRECTO`, `DESAFIO_VENCIDO`…): por eso se conserva el código.
     */
    data class NoAutorizado(val codigo: String? = null, val mensaje: String? = null) : AppError

    /** El API respondió `{ error, codigo }` con un estado HTTP de error. */
    data class Servidor(val estado: Int, val codigo: String?, val mensaje: String?) : AppError

    /** Respuesta que no se pudo interpretar, u otro error inesperado. */
    data class Desconocido(val detalle: String?) : AppError
}
