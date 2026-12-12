package mx.avantcode.control.sesion

import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonObject
import mx.avantcode.control.ui.ServidorFalso
import mx.avantcode.control.ui.falla
import mx.avantcode.control.ui.json
import mx.avantcode.core.common.AppError
import mx.avantcode.core.common.Resultado
import mx.avantcode.core.network.llamar
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** C1: sesión larga con `/auth/renovar` (rotación estricta, una renovación a la vez). */
@OptIn(ExperimentalCoroutinesApi::class)
class RenovacionSesionTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private val usuario = """{"id":7,"nombre":"Ana Pérez","correo":"ana@ejemplo.mx","rol":"empleado","registra_jornada":true}"""
    private val empresa = """{"id":1,"nombre":"Empresa Demo","estado":"activa"}"""
    private fun renovado(token: String, refresh: String) =
        """{"token":"$token","refresh_token":"$refresh","refresh_vence":"2027-02-09T00:00:00.000Z","usuario":$usuario,"empresa":$empresa}"""

    /** Responde 200 solo con el token [vigente]; con otro, 401 SESION_VENCIDA (como `middleware/auth.js`). */
    private fun ServidorFalso.protegida(ruta: String, vigente: () -> String) {
        rutas[ruta] = { req ->
            if (req.headers["Authorization"] == "Bearer ${vigente()}") json("""{"ok":true}""")
            else falla(HttpStatusCode.Unauthorized, "SESION_VENCIDA", "Tu sesión terminó. Inicia sesión de nuevo.")
        }
    }

    private suspend fun ServidorFalso.pedir(ruta: String): Resultado<JsonObject> = llamar { cliente.get(ruta) }

    /** Sesión activa con token T1 y renovación R1. */
    private suspend fun activa(s: ServidorFalso) {
        s.rutas["auth/entrar"] = { json("""{"token":"T1","refresh_token":"R1","refresh_vence":"2027-02-09T00:00:00.000Z","usuario":$usuario,"empresa":$empresa}""") }
        assertNull(s.sesion.entrar("ana@ejemplo.mx", "secreta1"))
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun jwt(expSeg: Long): String {
        val b = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
        return "${b.encode("""{"alg":"HS256"}""".encodeToByteArray())}.${b.encode("""{"sub":7,"exp":$expSeg}""".encodeToByteArray())}.firma"
    }

    @Test
    fun entrarGuardaElTokenDeRenovacionEnElAlmacenSeguro() = runTest {
        val s = ServidorFalso()
        activa(s)
        assertEquals("R1", s.almacen.leer(ClavesSesion.RENOVACION))
        assertEquals("2027-02-09T00:00:00.000Z", s.almacen.leer(ClavesSesion.RENOVACION_VENCE))
        assertTrue(s.cuerpos("auth/entrar").single().contains("\"cliente\":\"app\""))
    }

    @Test
    fun contrasenaTemporalNoTraeRenovacionYBorraLaAnterior() = runTest {
        val s = ServidorFalso()
        s.almacen.guardar(ClavesSesion.RENOVACION, "VIEJO")
        val temporal = usuario.replace("}", ""","debe_cambiar_contrasena":true}""")
        s.rutas["auth/entrar"] = { json("""{"token":"C1","usuario":$temporal,"empresa":$empresa}""") }
        s.sesion.entrar("ana@ejemplo.mx", "temporal")
        assertIs<EstadoControl.DebeCrearContrasena>(s.sesion.estado.value)
        assertNull(s.almacen.leer(ClavesSesion.RENOVACION))
    }

    @Test
    fun cambiarContrasenaGuardaLaRenovacionNueva() = runTest {
        val s = ServidorFalso()
        activa(s)
        s.rutas["cuenta/contrasena"] = { json(renovado("T9", "R9")) }
        assertNull(s.sesion.cambiarContrasena("secreta1", "Tlacuache7Verde"))
        assertEquals("R9", s.almacen.leer(ClavesSesion.RENOVACION))
        assertEquals("T9", s.tokens.token)
    }

    @Test
    fun un401RenuevaYReintentaUnaVez() = runTest {
        val s = ServidorFalso()
        activa(s)
        var vigente = "T2"
        s.protegida("jornada/hoy") { vigente }
        s.rutas["auth/renovar"] = { json(renovado("T2", "R2")) }

        assertIs<Resultado.Exito<JsonObject>>(s.pedir("jornada/hoy"))
        assertEquals(listOf("Bearer T1", "Bearer T2"), s.autorizaciones("jornada/hoy"))
        assertEquals("""{"refresh_token":"R1"}""", s.cuerpos("auth/renovar").single())
        assertNull(s.autorizaciones("auth/renovar").single(), "renovar no lleva Authorization")
        assertEquals("T2", s.tokens.token)
        assertEquals("R2", s.almacen.leer(ClavesSesion.RENOVACION))
        assertIs<EstadoControl.Activa>(s.sesion.estado.value)

        // Si el reintento también falla, no se renueva otra vez ni se reintenta de nuevo.
        vigente = "OTRO"
        s.rutas["auth/renovar"] = { json(renovado("T3", "R3")) }
        val r = s.pedir("jornada/hoy")
        assertEquals(AppError.NoAutorizado("SESION_VENCIDA", "Tu sesión terminó. Inicia sesión de nuevo."), (r as Resultado.Fallo).error)
        assertEquals(2, s.cuerpos("auth/renovar").size, "una sola renovación más")
        assertEquals(4, s.peticiones.count { it.url.encodedPath.endsWith("jornada/hoy") }, "un solo reintento")
    }

    @Test
    fun peticionesSimultaneasRenuevanUnaSolaVez() = runTest {
        val s = ServidorFalso()
        activa(s)
        s.protegida("jornada/hoy") { "T2" }
        s.protegida("avisos") { "T2" }
        s.rutas["auth/renovar"] = {
            delay(100) // mientras tanto llegan las otras peticiones con el token viejo
            json(renovado("T2", "R2"))
        }

        val resultados = coroutineScope {
            listOf(async { s.pedir("jornada/hoy") }, async { s.pedir("avisos") }, async { s.pedir("jornada/hoy") }).awaitAll()
        }
        assertTrue(resultados.all { it is Resultado.Exito })
        val conViejo = (s.autorizaciones("jornada/hoy") + s.autorizaciones("avisos")).count { it == "Bearer T1" }
        assertEquals(3, conViejo, "las tres salieron con el token viejo (simultáneas)")
        assertEquals(1, s.cuerpos("auth/renovar").size, "la rotación es estricta: una renovación a la vez")
        assertEquals("R2", s.almacen.leer(ClavesSesion.RENOVACION))
    }

    @Test
    fun sesionVencidaAlRenovarVuelveAEntrar() = runTest {
        val s = ServidorFalso()
        activa(s)
        s.protegida("jornada/hoy") { "T2" }
        s.rutas["auth/renovar"] = { falla(HttpStatusCode.Unauthorized, "SESION_VENCIDA", "Tu sesión terminó. Inicia sesión de nuevo.") }

        assertIs<Resultado.Fallo>(s.pedir("jornada/hoy"))
        val e = assertIs<EstadoControl.SinSesion>(s.sesion.estado.value)
        assertEquals("Tu sesión terminó. Inicia sesión de nuevo.", e.aviso)
        assertNull(s.tokens.token)
        assertNull(s.almacen.leer(ClavesSesion.RENOVACION))
        assertNull(s.almacen.leer(ClavesSesion.PERFIL))
    }

    @Test
    fun empresaSuspendidaAlRenovarCierraConSuAviso() = runTest {
        val s = ServidorFalso()
        activa(s)
        s.protegida("jornada/hoy") { "T2" }
        s.rutas["auth/renovar"] = { falla(HttpStatusCode.Forbidden, "EMPRESA_SUSPENDIDA", "Tu empresa está suspendida.") }

        s.pedir("jornada/hoy")
        assertEquals("Tu empresa está suspendida.", assertIs<EstadoControl.SinSesion>(s.sesion.estado.value).aviso)
    }

    @Test
    fun sinRedAlRenovarNoCierraLaSesion() = runTest {
        val s = ServidorFalso()
        activa(s)
        s.protegida("jornada/hoy") { "T2" }
        s.rutas["auth/renovar"] = { throw kotlinx.io.IOException("sin red") }

        val r = s.pedir("jornada/hoy") as Resultado.Fallo
        s.sesion.manejarVencida(r.error) // lo que hace cada ViewModel con el 401
        assertIs<EstadoControl.Activa>(s.sesion.estado.value)
        assertEquals("R1", s.almacen.leer(ClavesSesion.RENOVACION), "se reintentará después")
    }

    @Test
    fun renuevaAntesDeQueVenzaElToken() = runTest {
        val s = ServidorFalso()
        activa(s)
        val ahoraSeg = s.ahoraMs / 1000
        s.tokens.iniciar(jwt(ahoraSeg + 60)) // le queda 1 minuto
        s.protegida("jornada/hoy") { "T2" }
        s.rutas["auth/renovar"] = { json(renovado("T2", "R2")) }

        assertIs<Resultado.Exito<JsonObject>>(s.pedir("jornada/hoy"))
        assertEquals(listOf("Bearer T2"), s.autorizaciones("jornada/hoy"), "ya sale con el token nuevo")

        // Con tiempo de sobra no renueva.
        s.tokens.iniciar(jwt(ahoraSeg + 3_600))
        s.protegida("avisos") { s.tokens.token!! }
        s.pedir("avisos")
        assertEquals(1, s.cuerpos("auth/renovar").size)
    }

    @Test
    fun abrirLaAppDiasDespuesRenuevaSinPedirContrasena() = runTest {
        val s = ServidorFalso()
        s.tokens.iniciar(jwt(s.ahoraMs / 1000 - 3 * 86_400)) // venció hace 3 días
        s.almacen.guardar(ClavesSesion.RENOVACION, "R1")
        s.rutas["auth/renovar"] = { json(renovado("T2", "R2")) }
        s.rutas["auth/yo"] = { req ->
            if (req.headers["Authorization"] == "Bearer T2") json("""{"usuario":$usuario,"empresa":$empresa}""")
            else falla(HttpStatusCode.Unauthorized, "SESION_VENCIDA", "Tu sesión terminó.")
        }

        s.sesion.restaurar()
        assertEquals("Ana Pérez", assertIs<EstadoControl.Activa>(s.sesion.estado.value).perfil.usuario.nombre)
        assertEquals(1, s.cuerpos("auth/renovar").size)
    }

    @Test
    fun cerrarSesionAvisaAlServidorYBorraLoLocal() = runTest {
        val s = ServidorFalso(segundoPlano = this)
        activa(s)
        s.rutas["auth/salir"] = { json("""{"ok":true}""") }

        s.sesion.cerrarSesion()
        assertIs<EstadoControl.SinSesion>(s.sesion.estado.value)
        assertNull(s.tokens.token)
        assertNull(s.almacen.leer(ClavesSesion.RENOVACION))
        testScheduler.advanceUntilIdle()
        assertEquals("""{"refresh_token":"R1"}""", s.cuerpos("auth/salir").single())
        assertNull(s.autorizaciones("auth/salir").single())
    }

    @Test
    fun siSalirFallaNoDetieneANadie() = runTest {
        val s = ServidorFalso(segundoPlano = this)
        activa(s)
        s.rutas["auth/salir"] = { throw kotlinx.io.IOException("sin red") }
        s.sesion.cerrarSesion()
        testScheduler.advanceUntilIdle()
        assertIs<EstadoControl.SinSesion>(s.sesion.estado.value)
        assertFalse(s.renovacion.puedeRenovar)
    }

    @Test
    fun venceEnMsLeeElExpDelJwt() {
        assertEquals(1_800_000_000_000, RenovacionSesion.venceEnMs(jwt(1_800_000_000)))
        assertNull(RenovacionSesion.venceEnMs("T1"))
        assertNull(RenovacionSesion.venceEnMs("a.%%%.c"))
    }
}
