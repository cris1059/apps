package mx.avantcode.control.sesion

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpHeaders
import mx.avantcode.core.common.Resultado
import mx.avantcode.core.network.llamar

/** Endpoints de sesión de Control (`/api/auth/…`, `/api/cuenta/…`). */
internal class AuthApi(private val cliente: HttpClient) {

    suspend fun entrar(correo: String, contrasena: String): Resultado<RespuestaEntrar> =
        llamar { cliente.post("auth/entrar") { setBody(CuerpoEntrar(correo, contrasena)) } }

    suspend fun dosPasos(desafio: String, codigo: String): Resultado<RespuestaEntrar> =
        llamar { cliente.post("auth/dos-pasos") { setBody(CuerpoDosPasos(desafio, codigo)) } }

    /** Con [token] explícito: se usa al restaurar, antes de que la sesión esté activa. */
    suspend fun yo(token: String? = null): Resultado<RespuestaYo> =
        llamar { cliente.get("auth/yo") { token?.let { header(HttpHeaders.Authorization, "Bearer $it") } } }

    suspend fun primerAcceso(nueva: String): Resultado<RespuestaSesion> =
        llamar { cliente.post("cuenta/primer-acceso") { setBody(CuerpoPrimerAcceso(nueva)) } }

    suspend fun cambiarContrasena(actual: String?, nueva: String): Resultado<RespuestaSesion> =
        llamar { cliente.post("cuenta/contrasena") { setBody(CuerpoContrasena(actual, nueva)) } }

    suspend fun cambiarPin(pin: String, contrasena: String): Resultado<RespuestaPin> =
        llamar { cliente.post("cuenta/pin") { setBody(CuerpoPin(pin, contrasena)) } }
}
