package mx.avantcode.control.sesion

/**
 * Máquina de estados de la sesión de Control (Plan Maestro §2):
 *
 * ```
 * Iniciando ─┬─► SinSesion ──entrar──┬─► Desafio2FA ──código──┐
 *            │                       └────────────────────────┼─► DebeCrearContrasena ──crear──► Activa
 *            └─(token guardado)──────────────────────────────┴─────────────────────────────────► Activa
 * ```
 * `AvisoUbicacionPendiente` se agrega en SP-03 (lo pide `/jornada/marcar`, no el login).
 */
sealed interface EstadoControl {
    /** Revisando si hay una sesión guardada. */
    data object Iniciando : EstadoControl

    data class SinSesion(val aviso: String? = null) : EstadoControl

    /** Falta el código de la app autenticadora. [desafio] dura 5 min y no se guarda en disco. */
    data class Desafio2FA(val desafio: String) : EstadoControl

    /** Entró con contraseña temporal: solo puede crear su contraseña (token tipo `cambio`, 30 min). */
    data class DebeCrearContrasena(val perfil: Perfil) : EstadoControl

    data class Activa(val perfil: Perfil) : EstadoControl
}
