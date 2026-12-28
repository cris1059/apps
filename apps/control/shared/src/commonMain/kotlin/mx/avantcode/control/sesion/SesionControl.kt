package mx.avantcode.control.sesion

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import mx.avantcode.control.push.RegistroPush
import mx.avantcode.core.auth.AlmacenSeguro
import mx.avantcode.core.auth.AlmacenSesion
import mx.avantcode.core.common.AppError
import mx.avantcode.core.common.Resultado

/**
 * Dueña del estado de sesión de Control. Una instancia por app (singleton en Koin).
 * Las pantallas llaman a sus funciones y observan [estado]; nunca tocan el token directamente.
 *
 * Con [renovacion] (C1) la sesión dura mientras el token de renovación siga vigente (60 días desde la última
 * renovación): el cliente HTTP renueva solo y la persona no vuelve a escribir su contraseña.
 */
class SesionControl internal constructor(
    private val api: AuthApi,
    private val tokens: AlmacenSesion,
    private val almacen: AlmacenSeguro,
    private val renovacion: RenovacionSesion? = null,
    private val push: RegistroPush? = null,
    /** Donde corren las llamadas de «cerrar sesión» en el servidor (no detienen a la persona). */
    private val segundoPlano: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _estado = MutableStateFlow<EstadoControl>(EstadoControl.Iniciando)
    val estado: StateFlow<EstadoControl> = _estado.asStateFlow()

    private val json = Json { ignoreUnknownKeys = true }

    init {
        renovacion?.alRenovar = { perfil ->
            // Solo si la sesión sigue: si la persona cerró sesión mientras se renovaba, no se revive.
            val e = estado.value
            if (e is EstadoControl.Activa || e is EstadoControl.Iniciando) aplicar(perfil)
        }
        renovacion?.alTerminar = { aviso -> if (estado.value !is EstadoControl.SinSesion) cerrar(aviso) }
    }

    /** Id de la persona con sesión activa (para la cola de marcajes y el registro push). */
    val idUsuario: Int? get() = (estado.value as? EstadoControl.Activa)?.perfil?.usuario?.id

    /**
     * Al abrir la app. Con token guardado consulta `/auth/yo` (si el token venció, el cliente lo renueva antes);
     * si no hay red, abre con el perfil guardado (el servidor volverá a validar en la siguiente llamada).
     * Abrir la app días después no pide la contraseña: renueva y, si está activo, pide el desbloqueo local.
     */
    suspend fun restaurar() {
        tokens.token ?: return irA(EstadoControl.SinSesion())
        when (val r = api.yo()) {
            is Resultado.Exito -> aplicar(Perfil(r.valor.usuario, r.valor.empresa))
            is Resultado.Fallo -> when (val e = r.error) {
                // Si la renovación no se pudo hacer (falla del servidor), el token de renovación sigue: se abre con lo guardado.
                is AppError.NoAutorizado if renovacion?.puedeRenovar == true && perfilGuardado() != null -> aplicar(perfilGuardado()!!)
                is AppError.NoAutorizado -> cerrar(aviso = textoDelServidor(e.codigo, e.mensaje))
                // 403: empresa suspendida, prueba terminada… La sesión ya no sirve.
                is AppError.Servidor if e.estado == 403 -> cerrar(aviso = textoDelServidor(e.codigo, e.mensaje))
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
        is Resultado.Exito -> null.also { activar(r.valor.token, Perfil(r.valor.usuario, r.valor.empresa), r.valor.refreshToken, r.valor.refreshVence) }
        is Resultado.Fallo -> r.error.also { manejarVencida(it) }
    }

    /** Cambio desde Perfil. El servidor cierra las demás sesiones y devuelve un token nuevo (y uno de renovación). */
    suspend fun cambiarContrasena(actual: String?, nueva: String): AppError? = when (val r = api.cambiarContrasena(actual, nueva)) {
        is Resultado.Exito -> null.also { activar(r.valor.token, Perfil(r.valor.usuario, r.valor.empresa), r.valor.refreshToken, r.valor.refreshVence) }
        is Resultado.Fallo -> r.error.also { manejarVencida(it) }
    }

    fun cancelarDesafio() = irA(EstadoControl.SinSesion())

    /** Tras activar o desactivar los dos pasos desde Perfil: actualiza el perfil guardado (el servidor no manda uno nuevo). */
    fun marcarDosPasos(activo: Boolean) {
        val actual = estado.value as? EstadoControl.Activa ?: return
        aplicar(actual.perfil.copy(usuario = actual.perfil.usuario.copy(dosPasosActivo = activo)))
    }

    /**
     * «Cerrar sesión»: borra lo local de inmediato y, en segundo plano, avisa al servidor (`POST /auth/salir` con el
     * token de renovación y el de notificaciones). Si eso falla, no detiene a nadie.
     */
    fun cerrarSesion() {
        val refresh = renovacion?.leer()
        val sesionPrevia = tokens.token
        val tokenPush = push?.tokenRegistrado()
        push?.olvidar()
        cerrar(aviso = null)
        if (refresh == null && tokenPush == null) return
        segundoPlano.launch {
            runCatching {
                when {
                    refresh != null -> renovacion.salir(refresh, tokenPush)
                    // Sin token de renovación: se borra el token push con la sesión que había.
                    tokenPush != null && sesionPrevia != null -> push.borrarDelServidor(tokenPush, sesionPrevia)
                }
            }
        }
    }

    /**
     * Para cualquier llamada autenticada: si el servidor dice que la sesión terminó, vuelve al login.
     * Con token de renovación no: el cliente ya intentó renovar; si no pudo (sin red, falla del servidor), se reintenta
     * después. Si el servidor rechazó la renovación, [RenovacionSesion] ya cerró la sesión.
     */
    fun manejarVencida(error: AppError) {
        if (error !is AppError.NoAutorizado || error.codigo !in CODIGOS_SESION_TERMINADA) return
        if (renovacion?.puedeRenovar == true && estado.value is EstadoControl.Activa) return
        cerrar(textoDelServidor(error.codigo, error.mensaje))
    }

    // ---------- internos ----------

    private fun procesarEntrada(r: RespuestaEntrar): AppError? {
        if (r.dosPasos && r.desafio != null) {
            irA(EstadoControl.Desafio2FA(r.desafio))
            return null
        }
        val token = r.token ?: return AppError.Desconocido("Respuesta sin token")
        val perfil = Perfil(r.usuario ?: return AppError.Desconocido("Respuesta sin usuario"), r.empresa ?: return AppError.Desconocido("Respuesta sin empresa"))
        activar(token, perfil, r.refreshToken, r.refreshVence)
        return null
    }

    /** Sin [refresh] (contraseña temporal, o un servidor sin C1) se borra el anterior: ya no serviría. */
    private fun activar(token: String, perfil: Perfil, refresh: String?, vence: String?) {
        tokens.iniciar(token)
        renovacion?.guardar(refresh, vence) ?: almacen.borrar(ClavesSesion.RENOVACION)
        aplicar(perfil)
    }

    private fun aplicar(perfil: Perfil) {
        almacen.guardar(CLAVE_PERFIL, json.encodeToString(Perfil.serializer(), perfil))
        irA(if (perfil.usuario.debeCambiarContrasena) EstadoControl.DebeCrearContrasena(perfil) else EstadoControl.Activa(perfil))
    }

    private fun cerrar(aviso: String?) {
        tokens.cerrar()
        renovacion?.borrar()
        almacen.borrar(CLAVE_PERFIL)
        irA(EstadoControl.SinSesion(aviso))
    }

    private fun perfilGuardado(): Perfil? =
        almacen.leer(CLAVE_PERFIL)?.let { runCatching { json.decodeFromString(Perfil.serializer(), it) }.getOrNull() }

    private fun irA(nuevo: EstadoControl) {
        _estado.value = nuevo
    }

    private companion object {
        const val CLAVE_PERFIL = ClavesSesion.PERFIL
        val CODIGOS_SESION_TERMINADA = setOf("SESION_VENCIDA", "SIN_SESION", null)
    }
}
