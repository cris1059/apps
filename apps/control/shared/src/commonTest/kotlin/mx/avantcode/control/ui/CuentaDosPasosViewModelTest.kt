package mx.avantcode.control.ui

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.EstadoPermiso
import mx.avantcode.control.sesion.ayudaPermisoUbicacion
import mx.avantcode.control.sesion.estadoDosPasos
import mx.avantcode.control.sesion.muestraBannerUbicacion
import mx.avantcode.control.sesion.pideAjustes
import mx.avantcode.control.sesion.textoCodigosRespaldo
import mx.avantcode.control.sesion.textoPermiso
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CuentaDosPasosViewModelTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private val usuario = """{"id":7,"nombre":"Empleado Uno","correo":"empleado1@ejemplo.mx","rol":"empleado","dos_pasos_activo":false}"""
    private val empresa = """{"id":1,"nombre":"Empresa Demo","estado":"activa"}"""

    /** Sesión activa (entra con correo y contraseña) sobre el servidor simulado. */
    private suspend fun conSesion(vararg rutas: Pair<String, Ruta>): ServidorFalso {
        val s = ServidorFalso(
            "POST auth/entrar" to { json("""{"token":"T1","usuario":$usuario,"empresa":$empresa}""") },
            *rutas,
        )
        s.sesion.entrar("empleado1@ejemplo.mx", "x")
        return s
    }

    private fun ServidorFalso.dosPasosActivo() = (sesion.estado.value as EstadoControl.Activa).perfil.usuario.dosPasosActivo

    @Test
    fun activarMuestraElQrYLosCodigosYActualizaElPerfil() = runTest {
        val s = conSesion(
            "POST cuenta/dos-pasos/iniciar" to { json("""{"secreto":"ABCDEF234567","enlace":"otpauth://totp/AvantCode:empleado1?secret=ABCDEF234567"}""") },
            "POST cuenta/dos-pasos/confirmar" to { json("""{"ok":true,"codigos":["AAAA-1111","BBBB-2222"]}""") },
        )
        val vm = CuentaDosPasosViewModel(s.authApi, s.sesion)
        vm.empezarActivar()
        assertEquals(PasoDosPasos.ESCANEAR, vm.ui.value.paso)
        assertEquals("ABCDEF234567", vm.ui.value.secreto)
        assertTrue(vm.ui.value.enlace.startsWith("otpauth://"))

        vm.cambiarCodigo("12a34567")
        assertEquals("123456", vm.ui.value.codigo)
        vm.confirmar()
        assertEquals("""{"codigo":"123456"}""", s.cuerpos("dos-pasos/confirmar").single())
        assertEquals(PasoDosPasos.RESPALDO, vm.ui.value.paso)
        assertEquals(listOf("AAAA-1111", "BBBB-2222"), vm.ui.value.codigos)
        assertTrue(s.dosPasosActivo())

        vm.terminar()
        assertEquals(PasoDosPasos.LISTO, vm.ui.value.paso)
        assertTrue(vm.ui.value.codigos.isEmpty())
    }

    @Test
    fun codigoIncorrectoSeQuedaEnEscanearYLimpiaElCodigo() = runTest {
        val s = conSesion(
            "POST cuenta/dos-pasos/iniciar" to { json("""{"secreto":"S","enlace":"otpauth://x"}""") },
            "POST cuenta/dos-pasos/confirmar" to {
                falla(HttpStatusCode.BadRequest, "CODIGO_INCORRECTO", "El código no es correcto. Revisa que la hora de tu celular sea automática.")
            },
        )
        val vm = CuentaDosPasosViewModel(s.authApi, s.sesion)
        vm.empezarActivar()
        vm.cambiarCodigo("000000")
        vm.confirmar()
        assertEquals(PasoDosPasos.ESCANEAR, vm.ui.value.paso)
        assertEquals("El código no es correcto. Revisa que la hora de tu celular sea automática.", vm.ui.value.error)
        assertEquals("", vm.ui.value.codigo)
        assertFalse(s.dosPasosActivo())
    }

    @Test
    fun noConfirmaSinSeisDigitos() = runTest {
        val s = conSesion("POST cuenta/dos-pasos/iniciar" to { json("""{"secreto":"S","enlace":"otpauth://x"}""") })
        val vm = CuentaDosPasosViewModel(s.authApi, s.sesion)
        vm.empezarActivar()
        vm.cambiarCodigo("123")
        vm.confirmar()
        assertTrue(s.cuerpos("dos-pasos/confirmar").isEmpty())
    }

    @Test
    fun yaActivaAlIniciarMuestraElError() = runTest {
        val s = conSesion(
            "POST cuenta/dos-pasos/iniciar" to { falla(HttpStatusCode.BadRequest, "YA_ACTIVA", "Ya tienes activa la verificación en dos pasos.") },
        )
        val vm = CuentaDosPasosViewModel(s.authApi, s.sesion)
        vm.empezarActivar()
        assertEquals(PasoDosPasos.ERROR, vm.ui.value.paso)
        assertEquals("Ya tienes activa la verificación en dos pasos.", vm.ui.value.error)
    }

    @Test
    fun desactivarConContrasenaYCodigo() = runTest {
        val s = conSesion(
            "POST cuenta/dos-pasos/iniciar" to { json("""{"secreto":"S","enlace":"otpauth://x"}""") },
            "POST cuenta/dos-pasos/confirmar" to { json("""{"ok":true,"codigos":[]}""") },
            "POST cuenta/dos-pasos/desactivar" to { json("""{"ok":true}""") },
        )
        s.sesion.marcarDosPasos(true)
        val vm = CuentaDosPasosViewModel(s.authApi, s.sesion)
        vm.empezarDesactivar()
        assertEquals(PasoDosPasos.DESACTIVAR, vm.ui.value.paso)
        assertTrue(vm.ui.value.pideContrasena)
        vm.cambiarCodigo("654321")
        assertFalse(vm.ui.value.puedeDesactivar)
        vm.cambiarContrasena("Secreta123")
        vm.desactivar()
        assertEquals("""{"contrasena":"Secreta123","codigo":"654321"}""", s.cuerpos("dos-pasos/desactivar").single())
        assertEquals(PasoDosPasos.LISTO, vm.ui.value.paso)
        assertFalse(s.dosPasosActivo())
    }

    @Test
    fun contrasenaIncorrectaAlDesactivarLimpiaLosCampos() = runTest {
        val s = conSesion(
            "POST cuenta/dos-pasos/desactivar" to { falla(HttpStatusCode.BadRequest, "DATOS_INCORRECTOS", "La contraseña o el código no son correctos.") },
        )
        s.sesion.marcarDosPasos(true)
        val vm = CuentaDosPasosViewModel(s.authApi, s.sesion)
        vm.empezarDesactivar()
        vm.cambiarContrasena("mala")
        vm.cambiarCodigo("111222")
        vm.desactivar()
        assertEquals(PasoDosPasos.DESACTIVAR, vm.ui.value.paso)
        assertEquals("La contraseña o el código no son correctos.", vm.ui.value.error)
        assertEquals("", vm.ui.value.contrasena)
        assertEquals("", vm.ui.value.codigo)
        assertTrue(s.dosPasosActivo())
    }

    @Test
    fun textosDeSeguridadYPermisos() {
        assertEquals("Activada", estadoDosPasos(true))
        assertEquals("Desactivada", estadoDosPasos(false))
        assertEquals("A\nB", textoCodigosRespaldo(listOf("A", "B")))
        assertEquals("Solo aproximada", textoPermiso(EstadoPermiso.APROXIMADO))
        assertTrue(pideAjustes(EstadoPermiso.NEGADO))
        assertTrue(pideAjustes(EstadoPermiso.APROXIMADO))
        assertFalse(pideAjustes(EstadoPermiso.PERMITIDO))
        assertFalse(pideAjustes(EstadoPermiso.SIN_PREGUNTAR))
        assertNull(ayudaPermisoUbicacion(EstadoPermiso.PERMITIDO))
    }

    @Test
    fun elBannerDeHoySoloSaleConLaUbicacionNegada() {
        // E6: negada bloquea marcar; sin preguntar se pide al marcar y la aproximada sí deja marcar.
        assertTrue(muestraBannerUbicacion(EstadoPermiso.NEGADO))
        assertFalse(muestraBannerUbicacion(EstadoPermiso.SIN_PREGUNTAR))
        assertFalse(muestraBannerUbicacion(EstadoPermiso.APROXIMADO))
        assertFalse(muestraBannerUbicacion(EstadoPermiso.PERMITIDO))
    }
}
