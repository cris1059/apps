package mx.avantcode.control.jornada

import mx.avantcode.core.network.jsonApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** C1 y C3: distancia, zona, textos de «Mi ubicación» y detalle de un marcaje. */
class UbicacionMapaTest {
    private fun hoy(modalidad: String = "sucursal", lugar: Lugar? = Lugar("Matriz", 150, true, 19.4326, -99.1332)) =
        Hoy(ahora = "2026-12-15T15:00:00.000Z", fecha = "2026-12-15", zona = "America/Mexico_City", registraJornada = true, modalidad = modalidad, lugar = lugar)

    @Test
    fun distanciaConHaversineComoElServidor() {
        assertEquals(0, distanciaMetros(19.4326, -99.1332, 19.4326, -99.1332))
        assertEquals(111_195, distanciaMetros(0.0, 0.0, 1.0, 0.0))
        // Simétrica.
        assertEquals(distanciaMetros(19.40, -99.20, 19.4326, -99.1332), distanciaMetros(19.4326, -99.1332, 19.40, -99.20))
    }

    @Test
    fun laPrecisionCuentaAFavorHasta75Metros() {
        assertTrue(dentroDeZona(150, 0.0, 150))
        assertTrue(dentroDeZona(200, 75.0, 150))
        assertTrue(dentroDeZona(200, 500.0, 150), "solo cuentan 75 m: 200 - 75 = 125")
        assertFalse(dentroDeZona(240, 500.0, 150), "240 - 75 = 165 > 150")
        assertFalse(dentroDeZona(240, 12.0, 150))
        assertFalse(dentroDeZona(160, null, 150))
    }

    @Test
    fun dentroDeZona() {
        val e = evaluarUbicacion(LecturaUbicacion(19.4327, -99.1332, 12.0), hoy())
        assertFalse(e.fueraDeZona)
        assertEquals(Tono.OK, e.aviso?.tono)
        assertEquals("Estás dentro de Matriz (a 11 m del punto).", e.aviso?.texto)
        assertEquals(TextoConTono("Exacta · ±12 m", Tono.OK), e.insignia)
        assertNull(e.notaPrecision)
        assertEquals(1, e.circulos.size, "con 12 m de precisión no se dibuja su círculo")
        assertTrue(e.etiquetaMapa.contains("dentro de tu zona"))
    }

    @Test
    fun fueraDeZonaConElTextoDeLaWeb() {
        val e = evaluarUbicacion(LecturaUbicacion(19.4326, -99.1355, 20.0), hoy())
        assertTrue(e.fueraDeZona)
        assertEquals(241, e.distancia)
        assertEquals("Estás a 241 m de Matriz: si marcas aquí, quedará fuera de tu zona (radio de 150 m).", e.aviso?.texto)
        assertEquals(Tono.AVISO, e.aviso?.tono)
        assertEquals(2, e.circulos.size, "geocerca y precisión de 20 m")
        assertEquals("Mapa con tu ubicación: estás a 241 m de Matriz, fuera de tu zona", e.etiquetaMapa)
    }

    @Test
    fun sinZonaQueComparar() {
        val l = LecturaUbicacion(19.40, -99.20, 10.0)
        val viaje = evaluarUbicacion(l, hoy(modalidad = "viaje", lugar = Lugar("De viaje")))
        assertEquals(UBICACION_DE_VIAJE, viaje.aviso?.texto)
        assertFalse(viaje.fueraDeZona)
        assertNull(viaje.geocerca)
        assertEquals(UBICACION_SIN_SUCURSAL, evaluarUbicacion(l, hoy(lugar = null)).aviso?.texto)
        val sinPunto = evaluarUbicacion(l, hoy(lugar = Lugar("Bodega", 150, false)))
        assertEquals("Bodega aún no tiene punto en el mapa: al marcar se guarda tu ubicación, sin geocerca.", sinPunto.aviso?.texto)
        assertFalse(sinPunto.fueraDeZona)
    }

