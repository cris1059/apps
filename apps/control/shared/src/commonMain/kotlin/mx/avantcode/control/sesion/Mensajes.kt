package mx.avantcode.control.sesion

import mx.avantcode.core.common.AppError

/**
 * Texto para mostrar un error en Control. Para los códigos conocidos usa el texto del servidor
 * (ya está en español y es específico); sin texto, uno genérico.
 */
fun mensajeDe(error: AppError): String = when (error) {
    AppError.SinConexion -> "No hay conexión. Revisa tu internet e intenta de nuevo."
    is AppError.NoAutorizado -> textoDelServidor(error.codigo, error.mensaje) ?: "Tu sesión terminó. Inicia sesión de nuevo."
    is AppError.Servidor -> textoDelServidor(error.codigo, error.mensaje) ?: when (error.estado) {
        429 -> "Demasiados intentos. Espera unos minutos e intenta de nuevo."
        in 500..599 -> "El servidor tuvo un problema. Intenta en unos minutos."
        else -> "No se pudo completar (${error.estado})."
    }
    is AppError.Desconocido -> "Algo salió mal. Intenta de nuevo."
}

/**
 * Texto del servidor, salvo en los códigos con texto propio (`PRUEBA_TERMINADA`, `EMPRESA_SUSPENDIDA`):
 * el del servidor menciona contratar o planes de pago, y la app no los muestra (regla 3.1.1 de App Store).
 */
fun textoDelServidor(codigo: String?, mensaje: String?): String? = when (codigo) {
    CODIGO_PRUEBA_TERMINADA -> TEXTO_PRUEBA_TERMINADA
    CODIGO_EMPRESA_SUSPENDIDA -> TEXTO_EMPRESA_SUSPENDIDA
    else -> mensaje
}
