package mx.avantcode.control.sesion

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import mx.avantcode.core.auth.AlmacenSeguro
import mx.avantcode.core.auth.AlmacenSesion
import mx.avantcode.core.common.AppError
import mx.avantcode.core.common.Resultado
import mx.avantcode.core.network.ProveedorToken
import mx.avantcode.core.network.RenovadorSesion
import mx.avantcode.core.network.jsonApi
import mx.avantcode.core.network.llamar
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * `POST /auth/renovar` y `POST /auth/salir` (C1). No llevan `Authorization`: usan un cliente **sin** token ni
 * renovación, para que renovar nunca se llame a sí mismo.
 */
internal class RenovacionApi(private val clienteLibre: HttpClient) {
    suspend fun renovar(refresh: String): Resultado<RespuestaRenovar> =
        llamar { clienteLibre.post("auth/renovar") { setBody(CuerpoRenovar(refresh)) } }

    suspend fun salir(refresh: String, tokenPush: String?): Resultado<JsonObject> =
        llamar { clienteLibre.post("auth/salir") { setBody(CuerpoSalir(refresh, tokenPush)) } }
}

/** Claves de la sesión de Control en [AlmacenSeguro]. */
internal object ClavesSesion {
    const val TOKEN = "control.token"
    const val PERFIL = "control.perfil"
    const val RENOVACION = "control.renovacion"
    const val RENOVACION_VENCE = "control.renovacion_vence"
}

/**
 * Sesión larga de la app (C1): el token de sesión dura 12 h y el de renovación 60 días.
 *
 * - Es el [ProveedorToken] del cliente HTTP: si el token está por vencer (menos de [MARGEN_MS]), renueva antes de mandar.
 * - Es el [RenovadorSesion]: si el servidor responde 401, renueva y el cliente reintenta **una** vez.
 * - Renueva **una vez a la vez** ([Mutex]): la rotación es estricta y reusar un token de renovación revoca la sesión.
 *   Si otra petición ya renovó, se usa el token nuevo sin volver a llamar al servidor.
 * - 401 al renovar (`SESION_VENCIDA`) o 403 (empresa suspendida, prueba terminada…) → [alTerminar] (vuelve a Entrar).
 *   Sin red o falla del servidor: no se cierra nada; se intentará en la siguiente petición.
 */
@OptIn(ExperimentalTime::class)
class RenovacionSesion internal constructor(
    private val tokens: AlmacenSesion,
    private val almacen: AlmacenSeguro,
    private val api: RenovacionApi,
    private val ahoraMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ProveedorToken, RenovadorSesion {
    private val candado = Mutex()

    /** La renovación salió bien: usuario y empresa al día (los fija `SesionControl`). */
    internal var alRenovar: (Perfil) -> Unit = {}

    /** El servidor ya no acepta la renovación: hay que volver a Entrar con este aviso. */
    internal var alTerminar: (String?) -> Unit = {}

    /** ¿Hay token de renovación guardado? Sin él, un 401 sí termina la sesión. */
    val puedeRenovar: Boolean get() = almacen.leer(ClavesSesion.RENOVACION) != null

    internal fun guardar(refresh: String?, vence: String?) {
        if (refresh == null) return borrar()
        almacen.guardar(ClavesSesion.RENOVACION, refresh)
        vence?.let { almacen.guardar(ClavesSesion.RENOVACION_VENCE, it) } ?: almacen.borrar(ClavesSesion.RENOVACION_VENCE)
    }

    internal fun leer(): String? = almacen.leer(ClavesSesion.RENOVACION)

    internal fun borrar() {
        almacen.borrar(ClavesSesion.RENOVACION)
        almacen.borrar(ClavesSesion.RENOVACION_VENCE)
    }

    /** `POST /auth/salir`: revoca la sesión de la app en el servidor. Si falla no pasa nada (ya se borró lo local). */
    internal suspend fun salir(refresh: String, tokenPush: String?) {
        api.salir(refresh, tokenPush)
    }

    override suspend fun tokenActual(): String? {
        val token = tokens.token ?: return null
        val vence = venceEnMs(token) ?: return token
        if (vence - ahoraMs() > MARGEN_MS || !puedeRenovar) return token
        // Por vencer: se renueva antes de mandar. Si no se pudo (sin red), se manda el que hay.
        return renovarTras(token) ?: tokens.token
    }

    override suspend fun renovarTras(rechazado: String): String? = candado.withLock {
        val actual = tokens.token ?: return@withLock null // se cerró la sesión mientras tanto
        if (actual != rechazado) return@withLock actual // otra petición ya renovó
        val refresh = leer() ?: return@withLock null
        when (val r = api.renovar(refresh)) {
            is Resultado.Exito -> {
                guardar(r.valor.refreshToken, r.valor.refreshVence)
                tokens.iniciar(r.valor.token)
                alRenovar(Perfil(r.valor.usuario, r.valor.empresa))
                r.valor.token
            }
            is Resultado.Fallo -> {
                when (val e = r.error) {
                    is AppError.NoAutorizado -> {
                        borrar()
                        alTerminar(textoDelServidor(e.codigo, e.mensaje))
                    }
                    // Empresa suspendida, prueba terminada…: lo mismo que al abrir la app con ese código.
                    is AppError.Servidor if e.estado == 403 -> alTerminar(textoDelServidor(e.codigo, e.mensaje))
                    else -> Unit
                }
                null
            }
        }
    }

    internal companion object {
        /** Se renueva si al token le queda menos de esto. */
        const val MARGEN_MS = 2 * 60_000L

        /** `exp` del JWT en ms (sin validar la firma: solo para saber cuándo renovar). `null` si no se entiende. */
        @OptIn(ExperimentalEncodingApi::class)
        fun venceEnMs(jwt: String): Long? = runCatching {
            val carga = jwt.split('.').getOrNull(1) ?: return null
            val texto = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL).decode(carga).decodeToString()
            jsonApi.parseToJsonElement(texto).jsonObject["exp"]?.jsonPrimitive?.longOrNull?.times(1000)
        }.getOrNull()
    }
}
