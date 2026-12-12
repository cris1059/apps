package mx.avantcode.control.config

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.avantcode.control.ui.ServidorFalso
import mx.avantcode.control.ui.falla
import mx.avantcode.control.ui.json
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppConfigTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    @Test
    fun comparaVersionesPorNumero() {
        assertTrue(necesitaActualizar("1.9.0", "1.10"))
        assertTrue(necesitaActualizar("0.1.0", "0.2.0"))
        assertFalse(necesitaActualizar("1.10.0", "1.9.9"))
        assertFalse(necesitaActualizar("1.2", "1.2.0"))
        assertFalse(necesitaActualizar("1.2.0-beta", "1.2.0"))
        assertFalse(necesitaActualizar("1.0.0", null))
        assertFalse(necesitaActualizar("1.0.0", "uno"), "un texto raro no deja fuera a nadie")
    }

    @Test
    fun pideActualizarSoloSiLaVersionEsMenor() = runTest {
        val s = ServidorFalso("GET app-config" to { json("""{"version_minima":{"ios":"2.0.0","android":"1.0.0"},"flags":{"x":true}}""") })
        val api = AppConfigApi(s.cliente)
        assertNull(RevisarVersion(api, "1.0.0", plataforma = "android")())
        assertEquals(true, RevisarVersion(api, "1.0.0", plataforma = "ios")()?.contains("versión nueva"))
    }

    /** Forma exacta de `routes/appConfig.js` (C6): por omisión "0.0.0" y `{}`; `mensaje` solo si hay. */
    @Test
    fun leeLaRespuestaRealDeAppConfig() = runTest {
        val s = ServidorFalso("GET app-config" to { json("""{"version_minima":{"ios":"0.0.0","android":"0.0.0"},"flags":{}}""") })
        val api = AppConfigApi(s.cliente)
        assertNull(RevisarVersion(api, "0.1.0", plataforma = "android")())
        assertEquals("https://control.prueba/api/app-config", s.urls("app-config").single().toString())

        s.rutas["GET app-config"] = {
            json("""{"version_minima":{"ios":"0.2.0","android":"0.2.0"},"flags":{"cola":true},"mensaje":"Actualiza para marcar sin señal."}""")
        }
        assertEquals("Actualiza para marcar sin señal.", RevisarVersion(api, "0.1.0", plataforma = "ios")())
    }

    @Test
    fun sinEndpointNoBloquea() = runTest {
        val s = ServidorFalso("GET app-config" to { falla(HttpStatusCode.NotFound, "NO_EXISTE", "No existe") })
        assertNull(RevisarVersion(AppConfigApi(s.cliente), "0.1.0", plataforma = "android")())
    }
}
