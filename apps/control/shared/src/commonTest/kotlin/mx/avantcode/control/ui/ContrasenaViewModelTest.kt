package mx.avantcode.control.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.avantcode.control.sesion.TEXTO_CONTRASENA_CAMBIADA
import mx.avantcode.control.sesion.TEXTO_CONTRASENA_CREADA
import mx.avantcode.control.sesion.subtituloContrasena
import mx.avantcode.control.sesion.tituloContrasena
import com.russhwolf.settings.MapSettings
import mx.avantcode.core.storage.Preferencias
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ContrasenaViewModelTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private val empresa = """{"id":1,"nombre":"Empresa Demo","estado":"activa","plan":"base","prueba_vence":null,"marca_color":"#D4FF3F","marca_logo":null}"""
    private fun usuario(conContrasena: Boolean) =
        """{"id":7,"nombre":"Ana Pérez","correo":"ana@ejemplo.mx","rol":"empleado","puesto":null,"registra_jornada":true,"numero_empleado":"0007","debe_cambiar_contrasena":false,"dos_pasos_activo":false,"con_contrasena":$conContrasena}"""

    /** Sesión activa de una persona con o sin contraseña de Control; el cambio responde con un token nuevo. */
    private suspend fun conSesion(conContrasena: Boolean): ServidorFalso {
        val u = usuario(conContrasena)
        val s = ServidorFalso(
            "POST auth/entrar" to { json("""{"token":"T1","usuario":$u,"empresa":$empresa}""") },
            "POST cuenta/contrasena" to { json("""{"token":"T2","usuario":${u.replace("\"con_contrasena\":false", "\"con_contrasena\":true")},"empresa":$empresa}""") },
        )
        s.sesion.entrar("ana@ejemplo.mx", "Vieja1234")
        return s
    }

    private fun ContrasenaViewModel.llenar(actual: String?) {
        actual?.let(::cambiarActual)
        cambiarNueva("Tlacuache7Verde")
        cambiarConfirmar("Tlacuache7Verde")
    }

    @Test
    fun cambiarlaDejaElAvisoDeLaWeb() = runTest {
        val vm = ContrasenaViewModel(conSesion(conContrasena = true).sesion)
        assertTrue(vm.ui.value.pideActual)
        assertNull(vm.ui.value.aviso)
        vm.llenar("Vieja1234")
        vm.guardar()
        assertTrue(vm.ui.value.guardada)
        assertEquals(TEXTO_CONTRASENA_CAMBIADA, vm.ui.value.aviso)
    }

    @Test
    fun crearlaSinTenerUnaDejaOtroAviso() = runTest {
        val s = conSesion(conContrasena = false)
        val vm = ContrasenaViewModel(s.sesion)
        assertFalse(vm.ui.value.pideActual)
        vm.llenar(actual = null)
        vm.guardar()
        assertEquals("""{"nueva":"Tlacuache7Verde","cliente":"app"}""", s.cuerpos("cuenta/contrasena").single())
        assertEquals(TEXTO_CONTRASENA_CREADA, vm.ui.value.aviso)
    }

    @Test
    fun tituloYSubtituloComoLaWeb() {
        assertEquals("Cambiar contraseña", tituloContrasena(primerAcceso = false, pideActual = true))
        assertEquals("Crear contraseña", tituloContrasena(primerAcceso = false, pideActual = false))
        assertEquals("Crea tu contraseña", tituloContrasena(primerAcceso = true, pideActual = false))
        assertTrue(subtituloContrasena(primerAcceso = false, pideActual = false).startsWith("Entras desde Mi AvantCode"))
    }

    @Test
    fun perfilMuestraElAvisoHastaDescartarloOCerrarSesion() = runTest {
        val s = conSesion(conContrasena = true)
        val perfil = PerfilViewModel(s.sesion, Preferencias(MapSettings()))
        perfil.mostrarAviso(TEXTO_CONTRASENA_CAMBIADA)
        assertEquals(TEXTO_CONTRASENA_CAMBIADA, perfil.aviso.value)
        perfil.descartarAviso()
        assertNull(perfil.aviso.value)
        perfil.mostrarAviso(TEXTO_CONTRASENA_CAMBIADA)
        s.sesion.cerrarSesion()
        assertNull(perfil.aviso.value)
    }
}
