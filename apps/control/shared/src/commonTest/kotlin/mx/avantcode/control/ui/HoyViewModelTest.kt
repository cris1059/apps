package mx.avantcode.control.ui

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.avantcode.control.jornada.BuzonEnlaces
import mx.avantcode.control.jornada.FalloUbicacion
import mx.avantcode.control.jornada.JornadaApi
import mx.avantcode.control.jornada.LecturaUbicacion
import mx.avantcode.control.jornada.MetodoMarcaje
import mx.avantcode.control.jornada.OpcionesUbicacion
import mx.avantcode.control.jornada.ProveedorUbicacion
import mx.avantcode.control.jornada.ResultadoUbicacion
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.sesion.AuthApi
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.core.auth.AlmacenEnMemoria
import mx.avantcode.core.auth.AlmacenSesion
import mx.avantcode.core.network.ConfigRed
import mx.avantcode.core.network.crearClienteHttp
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HoyViewModelTest {
    private val clave = "3.59012345.AbCdEfGh_jKlMn-p"

    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private fun hoy(
        siguientes: String = """["entrada"]""",
        acepto: Boolean = true,
        metodo: String = "ambos",
        kiosco: Boolean = true,
    ) = """{"ahora":"2026-12-06T15:00:00.000Z","fecha":"2026-12-06","zona":"America/Mexico_City","registra_jornada":true,
        "metodo_marcaje":"$metodo","hay_kiosco":$kiosco,"acepto_ubicacion":$acepto,"terminada":null,"modalidad":"sucursal",
        "lugar":{"nombre":"Matriz","radio":150,"con_geocerca":true,"latitud":19.43,"longitud":-99.13},
        "turno":{"nombre":"Matutino","entrada":"09:00","salida":"18:00","tolerancia":10,"hoy":true},
        "siguientes":$siguientes,"marcajes":[],"hoy":[],"resumen":null,"campo_nuevo":1}"""

    private val marcado = """{"marcaje":{"id":9,"tipo":"entrada","hora":"2026-12-06T15:00:00.000Z","hora_local":"09:00","fecha_local":"2026-12-06",
        "estado":"validado","metodo":"web","latitud":19.43,"longitud":-99.13,"precision":12,"distancia":20,"lugar":"Matriz","aproximada":false,"geocerca":null},
        "ubicacion":{"estado":"validado","distancia":20,"zona":"Matriz"},"mensaje":"Entrada registrada a las 09:00 · Matriz.","siguientes":["inicio_descanso","salida"]}"""

    private class Servidor(val rutas: MutableMap<String, suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData>) {
        val peticiones = mutableListOf<HttpRequestData>()
        // En el despachador principal de la prueba (Unconfined): todo corre en el mismo hilo y en orden.
        val motor = MockEngine(
            MockEngineConfig().apply {
                dispatcher = Dispatchers.Main
                addHandler { req ->
                    peticiones += req
                    val ruta = req.url.encodedPath.removePrefix("/api/")
                    (rutas[ruta] ?: error("ruta no simulada: $ruta"))(this, req)
                }
            },
        )
        fun cuerpos(ruta: String) = peticiones.filter { it.url.encodedPath.endsWith(ruta) }.map { (it.body as? TextContent)?.text.orEmpty() }
    }

    private fun MockRequestHandleScope.json(cuerpo: String, estado: HttpStatusCode = HttpStatusCode.OK) =
        respond(cuerpo, estado, headersOf(HttpHeaders.ContentType, "application/json"))

    private fun MockRequestHandleScope.falla(estado: HttpStatusCode, codigo: String, mensaje: String) =
        json("""{"error":"$mensaje","codigo":"$codigo"}""", estado)

    private class GpsFalso(var resultado: ResultadoUbicacion = ResultadoUbicacion.Lista(LecturaUbicacion(19.43, -99.13, 12.0))) : ProveedorUbicacion {
        val pedidas = mutableListOf<OpcionesUbicacion>()
        override suspend fun actual(opciones: OpcionesUbicacion): ResultadoUbicacion = resultado.also { pedidas += opciones }
    }

    private class Armado(val vm: HoyViewModel, val sesion: SesionControl, val gps: GpsFalso, val buzon: BuzonEnlaces)

    private fun armar(servidor: Servidor, gps: GpsFalso = GpsFalso(), ahora: () -> Long = { 1_796_569_200_000 }): Armado {
        val almacen = AlmacenEnMemoria()
        val tokens = AlmacenSesion(almacen, "control.token").apply { iniciar("T1") }
        val cliente = crearClienteHttp(ConfigRed("https://control.prueba/api", "prueba"), tokens, motor = servidor.motor)
        val sesion = SesionControl(AuthApi(cliente), tokens, almacen)
        val buzon = BuzonEnlaces()
        return Armado(HoyViewModel(JornadaApi(cliente), sesion, gps, buzon, ahora), sesion, gps, buzon)
    }

    @Test
    fun cargaElDiaYCalculaElReloj() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy()) }))
        // El teléfono va 5 s atrasado respecto al servidor.
        val a = armar(s, ahora = { 1_796_569_195_000 })
        val ui = a.vm.ui.value
        assertEquals("Matriz", ui.datos?.lugar?.nombre)
        assertEquals(MetodoMarcaje.AMBOS, ui.datos?.metodoMarcaje)
        assertEquals(listOf(TipoMarcaje.ENTRADA), ui.botones)
        assertEquals(5_000, ui.desfaseMs)
        assertEquals("09:00:00", ui.horaServidor(1_796_569_195_000))
        assertTrue(ui.puedeEscanearQR)
    }

    @Test
    fun marcarConGpsEnviaLaUbicacion() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy()) }, "jornada/marcar" to { json(marcado, HttpStatusCode.Created) }))
        val a = armar(s)
        a.vm.marcar(TipoMarcaje.ENTRADA)

        val ui = a.vm.ui.value
        assertEquals(Tono.OK, ui.aviso?.tono)
        assertEquals("Entrada registrada a las 09:00 · Matriz.", ui.aviso?.texto)
        assertNull(ui.marcando)
        assertEquals(listOf(OpcionesUbicacion.NORMAL), a.gps.pedidas)
        val cuerpo = s.cuerpos("jornada/marcar").single()
        assertTrue(cuerpo.contains("\"tipo\":\"entrada\""))
        assertTrue(cuerpo.contains("\"latitud\":19.43"))
        assertTrue(cuerpo.contains("\"equipo\":\"app\""), "B2: la app nativa manda equipo «app»")
        assertTrue(Regex("\"id_cliente\":\"[0-9a-f-]{36}\"").containsMatchIn(cuerpo), "C2: cada marcaje lleva su UUID")
        assertFalse(cuerpo.contains("\"origen\""), "en línea no se manda el origen")
        assertFalse(cuerpo.contains("ubicacion_simulada"), "sin GPS falso no se manda")
        assertFalse(cuerpo.contains("\"qr\""), "sin QR no se manda el campo")
        assertEquals(2, s.cuerpos("jornada/hoy").size, "recarga el día después de marcar")
        assertEquals(1, ui.marcajesConfirmados, "A3: el destello se anima cuando sube este contador")
    }

    @Test
    fun soloLosMarcajesConfirmadosSubenElContadorDelDestello() = runTest {
        val s = Servidor(
            mutableMapOf(
                "jornada/hoy" to { json(hoy()) },
                "jornada/marcar" to { falla(HttpStatusCode.Conflict, "ORDEN", "Ya registraste tu entrada.") },
            ),
        )
        val a = armar(s)
        a.vm.marcar(TipoMarcaje.ENTRADA)
        assertEquals(0, a.vm.ui.value.marcajesConfirmados, "un error no dispara el destello")
    }

    @Test
    fun fueraDeZonaSeMuestraComoAviso() = runTest {
        val fuera = marcado.replace("""{"estado":"validado","distancia":20""", """{"estado":"fuera_de_zona","distancia":900""")
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy()) }, "jornada/marcar" to { json(fuera, HttpStatusCode.Created) }))
        val a = armar(s)
        a.vm.marcar(TipoMarcaje.ENTRADA)
        assertEquals(Tono.AVISO, a.vm.ui.value.aviso?.tono)
    }

    @Test
    fun sinPermisoNoLlamaAlServidor() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy()) }))
        val a = armar(s, GpsFalso(ResultadoUbicacion.Fallo(FalloUbicacion.SIN_PERMISO)))
        a.vm.marcar(TipoMarcaje.ENTRADA)
        assertEquals(FalloUbicacion.SIN_PERMISO.mensaje, a.vm.ui.value.aviso?.texto)
        assertTrue(s.cuerpos("jornada/marcar").isEmpty())
    }

    @Test
    fun errorDeOrdenMuestraElTextoYRecarga() = runTest {
        val s = Servidor(
            mutableMapOf(
                "jornada/hoy" to { json(hoy()) },
                "jornada/marcar" to { falla(HttpStatusCode.Conflict, "ORDEN", "Ya registraste tu entrada.") },
            ),
        )
        val a = armar(s)
        a.vm.marcar(TipoMarcaje.ENTRADA)
        assertEquals("Ya registraste tu entrada.", a.vm.ui.value.aviso?.texto)
        assertEquals(Tono.ERROR, a.vm.ui.value.aviso?.tono)
        assertEquals(2, s.cuerpos("jornada/hoy").size)
    }

    @Test
    fun avisoDeUbicacionPendiente() = runTest {
        var acepto = false
        val s = Servidor(
            mutableMapOf(
                "jornada/hoy" to { json(hoy(acepto = acepto)) },
                "jornada/aviso-ubicacion" to { acepto = true; json("""{"ok":true}""") },
            ),
        )
        val a = armar(s)
        assertTrue(a.vm.ui.value.botones.isEmpty(), "sin aceptar el aviso no hay botones")
        assertFalse(a.vm.ui.value.puedeEscanearQR)
        a.vm.aceptarAvisoUbicacion()
        assertEquals(true, a.vm.ui.value.datos?.aceptoUbicacion)
        assertEquals(listOf(TipoMarcaje.ENTRADA), a.vm.ui.value.botones)
    }

    @Test
    fun soloKioscoMuestraBotonesHastaLeerElQR() = runTest {
        val s = Servidor(
            mutableMapOf(
                "jornada/hoy" to { json(hoy(siguientes = """["inicio_descanso","salida"]""", metodo = "kiosco")) },
                "jornada/marcar" to { json(marcado.replace("\"tipo\":\"entrada\"", "\"tipo\":\"salida\""), HttpStatusCode.Created) },
            ),
        )
        val a = armar(s)
        assertTrue(a.vm.ui.value.botones.isEmpty())
        assertTrue(a.vm.ui.value.notaKiosco!!.startsWith("Tu empresa te pide marcar en el kiosco"))

        // Dos opciones: lee el QR y pide elegir.
        a.vm.alLeerQR("https://control.avantcode.mx/panel/marcar?k=$clave")
        assertEquals(clave, a.vm.ui.value.qr)
        assertEquals(Tono.NEUTRO, a.vm.ui.value.aviso?.tono)
        assertEquals(listOf(TipoMarcaje.INICIO_DESCANSO, TipoMarcaje.SALIDA), a.vm.ui.value.botones)

        a.vm.marcar(TipoMarcaje.SALIDA)
        assertTrue(s.cuerpos("jornada/marcar").single().contains("\"qr\":\"$clave\""))
        assertEquals(listOf(OpcionesUbicacion.RAPIDA), a.gps.pedidas)
        assertNull(a.vm.ui.value.qr, "el QR se usa una sola vez")
    }

    @Test
    fun qrConEntradaMarcaDeUnaVez() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy()) }, "jornada/marcar" to { json(marcado, HttpStatusCode.Created) }))
        val a = armar(s)
        a.vm.alLeerQR(clave)
        assertTrue(s.cuerpos("jornada/marcar").single().contains("\"tipo\":\"entrada\""))
    }

    @Test
    fun qrVencidoSeDescarta() = runTest {
        val s = Servidor(
            mutableMapOf(
                "jornada/hoy" to { json(hoy()) },
                "jornada/marcar" to { falla(HttpStatusCode.BadRequest, "QR", "El código QR ya cambió: vuelve a escanearlo en el kiosco.") },
            ),
        )
        val a = armar(s)
        a.vm.alLeerQR(clave)
        assertNull(a.vm.ui.value.qr)
        assertEquals("El código QR ya cambió: vuelve a escanearlo en el kiosco.", a.vm.ui.value.aviso?.texto)
    }

    @Test
    fun qrAjenoNoSeUsa() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy()) }))
        val a = armar(s)
        a.vm.alLeerQR("https://ejemplo.com/promo")
        assertNull(a.vm.ui.value.qr)
        assertEquals(Tono.ERROR, a.vm.ui.value.aviso?.tono)
        assertTrue(s.cuerpos("jornada/marcar").isEmpty())
    }

    @Test
    fun enlaceDelKioscoQueAbrioLaApp() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy()) }, "jornada/marcar" to { json(marcado, HttpStatusCode.Created) }))
        val a = armar(s)
        a.buzon.recibir("https://control.avantcode.mx/panel/marcar?k=$clave")
        assertEquals(clave, a.vm.enlacePendiente.value)
        a.vm.usarEnlace()
        assertNull(a.vm.enlacePendiente.value)
        assertTrue(s.cuerpos("jornada/marcar").single().contains("\"qr\":\"$clave\""))
    }

    @Test
    fun sesionVencidaVuelveAlLogin() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { falla(HttpStatusCode.Unauthorized, "SESION_VENCIDA", "Tu sesión venció.") }))
        val a = armar(s)
        assertIs<EstadoControl.SinSesion>(a.sesion.estado.value)
        assertEquals("Tu sesión venció.", a.vm.ui.value.errorCarga)
    }

    @Test
    fun qrOEnlaceSinAceptarElAvisoNoMarcan() = runTest {
        var acepto = false
        val s = Servidor(
            mutableMapOf(
                "jornada/hoy" to { json(hoy(acepto = acepto)) },
                "jornada/aviso-ubicacion" to { acepto = true; json("""{"ok":true}""") },
                "jornada/marcar" to { json(marcado, HttpStatusCode.Created) },
            ),
        )
        val a = armar(s)
        a.vm.alLeerQR(clave)
        assertNull(a.vm.ui.value.qr)
        assertEquals(Tono.NEUTRO, a.vm.ui.value.aviso?.tono)
        assertTrue(s.cuerpos("jornada/marcar").isEmpty())

        a.buzon.recibir("https://control.avantcode.mx/panel/marcar?k=$clave")
        a.vm.usarEnlace()
        assertEquals(clave, a.vm.enlacePendiente.value, "el enlace sigue pendiente hasta aceptar el aviso")
        assertTrue(s.cuerpos("jornada/marcar").isEmpty())

        a.vm.aceptarAvisoUbicacion()
        a.vm.usarEnlace()
        assertNull(a.vm.enlacePendiente.value)
        assertTrue(s.cuerpos("jornada/marcar").single().contains("\"qr\":\"$clave\""))
    }

    @Test
    fun permisoNegadoEsUnEstadoExplicito() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy()) }))
        val a = armar(s)
        a.vm.permisoUbicacionNegado()
        assertTrue(a.vm.ui.value.permisoNegado)
        assertEquals(Tono.ERROR, a.vm.ui.value.aviso?.tono)
        a.vm.mostrarError("Otro error")
        assertFalse(a.vm.ui.value.permisoNegado)
        a.vm.permisoUbicacionNegado()
        a.vm.descartarAviso()
        assertFalse(a.vm.ui.value.permisoNegado)
    }

    @Test
    fun recargarTerminaYUnFalloConDatosSeMuestra() = runTest {
        var falla = false
        val s = Servidor(
            mutableMapOf("jornada/hoy" to { if (falla) falla(HttpStatusCode.InternalServerError, "ERROR", "Algo falló.") else json(hoy()) }),
        )
        val a = armar(s)
        a.vm.recargar()
        assertFalse(a.vm.ui.value.recargando)
        assertNull(a.vm.ui.value.errorRecarga)

        falla = true
        a.vm.recargar()
        assertFalse(a.vm.ui.value.recargando)
        assertEquals("Algo falló.", a.vm.ui.value.errorRecarga)
        assertEquals("Matriz", a.vm.ui.value.datos?.lugar?.nombre, "los datos siguen en pantalla")

        falla = false
        a.vm.recargar()
        assertNull(a.vm.ui.value.errorRecarga, "se limpia al recargar bien")
    }

    @Test
    fun registrosDelDiaConLoMasRecienteArriba() = runTest {
        val m1 = marcado.substringAfter("\"marcaje\":").substringBefore("},") + "}"
        val m2 = m1.replace("\"id\":9", "\"id\":10").replace("\"hora_local\":\"09:00\"", "\"hora_local\":\"13:00\"").replace("\"tipo\":\"entrada\"", "\"tipo\":\"salida\"")
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy().replace("\"marcajes\":[]", "\"marcajes\":[$m1,$m2]")) }))
        val a = armar(s)
        assertEquals(listOf("13:00", "09:00"), a.vm.ui.value.registrosRecientesPrimero.map { it.horaLocal })
    }

    // C1: la ubicación del momento contra la geocerca (Matriz en 19.43, -99.13, radio 150 m).

    @Test
    fun fueraDeZonaPreguntaAntesDeMarcar() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy()) }, "jornada/marcar" to { json(marcado, HttpStatusCode.Created) }))
        val a = armar(s, gps = GpsFalso(ResultadoUbicacion.Lista(LecturaUbicacion(19.40, -99.20, 12.0))))
        a.vm.seguirUbicacion()
        a.vm.dejarDeSeguirUbicacion()
        val u = a.vm.ui.value.ubicacion
        assertTrue(u?.fueraDeZona == true)
        assertEquals(Tono.AVISO, u?.aviso?.tono)

        a.vm.marcar(TipoMarcaje.ENTRADA)
        val pregunta = a.vm.ui.value.confirmarFuera
        assertEquals(TipoMarcaje.ENTRADA, pregunta?.tipo)
        assertEquals("Matriz", pregunta?.lugar)
        assertEquals(150, pregunta?.radio)
        assertTrue(s.cuerpos("jornada/marcar").isEmpty(), "no marca hasta que la persona confirme")

        a.vm.cancelarMarcarFuera()
        assertNull(a.vm.ui.value.confirmarFuera)
        assertTrue(s.cuerpos("jornada/marcar").isEmpty())

        a.vm.marcar(TipoMarcaje.ENTRADA)
        a.vm.confirmarMarcarFuera()
        assertNull(a.vm.ui.value.confirmarFuera)
        assertEquals(1, s.cuerpos("jornada/marcar").size, "«Marcar de todos modos» sí marca")
    }

    @Test
    fun dentroDeZonaMarcaSinPreguntar() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy()) }, "jornada/marcar" to { json(marcado, HttpStatusCode.Created) }))
        val a = armar(s)
        a.vm.seguirUbicacion()
        a.vm.dejarDeSeguirUbicacion()
        assertFalse(a.vm.ui.value.ubicacion?.fueraDeZona == true)
        assertEquals(Tono.OK, a.vm.ui.value.ubicacion?.aviso?.tono)
        a.vm.marcar(TipoMarcaje.ENTRADA)
        assertNull(a.vm.ui.value.confirmarFuera)
        assertEquals(1, s.cuerpos("jornada/marcar").size)
    }

    @Test
    fun sinLecturaPreviaMarcaSinPreguntarYGuardaLaLectura() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy()) }, "jornada/marcar" to { json(marcado, HttpStatusCode.Created) }))
        val a = armar(s, gps = GpsFalso(ResultadoUbicacion.Lista(LecturaUbicacion(19.40, -99.20, 12.0))))
        // Sin mapa abierto no hay con qué comparar antes: decide el servidor (fuera de zona).
        a.vm.marcar(TipoMarcaje.ENTRADA)
        assertEquals(1, s.cuerpos("jornada/marcar").size)
        assertEquals(19.40, a.vm.ui.value.miUbicacion?.latitud, "la lectura del marcaje también va al mapa")
    }

    @Test
    fun sinPermisoNoHayLecturaNiPregunta() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy()) }, "jornada/marcar" to { json(marcado, HttpStatusCode.Created) }))
        val a = armar(s, gps = GpsFalso(ResultadoUbicacion.Fallo(FalloUbicacion.SIN_PERMISO)))
        a.vm.seguirUbicacion()
        a.vm.dejarDeSeguirUbicacion()
        assertNull(a.vm.ui.value.miUbicacion)
        assertEquals(1, a.gps.pedidas.size)
        assertEquals(false, a.vm.ui.value.ubicacion?.fueraDeZona)
    }

    @Test
    fun sinAceptarElAvisoNoLeeLaUbicacion() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy(acepto = false)) }))
        val a = armar(s)
        a.vm.seguirUbicacion()
        a.vm.dejarDeSeguirUbicacion()
        assertTrue(a.gps.pedidas.isEmpty())
    }

    @Test
    fun dosPantallasSiguenLaUbicacionYSoloSeDetieneAlSalirLaUltima() = runTest {
        val s = Servidor(mutableMapOf("jornada/hoy" to { json(hoy()) }))
        val a = armar(s)
        a.vm.seguirUbicacion()
        a.vm.seguirUbicacion()
        a.vm.dejarDeSeguirUbicacion()
        assertEquals(1, a.gps.pedidas.size)
        // Sigue activo: al pasar el intervalo vuelve a leer.
        testScheduler.advanceTimeBy(20_001)
        assertEquals(2, a.gps.pedidas.size)
        a.vm.dejarDeSeguirUbicacion()
        testScheduler.advanceTimeBy(60_000)
        assertEquals(2, a.gps.pedidas.size, "sin pantallas ya no lee")
    }
}
