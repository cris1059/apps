package mx.avantcode.control.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import mx.avantcode.control.jornada.JornadaApi
import mx.avantcode.control.jornada.MAXIMO_DIAS_RANGO
import mx.avantcode.control.jornada.validarRango
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** C8: rango libre de fechas en Registros (hasta 62 días). */
@OptIn(ExperimentalCoroutinesApi::class)
class RangoRegistrosTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private val hoy = LocalDate(2026, 12, 15)

    private fun servidor() = ServidorFalso(
        "jornada/mis-registros" to { json("""{"desde":"x","hasta":"y","jornadas":[]}""") },
        "jornada/correcciones/mias" to { json("""{"correcciones":[]}""") },
    )

    private fun armar(s: ServidorFalso) = RegistrosViewModel(JornadaApi(s.cliente), s.sesion) { hoy }

    @Test
    fun validaElRango() {
        assertNull(validarRango("2026-10-15", "2026-12-15", hoy)) // 62 días contando los dos
        assertNull(validarRango("2026-12-15", "2026-12-01", hoy)) // al revés también sirve
        assertEquals("Elige un rango de hasta 62 días (elegiste 63).", validarRango("2026-10-14", "2026-12-15", hoy))
        assertEquals("Elige fechas que ya pasaron.", validarRango("2026-12-10", "2026-12-16", hoy))
        assertEquals("Elige las dos fechas.", validarRango("", "2026-12-10", hoy))
        assertEquals(62, MAXIMO_DIAS_RANGO)
    }

    @Test
    fun aplicaUnRangoValidoYLoPide() = runTest {
        val s = servidor()
        val vm = armar(s)
        assertTrue(vm.elegirRango("2026-12-10", "2026-11-01"))
        val ui = vm.ui.value
        assertEquals("2026-11-01", ui.desde)
        assertEquals("2026-12-10", ui.hasta)
        assertTrue(ui.rangoLibre)
        assertFalse(ui.enHoy)
        val ultima = s.urls("jornada/mis-registros").last()
        assertEquals("2026-11-01", ultima.parameters["desde"])
        assertEquals("2026-12-10", ultima.parameters["hasta"])
        assertEquals("2026-12-15", vm.fechaMaximaRango)
    }

    @Test
    fun rangoDeMasDe62DiasNoSeAplica() = runTest {
        val s = servidor()
        val vm = armar(s)
        val antes = s.urls("jornada/mis-registros").size
        assertFalse(vm.elegirRango("2026-09-01", "2026-12-15"))
        val ui = vm.ui.value
        assertEquals("Elige un rango de hasta 62 días (elegiste 106).", ui.errorRango)
        assertEquals("2026-12-02", ui.desde) // sigue en los últimos 14 días
        assertEquals(antes, s.urls("jornada/mis-registros").size)
        vm.descartarErrorRango()
        assertNull(vm.ui.value.errorRango)
    }

    @Test
    fun volverALosUltimos14Dias() = runTest {
        val vm = armar(servidor())
        vm.elegirRango("2026-11-01", "2026-11-20")
        vm.volverAlPeriodo()
        val ui = vm.ui.value
        assertEquals("2026-12-02", ui.desde)
        assertEquals("2026-12-15", ui.hasta)
        assertFalse(ui.rangoLibre)
        assertTrue(ui.enHoy)
    }
}
