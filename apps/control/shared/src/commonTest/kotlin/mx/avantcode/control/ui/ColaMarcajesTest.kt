package mx.avantcode.control.ui

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.IOException
import mx.avantcode.control.jornada.BuzonEnlaces
import mx.avantcode.control.jornada.ColaMarcajes
import mx.avantcode.control.jornada.ESTADO_PENDIENTE
import mx.avantcode.control.jornada.JornadaApi
import mx.avantcode.control.jornada.LecturaUbicacion
import mx.avantcode.control.jornada.MarcajePendiente
import mx.avantcode.control.jornada.OpcionesUbicacion
import mx.avantcode.control.jornada.ProveedorUbicacion
import mx.avantcode.control.jornada.ResultadoUbicacion
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.textoEstadoMarcaje
import mx.avantcode.control.red.RedFija
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.core.storage.Preferencias
import com.russhwolf.settings.MapSettings
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** C2/C3 (decisión P7): marcajes sin conexión en una cola persistente; se envían en orden y quedan «en revisión». */
@OptIn(ExperimentalCoroutinesApi::class)
class ColaMarcajesTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private val usuario = """{"id":7,"nombre":"Ana Pérez","correo":"ana@ejemplo.mx","rol":"empleado","registra_jornada":true}"""
    private val empresa = """{"id":1,"nombre":"Empresa Demo","estado":"activa"}"""

    private fun hoy(siguientes: String = """["entrada"]""") =
        """{"ahora":"2026-12-06T15:00:00.000Z","fecha":"2026-12-06","zona":"America/Mexico_City","registra_jornada":true,
        "metodo_marcaje":"ambos","hay_kiosco":true,"acepto_ubicacion":true,"modalidad":"sucursal","siguientes":$siguientes,"marcajes":[],"hoy":[]}"""

    private fun marcado(tipo: String, estado: String = "revision", mensaje: String = "Entrada registrada sin conexión a las 09:00. Queda en revisión: tu administrador lo verá.") =
        """{"marcaje":{"id":9,"tipo":"$tipo","hora":"2026-12-06T15:00:00.000Z","hora_local":"09:00","fecha_local":"2026-12-06",
        "estado":"$estado","metodo":"app","origen":"sin_conexion","recibido":"2026-12-06T15:30:00.000Z","ubicacion_simulada":false,"id_cliente":"x"},
        "ubicacion":{"estado":"validado"},"mensaje":"$mensaje","siguientes":["inicio_descanso","salida"]}"""

    private class Gps(var simulada: Boolean = false) : ProveedorUbicacion {
        override suspend fun actual(opciones: OpcionesUbicacion) = ResultadoUbicacion.Lista(LecturaUbicacion(19.43, -99.13, 12.0, simulada))
    }

    private class Armado(val s: ServidorFalso, val vm: HoyViewModel, val cola: ColaMarcajes)

    private var ids = 0

    /** Hoy con sesión activa (Ana, id 7). [enLinea] decide si `/jornada/marcar` llega al servidor. */
    private suspend fun armar(gps: Gps = Gps(), marcar: Ruta? = null): Armado {
        val s = ServidorFalso(
            "auth/yo" to { json("""{"usuario":$usuario,"empresa":$empresa}""") },
            "jornada/hoy" to { json(hoy()) },
        )
        marcar?.let { s.rutas["jornada/marcar"] = it }
        s.sesion.restaurar()
        assertIs<EstadoControl.Activa>(s.sesion.estado.value)
        val cola = ColaMarcajes(JornadaApi(s.cliente), s.almacen, ahoraMs = { 1_796_569_200_000 })
        val vm = HoyViewModel(JornadaApi(s.cliente), s.sesion, gps, BuzonEnlaces(), { 1_796_569_200_000 }, cola) {
            "00000000-0000-4000-8000-00000000000${++ids}"
        }
        return Armado(s, vm, cola)
    }

    private val sinRed: Ruta = { throw IOException("sin red") }

    @Test
    fun sinRedSeGuardaEnLaColaYSeMuestraPendiente() = runTest {
        val a = armar(Gps(simulada = true), sinRed)
        a.vm.marcar(TipoMarcaje.ENTRADA)

        val ui = a.vm.ui.value
        assertEquals(Tono.AVISO, ui.aviso?.tono)
        assertTrue(ui.aviso!!.texto.startsWith("Sin conexión: tu registro (Entrada, 09:00)"), ui.aviso.texto)
        val pendiente = a.cola.de(7).single()
        assertEquals("00000000-0000-4000-8000-000000000001", pendiente.idCliente, "el mismo id del intento en línea")
        assertEquals("2026-12-06T15:00:00Z", pendiente.horaDispositivo)
        assertTrue(pendiente.simulada)
        // Se ve en Hoy como «Pendiente de enviar» y lo siguiente ya considera la cola.
        val primero = ui.registrosRecientesPrimero.first()
        assertEquals(ESTADO_PENDIENTE, primero.estado)
        assertEquals("Pendiente de enviar", textoEstadoMarcaje(primero.estado))
        assertEquals(listOf(TipoMarcaje.INICIO_DESCANSO, TipoMarcaje.SALIDA), ui.botones)
        assertTrue(ui.notaPendientes!!.startsWith("1 registro pendiente"))
        // Persistente: otra instancia (la app reabierta) la lee del almacén cifrado.
        assertEquals(listOf(pendiente), ColaMarcajes(JornadaApi(a.s.cliente), a.s.almacen).pendientes.value)
    }

    @Test
    fun alGuardarEnLaColaSeQuitaElErrorDeRecarga() = runTest {
        val a = armar(marcar = sinRed)
        a.s.rutas["jornada/hoy"] = sinRed
        a.vm.recargar()
        assertNotNull(a.vm.ui.value.errorRecarga, "sin red, la recarga muestra el error")

        a.vm.marcar(TipoMarcaje.ENTRADA)
        assertEquals(Tono.AVISO, a.vm.ui.value.aviso?.tono)
        assertNull(a.vm.ui.value.errorRecarga, "el aviso «quedó guardado» basta")
    }

    @Test
    fun alVolverLaRedSeEnvianEnOrdenConElMismoIdCliente() = runTest {
        val a = armar(marcar = sinRed)
        a.vm.marcar(TipoMarcaje.ENTRADA)
        a.vm.marcar(TipoMarcaje.INICIO_DESCANSO) // con cola: va directo a la cola, detrás de la entrada
        assertEquals(listOf(TipoMarcaje.ENTRADA, TipoMarcaje.INICIO_DESCANSO), a.cola.de(7).map { it.tipo })
        assertEquals(listOf(TipoMarcaje.FIN_DESCANSO), a.vm.ui.value.botones)

        val enviadosAntes = a.s.cuerpos("jornada/marcar").size
        a.s.rutas["jornada/marcar"] = { req -> json(marcado(if (a.s.cuerpos("jornada/marcar").size == enviadosAntes + 1) "entrada" else "inicio_descanso"), HttpStatusCode.Created) }
        a.vm.cargar() // al volver a la app / cada minuto

        val enviados = a.s.cuerpos("jornada/marcar").drop(enviadosAntes)
        assertEquals(2, enviados.size)
        assertTrue(enviados[0].contains("\"tipo\":\"entrada\"") && enviados[1].contains("\"tipo\":\"inicio_descanso\""), "en orden")
        assertTrue(enviados.all { it.contains("\"origen\":\"sin_conexion\"") })
        assertTrue(enviados[0].contains("\"id_cliente\":\"00000000-0000-4000-8000-000000000001\""))
        assertTrue(enviados[0].contains("\"hora_dispositivo\":\"2026-12-06T15:00:00Z\""))
        assertTrue(a.cola.de(7).isEmpty())
        assertEquals(Tono.AVISO, a.vm.ui.value.aviso?.tono)
        assertTrue(a.vm.ui.value.aviso!!.texto.contains("Quedan en revisión"))
    }

    @Test
    fun unReintentoReusaElMismoIdCliente() = runTest {
        val a = armar(marcar = sinRed)
        a.vm.marcar(TipoMarcaje.ENTRADA)
        a.s.rutas["jornada/marcar"] = { json(marcado("entrada"), HttpStatusCode.Created) }
        a.cola.enviar(7)
        val cuerpos = a.s.cuerpos("jornada/marcar")
        val id = Regex("\"id_cliente\":\"([^\"]+)\"")
        assertEquals(2, cuerpos.size)
        assertEquals(id.find(cuerpos[0])!!.groupValues[1], id.find(cuerpos[1])!!.groupValues[1], "el servidor no duplica")
    }

    @Test
    fun cadaRechazoDefinitivoSaleDeLaColaYPideCorreccion() = runTest {
        for ((estado, codigo) in listOf(
            HttpStatusCode.Conflict to "MARCAJE_POSTERIOR",
            HttpStatusCode.BadRequest to "SIN_CONEXION_VENCIDO",
            HttpStatusCode.BadRequest to "HORA_INVALIDA",
            HttpStatusCode.Conflict to "ORDEN",
            HttpStatusCode.Conflict to "JORNADA_TERMINADA",
        )) {
            val a = armar(marcar = sinRed)
            a.vm.marcar(TipoMarcaje.ENTRADA)
            a.s.rutas["jornada/marcar"] = { falla(estado, codigo, "Mensaje del servidor") }
            val r = a.cola.enviar(7)
            assertEquals(1, r.rechazados, codigo)
            assertTrue(a.cola.de(7).isEmpty(), "$codigo sale de la cola")
            val aviso = a.vm.ui.value.aviso!!
            assertEquals(Tono.ERROR, aviso.tono, codigo)
            assertTrue(aviso.texto.contains("Pide una corrección en Registros"), "$codigo: ${aviso.texto}")
            assertFalse(aviso.texto.contains("Mensaje del servidor"), "$codigo: la app decide el texto")
        }
    }

    @Test
    fun fallaDelServidorOSinRedLoDejaEnLaCola() = runTest {
        val a = armar(marcar = sinRed)
        a.vm.marcar(TipoMarcaje.ENTRADA)
        a.cola.enviar(7)
        assertEquals(1, a.cola.de(7).size, "sin red, se queda")
        a.s.rutas["jornada/marcar"] = { falla(HttpStatusCode.InternalServerError, "ERROR", "falló") }
        assertEquals(1, a.cola.enviar(7).quedan, "5xx, se queda")
        a.s.rutas["jornada/marcar"] = { falla(HttpStatusCode.Forbidden, "EMPRESA_SUSPENDIDA", "suspendida") }
        assertEquals(1, a.cola.enviar(7).quedan, "empresa suspendida: se manda cuando se reactive")
    }

    @Test
    fun conElQrSinRedNoSeEncola() = runTest {
        val a = armar(marcar = sinRed)
        a.vm.alLeerQR("https://control.avantcode.mx/panel/marcar?k=3.59012345.AbCdEfGh_jKlMn-p")
        assertTrue(a.cola.de(7).isEmpty())
        val ui = a.vm.ui.value
        assertEquals(Tono.ERROR, ui.aviso?.tono)
        assertTrue(ui.aviso!!.texto.startsWith("Sin conexión no se puede marcar con el QR"))
        assertEquals(null, ui.qr)
    }

    @Test
    fun alVolverLaRedLaRaizEnviaLaCola() = runTest {
        val a = armar(marcar = sinRed)
        a.vm.marcar(TipoMarcaje.ENTRADA)
        a.s.rutas["jornada/marcar"] = { json(marcado("entrada"), HttpStatusCode.Created) }
        val red = RedFija(false)
        RaizViewModel(a.s.sesion, Preferencias(MapSettings()), cola = a.cola, red = red)
        assertEquals(1, a.cola.de(7).size)
        red.conectado.value = true
        assertTrue(a.cola.de(7).isEmpty())
        assertEquals(Tono.AVISO, a.vm.ui.value.aviso?.tono)
    }

    @Test
    fun lasDeOtraPersonaNoSeEnvianYCaducan() = runTest {
        val a = armar()
        a.cola.agregar(
            MarcajePendiente("00000000-0000-4000-8000-0000000000aa", 99, TipoMarcaje.ENTRADA, 19.4, -99.1, 10.0, "2026-12-01T15:00:00Z", "09:00", "2026-12-01"),
        )
        a.cola.enviar(7)
        assertTrue(a.s.cuerpos("jornada/marcar").isEmpty(), "nunca se manda con la sesión de otra persona")
        assertTrue(a.cola.pendientes.value.isEmpty(), "ya pasaron más de 72 h: se descarta")
    }

    @Test
    fun enRevisionSeMuestraEnRegistros() {
        assertEquals("En revisión", textoEstadoMarcaje("revision"))
        assertEquals(Tono.AVISO, mx.avantcode.control.jornada.tonoMarcaje("revision"))
        assertTrue(ColaMarcajes.esDefinitivo(mx.avantcode.core.common.AppError.Servidor(409, "MARCAJE_POSTERIOR", null)))
        assertFalse(ColaMarcajes.esDefinitivo(mx.avantcode.core.common.AppError.SinConexion))
        assertFalse(ColaMarcajes.esDefinitivo(mx.avantcode.core.common.AppError.Servidor(429, null, null)))
    }
}
