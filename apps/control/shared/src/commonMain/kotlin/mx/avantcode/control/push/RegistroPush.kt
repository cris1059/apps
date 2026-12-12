package mx.avantcode.control.push

import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpHeaders
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import mx.avantcode.core.common.Resultado
import mx.avantcode.core.network.llamar
import mx.avantcode.core.storage.Preferencias

/**
 * El token de notificaciones del celular (FCM en Android; APNs o FCM en iOS). Lo da cada plataforma.
 * Hoy no hay ninguno real: falta Firebase / APNs (P10), así que las dos plataformas usan [SinPush].
 */
interface ProveedorTokenPush {
    /** «ios» o «android». */
    val plataforma: String

    /** El token vigente, o `null` si no hay (sin permiso, sin servicio o aún no configurado). */
    suspend fun token(): String?
}

/** Sin servicio de notificaciones todavía (P10): nunca hay token y no se registra nada. */
class SinPush(override val plataforma: String) : ProveedorTokenPush {
    override suspend fun token(): String? = null
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
internal data class CuerpoPush(
    val token: String,
    val plataforma: String,
    /** Se manda aunque sea el valor por omisión del servidor. */
    @EncodeDefault val app: String = "control",
)

@Serializable
internal data class CuerpoBorrarPush(val token: String)

/** `POST/DELETE /api/dispositivos-push` (C4). Con la sesión de la persona. */
internal class PushApi(private val cliente: HttpClient) {
    /** 201 alta · 200 ya existía (si era de otra cuenta, pasa a esta). */
    suspend fun registrar(token: String, plataforma: String): Resultado<JsonObject> =
        llamar { cliente.post("dispositivos-push") { setBody(CuerpoPush(token, plataforma)) } }

    /** 200 aunque no exista. Con [tokenSesion] explícito: se usa al cerrar sesión, cuando lo local ya se borró. */
    suspend fun borrar(token: String, tokenSesion: String? = null): Resultado<JsonObject> =
        llamar {
            cliente.delete("dispositivos-push") {
                tokenSesion?.let { header(HttpHeaders.Authorization, "Bearer $it") }
                setBody(CuerpoBorrarPush(token))
            }
        }
}

/**
 * Registra el token de notificaciones de este celular para la persona con sesión, una sola vez por persona y token
 * (lo recuerda en [Preferencias]). Al cerrar sesión, `SesionControl` lo manda en `/auth/salir` y lo olvida.
 */
class RegistroPush internal constructor(
    private val api: PushApi,
    private val proveedor: ProveedorTokenPush,
    private val preferencias: Preferencias,
) {
    /** Al tener sesión activa (entrar o abrir la app). Sin token, no hace nada. */
    suspend fun registrar(idUsuario: Int) {
        val token = proveedor.token()?.takeIf { it.isNotBlank() } ?: return
        val clave = "$idUsuario|$token"
        if (preferencias.leer(CLAVE) == clave) return
        if (api.registrar(token, proveedor.plataforma) is Resultado.Exito) preferencias.guardar(CLAVE, clave)
    }

    /** El token que quedó registrado en el servidor, si hay. */
    fun tokenRegistrado(): String? = preferencias.leer(CLAVE)?.substringAfter('|')?.takeIf { it.isNotEmpty() }

    fun olvidar() = preferencias.borrar(CLAVE)

    /** `DELETE /dispositivos-push` con el token de sesión que había (cuando no hay token de renovación para `/auth/salir`). */
    internal suspend fun borrarDelServidor(token: String, tokenSesion: String) {
        api.borrar(token, tokenSesion)
    }

    private companion object {
        const val CLAVE = "control.push.registrado"
    }
}
