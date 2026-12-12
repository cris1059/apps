package mx.avantcode.control.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import mx.avantcode.control.jornada.BuzonEnlaces
import mx.avantcode.control.jornada.ETIQUETA_RECHAZADO
import mx.avantcode.control.jornada.JornadaApi
import mx.avantcode.control.jornada.LecturaUbicacion
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.OpcionesUbicacion
import mx.avantcode.control.jornada.ProveedorUbicacion
import mx.avantcode.control.jornada.ResultadoUbicacion
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.textoEstadoMarcaje
import mx.avantcode.control.jornada.textoMotivoRechazo
import mx.avantcode.control.jornada.tonoMarcaje
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.core.network.jsonApi
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** C8: los marcajes que quien administra rechazó llegan aparte (`rechazados`) y se muestran como «Rechazado». */
@OptIn(ExperimentalCoroutinesApi::class)
class MarcajesRechazadosTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private val usuario = """{"id":7,"nombre":"Ana Pérez","correo":"ana@ejemplo.mx","rol":"empleado","registra_jornada":true}"""
    private val empresa = """{"id":1,"nombre":"Empresa Demo","estado":"activa"}"""

    private fun marcaje(id: Int, tipo: String, hora: String, fecha: String, estado: String, revision: String = "null", origen: String = "en_linea") =
        """{"id":$id,"id_usuario":7,"tipo":"$tipo","hora":"${fecha}T15:00:00.000Z","hora_local":"$hora","fecha_local":"$fecha","estado":"$estado",
        "metodo":"app","origen":"$origen","revision":$revision}"""

    private val rechazo = """{"resultado":"rechazado","en":"2026-12-06T18:00:00.000Z","motivo":"Estabas fuera de la oficina"}"""
    private val validacion = """{"resultado":"validado","en":"2026-12-06T18:00:00.000Z","motivo":null}"""

    private val hoyJson = """{"ahora":"2026-12-06T20:00:00.000Z","fecha":"2026-12-06","zona":"America/Mexico_City","registra_jornada":true,
        "metodo_marcaje":"ambos","hay_kiosco":false,"acepto_ubicacion":true,"modalidad":"sucursal","siguientes":["salida"],
        "marcajes":[${marcaje(1, "entrada", "09:00", "2026-12-06", "validado", validacion, "sin_conexion")}],
        "hoy":[],
        "rechazados":[${marcaje(5, "salida", "08:00", "2026-12-05", "rechazado", rechazo)},${marcaje(6, "entrada", "09:30", "2026-12-06", "rechazado", rechazo)}]}"""

    private object Gps : ProveedorUbicacion {
        override suspend fun actual(opciones: OpcionesUbicacion) = ResultadoUbicacion.Lista(LecturaUbicacion(19.43, -99.13, 12.0, false))
    }

    @Test
    fun hoyMuestraSoloLosRechazadosDeHoyYNoLosCuentaEnLosRegistros() = runTest {
        val s = ServidorFalso("auth/yo" to { json("""{"usuario":$usuario,"empresa":$empresa}""") }, "jornada/hoy" to { json(hoyJson) })
        s.sesion.restaurar()
        val ui = HoyViewModel(JornadaApi(s.cliente), s.sesion, Gps, BuzonEnlaces(), { 1_796_569_200_000 }).ui.value
        // Los de ayer vienen en la respuesta pero no se muestran en Hoy.
        assertEquals(2, ui.datos!!.rechazados.size)
        val rechazados = ui.rechazadosDeHoy
        assertEquals(listOf(6), rechazados.map { it.id })
        assertTrue(rechazados.single().rechazado)
        assertEquals("Motivo: Estabas fuera de la oficina", textoMotivoRechazo(rechazados.single()))
        // El validado que venía de sin conexión se muestra normal; el rechazado no cuenta en los registros ni en lo siguiente.
        assertEquals(listOf(1), ui.registrosRecientesPrimero.map { it.id })
        assertEquals("validado", ui.registrosRecientesPrimero.single().revision?.resultado)
        assertFalse(ui.registrosRecientesPrimero.single().rechazado)
        assertEquals(listOf(TipoMarcaje.SALIDA), ui.siguientes)
    }

    @Test
    fun hoyTolerantePorSiElServidorNoMandaRechazados() = runTest {
        val sin = """{"ahora":"2026-12-06T20:00:00.000Z","fecha":"2026-12-06","zona":"America/Mexico_City","registra_jornada":true,"marcajes":[],"hoy":[]}"""
        val s = ServidorFalso("auth/yo" to { json("""{"usuario":$usuario,"empresa":$empresa}""") }, "jornada/hoy" to { json(sin) })
        s.sesion.restaurar()
        val ui = HoyViewModel(JornadaApi(s.cliente), s.sesion, Gps, BuzonEnlaces(), { 1_796_569_200_000 }).ui.value
        assertTrue(ui.rechazadosDeHoy.isEmpty())
    }

    @Test
    fun registrosTraeLosRechazadosYSeCorrigenConLaHojaDeSiempre() = runTest {
        val registros = """{"desde":"2026-11-23","hasta":"2026-12-06","jornadas":[
            {"fecha":"2026-12-06","abierta":true,"sin_salida":false,"resumen":{"minutosTrabajados":60},
             "marcajes":[${marcaje(1, "entrada", "09:00", "2026-12-06", "validado")}]}],
            "rechazados":[${marcaje(6, "entrada", "09:30", "2026-12-06", "rechazado", rechazo)},${marcaje(5, "salida", "08:00", "2026-12-05", "rechazado", """{"resultado":"rechazado","en":null,"motivo":null}""")}]}"""
        val s = ServidorFalso(
            "jornada/mis-registros" to { json(registros) },
            "jornada/correcciones/mias" to { json("""{"correcciones":[]}""") },
        )
        val vm = RegistrosViewModel(JornadaApi(s.cliente), s.sesion) { LocalDate(2026, 12, 6) }
        val datos = assertNotNull(vm.ui.value.datos)
        assertEquals(listOf(6, 5), datos.rechazados.map { it.id })
        // Las jornadas no incluyen a los rechazados.
        assertEquals(listOf(1), datos.jornadas.single().marcajes.map { it.id })
        assertEquals("Motivo: Estabas fuera de la oficina", textoMotivoRechazo(datos.rechazados[0]))
        assertNull(textoMotivoRechazo(datos.rechazados[1]), "sin motivo no se inventa")

        vm.abrirCorreccion(datos.rechazados[0])
        val f = assertNotNull(vm.ui.value.formulario)
        assertEquals(6, f.idOriginal)
        assertEquals(TipoMarcaje.ENTRADA, f.tipo)
        assertEquals("09:30", f.hora)
        assertEquals("2026-12-06", f.fecha)
    }

    @Test
    fun registrosTolerantePorSiElServidorNoMandaRechazados() = runTest {
        val s = ServidorFalso(
            "jornada/mis-registros" to { json("""{"desde":"2026-11-23","hasta":"2026-12-06","jornadas":[]}""") },
            "jornada/correcciones/mias" to { json("""{"correcciones":[]}""") },
        )
        val vm = RegistrosViewModel(JornadaApi(s.cliente), s.sesion) { LocalDate(2026, 12, 6) }
        assertTrue(vm.ui.value.datos!!.rechazados.isEmpty())
    }

    @Test
    fun elEstadoRechazadoTieneEtiquetaYTonoDeError() {
        assertEquals("Rechazado", ETIQUETA_RECHAZADO)
        assertEquals(ETIQUETA_RECHAZADO, textoEstadoMarcaje("rechazado"))
        assertEquals(Tono.ERROR, tonoMarcaje("rechazado"))
        // Un validado (aunque venga de sin conexión) es un registro normal.
        assertEquals(Tono.OK, tonoMarcaje("validado"))
    }

    @Test
    fun elMarcajeSinCamposNuevosSigueLeyendose() {
        val m = jsonApi.decodeFromString<Marcaje>("""{"id":1,"tipo":"entrada","hora":"x","hora_local":"09:00","fecha_local":"2026-12-06","estado":"registrado","metodo":"app"}""")
        assertNull(m.revision)
        assertNull(m.idUsuario)
        assertFalse(m.rechazado)
        // Un estado nuevo que la app no conoce no rompe nada.
        val raro = jsonApi.decodeFromString<Marcaje>("""{"id":2,"tipo":"salida","hora":"x","hora_local":"09:00","fecha_local":"2026-12-06","estado":"otro","metodo":"app","revision":{"resultado":"rechazado"}}""")
        assertTrue(raro.rechazado)
        assertNull(raro.revision?.motivo)
    }
}
