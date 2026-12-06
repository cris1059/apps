package mx.avantcode.control.config

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import mx.avantcode.core.common.Resultado
import mx.avantcode.core.network.llamar

/** `GET /api/app-config` (cambio de backend C6, propuesto). */
@Serializable
data class AppConfig(
    @SerialName("version_minima") val versionMinima: VersionMinima? = null,
    val flags: Map<String, JsonElement> = emptyMap(),
    val mensaje: String? = null,
)

@Serializable
data class VersionMinima(val ios: String? = null, val android: String? = null)

internal class AppConfigApi(private val cliente: HttpClient) {
    suspend fun leer(): Resultado<AppConfig> = llamar { cliente.get("app-config") }
}

/** «android» o «ios»: la llave de `version_minima` que le toca a esta app. */
internal expect val plataformaApp: String

/**
 * `true` si [version] es menor que [minima] (comparando por números: 1.10 > 1.9).
 * Sin mínima o con un texto que no se entiende, no pide actualizar: nunca hay que dejar fuera a nadie por un error.
 */
fun necesitaActualizar(version: String, minima: String?): Boolean {
    fun partes(v: String): List<Int>? = v.trim().substringBefore('-').split('.').map { it.toIntOrNull() ?: return null }
    val a = partes(version) ?: return false
    val b = minima?.let(::partes) ?: return false
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x < y
    }
    return false
}

/** Revisa la versión mínima al abrir. Si el endpoint aún no existe (404) o falla, devuelve `null` y la app sigue. */
internal class RevisarVersion(private val api: AppConfigApi, private val version: String, private val plataforma: String = plataformaApp) {
    suspend operator fun invoke(): String? {
        val config = (api.leer() as? Resultado.Exito)?.valor ?: return null
        val minima = if (plataforma == "ios") config.versionMinima?.ios else config.versionMinima?.android
        return if (necesitaActualizar(version, minima)) {
            config.mensaje ?: "Hay una versión nueva de AvantCode Control. Actualízala para seguir registrando tu jornada."
        } else {
            null
        }
    }
}