    @Test
    fun conUnKilometroDePrecisionNoSeSabeSiEstaDentro() {
        val e = evaluarUbicacion(LecturaUbicacion(19.40, -99.20, 2_000.0), hoy())
        assertNull(e.aviso)
        assertFalse(e.fueraDeZona, "sin saberlo no se pregunta antes de marcar")
        assertEquals(Tono.AVISO, e.insignia?.tono)
        assertEquals("Aproximada · ±2 km", e.insignia?.texto)
        assertTrue(e.notaPrecision!!.startsWith("Esta ubicación es aproximada (±2 km)"))
        val media = evaluarUbicacion(LecturaUbicacion(19.4326, -99.1332, 300.0), hoy())
        assertTrue(media.notaPrecision!!.startsWith("Tu ubicación todavía no es exacta (±300 m)"))
    }

    @Test
    fun sinLecturaSoloLaGeocerca() {
        val e = evaluarUbicacion(null, hoy())
        assertTrue(e.hayMapa)
        assertNull(e.insignia)
        assertNull(e.aviso)
        assertEquals("Mapa de Matriz, con una zona de 150 m", e.etiquetaMapa)
        assertFalse(evaluarUbicacion(null, hoy(lugar = null)).hayMapa)
    }

    @Test
    fun geocercaDelMarcajeDesdeElJson() {
        val m = jsonApi.decodeFromString<Marcaje>(
            """{"id":1,"tipo":"entrada","hora":"x","hora_local":"09:02","fecha_local":"2026-12-13","estado":"validado","metodo":"app",
            "latitud":19.4327,"longitud":-99.1332,"precision":12,"distancia":11,"lugar":"Matriz",
            "geocerca":{"latitud":19.4326,"longitud":-99.1332,"radio":150,"nombre":"Matriz"}}""",
        )
        assertEquals(Geocerca(19.4326, -99.1332, 150, "Matriz"), m.geocerca)
        val sinGeocerca = jsonApi.decodeFromString<Marcaje>(
            """{"id":2,"tipo":"salida","hora":"x","hora_local":"18:00","fecha_local":"2026-12-13","estado":"registrado","metodo":"app","geocerca":null}""",
        )
        assertNull(sinGeocerca.geocerca)
        val sinRadio = jsonApi.decodeFromString<Geocerca>("""{"latitud":1.0,"longitud":2.0,"radio":null}""")
        assertEquals(RADIO_GEOCERCA_POR_OMISION, sinRadio.radioMetros)
    }

    private fun marcaje(
        lugar: String? = "Matriz",
        lat: Double? = 19.4327,
        lng: Double? = -99.1332,
        distancia: Double? = 11.0,
        aproximada: Boolean = false,
        precision: Double? = 12.0,
        geocerca: Geocerca? = null,
        estado: String = "validado",
    ) = Marcaje(1, TipoMarcaje.ENTRADA, "x", "09:02", "2026-12-14", estado, "app", lat, lng, precision, distancia, lugar, aproximada, geocerca = geocerca)

    @Test
    fun detalleConLaGeocercaDelLugarDeHoyComoRespaldo() {
        val lugar = Lugar("Matriz", 150, true, 19.4326, -99.1332)
        val d = detalleUbicacion(marcaje(), lugar)
        assertTrue(d.hayMapa)
        assertEquals("Matriz", d.geocerca?.nombre)
        assertEquals(
            listOf(
                DatoDetalle("Lugar", "Matriz"),
                DatoDetalle("Estado", "En su zona"),
                DatoDetalle("Distancia a tu zona", "11 m (radio de 150 m)"),
                DatoDetalle("Coordenadas y precisión", "19.43270, -99.13320 · ±12 m"),
            ),
            d.datos,
        )
        assertEquals("Mapa del registro: a 11 m de Matriz, radio de 150 m, dentro de la zona", d.etiquetaMapa)
        assertNull(d.notaAproximada)
        // Otro lugar: la geocerca de Hoy no aplica.
        assertNull(detalleUbicacion(marcaje(lugar = "Sucursal Norte"), lugar).geocerca)
    }

    @Test
    fun detalleSinCoordenadasNoTieneMapa() {
        val d = detalleUbicacion(marcaje(lat = null, lng = null, distancia = null))
        assertFalse(d.hayMapa)
        assertEquals(DETALLE_SIN_UBICACION, d.sinMapa)
        assertEquals("Sin geocerca para comparar", d.datos.first { it.etiqueta == DETALLE_DISTANCIA }.valor)
        assertTrue(d.datos.none { it.etiqueta == DETALLE_COORDENADAS })
    }

