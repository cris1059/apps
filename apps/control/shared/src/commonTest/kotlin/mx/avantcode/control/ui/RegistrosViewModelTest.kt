package mx.avantcode.control.ui

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import mx.avantcode.control.jornada.EstadoCorreccion
import mx.avantcode.control.jornada.JornadaApi
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.sesion.EstadoControl
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RegistrosViewModelTest {
    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private val hoy = LocalDate(2026, 12, 6)

    private fun marcaje(id: Int, tipo: String, hora: String, fecha: String = "2026-12-05", estado: String = "validado") =
        """{"id":$id,"tipo":"$tipo","hora":"${fecha}T15:00:00.000Z","hora_local":"$hora","fecha_local":"$fecha","estado":"$estado",
            "metodo":"app","lugar":"Matriz","aproximada":false,"geocerca":{"latitud":19.4,"longitud":-99.1,"radio":150,"nombre":"Matriz"}}"""

    private val registros = """{"desde":"2026-11-23","hasta":"2026-12-06","jornadas":[
        {"fecha":"2026-12-05","abierta":false,"sin_salida":false,
         "resumen":{"entrada":"x","salida":"y","minutosTrabajados":480,"minutosDescanso":30,"abierto":false,"enDescanso":false,"fueraDeZona":true},
         "marcajes":[${marcaje(1, "entrada", "09:00")},${marcaje(2, "salida", "17:30", estado = "fuera_de_zona")}]},
        {"fecha":"2026-12-04","abierta":false,"sin_salida":true,
         "resumen":{"entrada":"x","salida":null,"minutosTrabajados":60,"minutosDescanso":0,"abierto":true,"enDescanso":false,"fueraDeZona":false},
         "marcajes":[${marcaje(3, "entrada", "09:10", "2026-12-04")}]}]}"""

    private val correcciones = """{"correcciones":[{"id":7,"tipo":"salida","hora_propuesta":"2026-12-04T23:00:00.000Z","hora_local":"17:00",
        "fecha_local":"2026-12-04","motivo":"Se me olvidó","estado":"rechazada","comentario":"No coincide","original":null,"persona":null}]}"""

    private fun servidor() = ServidorFalso(
        "jornada/mis-registros" to { json(registros) },
        "jornada/correcciones/mias" to { json(correcciones) },
    )

    private fun armar(s: ServidorFalso) = RegistrosViewModel(JornadaApi(s.cliente), s.sesion) { hoy }

    @Test
    fun cargaLasUltimasDosSemanasYLasCorrecciones() = runTest {
        val s = servidor()
        val ui = armar(s).ui.value
        assertEquals("2026-11-23", ui.desde)
        assertEquals("2026-12-06", ui.hasta)
        assertEquals("23 nov – 6 dic", ui.rango)
        val url = s.urls("jornada/mis-registros").single()
        assertEquals("2026-11-23", url.parameters["desde"])
        assertEquals("2026-12-06", url.parameters["hasta"])
        assertEquals(2, ui.datos?.jornadas?.size)
        assertEquals("2 jornadas · 9 h trabajadas", ui.resumenPeriodo)
        assertTrue(ui.datos!!.jornadas[1].sinSalida)
        assertEquals(EstadoCorreccion.RECHAZADA, ui.correcciones.single().estado)
        assertEquals("No coincide", ui.correcciones.single().comentario)
        assertTrue(ui.enHoy)
    }

    @Test
    fun navegaPorPeriodosSinPasarDeHoy() = runTest {
        val s = servidor()
        val vm = armar(s)
        vm.siguiente() // ya está en hoy: no hace nada
        assertEquals(1, s.urls("jornada/mis-registros").size)
        vm.anterior()
        assertEquals("2026-11-09", vm.ui.value.desde)
        assertEquals("2026-11-22", vm.ui.value.hasta)
        assertFalse(vm.ui.value.enHoy)
        vm.siguiente()
        assertEquals("2026-12-06", vm.ui.value.hasta)
        assertTrue(vm.ui.value.enHoy)
        assertEquals(3, s.urls("jornada/mis-registros").size)
    }

    @Test
    fun corregirUnMarcajeLlenaElFormularioYLoEnvia() = runTest {
        val s = servidor()
        s.rutas["POST jornada/correcciones"] = { json("""{"correccion":{"id_correccion":8}}""", HttpStatusCode.Created) }
        val vm = armar(s)
        val salida = vm.ui.value.datos!!.jornadas[0].marcajes[1]
        vm.abrirCorreccion(salida)
        val f = vm.ui.value.formulario!!
        assertEquals("Corregir este registro", f.titulo)
        assertEquals(TipoMarcaje.SALIDA, f.tipo)
        assertEquals("2026-12-05", f.fecha)
        assertEquals("17:30", f.hora)
        assertEquals("2026-11-05", f.fechaMinima)

        vm.cambiarHora("18:00")
        vm.cambiarMotivo("Salí más tarde, no tenía señal.")
        vm.enviarCorreccion()
        val cuerpo = s.cuerpos("jornada/correcciones").single()
        assertTrue(cuerpo.contains(""""tipo":"salida""""), cuerpo)
        assertTrue(cuerpo.contains(""""hora":"18:00""""), cuerpo)
        assertTrue(cuerpo.contains(""""id_marcaje_original":2"""), cuerpo)
        assertNull(vm.ui.value.formulario)
        assertEquals(Tono.OK, vm.ui.value.aviso?.tono)
        // Recarga para ver la corrección nueva.
        assertEquals(2, s.urls("jornada/correcciones/mias").size)
    }

    @Test
    fun validaAntesDeEnviar() = runTest {
        val s = servidor()
        val vm = armar(s)
        vm.abrirCorreccion()
        val f = vm.ui.value.formulario!!
        assertEquals("Pedir una corrección", f.titulo)
        assertEquals(TipoMarcaje.ENTRADA, f.tipo)
        assertEquals("2026-12-06", f.fecha)
        // La hora que muestra el selector es la que se envía.
        assertEquals("09:00", f.hora)
        vm.cambiarHora("")
        vm.enviarCorreccion()
        assertEquals("Escribe la hora correcta.", vm.ui.value.formulario?.error)
        vm.cambiarHora("08:55")
        assertNull(vm.ui.value.formulario?.error)
        vm.cambiarMotivo("no")
        vm.enviarCorreccion()
        assertEquals("Explica en pocas palabras qué pasó.", vm.ui.value.formulario?.error)
        vm.cambiarMotivo("Llegué sin señal")
        vm.cambiarFecha("2026-10-01")
        vm.enviarCorreccion()
        assertEquals("Solo se corrigen registros del último mes.", vm.ui.value.formulario?.error)
        assertTrue(s.cuerpos("jornada/correcciones").none { it.isNotEmpty() })
    }

    @Test
    fun muestraElErrorDelServidorEnElFormulario() = runTest {
        val s = servidor()
        s.rutas["POST jornada/correcciones"] = { falla(HttpStatusCode.BadRequest, "FUTURO", "La hora que propones todavía no pasa.") }
        val vm = armar(s)
        vm.abrirCorreccion()
        vm.cambiarHora("23:00")
        vm.cambiarMotivo("Olvidé marcar")
        vm.enviarCorreccion()
        val f = vm.ui.value.formulario
        assertNotNull(f)
        assertEquals("La hora que propones todavía no pasa.", f.error)
        assertFalse(f.enviando)
    }

    @Test
    fun laHoraInicialSeEnviaSinTocarElSelector() = runTest {
        val s = servidor()
        s.rutas["POST jornada/correcciones"] = { json("""{"correccion":{"id_correccion":9}}""", HttpStatusCode.Created) }
        val vm = armar(s)
        vm.abrirCorreccion()
        vm.cambiarMotivo("Olvidé marcar la entrada")
        vm.enviarCorreccion()
        assertTrue(s.cuerpos("jornada/correcciones").single().contains(""""hora":"09:00""""))
        assertNull(vm.ui.value.formulario)
    }

    @Test
    fun lasJornadasQuedanDeLaMasRecienteALaMasAntigua() = runTest {
        val fechas = armar(servidor()).ui.value.datos!!.jornadas.map { it.fecha }
        assertEquals(fechas.sortedDescending(), fechas)
    }

    @Test
    fun recargarMuestraElErrorSobreLosDatosYSeLimpiaAlRecargarBien() = runTest {
        val s = servidor()
        val vm = armar(s)
        s.rutas["jornada/mis-registros"] = { falla(HttpStatusCode.InternalServerError, "ERROR", "Sin conexión.") }
        vm.recargar()
        assertNotNull(vm.ui.value.datos)
        assertNull(vm.ui.value.errorCarga)
        assertEquals("Sin conexión.", vm.ui.value.errorRecarga)
        s.rutas["jornada/mis-registros"] = { json(registros) }
        vm.recargar()
        assertNull(vm.ui.value.errorRecarga)
        assertFalse(vm.ui.value.recargando)
    }

    @Test
    fun sesionVencidaCierraLaSesion() = runTest {
        val s = ServidorFalso(
            "jornada/mis-registros" to { falla(HttpStatusCode.Unauthorized, "SESION_VENCIDA", "Tu sesión venció.") },
            "jornada/correcciones/mias" to { falla(HttpStatusCode.Unauthorized, "SESION_VENCIDA", "Tu sesión venció.") },
        )
        val vm = armar(s)
        assertNotNull(vm.ui.value.errorCarga)
        assertIs<EstadoControl.SinSesion>(s.sesion.estado.value)
    }
}
