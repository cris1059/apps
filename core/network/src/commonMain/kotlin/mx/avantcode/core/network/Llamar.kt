package mx.avantcode.core.network

import io.ktor.client.call.body
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import mx.avantcode.core.common.AppError
import mx.avantcode.core.common.Resultado

/** Cuerpo de error de ambos APIs: `{ "error": "texto", "codigo": "SOLO_KIOSCO" }`. */
@Serializable
data class CuerpoError(val error: String? = null, val codigo: String? = null)

/**
 * Ejecuta una petición y traduce la respuesta a [Resultado]:
 * 2xx → [Resultado.Exito] con el cuerpo · 401 → [AppError.NoAutorizado] con `codigo` ·
 * otro error → [AppError.Servidor] con `codigo` · sin red → [AppError.SinConexion].
 */
suspend inline fun <reified T> llamar(crossinline peticion: suspend () -> HttpResponse): Resultado<T> = try {
    val respuesta = peticion()
    when {
        respuesta.status.isSuccess() -> Resultado.Exito(respuesta.body<T>())
        else -> Resultado.Fallo(errorDeServidor(respuesta))
    }
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    Resultado.Fallo(traducirExcepcion(e))
}

suspend fun errorDeServidor(respuesta: HttpResponse): AppError {
    val cuerpo = runCatching { jsonApi.decodeFromString<CuerpoError>(respuesta.bodyAsText()) }.getOrNull()
    return if (respuesta.status == HttpStatusCode.Unauthorized) {
        AppError.NoAutorizado(cuerpo?.codigo, cuerpo?.error)
    } else {
        AppError.Servidor(respuesta.status.value, cuerpo?.codigo, cuerpo?.error)
    }
}

fun traducirExcepcion(e: Throwable): AppError = when (e) {
    is HttpRequestTimeoutException, is ConnectTimeoutException, is IOException -> AppError.SinConexion
    else -> AppError.Desconocido(e.message ?: e::class.simpleName)
}
