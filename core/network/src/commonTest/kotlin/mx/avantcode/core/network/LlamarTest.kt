package mx.avantcode.core.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import mx.avantcode.core.common.AppError
import mx.avantcode.core.common.Resultado
import kotlin.test.Test
import kotlin.test.assertEquals

class LlamarTest {
    private val json = headersOf(HttpHeaders.ContentType, "application/json")
    private val config = ConfigRed(urlBase = "https://api.prueba.mx/api", agente = "prueba")

    @Test
    fun saludExitosaYUrlCorrecta() = runTest {
        var url = ""
        var auth: String? = null
        val motor = MockEngine { req ->
            url = req.url.toString(); auth = req.headers[HttpHeaders.Authorization]
            respond("""{"ok":true,"servicio":"AvantCode Control","fecha":"2026-12-04T00:00:00Z","extra":1}""", headers = json)
        }
        val api = SaludApi(crearClienteHttp(config, ProveedorToken { "abc" }, motor = motor))

        assertEquals(Resultado.Exito(Salud(true, "AvantCode Control", "2026-12-04T00:00:00Z")), api.consultar())
        assertEquals("https://api.prueba.mx/api/salud", url)
        assertEquals("Bearer abc", auth)
    }

    @Test
    fun errorConCodigoDelServidor() = runTest {
        val motor = MockEngine { respond("""{"error":"Solo en kiosco","codigo":"SOLO_KIOSCO"}""", HttpStatusCode.Forbidden, json) }
        val r = SaludApi(crearClienteHttp(config, motor = motor)).consultar()
        assertEquals(Resultado.Fallo(AppError.Servidor(403, "SOLO_KIOSCO", "Solo en kiosco")), r)
    }

    @Test
    fun noAutorizadoYSinConexion() = runTest {
        val r401 = SaludApi(crearClienteHttp(config, motor = MockEngine { respondError(HttpStatusCode.Unauthorized) })).consultar()
        assertEquals(Resultado.Fallo(AppError.NoAutorizado()), r401)

        val motor = MockEngine { respond("""{"error":"Datos","codigo":"DATOS_INCORRECTOS"}""", HttpStatusCode.Unauthorized, json) }
        val conCodigo = SaludApi(crearClienteHttp(config, motor = motor)).consultar()
        assertEquals(Resultado.Fallo(AppError.NoAutorizado("DATOS_INCORRECTOS", "Datos")), conCodigo)

        val sinRed = SaludApi(crearClienteHttp(config, motor = MockEngine { throw IOException("sin red") })).consultar()
        assertEquals(Resultado.Fallo(AppError.SinConexion), sinRed)
    }

    @Test
    fun esquemaKiosco() = runTest {
        var auth: String? = null
        val motor = MockEngine { auth = it.headers[HttpHeaders.Authorization]; respond("""{"ok":true,"servicio":"x","fecha":"y"}""", headers = json) }
        SaludApi(crearClienteHttp(config, ProveedorToken { "llave" }, EsquemaAutorizacion.Kiosco, motor)).consultar()
        assertEquals("Kiosco llave", auth)
    }
}
