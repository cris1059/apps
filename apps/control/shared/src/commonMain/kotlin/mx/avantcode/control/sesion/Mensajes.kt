package mx.avantcode.control.sesion

import mx.avantcode.core.common.AppError

/**
 * Texto para mostrar un error en Control. Para los códigos conocidos usa el texto del servidor
 * (ya está en español y es específico); sin texto, uno genérico.
 */
fun mensajeDe(error: AppError): String = when (error) {
    AppError.SinConexion -> "No hay conexión. Revisa tu internet e intenta de nuevo."
    is AppError.NoAutorizado -> error.mensaje ?: "Tu sesión terminó. Inicia sesión de nuevo."
    is AppError.Servidor -> error.mensaje ?: when (error.estado) {
        429 -> "Demasiados intentos. Espera unos minutos e intenta de nuevo."
        in 500..599 -> "El servidor tuvo un problema. Intenta en unos minutos."
        else -> "No se pudo completar (${error.estado})."
    }
    is AppError.Desconocido -> "Algo salió mal. Intenta de nuevo."
}
