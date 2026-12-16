package mx.avantcode.control.ui

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import mx.avantcode.control.equipo.Decision
import mx.avantcode.control.equipo.EquipoApi
import mx.avantcode.control.equipo.MOTIVO_OPCIONAL
import mx.avantcode.control.equipo.RECHAZAR_REGISTRO_TITULO
import mx.avantcode.control.equipo.VALIDAR_TITULO
import mx.avantcode.control.jornada.Tono
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PorResolverViewModelTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private val empresa = """{"id":1,"nombre":"Empresa Demo","estado":"activa"}"""
    private fun usuario(id: Int, rol: String) = """{"id":$id,"nombre":"Persona $id","correo":"p$id@ejemplo.mx","rol":"$rol"}"""

    private fun marcaje(id: Int, idUsuario: Int, persona: String, estado: String = "revision") =
        """{"id":$id,"id_usuario":$idUsuario,"tipo":"salida","hora":"2026-12-13T18:05:00.000Z","hora_local":"18:05","fecha_local":"2026-12-13",
           "estado":"$estado","metodo":"app","lugar":"Matriz","distancia":15,"origen":"sin_conexion","persona":"$persona"}"""

    private fun correccion(id: Int, idPersona: Int, nombre: String) =
        """{"id":$id,"tipo":"entrada","hora_propuesta":"2026-12-14T15:00:00.000Z","hora_local":"09:00","fecha_local":"2026-12-14",
           "motivo":"Olvidé marcar","estado":"pendiente","persona":{"id":$idPersona,"nombre":"$nombre"},"original":null}"""

    private suspend fun conSesion(idYo: Int = 105, rol: String = "administrador", vararg rutas: Pair<String, Ruta>): ServidorFalso {
        val s = ServidorFalso(
            "POST auth/entrar" to { json("""{"token":"T1","usuario":${usuario(idYo, rol)},"empresa":$empresa}""") },
            *rutas,
        )
        s.sesion.entrar("admin@ejemplo.mx", "x")
        return s
    }

    private fun vm(s: ServidorFalso) = PorResolverViewModel(EquipoApi(s.cliente), s.sesion) { LocalDate(2026, 12, 15) }

    @Test
    fun cargaRevisionesYCorreccionesConLaVentanaDe62Dias() = runTest {
        val s = conSesion(
            rutas = arrayOf(
                "GET jornada/registros" to { json("""{"desde":"2026-10-14","hasta":"2026-12-15","personas":[],"registros":[${marcaje(9, 101, "Empleado Uno")}]}""") },
                "GET jornada/correcciones" to { json("""{"correcciones":[${correccion(3, 101, "Empleado Uno")}]}""") },
            ),
        )
        val vm = vm(s)
        val ui = vm.ui.value
        assertEquals(listOf(9), ui.revisiones?.map { it.id })
        assertEquals("Empleado Uno", ui.revisiones?.single()?.persona)
        assertEquals(listOf(3), ui.correcciones?.map { it.id })
        assertEquals("Empleado Uno", ui.correcciones?.single()?.persona?.nombre)
        assertEquals(2, ui.total)
        assertEquals("2", ui.insignia)
        assertFalse(ui.cargando)
        val url = s.urls("jornada/registros").single()
        assertEquals("revision", url.parameters["estado"])
        assertEquals("2026-10-14", url.parameters["desde"])
        assertEquals("2026-12-15", url.parameters["hasta"])
        assertEquals("pendiente", s.urls("jornada/correcciones").single().parameters["estado"])
    }

    @Test
    fun listasVaciasNoTienenInsignia() = runTest {
        val s = conSesion(
            rutas = arrayOf(
                "GET jornada/registros" to { json("""{"desde":"a","hasta":"b","registros":[]}""") },
                "GET jornada/correcciones" to { json("""{"correcciones":[]}""") },
            ),
        )
        val ui = vm(s).ui.value
        assertTrue(ui.vacio)
        assertNull(ui.insignia)
        assertEquals(0, ui.total)
    }

    @Test
    fun sinPermisoMuestraElErrorDelServidor() = runTest {
        val s = conSesion(
            idYo = 101,
            rol = "empleado",
            rutas = arrayOf(
                "GET jornada/registros" to { falla(HttpStatusCode.Forbidden, "SIN_PERMISO", "Esta sección es para quien administra la empresa.") },
                "GET jornada/correcciones" to { falla(HttpStatusCode.Forbidden, "SIN_PERMISO", "Esta sección es para quien administra la empresa.") },
            ),
        )
        val ui = vm(s).ui.value
        assertEquals("Esta sección es para quien administra la empresa.", ui.errorCarga)
        assertFalse(ui.cargando)
    }

    @Test
    fun validarPideConfirmacionYQuitaElRegistro() = runTest {
        val s = conSesion(
            rutas = arrayOf(
                "GET jornada/registros" to { json("""{"desde":"a","hasta":"b","registros":[${marcaje(9, 101, "Empleado Uno")}]}""") },
                "GET jornada/correcciones" to { json("""{"correcciones":[]}""") },
                "POST jornada/marcajes/9/revisar" to { json("""{"ok":true}""") },
            ),
        )
        val vm = vm(s)
        vm.pedirRevision(vm.ui.value.revisiones!!.single(), Decision.VALIDAR)
        val c = assertNotNull(vm.ui.value.confirmacion)
        assertEquals(VALIDAR_TITULO, c.titulo)
        assertFalse(c.pideTexto)
        assertTrue(c.registro.startsWith("Empleado Uno · Salida"))
        vm.confirmar()
        assertEquals("""{"decision":"validar"}""", s.cuerpos("marcajes/9/revisar").single())
        assertNull(vm.ui.value.confirmacion)
        assertEquals(emptyList(), vm.ui.value.revisiones)
        assertEquals("Registro de Empleado Uno validado.", vm.ui.value.aviso?.texto)
        assertEquals(Tono.OK, vm.ui.value.aviso?.tono)
    }

    @Test
    fun rechazarRegistroMandaElMotivoRecortado() = runTest {
        val s = conSesion(
            rutas = arrayOf(
                "GET jornada/registros" to { json("""{"desde":"a","hasta":"b","registros":[${marcaje(9, 101, "Empleado Uno")}]}""") },
                "GET jornada/correcciones" to { json("""{"correcciones":[]}""") },
                "POST jornada/marcajes/9/revisar" to { json("""{"ok":true}""") },
            ),
        )
        val vm = vm(s)
        vm.pedirRevision(vm.ui.value.revisiones!!.single(), Decision.RECHAZAR)
        val c = assertNotNull(vm.ui.value.confirmacion)
        assertEquals(RECHAZAR_REGISTRO_TITULO, c.titulo)
        assertTrue(c.pideTexto)
        assertEquals(MOTIVO_OPCIONAL, c.etiquetaTexto)
        vm.cambiarTexto("  No coincide con la cámara.  ")
        assertEquals("  No coincide con la cámara.  ", vm.ui.value.confirmacion?.textoLibre)
        vm.confirmar()
        assertEquals("""{"decision":"rechazar","motivo":"No coincide con la cámara."}""", s.cuerpos("marcajes/9/revisar").single())
        assertEquals("Registro de Empleado Uno rechazado.", vm.ui.value.aviso?.texto)
    }

    @Test
    fun aprobarYRechazarCorreccion() = runTest {
        val s = conSesion(
            rutas = arrayOf(
                "GET jornada/registros" to { json("""{"desde":"a","hasta":"b","registros":[]}""") },
                "GET jornada/correcciones" to { json("""{"correcciones":[${correccion(3, 101, "Empleado Uno")},${correccion(4, 104, "Empleado Cuatro")}]}""") },
                "POST jornada/correcciones/3/resolver" to { json("""{"ok":true}""") },
                "POST jornada/correcciones/4/resolver" to { json("""{"ok":true}""") },
            ),
        )
        val vm = vm(s)
        val (c3, c4) = vm.ui.value.correcciones!!
        vm.pedirCorreccion(c3, Decision.APROBAR)
        vm.confirmar()
        assertEquals("""{"decision":"aprobar"}""", s.cuerpos("correcciones/3/resolver").single())
        assertEquals("Corrección de Empleado Uno aprobada.", vm.ui.value.aviso?.texto)
        vm.pedirCorreccion(c4, Decision.RECHAZAR)
        vm.cambiarTexto("Sí marcaste a tiempo")
        vm.confirmar()
        assertEquals("""{"decision":"rechazar","comentario":"Sí marcaste a tiempo"}""", s.cuerpos("correcciones/4/resolver").single())
        assertTrue(vm.ui.value.correcciones!!.isEmpty())
    }

    @Test
    fun loPropioNoSeResuelveSalvoElDueno() = runTest {
        val rutas = arrayOf<Pair<String, Ruta>>(
            "GET jornada/registros" to { json("""{"desde":"a","hasta":"b","registros":[${marcaje(9, 105, "Administrador Demo")}]}""") },
            "GET jornada/correcciones" to { json("""{"correcciones":[${correccion(3, 105, "Administrador Demo")}]}""") },
        )
        val admin = vm(conSesion(idYo = 105, rol = "administrador", rutas = rutas))
        assertFalse(admin.puedeResolver(admin.ui.value.revisiones!!.single()))
        assertFalse(admin.puedeResolverCorreccion(admin.ui.value.correcciones!!.single()))
        admin.pedirRevision(admin.ui.value.revisiones!!.single(), Decision.VALIDAR)
        assertNull(admin.ui.value.confirmacion)

        val dueno = vm(conSesion(idYo = 105, rol = "dueno", rutas = rutas))
        assertTrue(dueno.puedeResolver(dueno.ui.value.revisiones!!.single()))
        assertTrue(dueno.puedeResolverCorreccion(dueno.ui.value.correcciones!!.single()))
    }

    @Test
    fun yaResueltoPorOtraPersonaSeQuitaYRecarga() = runTest {
        var cargas = 0
        val s = conSesion(
            rutas = arrayOf(
                "GET jornada/registros" to {
                    cargas++
                    json("""{"desde":"a","hasta":"b","registros":[${if (cargas == 1) marcaje(9, 101, "Empleado Uno") else ""}]}""")
                },
                "GET jornada/correcciones" to { json("""{"correcciones":[]}""") },
                "POST jornada/marcajes/9/revisar" to { falla(HttpStatusCode.Conflict, "NO_EN_REVISION", "Ese registro ya no está en revisión.") },
            ),
        )
        val vm = vm(s)
        vm.pedirRevision(vm.ui.value.revisiones!!.single(), Decision.VALIDAR)
        vm.confirmar()
        assertNull(vm.ui.value.confirmacion)
        assertEquals(emptyList(), vm.ui.value.revisiones)
        assertEquals("Ese registro ya no está en revisión.", vm.ui.value.aviso?.texto)
        assertEquals(Tono.AVISO, vm.ui.value.aviso?.tono)
        assertEquals(2, cargas)
    }

    @Test
    fun otroErrorSeQuedaEnLaConfirmacion() = runTest {
        val s = conSesion(
            rutas = arrayOf(
                "GET jornada/registros" to { json("""{"desde":"a","hasta":"b","registros":[${marcaje(9, 101, "Empleado Uno")}]}""") },
                "GET jornada/correcciones" to { json("""{"correcciones":[]}""") },
                "POST jornada/marcajes/9/revisar" to { falla(HttpStatusCode.InternalServerError, "ERROR", "Algo falló.") },
            ),
        )
        val vm = vm(s)
        vm.pedirRevision(vm.ui.value.revisiones!!.single(), Decision.RECHAZAR)
        vm.confirmar()
        val c = assertNotNull(vm.ui.value.confirmacion)
        assertFalse(c.enviando)
        assertEquals("Algo falló.", c.error)
        assertEquals(1, vm.ui.value.revisiones!!.size)
        vm.cancelar()
        assertNull(vm.ui.value.confirmacion)
    }
}
