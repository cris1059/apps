package mx.avantcode.control.ui

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.kiosco.KioscoApi
import mx.avantcode.control.kiosco.ModoKiosco
import mx.avantcode.core.auth.AlmacenEnMemoria
import mx.avantcode.core.network.EsquemaAutorizacion
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class KioscoViewModelTest {
    private val programador = TestCoroutineScheduler()

    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher(programador))
    @AfterTest fun despues() = Dispatchers.resetMain()

    /** 2026-12-06 12:00:00 en CDMX (18:00 UTC). El equipo va 5 s atrasado. */
    private val servidor = 1_796_580_000_000L
    private val estado = """{"kiosco":{"nombre":"Kiosco 1"},"sucursal":{"nombre":"Matriz","zona":"America/Mexico_City"},
        "empresa":{"nombre":"Empresa 1"},"ahora":"2026-12-06T18:00:00.000Z","qr":"7.59886305.abc_-XYZ","qr_cada_ms":30000}"""

    private class Kiosco(val s: ServidorFalso, val modo: ModoKiosco, val vm: KioscoViewModel)

    private fun kiosco(llave: String? = "LLAVE", vararg rutas: Pair<String, Ruta>): Kiosco {
        val s = ServidorFalso(*rutas)
        val almacen = AlmacenEnMemoria().apply { llave?.let { guardar(ModoKiosco.CLAVE, it) } }
        val modo = ModoKiosco(almacen)
        val api = KioscoApi(s.clienteCon(modo, EsquemaAutorizacion.Kiosco))
        return Kiosco(s, modo, KioscoViewModel(api, modo, "https://control.prueba", ahoraMs = { servidor - 5_000 }))
    }

    private fun HttpRequestData.autorizacion() = headers[HttpHeaders.Authorization]

    @Test
    fun activaConElCodigoYGuardaLaLlave() = runTest(programador) {
        val k = kiosco(
            llave = null,
            "POST kiosco/activar" to { json("""{"llave":"NUEVA","kiosco":{"nombre":"Kiosco 1","sucursal":"Matriz","empresa":"Empresa 1"}}""") },
            "GET kiosco/estado" to { json(estado) },
        )
        assertEquals(ModoKiosco.Estado.APAGADO, k.modo.estado.value)
        k.modo.empezarActivacion()
        k.vm.cambiarCodigo("abcd-2345")
        assertEquals("abcd-2345", k.vm.ui.value.codigo, "el campo conserva lo que se escribe")
        assertEquals("ABCD2345", k.vm.ui.value.codigoNormalizado)
        k.vm.activar()

        assertEquals(ModoKiosco.Estado.ACTIVO, k.modo.estado.value)
        assertTrue(k.s.cuerpos("kiosco/activar").single().contains("\"codigo\":\"ABCD2345\""))
        // Ya activo, pide el estado con la llave nueva y el esquema «Kiosco».
        assertEquals("Kiosco NUEVA", k.s.peticiones.last().autorizacion())
        assertEquals("Empresa 1 · Matriz · Kiosco 1", k.vm.ui.value.lugar)
    }

    @Test
    fun codigoVencidoMuestraElError() = runTest(programador) {
        val k = kiosco(llave = null, "POST kiosco/activar" to { falla(HttpStatusCode.BadRequest, "CODIGO", "Ese código no existe o ya venció.") })
        k.modo.empezarActivacion()
        k.vm.cambiarCodigo("ABCD2345")
        k.vm.activar()
        assertEquals(ModoKiosco.Estado.ACTIVANDO, k.modo.estado.value)
        assertEquals("Ese código no existe o ya venció.", k.vm.ui.value.mensaje?.texto)
        assertEquals(false, k.vm.ui.value.activando)
    }

    @Test
    fun horaDelServidorYQr() = runTest(programador) {
        val k = kiosco("LLAVE", "GET kiosco/estado" to { json(estado) })
        k.vm.cargarEstado()
        assertEquals(5_000, k.vm.ui.value.desfaseMs)
        assertEquals("12:00:00", k.vm.hora())
        assertEquals("https://control.prueba/panel/marcar?k=7.59886305.abc_-XYZ", k.vm.ui.value.qr)
    }

    @Test
    fun numeroPinElegirYMarcar() = runTest(programador) {
        val k = kiosco(
            "LLAVE",
            "POST kiosco/identificar" to { json("""{"persona":{"nombre":"Persona"},"siguientes":["inicio_descanso","salida"]}""") },
            "POST kiosco/marcar" to { json("""{"mensaje":"Salida registrada a las 18:02, Persona."}""", HttpStatusCode.Created) },
        )
        "105".forEach(k.vm::digito)
        k.vm.continuar()
        "2580".forEach(k.vm::digito)
        assertEquals("••••", k.vm.ui.value.pantalla)
        k.vm.entrar()
        assertEquals(PasoKiosco.ELEGIR, k.vm.ui.value.paso)
        assertEquals("Persona", k.vm.ui.value.persona)
        assertEquals(listOf(TipoMarcaje.INICIO_DESCANSO, TipoMarcaje.SALIDA), k.vm.ui.value.siguientes)

        k.vm.marcar(TipoMarcaje.SALIDA)
        assertTrue(k.s.cuerpos("kiosco/marcar").single().contains("\"tipo\":\"salida\""))
        assertEquals(PasoKiosco.LISTO, k.vm.ui.value.paso)
        assertEquals(Tono.OK, k.vm.ui.value.mensaje?.tono)
        assertEquals("", k.vm.ui.value.pin, "el PIN no se queda en memoria")
        assertEquals(1, k.vm.ui.value.marcajesConfirmados, "A3: el destello se anima cuando sube este contador")

        // 5 s después de marcar vuelve al inicio para la siguiente persona.
        advanceTimeBy(KioscoViewModel.LISTO_MS + 1)
        assertEquals(PasoKiosco.NUMERO, k.vm.ui.value.paso)
        assertEquals("", k.vm.ui.value.numero)
    }

    @Test
    fun pinEquivocadoLoBorraYSinActividadVuelveAlInicio() = runTest(programador) {
        val k = kiosco("LLAVE", "POST kiosco/identificar" to { falla(HttpStatusCode.Unauthorized, "PIN", "Revisa tu número de empleado y tu PIN.") })
        "105".forEach(k.vm::digito)
        k.vm.continuar()
        "1111".forEach(k.vm::digito)
        k.vm.entrar()
        assertEquals(PasoKiosco.PIN, k.vm.ui.value.paso)
        assertEquals("", k.vm.ui.value.pin)
        assertEquals("Revisa tu número de empleado y tu PIN.", k.vm.ui.value.mensaje?.texto)
        assertEquals(ModoKiosco.Estado.ACTIVO, k.modo.estado.value, "un PIN equivocado no desactiva el kiosco")

        advanceTimeBy(KioscoViewModel.INACTIVO_MS - 1_000)
        assertEquals(PasoKiosco.PIN, k.vm.ui.value.paso)
        advanceTimeBy(2_000)
        assertEquals(PasoKiosco.NUMERO, k.vm.ui.value.paso)
        assertEquals("", k.vm.ui.value.numero)
    }

    @Test
    fun kioscoDesactivadoPideCodigoNuevo() = runTest(programador) {
        val k = kiosco("LLAVE", "GET kiosco/estado" to { falla(HttpStatusCode.Unauthorized, "KIOSCO_INACTIVO", "Este kiosco ya no está activo.") })
        k.vm.cargarEstado()
        assertEquals(ModoKiosco.Estado.ACTIVANDO, k.modo.estado.value)
        assertNull(k.modo.run { kotlinx.coroutines.runBlocking { tokenActual() } })
        assertEquals("Este kiosco ya no está activo.", k.vm.ui.value.mensaje?.texto)
    }

    @Test
    fun salirDelModoBorraLaLlave() = runTest(programador) {
        val k = kiosco("LLAVE")
        k.vm.salirDelModo()
        assertEquals(ModoKiosco.Estado.APAGADO, k.modo.estado.value)
        assertNull(k.modo.tokenActual())
    }

    @Test
    fun laInactividadCancelaElEntrarEnCurso() = runTest(programador) {
        val k = kiosco("LLAVE", "POST kiosco/identificar" to { delay(60_000); json("""{"persona":{"nombre":"Persona"},"siguientes":["entrada"]}""") })
        "105".forEach(k.vm::digito)
        k.vm.continuar()
        "2580".forEach(k.vm::digito)
        k.vm.entrar()
        assertTrue(k.vm.ui.value.ocupado)

        // El servidor tarda más que la inactividad: se reinicia y la respuesta tardía no deja a nadie identificado.
        advanceTimeBy(KioscoViewModel.INACTIVO_MS + 1)
        assertEquals(PasoKiosco.NUMERO, k.vm.ui.value.paso)
        assertFalse(k.vm.ui.value.ocupado)
        advanceTimeBy(60_000)
        assertEquals(PasoKiosco.NUMERO, k.vm.ui.value.paso)
        assertNull(k.vm.ui.value.persona)
        assertEquals("", k.vm.ui.value.numero)
        assertEquals("", k.vm.ui.value.pin)
    }

    @Test
    fun cargarEstadoNoEncadenaConsultas() = runTest(programador) {
        val k = kiosco("LLAVE", "GET kiosco/estado" to { delay(10_000); json(estado) })
        k.vm.cargarEstado()
        k.vm.cargarEstado()
        k.vm.cargarEstado()
        advanceTimeBy(10_001)
        assertEquals(1, k.s.peticiones.count { it.url.encodedPath.endsWith("kiosco/estado") })
    }

    @Test
    fun elQrQueNoSeRenuevaSeOcultaYAvisa() = runTest(programador) {
        val k = kiosco("LLAVE", "GET kiosco/estado" to { json(estado) })
        k.vm.cargarEstado()
        assertTrue(k.vm.ui.value.qr != null)
        // Sin renovar durante dos ventanas (60 s) el QR ya no sirve.
        advanceTimeBy(59_000)
        assertTrue(k.vm.ui.value.qr != null)
        advanceTimeBy(2_000)
        assertNull(k.vm.ui.value.qr)
        assertTrue(k.vm.ui.value.qrCaducado)
        // Al volver la conexión reaparece.
        k.vm.cargarEstado()
        assertTrue(k.vm.ui.value.qr != null)
        assertFalse(k.vm.ui.value.qrCaducado)
    }

    @Test
    fun conLectorDePantallaLaInactividadDuraElDoble() = runTest(programador) {
        val k = kiosco("LLAVE")
        k.vm.lectorDePantalla(true)
        "105".forEach(k.vm::digito)
        advanceTimeBy(KioscoViewModel.INACTIVO_MS + 1)
        assertEquals("105", k.vm.ui.value.numero)
        advanceTimeBy(KioscoViewModel.INACTIVO_MS + 1)
        assertEquals("", k.vm.ui.value.numero)
    }
}
