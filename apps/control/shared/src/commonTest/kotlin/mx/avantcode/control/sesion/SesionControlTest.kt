package mx.avantcode.control.sesion

import app.cash.turbine.test
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import mx.avantcode.core.auth.AlmacenEnMemoria
import mx.avantcode.core.auth.AlmacenSesion
import mx.avantcode.core.common.AppError
import mx.avantcode.core.network.ConfigRed
import mx.avantcode.core.network.crearClienteHttp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SesionControlTest {
    private val usuario = """{"id":7,"nombre":"Ana Pérez","correo":"ana@x.mx","rol":"empleado","puesto":null,"registra_jornada":true,"numero_empleado":"0007","debe_cambiar_contrasena":false,"dos_pasos_activo":false}"""
    private val usuarioTemporal = usuario.replace("\"debe_cambiar_contrasena\":false", "\"debe_cambiar_contrasena\":true")
    private val empresa = """{"id":1,"nombre":"Empresa Demo","estado":"activa","plan":"base","prueba_vence":null,"marca_color":"#D4FF3F","marca_logo":null}"""

    /** Servidor falso: la ruta (sin `/api/`) decide la respuesta. Guarda las peticiones para revisarlas. */
    private class Servidor(val rutas: Map<String, suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData>) {
        val peticiones = mutableListOf<HttpRequestData>()
        val motor = MockEngine { req ->
            peticiones += req
            val ruta = req.url.encodedPath.removePrefix("/api/")
            (rutas[ruta] ?: error("ruta no simulada: $ruta"))(this, req)
        }
    }

    private fun MockRequestHandleScope.ok(cuerpo: String) = respond(cuerpo, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
    private fun MockRequestHandleScope.falla(estado: HttpStatusCode, codigo: String, mensaje: String) =
        respond("""{"error":"$mensaje","codigo":"$codigo"}""", estado, headersOf(HttpHeaders.ContentType, "application/json"))

    private fun armar(servidor: Servidor, almacen: AlmacenEnMemoria = AlmacenEnMemoria()): Triple<SesionControl, AlmacenSesion, AlmacenEnMemoria> {
        val tokens = AlmacenSesion(almacen, "control.token")
        val cliente = crearClienteHttp(ConfigRed("https://control.prueba/api", "prueba"), tokens, motor = servidor.motor)
        return Triple(SesionControl(AuthApi(cliente), tokens, almacen), tokens, almacen)
    }

    @Test
    fun entrarSinDosPasosActivaLaSesion() = runTest {
        val s = Servidor(mapOf("auth/entrar" to { ok("""{"token":"T1","usuario":$usuario,"empresa":$empresa}""") }))
        val (sesion, tokens) = armar(s)

        assertNull(sesion.entrar("  ANA@x.mx ", "secreta1"))
        val estado = assertIs<EstadoControl.Activa>(sesion.estado.value)
        assertEquals("Ana Pérez", estado.perfil.usuario.nombre)
        assertEquals("T1", tokens.tokenActual())
        // correo normalizado como lo hace el servidor
        assertTrue((s.peticiones.single().body as TextContent).text.contains("\"correo\":\"ana@x.mx\""))
    }

    @Test
    fun datosIncorrectosConservaElCodigo() = runTest {
        val s = Servidor(mapOf("auth/entrar" to { falla(HttpStatusCode.Unauthorized, "DATOS_INCORRECTOS", "Los datos de acceso no son correctos.") }))
        val (sesion) = armar(s)
        sesion.restaurar() // sin token guardado → SinSesion

        val error = sesion.entrar("ana@x.mx", "mala")
        assertEquals(AppError.NoAutorizado("DATOS_INCORRECTOS", "Los datos de acceso no son correctos."), error)
        assertEquals("Los datos de acceso no son correctos.", mensajeDe(error!!))
        assertIs<EstadoControl.SinSesion>(sesion.estado.value)
    }

    @Test
    fun dosPasosCompleto() = runTest {
        val s = Servidor(
            mapOf(
                "auth/entrar" to { ok("""{"dos_pasos":true,"desafio":"D1"}""") },
                "auth/dos-pasos" to { req ->
                    val cuerpo = (req.body as TextContent).text
                    if ("\"codigo\":\"123456\"" in cuerpo && "\"desafio\":\"D1\"" in cuerpo) ok("""{"token":"T2","usuario":$usuario,"empresa":$empresa}""")
                    else falla(HttpStatusCode.Unauthorized, "CODIGO_INCORRECTO", "El código no es correcto.")
                },
            ),
        )
        val (sesion, tokens) = armar(s)

        sesion.estado.test {
            assertEquals(EstadoControl.Iniciando, awaitItem())
            assertNull(sesion.entrar("ana@x.mx", "secreta1"))
            assertEquals(EstadoControl.Desafio2FA("D1"), awaitItem())

            assertEquals("CODIGO_INCORRECTO", (sesion.verificarCodigo("000000") as AppError.NoAutorizado).codigo)
            assertNull(sesion.verificarCodigo("123456"))
            assertIs<EstadoControl.Activa>(awaitItem())
        }
        assertEquals("T2", tokens.tokenActual())
    }

    @Test
    fun desafioVencidoRegresaAlLogin() = runTest {
        val s = Servidor(
            mapOf(
                "auth/entrar" to { ok("""{"dos_pasos":true,"desafio":"D1"}""") },
                "auth/dos-pasos" to { falla(HttpStatusCode.Unauthorized, "DESAFIO_VENCIDO", "El tiempo terminó.") },
            ),
        )
        val (sesion) = armar(s)
        sesion.entrar("ana@x.mx", "secreta1")
        sesion.verificarCodigo("123456")
        assertEquals(EstadoControl.SinSesion("El tiempo terminó."), sesion.estado.value)
    }

    @Test
    fun primerAccesoConContrasenaTemporal() = runTest {
        val s = Servidor(
            mapOf(
                "auth/entrar" to { ok("""{"token":"CAMBIO","usuario":$usuarioTemporal,"empresa":$empresa}""") },
                "cuenta/primer-acceso" to { req ->
                    assertEquals("Bearer CAMBIO", req.headers[HttpHeaders.Authorization])
                    ok("""{"token":"SESION","usuario":$usuario,"empresa":$empresa}""")
                },
            ),
        )
        val (sesion, tokens) = armar(s)

        sesion.entrar("ana@x.mx", "Temporal1")
        assertIs<EstadoControl.DebeCrearContrasena>(sesion.estado.value)
        assertNull(sesion.crearContrasena("Tlacuache7Verde"))
        assertIs<EstadoControl.Activa>(sesion.estado.value)
        assertEquals("SESION", tokens.tokenActual())
    }

    @Test
    fun restaurarConTokenGuardado() = runTest {
        val almacen = AlmacenEnMemoria().apply { guardar("control.token", "GUARDADO") }
        val s = Servidor(
            mapOf(
                "auth/yo" to { req ->
                    assertEquals("Bearer GUARDADO", req.headers[HttpHeaders.Authorization])
                    ok("""{"usuario":$usuario,"empresa":$empresa}""")
                },
            ),
        )
        val (sesion) = armar(s, almacen)
        sesion.restaurar()
        assertIs<EstadoControl.Activa>(sesion.estado.value)
    }

    @Test
    fun restaurarSinRedUsaElPerfilGuardado() = runTest {
        val almacen = AlmacenEnMemoria()
        // 1) Inicia sesión con red: guarda token y perfil.
        val conRed = Servidor(mapOf("auth/entrar" to { ok("""{"token":"T1","usuario":$usuario,"empresa":$empresa}""") }))
        armar(conRed, almacen).first.entrar("ana@x.mx", "secreta1")
        // 2) Reabre sin red.
        val sinRed = Servidor(mapOf("auth/yo" to { throw IOException("sin red") }))
        val (sesion) = armar(sinRed, almacen)
        sesion.restaurar()
        assertEquals("Ana Pérez", assertIs<EstadoControl.Activa>(sesion.estado.value).perfil.usuario.nombre)
    }

    @Test
    fun restaurarConSesionVencidaLimpiaTodo() = runTest {
        val almacen = AlmacenEnMemoria().apply { guardar("control.token", "VIEJO"); guardar("control.perfil", "{}") }
        val s = Servidor(mapOf("auth/yo" to { falla(HttpStatusCode.Unauthorized, "SESION_VENCIDA", "Tu sesión terminó.") }))
        val (sesion, tokens) = armar(s, almacen)
        sesion.restaurar()
        assertEquals(EstadoControl.SinSesion("Tu sesión terminó."), sesion.estado.value)
        assertNull(tokens.tokenActual())
        assertNull(almacen.leer("control.perfil"))
    }

    @Test
    fun restaurarConServidorCaidoNoCierraSesion() = runTest {
        val almacen = AlmacenEnMemoria()
        armar(Servidor(mapOf("auth/entrar" to { ok("""{"token":"T1","usuario":$usuario,"empresa":$empresa}""") })), almacen).first.entrar("ana@x.mx", "x")
        val (sesion, tokens) = armar(Servidor(mapOf("auth/yo" to { falla(HttpStatusCode.BadGateway, "X", "caído") })), almacen)
        sesion.restaurar()
        assertIs<EstadoControl.Activa>(sesion.estado.value)
        assertEquals("T1", tokens.tokenActual())
    }

    @Test
    fun empresaSuspendidaCierraSesion() = runTest {
        val almacen = AlmacenEnMemoria().apply { guardar("control.token", "T") }
        val s = Servidor(mapOf("auth/yo" to { falla(HttpStatusCode.Forbidden, "EMPRESA_SUSPENDIDA", "Tu empresa está suspendida.") }))
        val (sesion) = armar(s, almacen)
        sesion.restaurar()
        assertEquals(EstadoControl.SinSesion("Tu empresa está suspendida."), sesion.estado.value)
    }

    @Test
    fun cambiarContrasenaReemplazaElToken() = runTest {
        val s = Servidor(
            mapOf(
                "auth/entrar" to { ok("""{"token":"T1","usuario":$usuario,"empresa":$empresa}""") },
                "cuenta/contrasena" to { req ->
                    assertTrue("\"actual\":\"vieja1234\"" in (req.body as TextContent).text)
                    ok("""{"token":"T2","usuario":$usuario,"empresa":$empresa}""")
                },
            ),
        )
        val (sesion, tokens) = armar(s)
        sesion.entrar("ana@x.mx", "vieja1234")
        assertNull(sesion.cambiarContrasena("vieja1234", "Tlacuache7Verde"))
        assertEquals("T2", tokens.tokenActual())
    }
}
