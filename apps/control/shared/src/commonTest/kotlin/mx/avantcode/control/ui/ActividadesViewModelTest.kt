package mx.avantcode.control.ui

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.avantcode.control.actividades.ActividadesApi
import mx.avantcode.control.actividades.EstadoActividad
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ActividadesViewModelTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private fun actividad(id: Int, estado: String, fecha: String? = null, vencida: Boolean = false) =
        """{"id":$id,"titulo":"Tarea $id","descripcion":null,"prioridad":"alta","estado":"$estado",
            "fecha_limite":${fecha?.let { "\"$it\"" } ?: "null"},"vencida":$vencida,"asignado":{"id":101,"nombre":"Empleado Uno","sucursal":"Matriz"},
            "creada_por":"Administrador Demo","creada_en":"2026-12-14T15:00:00.000Z","completada_en":null,"mia":true}"""

    private val lista = """{"vista":"mias","actividades":[
        ${actividad(1, "pendiente", "2026-12-14", vencida = true)},${actividad(2, "en_progreso")},
        ${actividad(3, "en_revision")},${actividad(4, "completada")},${actividad(5, "pendiente")}],"personas":[]}"""

    private fun vm(s: ServidorFalso) = ActividadesViewModel(ActividadesApi(s.cliente), s.sesion)

    @Test
    fun cargaLasMiasYArmaLaTarjeta() = runTest {
        val s = ServidorFalso("GET actividades" to { json(lista) })
        val ui = vm(s).ui.value
        assertEquals("mias", s.urls("actividades").single().parameters["vista"])
        assertTrue(ui.mostrarEnHoy)
        assertEquals(listOf(1, 2, 5), ui.enHoy.map { it.id }) // por hacer primero (con fecha antes), máximo 3; la en revisión queda fuera
        assertTrue(ui.hayMas)
        assertEquals(
            listOf(EstadoActividad.PENDIENTE, EstadoActividad.EN_PROGRESO, EstadoActividad.EN_REVISION, EstadoActividad.COMPLETADA),
            ui.grupos.map { it.estado },
        )
        assertEquals(listOf(1, 5), ui.grupos.first().actividades.map { it.id })
    }

    @Test
    fun sinActividadesLaTarjetaNoSeMuestra() = runTest {
        val s = ServidorFalso("GET actividades" to { json("""{"vista":"mias","actividades":[],"personas":[]}""") })
        assertFalse(vm(s).ui.value.mostrarEnHoy)
    }

    @Test
    fun empezarYEnviarARevision() = runTest {
        val s = ServidorFalso(
            "GET actividades" to { json(lista) },
            "PATCH actividades/1" to { json("""{"actividad":${actividad(1, "en_progreso")}}""") },
            "PATCH actividades/2" to { json("""{"actividad":${actividad(2, "en_revision")}}""") },
        )
        val vm = vm(s)
        vm.avanzar(1)
        assertEquals("""{"estado":"en_progreso"}""", s.cuerpos("actividades/1").single())
        assertEquals(EstadoActividad.EN_PROGRESO, vm.ui.value.actividades!!.first { it.id == 1 }.estadoActividad)
        vm.avanzar(2)
        assertEquals("""{"estado":"en_revision"}""", s.cuerpos("actividades/2").single())
        assertNull(vm.ui.value.cambiando)
        assertNull(vm.ui.value.error)
    }

    @Test
    fun enRevisionYaNoSeAvanzaDesdeLaApp() = runTest {
        val s = ServidorFalso("GET actividades" to { json(lista) })
        val vm = vm(s)
        vm.avanzar(3)
        assertEquals("Pásala a «En revisión»: quien te la asignó la da por completada.", vm.ui.value.error)
        assertTrue(s.cuerpos("actividades/3").isEmpty()) // no se pidió nada al servidor
    }

    @Test
    fun errorDelServidorAlAvanzarSeMuestraYRecarga() = runTest {
        val s = ServidorFalso(
            "GET actividades" to { json(lista) },
            "PATCH actividades/5" to { falla(HttpStatusCode.Forbidden, "SIN_PERMISO", "Esa actividad no es tuya.") },
        )
        val vm = vm(s)
        vm.avanzar(5)
        assertEquals("Esa actividad no es tuya.", vm.ui.value.error)
        assertNull(vm.ui.value.cambiando)
        assertEquals(2, s.urls("actividades").count { it.encodedPath.endsWith("/actividades") })
        vm.descartarError()
        assertNull(vm.ui.value.error)
    }

    @Test
    fun errorDeCargaSinDatosNoMuestraLaTarjeta() = runTest {
        val s = ServidorFalso("GET actividades" to { falla(HttpStatusCode.InternalServerError, "X", "Se cayó.") })
        val ui = vm(s).ui.value
        assertFalse(ui.mostrarEnHoy)
        assertNull(ui.error)
    }
}
