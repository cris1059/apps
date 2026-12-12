package mx.avantcode.control.sesion

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `usuario` de `/auth/entrar`, `/auth/dos-pasos`, `/auth/yo` y `/cuenta/…` (ver `resumen()` en routes/auth.js). */
@Serializable
data class Usuario(
    val id: Int,
    val nombre: String,
    val correo: String? = null,
    val rol: String,
    val puesto: String? = null,
    @SerialName("registra_jornada") val registraJornada: Boolean = true,
    @SerialName("numero_empleado") val numeroEmpleado: String? = null,
    @SerialName("debe_cambiar_contrasena") val debeCambiarContrasena: Boolean = false,
    @SerialName("dos_pasos_activo") val dosPasosActivo: Boolean = false,
    /** Solo lo manda `/auth/yo` y `/cuenta/contrasena`. `false` = entra solo desde Mi AvantCode. */
    @SerialName("con_contrasena") val conContrasena: Boolean? = null,
) {
    val esAdministrador: Boolean get() = rol == "dueno" || rol == "administrador"
}

@Serializable
data class Empresa(
    val id: Int,
    val nombre: String,
    val estado: String,
    val plan: String? = null,
    @SerialName("prueba_vence") val pruebaVence: String? = null,
    @SerialName("marca_color") val marcaColor: String? = null,
    @SerialName("marca_logo") val marcaLogo: String? = null,
)

/** Persona + empresa: lo que la app muestra de la sesión. Se guarda cifrado para abrir sin red. */
@Serializable
data class Perfil(val usuario: Usuario, val empresa: Empresa)

/**
 * Respuesta de `/auth/entrar`, `/auth/dos-pasos` y `/auth/sso`: o pide código, o trae la sesión.
 * Con sesión completa, la app recibe además el token de renovación (C1); con contraseña temporal, no.
 */
@Serializable
internal data class RespuestaEntrar(
    @SerialName("dos_pasos") val dosPasos: Boolean = false,
    val desafio: String? = null,
    val token: String? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("refresh_vence") val refreshVence: String? = null,
    val usuario: Usuario? = null,
    val empresa: Empresa? = null,
)

/** Respuesta con sesión: `/cuenta/primer-acceso`, `/cuenta/contrasena` (con token de renovación nuevo). */
@Serializable
internal data class RespuestaSesion(
    val token: String,
    val usuario: Usuario,
    val empresa: Empresa,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("refresh_vence") val refreshVence: String? = null,
)

/** `POST /auth/renovar` → 200. El token de renovación anterior ya no sirve (rotación estricta). */
@Serializable
internal data class RespuestaRenovar(
    val token: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("refresh_vence") val refreshVence: String? = null,
    val usuario: Usuario,
    val empresa: Empresa,
)

@Serializable internal data class CuerpoRenovar(@SerialName("refresh_token") val refreshToken: String)

@Serializable
internal data class CuerpoSalir(
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("token_push") val tokenPush: String? = null,
)

/** Respuesta de `/auth/yo`. */
@Serializable
internal data class RespuestaYo(val usuario: Usuario, val empresa: Empresa)

/*
  `cliente: "app"`: el servidor reconoce la app por su agente (`AvantCodeControl/…`) o por este campo, y solo
  entonces entrega el token de renovación. Se manda también por si un motor HTTP cambiara el agente.
*/
@OptIn(ExperimentalSerializationApi::class)
@Serializable internal data class CuerpoEntrar(val correo: String, val contrasena: String, @EncodeDefault val cliente: String = CLIENTE_APP)
@OptIn(ExperimentalSerializationApi::class)
@Serializable internal data class CuerpoDosPasos(val desafio: String, val codigo: String, @EncodeDefault val cliente: String = CLIENTE_APP)
@OptIn(ExperimentalSerializationApi::class)
@Serializable internal data class CuerpoPrimerAcceso(val nueva: String, @EncodeDefault val cliente: String = CLIENTE_APP)
@OptIn(ExperimentalSerializationApi::class)
@Serializable internal data class CuerpoContrasena(val actual: String?, val nueva: String, @EncodeDefault val cliente: String = CLIENTE_APP)

internal const val CLIENTE_APP = "app"
@Serializable internal data class CuerpoPin(val pin: String, val contrasena: String)
@Serializable internal data class RespuestaPin(@SerialName("numero_empleado") val numeroEmpleado: String? = null)
