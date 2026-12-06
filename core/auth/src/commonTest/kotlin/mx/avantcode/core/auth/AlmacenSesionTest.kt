package mx.avantcode.core.auth

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AlmacenSesionTest {
    @Test
    fun iniciarYCerrarSesion() = runTest {
        val almacen = AlmacenEnMemoria()
        val sesion = AlmacenSesion(almacen)
        sesion.estado.test {
            assertEquals(EstadoSesion.SinSesion, awaitItem())
            sesion.iniciar("t1")
            assertEquals(EstadoSesion.Activa("t1"), awaitItem())
            assertEquals("t1", sesion.tokenActual())
            sesion.cerrar()
            assertEquals(EstadoSesion.SinSesion, awaitItem())
        }
        assertNull(almacen.leer("token_sesion"))
    }

    @Test
    fun recuperaSesionGuardada() = runTest {
        val almacen = AlmacenEnMemoria().apply { guardar("token_sesion", "previo") }
        assertEquals("previo", AlmacenSesion(almacen).tokenActual())
    }
}
