package mx.avantcode.control.sesion

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import mx.avantcode.core.auth.AlmacenSeguro
import mx.avantcode.core.auth.AlmacenSesion
import mx.avantcode.core.common.AppError
import mx.avantcode.core.common.Resultado

/**
 * Dueña del estado de sesión de Control. Una instancia por app (singleton en Koin).
 * Las pantallas llaman a sus funciones y observan [estado]; nunca tocan el token directamente.
 */
class SesionControl internal constructor(
    private val api: AuthApi,
    private val tokens: AlmacenSesion,
    private val almacen: AlmacenSeguro,
) {
    private val _estado = MutableStateFlow<EstadoControl>(EstadoControl.Iniciando)
    val estado: StateFlow<EstadoControl> = _estado.asStateFlow()

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Al abrir la app. Con token guardado consulta `/auth/yo`; si no hay red, abre con el perfil guardado
     * (el servidor volverá a validar en la siguiente llamada).
     */
    suspend fun restaurar() {
        val token = tokens.tokenActual() ?: return irA(EstadoControl.SinSesion())
        when (val r = api.yo(token)) {
            is Resultado.Exito -> aplicar(Perfil(r.valor.usuario, r.valor.empresa))
            is Resultado.Fallo -> when (val e = r.error) {
                is AppError.NoAutorizado -> cerrar(aviso = e.mensaje)
                // 403: empresa suspendida, prueba terminada… La sesión ya no sirve.
                is AppError.Servidor if e.estado == 403 -> cerrar(aviso = e.mensaje)
                // Sin red o falla del servidor (5xx): se abre con lo guardado y se reintenta después.
                else -> perfilGuardado()?.let { aplicar(it) } ?: irA(EstadoControl.SinSesion())
            }
        }
    }

    /** `POST /auth/entrar`. Devuelve el error para mostrarlo en el formulario; el éxito cambia [estado]. */
    suspend fun entrar(correo: String, contrasena: String): AppError? =
        when (val r = api.entrar(correo.trim().lowercase(), contrasena)) {
            is Resultado.Exito -> procesarEntrada(r.valor)
            is Resultado.Fallo -> r.error
        }

    suspend fun verificarCodigo(codigo: String): AppError? {
        val desafio = (estado.value as? EstadoControl.Desafio2FA)?.desafio ?: return AppError.NoAutorizado("DESAFIO_VENCIDO")
        return when (val r = api.dosPasos(desafio, codigo.trim())) {
            is Resultado.Exito -> procesarEntrada(r.valor)
            is Resultado.Fallo -> r.error.also {
                // El desafío venció: no tiene caso seguir en esta pantalla.
                if (it is AppError.NoAutorizado && it.codigo == "DESAFIO_VENCIDO") irA(EstadoControl.SinSesion(it.mensaje))
            }
        }
    }

    /** Primer acceso: crea la contraseña con el token tipo `cambio` y recibe una sesión completa. */
    suspend fun crearContrasena(nueva: String): AppError? = when (val r = api.primerAcceso(nueva)) {
        is Resultado.Exito -> null.also { activar(r.valor.token, Perfil(r.valor.usuario, r.valor.empresa)) }
        is Resultado.Fallo -> r.error.also { manejarVencida(it) }
    }

    /** Cambio desde Perfil. El servidor cierra las demás sesiones y devuelve un token nuevo. */
    suspend fun cambiarContrasena(actual: String?, nueva: String): AppError? = when (val r = api.cambiarContrasena(actual, nueva)) {
        is Resultado.Exito -> null.also { activar(r.valor.token, Perfil(r.valor.usuario, r.valor.empresa)) }
        is Resultado.Fallo -> r.error.also { manejarVencida(it) }
    }

    fun cancelarDesafio() = irA(EstadoControl.SinSesion())

    fun cerrarSesion() = cerrar(aviso = null)

    /** Para cualquier llamada autenticada: si el servidor dice que la sesión terminó, vuelve al login. */
    fun manejarVencida(error: AppError) {
        if (error is AppError.NoAutorizado && error.codigo in CODIGOS_SESION_TERMINADA) cerrar(error.mensaje)
    }

    // ---------- internos ----------

    private fun procesarEntrada(r: RespuestaEntrar): AppError? {
        if (r.dosPasos && r.desafio != null) {
            irA(EstadoControl.Desafio2FA(r.desafio))
            return null
        }
        val token = r.token ?: return AppError.Desconocido("Respuesta sin token")
        val perfil = Perfil(r.usuario ?: return AppError.Desconocido("Respuesta sin usuario"), r.empresa ?: return AppError.Desconocido("Respuesta sin empresa"))
        activar(token, perfil)
        return null
    }

    private fun activar(token: String, perfil: Perfil) {
        tokens.iniciar(token)
        aplicar(perfil)
    }

    private fun aplicar(perfil: Perfil) {
        almacen.guardar(CLAVE_PERFIL, json.encodeToString(Perfil.serializer(), perfil))
        irA(if (perfil.usuario.debeCambiarContrasena) EstadoControl.DebeCrearContrasena(perfil) else EstadoControl.Activa(perfil))
    }

    private fun cerrar(aviso: String?) {
        tokens.cerrar()
        almacen.borrar(CLAVE_PERFIL)
        irA(EstadoControl.SinSesion(aviso))
    }

    private fun perfilGuardado(): Perfil? =
        almacen.leer(CLAVE_PERFIL)?.let { runCatching { json.decodeFromString(Perfil.serializer(), it) }.getOrNull() }

    private fun irA(nuevo: EstadoControl) {
        _estado.value = nuevo
    }

    private companion object {
        const val CLAVE_PERFIL = "control.perfil"
        val CODIGOS_SESION_TERMINADA = setOf("SESION_VENCIDA", "SIN_SESION", null)
    }
}
