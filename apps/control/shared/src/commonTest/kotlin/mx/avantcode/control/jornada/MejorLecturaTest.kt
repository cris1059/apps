package mx.avantcode.control.jornada

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MejorLecturaTest {
    private fun l(precision: Double) = LecturaUbicacion(19.4, -99.1, precision)

    @Test
    fun terminaEnCuantoLlegaAlObjetivo() = runTest {
        val c = Channel<LecturaUbicacion>(Channel.UNLIMITED)
        launch { c.send(l(80.0)); delay(500); c.send(l(25.0)); delay(500); c.send(l(5.0)) }
        assertEquals(25.0, mejorLectura(c, OpcionesUbicacion.NORMAL)?.precision)
        assertEquals(500, currentTime)
    }

    @Test
    fun sinObjetivoSeQuedaConLaMejorTrasLaEspera() = runTest {
        val c = Channel<LecturaUbicacion>(Channel.UNLIMITED)
        launch { c.send(l(300.0)); delay(1000); c.send(l(60.0)); delay(1000); c.send(l(90.0)) }
        assertEquals(60.0, mejorLectura(c, OpcionesUbicacion.NORMAL)?.precision)
        assertEquals(4000, currentTime) // 4 s después de la primera
    }

    @Test
    fun unaLecturaSimuladaMarcaElResultado() = runTest {
        val c = Channel<LecturaUbicacion>(Channel.UNLIMITED)
        launch { c.send(l(80.0).copy(simulada = true)); delay(500); c.send(l(25.0)) }
        val r = mejorLectura(c, OpcionesUbicacion.NORMAL)
        assertEquals(25.0, r?.precision)
        assertEquals(true, r?.simulada, "B3: si alguna vino de un GPS falso, se avisa")
    }

    @Test
    fun sinLecturasDevuelveNullAlMaximo() = runTest {
        val c = Channel<LecturaUbicacion>(Channel.UNLIMITED)
        assertNull(mejorLectura(c, OpcionesUbicacion.RAPIDA))
        assertEquals(8000, currentTime)
    }
}