    @Test
    fun detalleAproximadoDibujaLaPrecision() {
        val d = detalleUbicacion(marcaje(aproximada = true, precision = 2_500.0, distancia = null, geocerca = Geocerca(19.4326, -99.1332, 150, "Matriz")))
        assertEquals(2, d.circulos.size)
        assertEquals("La ubicación de este registro es aproximada (±3 km) y no se comparó con la geocerca.", d.notaAproximada)
        assertEquals("Sin geocerca para comparar", d.datos.first { it.etiqueta == DETALLE_DISTANCIA }.valor, "aproximada: no se calcula la distancia")
    }

    @Test
    fun detalleDeUnPendienteCalculaLaDistancia() {
        val d = detalleUbicacion(marcaje(distancia = null, estado = ESTADO_PENDIENTE, geocerca = Geocerca(19.4326, -99.1332, 150, "Matriz")))
        assertEquals("11 m (radio de 150 m)", d.datos.first { it.etiqueta == DETALLE_DISTANCIA }.valor)
    }

    @Test
    fun enlacesParaAbrirEnMapas() {
        assertEquals("geo:19.432600,-99.133200?q=19.432600,-99.133200(Matriz%20Centro)", uriGeo(19.4326, -99.1332, "Matriz Centro"))
        assertEquals("geo:19.432600,-99.133200?q=19.432600,-99.133200", uriGeo(19.4326, -99.1332, null))
        assertEquals("https://maps.apple.com/?ll=19.432600,-99.133200&q=Matriz%20Centro", enlaceAppleMaps(19.4326, -99.1332, "Matriz Centro"))
        assertEquals("Sucursal%20%C3%91", codificar("Sucursal Ñ"))
    }

    @Test
    fun decimalesSinFormatoDePlataforma() {
        assertEquals("19.43260", decimales(19.4326, 5))
        assertEquals("-99.13320", decimales(-99.1332, 5))
        assertEquals("0.00000", decimales(-0.000001, 5))
        assertEquals("3", decimales(2.6, 0))
        assertEquals("±12 m", textoPrecision(12.4))
        assertEquals("±2 km", textoPrecision(1_600.0))
    }

    @Test
    fun avisoDeConfirmacion() {
        val a = AvisoFueraDeZona(TipoMarcaje.ENTRADA, 240, "Matriz", 150)
        assertEquals(UBICACION_TITULO_FUERA, a.titulo)
        assertEquals("Estás a 240 m de Matriz: quedará fuera de tu zona (radio de 150 m) y quien administra lo verá.", a.texto)
        assertNotNull(tituloDetalleMarcaje(marcaje(), de24 = false).takeIf { it == "Entrada · 9:02 a. m." })
    }

    @Test
    fun detalleDeOtraPersonaNoDiceTuZona() {
        val d = detalleUbicacion(marcaje(lugar = null, geocerca = null), deOtraPersona = true)
        assertTrue(d.datos.any { it.etiqueta == "Distancia a la zona" })
        assertEquals("Mapa del registro: a 11 m de la zona, dentro de la zona", d.etiquetaMapa)
        val propio = detalleUbicacion(marcaje(lugar = null, geocerca = null))
        assertTrue(propio.datos.any { it.etiqueta == "Distancia a tu zona" })
    }

    @Test
    fun correccionSinUbicacionNoMuestraZona() {
        val c = Marcaje(2, TipoMarcaje.ENTRADA, "x", "09:00", "2026-12-14", "validado", METODO_CORRECCION, lugar = "Corrección aprobada")
        val d = detalleUbicacion(c)
        assertEquals(listOf(DatoDetalle("Lugar", "Corrección aprobada")), d.datos)
        assertTrue(!d.hayMapa)
        assertNull(etiquetaEstadoMarcaje(c))
        assertEquals("9:00 a. m., Entrada, Corrección aprobada", descripcionMarcaje(c, "9:00 a. m."))
        assertEquals("En su zona", etiquetaEstadoMarcaje(marcaje())?.texto)
    }
}
