package mx.avantcode.academy.hola

import app.cash.turbine.test
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.IOException
import mx.avantcode.core.common.Ambiente
import mx.avantcode.core.network.ConfigRed
import mx.avantcode.core.network.SaludApi
import mx.avantcode.core.network.crearClienteHttp
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class HolaViewModelTest {
    private val despachador = StandardTestDispatcher()

    @BeforeTest fun antes() = Dispatchers.setMain(despachador)
    @AfterTest fun despues() = Dispatchers.resetMain()

    private fun api(motor: MockEngine) = SaludApi(crearClienteHttp(ConfigRed("https://x.mx/api", "prueba"), motor = motor))

    @Test
    fun conectaConElServidor() = runTest(despachador) {
        val motor = MockEngine {
            respond("""{"ok":true,"servicio":"AvantCode Academy","fecha":"2026-12-04"}""", headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }
        HolaViewModel(api(motor), Ambiente.PROD).estado.test {
            assertEquals(HolaUiState.Cargando("PROD"), awaitItem())
            assertEquals(HolaUiState.Conectado("PROD", "AvantCode Academy", "2026-12-04"), awaitItem())
        }
    }

    @Test
    fun muestraErrorSinConexion() = runTest(despachador) {
        HolaViewModel(api(MockEngine { throw IOException() }), Ambiente.LOCAL).estado.test {
            assertIs<HolaUiState.Cargando>(awaitItem())
            assertEquals(HolaUiState.Error("LOCAL", "Sin conexión con el servidor"), awaitItem())
        }
    }
}
