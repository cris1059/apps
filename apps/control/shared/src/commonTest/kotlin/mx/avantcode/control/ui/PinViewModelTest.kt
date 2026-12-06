package mx.avantcode.control.ui

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PinViewModelTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    @Test
    fun reglasDelPin() {
        assertEquals("El PIN son 4 a 6 números.", errorDePin("123"))
        assertEquals("Elige un PIN menos obvio (no repetido ni seguido).", errorDePin("1111"))
        assertEquals("Elige un PIN menos obvio (no repetido ni seguido).", errorDePin("3456"))
        assertEquals("Elige un PIN menos obvio (no repetido ni seguido).", errorDePin("8765"))
        assertNull(errorDePin("2580"))
    }

    @Test
    fun soloAceptaNumerosYPideConfirmacion() = runTest {
        val s = ServidorFalso()
        val vm = PinViewModel(s.authApi, s.sesion)
        vm.cambiarPin("25a80999")
        assertEquals("258099", vm.ui.value.pin)
        vm.cambiarConfirmacion("258098")
        vm.cambiarContrasena("x")
        vm.guardar()
        assertEquals("Los PIN no coinciden.", vm.ui.value.error)
        assertTrue(s.peticiones.isEmpty())
    }

    @Test
    fun guardaYMuestraElNumeroDeEmpleado() = runTest {
        val s = ServidorFalso("POST cuenta/pin" to { json("""{"ok":true,"numero_empleado":"E-104"}""") })
        val vm = PinViewModel(s.authApi, s.sesion)
        vm.cambiarPin("2580"); vm.cambiarConfirmacion("2580"); vm.cambiarContrasena("Secreta123")
        vm.guardar()
        assertEquals("""{"pin":"2580","contrasena":"Secreta123"}""", s.cuerpos("cuenta/pin").single())
        assertEquals("E-104", vm.ui.value.listo)
        assertEquals("", vm.ui.value.pin)
    }

    @Test
    fun contrasenaIncorrectaLimpiaLaContrasena() = runTest {
        val s = ServidorFalso("POST cuenta/pin" to { falla(HttpStatusCode.BadRequest, "CONTRASENA", "Tu contraseña no es correcta.") })
        val vm = PinViewModel(s.authApi, s.sesion)
        vm.cambiarPin("2580"); vm.cambiarConfirmacion("2580"); vm.cambiarContrasena("mala")
        vm.guardar()
        assertEquals("Tu contraseña no es correcta.", vm.ui.value.error)
        assertEquals("", vm.ui.value.contrasena)
        assertEquals("2580", vm.ui.value.pin)
    }
}
