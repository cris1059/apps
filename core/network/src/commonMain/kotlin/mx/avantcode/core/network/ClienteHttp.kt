package mx.avantcode.core.network

import co.touchlab.kermit.Logger as KLogger
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Configuración de red de una app (una por API). */
data class ConfigRed(
    /** URL base del API **terminando en `/api`**, sin diagonal final. Ej. `https://control.avantcode.mx/api`. */
    val urlBase: String,
    /** Se manda en `User-Agent` para identificar la app en los logs del servidor. */
    val agente: String,
    val registrarPeticiones: Boolean = false,
)

/** Da el token vigente (o `null` si no hay sesión). Lo implementa `core:auth`. */
fun interface ProveedorToken {
    suspend fun tokenActual(): String?
}

/** Esquema del header `Authorization`. Control usa `Bearer` para personas y `Kiosco` para tabletas. */
fun interface EsquemaAutorizacion {
    fun header(token: String): String

    companion object {
        val Bearer = EsquemaAutorizacion { "Bearer $it" }
        val Kiosco = EsquemaAutorizacion { "Kiosco $it" }
    }
}

val jsonApi: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    isLenient = true
}

/** Motor HTTP de la plataforma: OkHttp en Android, NSURLSession (Darwin) en iOS. */
expect fun motorHttp(): HttpClientEngine

fun crearClienteHttp(
    config: ConfigRed,
    proveedorToken: ProveedorToken = ProveedorToken { null },
    esquema: EsquemaAutorizacion = EsquemaAutorizacion.Bearer,
    motor: HttpClientEngine = motorHttp(),
): HttpClient = HttpClient(motor) {
    expectSuccess = false // los errores se traducen en `llamar`, no con excepciones

    install(ContentNegotiation) { json(jsonApi) }
    install(HttpTimeout) {
        connectTimeoutMillis = 15_000
        requestTimeoutMillis = 30_000
        socketTimeoutMillis = 30_000
    }
    if (config.registrarPeticiones) {
        install(Logging) {
            level = LogLevel.INFO
            logger = object : Logger {
                override fun log(message: String) = KLogger.withTag("HTTP").d { message }
            }
            sanitizeHeader { it == HttpHeaders.Authorization }
        }
    }
    install(
        createClientPlugin("TokenAvantCode") {
            onRequest { request, _ ->
                if (request.headers[HttpHeaders.Authorization] == null) {
                    proveedorToken.tokenActual()?.let { request.headers.append(HttpHeaders.Authorization, esquema.header(it)) }
                }
            }
        },
    )
    defaultRequest {
        url(config.urlBase.trimEnd('/') + "/")
        contentType(ContentType.Application.Json)
        headers.append(HttpHeaders.UserAgent, config.agente)
    }
}
