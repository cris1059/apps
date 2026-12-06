package mx.avantcode.control.sesion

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

/** Respuesta de `/auth/entrar` y `/auth/dos-pasos`: o pide código, o trae la sesión. */
@Serializable
internal data class RespuestaEntrar(
    @SerialName("dos_pasos") val dosPasos: Boolean = false,
    val desafio: String? = null,
    val token: String? = null,
    val usuario: Usuario? = null,
    val empresa: Empresa? = null,
)

/** Respuesta con sesión: `/cuenta/primer-acceso`, `/cuenta/contrasena`. */
@Serializable
internal data class RespuestaSesion(val token: String, val usuario: Usuario, val empresa: Empresa)

/** Respuesta de `/auth/yo`. */
@Serializable
internal data class RespuestaYo(val usuario: Usuario, val empresa: Empresa)

@Serializable internal data class CuerpoEntrar(val correo: String, val contrasena: String)
@Serializable internal data class CuerpoDosPasos(val desafio: String, val codigo: String)
@Serializable internal data class CuerpoPrimerAcceso(val nueva: String)
@Serializable internal data class CuerpoContrasena(val actual: String?, val nueva: String)
@Serializable internal data class CuerpoPin(val pin: String, val contrasena: String)
@Serializable internal data class RespuestaPin(@SerialName("numero_empleado") val numeroEmpleado: String? = null)
