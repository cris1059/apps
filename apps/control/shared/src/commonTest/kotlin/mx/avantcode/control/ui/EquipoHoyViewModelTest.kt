package mx.avantcode.control.ui

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.avantcode.control.equipo.EquipoApi
import mx.avantcode.control.equipo.FiltroEquipo
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EquipoHoyViewModelTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private val equipo = """{"fecha":"2026-12-15",
        "resumen":{"personas":3,"trabajando":1,"descanso":0,"salieron":1,"sin_entrada":1,"retardos":1,"fuera_de_zona":1},
        "personas":[
          {"id":101,"nombre":"Empleado Uno","puesto":"Ventas","sucursal":"Matriz","modalidad":"sucursal","turno":{"nombre":"Matutino","entrada":"09:00","salida":"18:00"},
           "estado":"trabajando","entrada":"09:20","ultima":{"id":5,"tipo":"entrada","hora":"09:20","hora_local":"09:20","fecha_local":"2026-12-15","estado":"fuera_de_zona","metodo":"app"},
           "minutos":95,"retardo":20,"fuera_de_zona":true},
          {"id":104,"nombre":"Empleado Cuatro","sucursal":"Matriz","modalidad":"sucursal","turno":null,"estado":"salio","entrada":"08:00","minutos":480,"retardo":0,"fuera_de_zona":false},
          {"id":105,"nombre":"Administrador Demo","modalidad":"home_office","estado":"sin_entrada","minutos":0,"retardo":0,"fuera_de_zona":false}
        ]}"""

    private fun vm(s: ServidorFalso) = EquipoHoyViewModel(EquipoApi(s.cliente), s.sesion, urlPanel = "https://control.prueba/")

    @Test
    fun cargaYFiltra() = runTest {
        val s = ServidorFalso("GET jornada/equipo" to { json(equipo) })
        val vm = vm(s)
        val ui = vm.ui.value
        assertFalse(ui.cargando)
        assertEquals(3, ui.personas.size)
        assertEquals(1, ui.datos?.resumen?.trabajando)
        assertEquals(1, ui.datos?.resumen?.fueraDeZona)

        vm.elegirFiltro(FiltroEquipo.RETARDOS)
        assertEquals(listOf(101), vm.ui.value.personas.map { it.id })
        vm.elegirFiltro(FiltroEquipo.SALIERON)
        assertEquals(listOf(104), vm.ui.value.personas.map { it.id })
        vm.elegirFiltro(FiltroEquipo.FUERA)
        assertEquals(listOf(101), vm.ui.value.personas.map { it.id })
        vm.elegirFiltro(FiltroEquipo.DESCANSO)
        assertTrue(vm.ui.value.personas.isEmpty())
        assertFalse(vm.ui.value.sinPersonas)
        assertEquals("https://control.prueba/panel", vm.enlacePanel)
    }

    @Test
    fun equipoVacio() = runTest {
        val s = ServidorFalso("GET jornada/equipo" to { json("""{"fecha":"2026-12-15","resumen":{},"personas":[]}""") })
        assertTrue(vm(s).ui.value.sinPersonas)
    }

    @Test
    fun errorAlCargarYReintentar() = runTest {
        var falla = true
        val s = ServidorFalso(
            "GET jornada/equipo" to {
                if (falla) falla(HttpStatusCode.Forbidden, "SIN_PERMISO", "Esta sección es para quien administra la empresa.") else json(equipo)
            },
        )
        val vm = vm(s)
        assertEquals("Esta sección es para quien administra la empresa.", vm.ui.value.errorCarga)
        falla = false
        vm.reintentar()
        assertEquals(null, vm.ui.value.errorCarga)
        assertEquals(3, vm.ui.value.personas.size)
    }

    @Test
    fun errorDeRecargaConDatosNoBorraLaLista() = runTest {
        var falla = false
        val s = ServidorFalso("GET jornada/equipo" to { if (falla) falla(HttpStatusCode.InternalServerError, "X", "Se cayó.") else json(equipo) })
        val vm = vm(s)
        falla = true
        vm.cargar()
        assertEquals("Se cayó.", vm.ui.value.errorRecarga)
        assertEquals(3, vm.ui.value.personas.size)
    }
}
