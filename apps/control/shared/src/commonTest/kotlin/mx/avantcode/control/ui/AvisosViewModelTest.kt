package mx.avantcode.control.ui

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.avantcode.control.avisos.AvisosApi
import mx.avantcode.control.avisos.DestinoAviso
import mx.avantcode.control.jornada.Tono
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AvisosViewModelTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    /** 2026-12-06 12:00 en CDMX. */
    private val ahora = 1_796_580_000_000L

    private val lista = """{"no_leidos":2,"avisos":[
        {"id":3,"tipo":"correccion_resuelta","titulo":"Corrección aprobada","texto":"Tu salida quedó a las 18:00.","enlace":"/panel/mis-registros","por_correo":false,"leido":false,"creado_en":"2026-12-06T17:55:00.000Z"},
        {"id":2,"tipo":"fuera_de_zona","titulo":"Marcaje fuera de zona","texto":"Persona 1 marcó a 800 m.","enlace":"/panel/ubicacion","por_correo":true,"leido":false,"creado_en":"2026-12-05T17:00:00.000Z"},
        {"id":1,"tipo":"salida_pendiente","titulo":"Salida pendiente","texto":"No has marcado tu salida.","enlace":null,"por_correo":false,"leido":true,"creado_en":"2026-11-20T17:00:00.000Z"}]}"""

    private val preferencias = """{"plan":"profesional","canales":{"sistema":true,"correo":true,"whatsapp":false},"tipos":[
        {"id":"salida_pendiente","titulo":"Salida pendiente","cuando":"30 min después","activo":true},
        {"id":"descanso_obligatorio","titulo":"Próximo descanso obligatorio","cuando":"7 días antes","activo":false}]}"""

    private val yo = { rol: String ->
        """{"usuario":{"id":1,"nombre":"Persona 1","rol":"$rol"},"empresa":{"id":1,"nombre":"Empresa 1","estado":"activa"}}"""
    }

    private suspend fun armar(s: ServidorFalso, rol: String = "empleado"): AvisosViewModel {
        s.rutas["auth/yo"] = { json(yo(rol)) }
        s.sesion.restaurar()
        return AvisosViewModel(AvisosApi(s.cliente), s.sesion, "https://control.prueba") { ahora }
    }

    @Test
    fun cargaLosAvisosConSuInsigniaYFechas() = runTest {
        val s = ServidorFalso("avisos" to { json(lista) })
        val vm = armar(s)
        val ui = vm.ui.value
        assertEquals(3, ui.avisos?.size)
        assertEquals("2", ui.insignia)
        assertFalse(ui.esAdministrador)
        assertNull(ui.preferencias)
        assertTrue(s.urls("avisos/preferencias").isEmpty())
        assertEquals("hace 5 min", vm.hace(ui.avisos!![0]))
        assertEquals("ayer", vm.hace(ui.avisos[1]))
        assertEquals("vie 20 nov", vm.hace(ui.avisos[2]))
    }

    @Test
    fun abrirUnAvisoLoMarcaLeidoYDiceADondeIr() = runTest {
        val s = ServidorFalso("avisos" to { json(lista) }, "POST avisos/leidos" to { json("""{"ok":true}""") })
        val vm = armar(s)
        val primero = vm.ui.value.avisos!![0]
        assertEquals(DestinoAviso.Registros, vm.destino(primero))
        assertEquals(DestinoAviso.Web("https://control.prueba/panel/ubicacion"), vm.destino(vm.ui.value.avisos!![1]))
        assertNull(vm.destino(vm.ui.value.avisos!![2]))
        vm.abrir(primero)
        assertEquals(1, vm.ui.value.noLeidos)
        assertTrue(vm.ui.value.avisos!![0].leido)
        assertEquals("""{"ids":[3]}""", s.cuerpos("avisos/leidos").single())
        // Uno ya leído no vuelve a llamar.
        vm.abrir(vm.ui.value.avisos!![2])
        assertEquals(1, s.cuerpos("avisos/leidos").size)
    }

    @Test
    fun marcarTodosRegresaSiFalla() = runTest {
        val s = ServidorFalso("avisos" to { json(lista) }, "POST avisos/leidos" to { falla(HttpStatusCode.InternalServerError, "ERROR", "Algo falló.") })
        val vm = armar(s)
        vm.marcarTodos()
        assertEquals("""{"todos":true}""", s.cuerpos("avisos/leidos").single())
        assertEquals(2, vm.ui.value.noLeidos)
        assertEquals(Tono.ERROR, vm.ui.value.aviso?.tono)
    }

    @Test
    fun quienAdministraVeYCambiaLasPreferencias() = runTest {
        val s = ServidorFalso(
            "avisos" to { json(lista) },
            "GET avisos/preferencias" to { json(preferencias) },
            "PUT avisos/preferencias" to { json(preferencias.replace(""""activo":false""", """"activo":true""").replace(""""plan":"profesional",""", "")) },
        )
        val vm = armar(s, rol = "administrador")
        assertTrue(vm.ui.value.esAdministrador)
        assertEquals(2, vm.ui.value.preferencias?.tipos?.size)
        assertTrue(vm.ui.value.preferencias!!.canales.correo)
        vm.cambiarPreferencia("descanso_obligatorio", true)
        assertEquals("""{"descanso_obligatorio":true}""", s.cuerpos("avisos/preferencias").last())
        assertTrue(vm.ui.value.preferencias!!.tipos.all { it.activo })
        assertEquals("profesional", vm.ui.value.preferencias?.plan)
        assertNull(vm.ui.value.guardando)
    }

    @Test
    fun siNoSeGuardaLaPreferenciaVuelveComoEstaba() = runTest {
        val s = ServidorFalso(
            "avisos" to { json(lista) },
            "GET avisos/preferencias" to { json(preferencias) },
            "PUT avisos/preferencias" to { falla(HttpStatusCode.Forbidden, "SIN_PERMISO", "Esta sección es para quien administra la empresa.") },
        )
        val vm = armar(s, rol = "dueno")
        vm.cambiarPreferencia("salida_pendiente", false)
        assertTrue(vm.ui.value.preferencias!!.tipos.first { it.id == "salida_pendiente" }.activo)
        assertEquals("Esta sección es para quien administra la empresa.", vm.ui.value.aviso?.texto)
    }

    @Test
    fun siFallaLaRecargaConAvisosMuestraElErrorEncimaYSeLimpia() = runTest {
        var fallar = false
        val s = ServidorFalso("avisos" to { if (fallar) falla(HttpStatusCode.InternalServerError, "ERROR", "Algo falló.") else json(lista) })
        val vm = armar(s)
        fallar = true
        vm.recargar()
        assertEquals(3, vm.ui.value.avisos?.size)
        assertNull(vm.ui.value.errorCarga)
        assertEquals("Algo falló.", vm.ui.value.errorRecarga)
        assertFalse(vm.ui.value.recargando)
        fallar = false
        vm.recargar()
        assertNull(vm.ui.value.errorRecarga)
    }

    @Test
    fun elErrorDeMarcarTodosSeLimpiaAlRecargar() = runTest {
        val s = ServidorFalso("avisos" to { json(lista) }, "POST avisos/leidos" to { falla(HttpStatusCode.InternalServerError, "ERROR", "Algo falló.") })
        val vm = armar(s)
        vm.marcarTodos()
        assertEquals(Tono.ERROR, vm.ui.value.aviso?.tono)
        vm.recargar()
        assertNull(vm.ui.value.aviso)
    }

    @Test
    fun laEtiquetaDeLaPestanaDiceLosNoLeidosUnaSolaVez() {
        assertEquals("Avisos", mx.avantcode.control.avisos.etiquetaPestanaAvisos(null))
        assertEquals("Avisos, 3 sin leer", mx.avantcode.control.avisos.etiquetaPestanaAvisos("3"))
    }
}
