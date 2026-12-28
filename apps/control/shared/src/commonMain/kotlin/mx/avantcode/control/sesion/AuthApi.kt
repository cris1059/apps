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

    /** Genera el secreto TOTP: `{ secreto, enlace }` (`otpauth://…` para el QR). 400 `YA_ACTIVA`. */
    suspend fun iniciarDosPasos(): Resultado<RespuestaIniciarDosPasos> =
        llamar { cliente.post("cuenta/dos-pasos/iniciar") }

    /** La activa y devuelve los códigos de respaldo (se ven una sola vez). 400 `CODIGO_INCORRECTO` / `YA_ACTIVA`. */
    suspend fun confirmarDosPasos(codigo: String): Resultado<RespuestaConfirmarDosPasos> =
        llamar { cliente.post("cuenta/dos-pasos/confirmar") { setBody(CuerpoCodigoDosPasos(codigo)) } }

    /** 400 `DATOS_INCORRECTOS` (contraseña o código) / `NO_ACTIVA`. */
    suspend fun desactivarDosPasos(contrasena: String?, codigo: String): Resultado<RespuestaOk> =
        llamar { cliente.post("cuenta/dos-pasos/desactivar") { setBody(CuerpoDesactivarDosPasos(contrasena, codigo)) } }
}
