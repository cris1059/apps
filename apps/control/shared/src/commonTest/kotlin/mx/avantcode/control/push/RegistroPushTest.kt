package mx.avantcode.control.push

import com.russhwolf.settings.MapSettings
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.ui.RaizViewModel
import mx.avantcode.control.ui.ServidorFalso
import mx.avantcode.control.ui.json
import mx.avantcode.core.storage.Preferencias
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** C4: registro del token de notificaciones (`/api/dispositivos-push`). */
@OptIn(ExperimentalCoroutinesApi::class)
class RegistroPushTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private val usuario = """{"id":7,"nombre":"Ana Pérez","rol":"empleado"}"""
    private val empresa = """{"id":1,"nombre":"Empresa Demo","estado":"activa"}"""
    private val tokenFcm = "fcm:APA91bHPRgkF3JUikC4ENAHEeMrd41Zxv3hVZjC9KtT8OvPVGJ"

    private class TokenFijo(var valor: String?) : ProveedorTokenPush {
        override val plataforma = "android"
        override suspend fun token() = valor
    }

    @Test
    fun registraUnaVezPorPersonaYToken() = runTest {
        val s = ServidorFalso("POST dispositivos-push" to { json("""{"ok":true}""", HttpStatusCode.Created) })
        val proveedor = TokenFijo(tokenFcm)
        val push = RegistroPush(PushApi(s.cliente), proveedor, Preferencias(MapSettings()))

        push.registrar(7)
        push.registrar(7)
        assertEquals(listOf("""{"token":"$tokenFcm","plataforma":"android","app":"control"}"""), s.cuerpos("dispositivos-push"))
        assertEquals("Bearer T1", s.autorizaciones("dispositivos-push").single(), "con la sesión de la persona")
        assertEquals(tokenFcm, push.tokenRegistrado())

        push.registrar(8) // otra cuenta en el mismo celular: el servidor lo pasa a esta
        assertEquals(2, s.cuerpos("dispositivos-push").size)
    }

    @Test
    fun sinTokenNoHaceNada() = runTest {
        val s = ServidorFalso()
        val push = RegistroPush(PushApi(s.cliente), SinPush("ios"), Preferencias(MapSettings()))
        push.registrar(7)
        assertTrue(s.peticiones.isEmpty())
        assertNull(push.tokenRegistrado())
    }

    @Test
    fun alActivarseLaSesionSeRegistra() = runTest {
        val s = ServidorFalso(
            "auth/yo" to { json("""{"usuario":$usuario,"empresa":$empresa}""") },
            "POST dispositivos-push" to { json("""{"ok":true}""", HttpStatusCode.Created) },
        )
        val push = RegistroPush(PushApi(s.cliente), TokenFijo(tokenFcm), Preferencias(MapSettings()))
        RaizViewModel(s.sesion, Preferencias(MapSettings()), registroPush = push)
        assertIs<EstadoControl.Activa>(s.sesion.estado.value)
        assertEquals(1, s.cuerpos("dispositivos-push").size)
    }

    @Test
    fun alCerrarSesionSeBorraElToken() = runTest {
        // Con token de renovación: va en /auth/salir (sin Authorization, la sesión pudo vencer).
        val s = ServidorFalso(
            "auth/entrar" to { json("""{"token":"T1","refresh_token":"R1","usuario":$usuario,"empresa":$empresa}""") },
            "POST dispositivos-push" to { json("""{"ok":true}""", HttpStatusCode.Created) },
            "auth/salir" to { json("""{"ok":true}""") },
            segundoPlano = this,
        )
        val push = RegistroPush(PushApi(s.cliente), TokenFijo(tokenFcm), Preferencias(MapSettings()))
        val sesion = SesionControl(s.authApi, s.tokens, s.almacen, s.renovacion, push, segundoPlano = this)
        sesion.entrar("ana@ejemplo.mx", "secreta1")
        push.registrar(7)
        sesion.cerrarSesion()
        testScheduler.advanceUntilIdle()
        assertEquals("""{"refresh_token":"R1","token_push":"$tokenFcm"}""", s.cuerpos("auth/salir").single())
        assertNull(push.tokenRegistrado())
    }

    @Test
    fun sinRenovacionSeBorraConDelete() = runTest {
        val s = ServidorFalso(
            "auth/entrar" to { json("""{"token":"T7","usuario":$usuario,"empresa":$empresa}""") },
            "POST dispositivos-push" to { json("""{"ok":true}""", HttpStatusCode.Created) },
            "DELETE dispositivos-push" to { json("""{"ok":true}""") },
        )
        val push = RegistroPush(PushApi(s.cliente), TokenFijo(tokenFcm), Preferencias(MapSettings()))
        val sesion = SesionControl(s.authApi, s.tokens, s.almacen, s.renovacion, push, segundoPlano = this)
        sesion.entrar("ana@ejemplo.mx", "secreta1")
        push.registrar(7)
        sesion.cerrarSesion()
        testScheduler.advanceUntilIdle()
        val borrar = s.peticiones.single { it.method.value == "DELETE" }
        assertEquals("Bearer T7", borrar.headers["Authorization"])
        assertEquals("""{"token":"$tokenFcm"}""", s.cuerpos("dispositivos-push").last())
    }
}
