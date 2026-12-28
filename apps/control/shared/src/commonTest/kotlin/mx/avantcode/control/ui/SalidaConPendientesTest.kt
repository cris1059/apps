package mx.avantcode.control.ui

import com.russhwolf.settings.MapSettings
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.IOException
import mx.avantcode.control.jornada.ColaMarcajes
import mx.avantcode.control.jornada.JornadaApi
import mx.avantcode.control.jornada.MarcajePendiente
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.textoSalidaConPendientes
import mx.avantcode.control.red.RedFija
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.core.storage.Preferencias
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** «Cerrar sesión» siempre pregunta (E7); con marcajes sin enviar primero intenta enviarlos y, si quedan, lo dice. */
@OptIn(ExperimentalCoroutinesApi::class)
class SalidaConPendientesTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private val usuario = """{"id":7,"nombre":"Ana Pérez","correo":"ana@ejemplo.mx","rol":"empleado","registra_jornada":true}"""
    private val empresa = """{"id":1,"nombre":"Empresa Demo","estado":"activa"}"""
    private val aceptado =
        """{"marcaje":{"id":9,"tipo":"entrada","hora":"2026-12-06T15:00:00.000Z","hora_local":"09:00","fecha_local":"2026-12-06",
        "estado":"revision","metodo":"app","origen":"sin_conexion"},"ubicacion":{"estado":"validado"},"mensaje":"Entrada registrada sin conexión.","siguientes":[]}"""

    private fun pendiente(n: Int, usuario: Int = 7) = MarcajePendiente(
        idCliente = "00000000-0000-4000-8000-00000000000$n",
        idUsuario = usuario,
        tipo = if (n == 1) TipoMarcaje.ENTRADA else TipoMarcaje.SALIDA,
        latitud = 19.43,
        longitud = -99.13,
        horaDispositivo = "2026-12-06T15:0$n:00Z",
        horaLocal = "09:0$n",
        fechaLocal = "2026-12-06",
    )

    private class Armado(val s: ServidorFalso, val vm: PerfilViewModel, val cola: ColaMarcajes, val red: RedFija)

    private suspend fun armar(pendientes: Int, hayRed: Boolean = true, marcar: Ruta): Armado {
        val s = ServidorFalso("auth/yo" to { json("""{"usuario":$usuario,"empresa":$empresa}""") }, "jornada/marcar" to marcar)
        s.sesion.restaurar()
        assertIs<EstadoControl.Activa>(s.sesion.estado.value)
        val cola = ColaMarcajes(JornadaApi(s.cliente), s.almacen, ahoraMs = { 1_796_569_200_000 })
        (1..pendientes).forEach { cola.agregar(pendiente(it)) }
        val red = RedFija(hayRed)
        return Armado(s, PerfilViewModel(s.sesion, Preferencias(MapSettings()), cola, red), cola, red)
    }

    private val sinRed: Ruta = { throw IOException("sin red") }
    private val acepta: Ruta = { json(aceptado, HttpStatusCode.Created) }

    @Test
    fun sinPendientesPreguntaConLaConfirmacionSimple() = runTest {
        val a = armar(pendientes = 0, marcar = sinRed)
        a.vm.pedirCerrarSesion()
        val c = assertNotNull(a.vm.confirmacionSalida.value, "E7: siempre se pregunta")
        assertEquals("¿Cerrar sesión?", c.titulo)
        assertEquals("Para volver a entrar necesitarás tu correo y tu contraseña.", c.texto)
        assertEquals("Cerrar sesión", c.confirmar)
        assertEquals("Cancelar", c.cancelar)
        assertIs<EstadoControl.Activa>(a.s.sesion.estado.value, "no sale hasta confirmar")
        assertEquals(0, a.s.cuerpos("jornada/marcar").size)
        a.vm.confirmarSalida()
        assertIs<EstadoControl.SinSesion>(a.s.sesion.estado.value)
    }

    @Test
    fun sinPendientesCancelarSeQuedaConLaSesion() = runTest {
        val a = armar(pendientes = 0, marcar = sinRed)
        a.vm.pedirCerrarSesion()
        a.vm.cancelarSalida()
        assertNull(a.vm.confirmacionSalida.value)
        assertIs<EstadoControl.Activa>(a.s.sesion.estado.value)
    }

    @Test
    fun conPendientesSinRedPreguntaYNoIntentaEnviar() = runTest {
        val a = armar(pendientes = 2, hayRed = false, marcar = sinRed)
        a.vm.pedirCerrarSesion()
        val c = assertNotNull(a.vm.confirmacionSalida.value)
        assertEquals("Marcajes sin enviar", c.titulo)
        assertEquals("Tienes 2 marcajes sin enviar. Si cierras sesión ahora, podrían no registrarse.", c.texto)
        assertEquals("Cerrar sesión de todos modos", c.confirmar)
        assertEquals("Cancelar", c.cancelar)
        assertIs<EstadoControl.Activa>(a.s.sesion.estado.value)
        assertEquals(0, a.s.cuerpos("jornada/marcar").size, "sin red ni se intenta")
        assertFalse(a.vm.comprobandoSalida.value)
    }

    @Test
    fun cancelarSeQuedaConLaSesionYLaCola() = runTest {
        val a = armar(pendientes = 2, hayRed = false, marcar = sinRed)
        a.vm.pedirCerrarSesion()
        a.vm.cancelarSalida()
        assertNull(a.vm.confirmacionSalida.value)
        assertIs<EstadoControl.Activa>(a.s.sesion.estado.value)
        assertEquals(2, a.cola.de(7).size)
    }

    @Test
    fun confirmarCierraLaSesion() = runTest {
        val a = armar(pendientes = 2, hayRed = false, marcar = sinRed)
        a.vm.pedirCerrarSesion()
        a.vm.confirmarSalida()
        assertNull(a.vm.confirmacionSalida.value)
        assertIs<EstadoControl.SinSesion>(a.s.sesion.estado.value)
    }

    @Test
    fun conRedEnviaLaColaYSiSeVaciaPreguntaLoSimple() = runTest {
        val a = armar(pendientes = 2, marcar = acepta)
        a.vm.pedirCerrarSesion()
        assertEquals(2, a.s.cuerpos("jornada/marcar").size)
        assertEquals(0, a.cola.de(7).size)
        val c = assertNotNull(a.vm.confirmacionSalida.value)
        assertEquals(0, c.pendientes)
        assertEquals("¿Cerrar sesión?", c.titulo)
        assertIs<EstadoControl.Activa>(a.s.sesion.estado.value)
    }

    @Test
    fun conRedPeroSinSenalRealPreguntaConLoQueQueda() = runTest {
        val a = armar(pendientes = 1, marcar = sinRed)
        a.vm.pedirCerrarSesion()
        assertEquals(1, a.s.cuerpos("jornada/marcar").size, "lo intentó antes de preguntar")
        val c = assertNotNull(a.vm.confirmacionSalida.value)
        assertEquals("Tienes 1 marcaje sin enviar. Si cierras sesión ahora, podría no registrarse.", c.texto)
        assertIs<EstadoControl.Activa>(a.s.sesion.estado.value)
    }

    @Test
    fun soloCuentanLosPendientesDeEstaPersona() = runTest {
        val a = armar(pendientes = 0, hayRed = false, marcar = sinRed)
        a.cola.agregar(pendiente(2, usuario = 99))
        a.vm.pedirCerrarSesion()
        assertEquals(0, assertNotNull(a.vm.confirmacionSalida.value).pendientes)
        assertIs<EstadoControl.Activa>(a.s.sesion.estado.value)
    }

    @Test
    fun elPluralSeAjusta() {
        assertEquals("Tienes 1 marcaje sin enviar. Si cierras sesión ahora, podría no registrarse.", textoSalidaConPendientes(1))
        assertEquals("Tienes 3 marcajes sin enviar. Si cierras sesión ahora, podrían no registrarse.", textoSalidaConPendientes(3))
    }
}
