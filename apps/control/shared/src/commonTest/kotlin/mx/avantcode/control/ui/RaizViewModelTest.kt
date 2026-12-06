package mx.avantcode.control.ui

import com.russhwolf.settings.MapSettings
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.avantcode.control.sesion.AuthApi
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.core.auth.AlmacenEnMemoria
import mx.avantcode.core.auth.AlmacenSesion
import mx.avantcode.core.network.ConfigRed
import mx.avantcode.core.network.crearClienteHttp
import mx.avantcode.core.storage.Preferencias
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RaizViewModelTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    /** Regresión (SP-03): cerrar sesión desde el bloqueo dejaba la huella activa y la siguiente entrada se bloqueaba. */
    @Test
    fun sinSesionApagaElDesbloqueoConHuella() = runTest {
        val motor = MockEngine(
            MockEngineConfig().apply {
                dispatcher = Dispatchers.Main
                addHandler {
                    respond("""{"error":"Tu sesión terminó.","codigo":"SESION_VENCIDA"}""", HttpStatusCode.Unauthorized, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            },
        )
        val almacen = AlmacenEnMemoria()
        val tokens = AlmacenSesion(almacen, "control.token").apply { iniciar("T1") }
        val sesion = SesionControl(AuthApi(crearClienteHttp(ConfigRed("https://x/api", "prueba"), tokens, motor = motor)), tokens, almacen)
        val preferencias = Preferencias(MapSettings()).apply { biometriaActiva = true }

        RaizViewModel(sesion, preferencias) // restaura → el servidor dice que la sesión venció
        assertIs<EstadoControl.SinSesion>(sesion.estado.value)
        assertFalse(preferencias.biometriaActiva)

        // También al cerrar sesión a mano.
        preferencias.biometriaActiva = true
        assertTrue(preferencias.biometriaActiva)
        sesion.cerrarSesion()
        assertFalse(preferencias.biometriaActiva)
    }
}
