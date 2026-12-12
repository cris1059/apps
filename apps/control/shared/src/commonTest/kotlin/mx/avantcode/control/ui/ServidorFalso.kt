package mx.avantcode.control.ui

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import mx.avantcode.control.sesion.AuthApi
import mx.avantcode.control.sesion.RenovacionApi
import mx.avantcode.control.sesion.RenovacionSesion
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.core.auth.AlmacenEnMemoria
import mx.avantcode.core.auth.AlmacenSesion
import mx.avantcode.core.network.ConfigRed
import mx.avantcode.core.network.EsquemaAutorizacion
import mx.avantcode.core.network.ProveedorToken
import mx.avantcode.core.network.crearClienteHttp

internal typealias Ruta = suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData

/**
 * Backend simulado para las pruebas de ViewModels; la clave es «MÉTODO ruta» o solo «ruta».
 * El cliente es el de la app: pone el token, lo renueva (`/auth/renovar`) y reintenta una vez tras un 401.
 */
internal class ServidorFalso(vararg iniciales: Pair<String, Ruta>, segundoPlano: CoroutineScope = MainScope()) {
    val rutas = mutableMapOf(*iniciales)
    val peticiones = mutableListOf<HttpRequestData>()
    private val motor = MockEngine(
        MockEngineConfig().apply {
            dispatcher = Dispatchers.Main
            addHandler { req ->
                peticiones += req
                val ruta = req.url.encodedPath.removePrefix("/api/")
                val r = rutas["${req.method.value} $ruta"] ?: rutas[ruta] ?: error("ruta no simulada: ${req.method.value} $ruta")
                r(this, req)
            }
        },
    )
    val almacen = AlmacenEnMemoria()
    val tokens = AlmacenSesion(almacen, "control.token").apply { iniciar("T1") }

    /** Hora del teléfono para la renovación anticipada (ms). */
    var ahoraMs: Long = 1_796_569_200_000
    val clienteLibre: HttpClient = crearClienteHttp(ConfigRed("https://control.prueba/api", "prueba"), motor = motor)
    val renovacion = RenovacionSesion(tokens, almacen, RenovacionApi(clienteLibre)) { ahoraMs }
    val cliente: HttpClient =
        crearClienteHttp(ConfigRed("https://control.prueba/api", "prueba"), renovacion, motor = motor, renovador = renovacion)
    val authApi = AuthApi(cliente)
    val sesion = SesionControl(authApi, tokens, almacen, renovacion, segundoPlano = segundoPlano)

    /** Cliente con otra llave (p. ej. la del kiosco) sobre el mismo backend simulado. */
    fun clienteCon(proveedor: ProveedorToken, esquema: EsquemaAutorizacion): HttpClient =
        crearClienteHttp(ConfigRed("https://control.prueba/api", "prueba"), proveedor, esquema, motor)

    fun autorizaciones(ruta: String) = peticiones.filter { it.url.encodedPath.endsWith(ruta) }.map { it.headers[HttpHeaders.Authorization] }

    fun cuerpos(ruta: String) = peticiones.filter { it.url.encodedPath.endsWith(ruta) }.map { (it.body as? TextContent)?.text.orEmpty() }
    fun urls(ruta: String) = peticiones.filter { it.url.encodedPath.endsWith(ruta) }.map { it.url }
}

internal fun MockRequestHandleScope.json(cuerpo: String, estado: HttpStatusCode = HttpStatusCode.OK) =
    respond(cuerpo, estado, headersOf(HttpHeaders.ContentType, "application/json"))

internal fun MockRequestHandleScope.falla(estado: HttpStatusCode, codigo: String, mensaje: String) =
    json("""{"error":"$mensaje","codigo":"$codigo"}""", estado)
