package mx.avantcode.control.jornada

import kotlin.test.Test
import kotlin.test.assertEquals

/** SP-06B paso 2: notas del marcaje (C4), cifra del turno (C6), encabezado de Hoy y semanas de Registros (B2). */
class DistribucionTest {
    private fun m(
        lugar: String? = "Matriz",
        simulada: Boolean = false,
        revision: RevisionMarcaje? = null,
        origen: String = ORIGEN_EN_LINEA,
        recibido: String? = null,
        distancia: Double? = null,
    ) = Marcaje(
        1, TipoMarcaje.ENTRADA, "2026-12-13T15:02:00Z", "09:02", "2026-12-13", "validado", "app",
        lugar = lugar, distancia = distancia, origen = origen, recibido = recibido, ubicacionSimulada = simulada, revision = revision,
    )

    @Test
    fun notasComoLaWeb() {
        assertEquals(emptyList(), notasMarcaje(m()))
        assertEquals(listOf("Ubicación simulada (GPS falso)"), notasMarcaje(m(simulada = true)))
        assertEquals(listOf("Validado por quien administra"), notasMarcaje(m(revision = RevisionMarcaje("validado"))))
        assertEquals(listOf("Rechazado: «No coincide»"), notasMarcaje(m(revision = RevisionMarcaje("rechazado", motivo = " No coincide "))))
        assertEquals(listOf("Rechazado"), notasMarcaje(m(revision = RevisionMarcaje("rechazado", motivo = "  "))))
        // 2026-12-14T00:20Z = 13 dic, 18:20 en Ciudad de México.
        assertEquals(
            listOf("Sin conexión · llegó el 13 dic a las 18:20"),
            notasMarcaje(m(origen = ORIGEN_SIN_CONEXION, recibido = "2026-12-14T00:20:00.000Z")),
        )
        assertEquals(
            listOf("Sin conexión · llegó el 13 dic a las 6:20 p. m."),
            notasMarcaje(m(origen = ORIGEN_SIN_CONEXION, recibido = "2026-12-14T00:20:00.000Z"), de24 = false),
        )
        assertEquals(listOf("Sin conexión"), notasMarcaje(m(origen = ORIGEN_SIN_CONEXION)))
    }

    @Test
    fun detalleJuntaLugarYNotasSinRepetirSinConexion() {
        assertEquals("Matriz · a 35 m", detalleMarcaje(m(distancia = 34.6)))
        assertEquals(
            "Matriz · Validado por quien administra · Sin conexión · llegó el 13 dic a las 18:20",
            detalleMarcaje(m(revision = RevisionMarcaje("validado"), origen = ORIGEN_SIN_CONEXION, recibido = "2026-12-14T00:20:00Z")),
        )
        assertEquals("", detalleMarcaje(m(lugar = null)))
    }

    @Test
    fun cifraDelTurno() {
        val base = Hoy(ahora = "2026-12-15T15:00:00Z", fecha = "2026-12-15", zona = "America/Mexico_City", registraJornada = true)
        assertEquals(CifraTexto("Sin turno", "Pídelo a quien administra"), cifraTurno(base))
        val t = Turno("Matutino", "09:00", "18:00", 10)
        assertEquals(CifraTexto("Matutino", "09:00 a 18:00 · tolerancia 10 min"), cifraTurno(base.copy(turno = t)))
        assertEquals(CifraTexto("Matutino", "9:00 a. m. a 6:00 p. m."), cifraTurno(base.copy(turno = t.copy(tolerancia = null)), de24 = false))
        assertEquals(CifraTexto("Matutino", "Hoy no te toca trabajar"), cifraTurno(base.copy(turno = t.copy(hoy = false))))
    }

    @Test
    fun encabezadoDeHoy() {
        assertEquals("Empresa Demo · Martes, 15 de diciembre", lineaEmpresaFecha("Empresa Demo", "2026-12-15"))
        assertEquals("Martes, 15 de diciembre", lineaEmpresaFecha(" ", "2026-12-15"))
        assertEquals("Martes, 15 de diciembre", lineaEmpresaFecha(null, "2026-12-15"))
    }

    @Test
    fun semanasDeLunesADomingo() {
        fun j(fecha: String) = JornadaDia(fecha)
        // 15 dic 2026 es martes; 14 dic es lunes; 13 dic es domingo.
        val semanas = agruparPorSemana(listOf(j("2026-12-15"), j("2026-12-14"), j("2026-12-13"), j("2026-12-07"), j("2026-12-02")))
        assertEquals(listOf("Semana del 14 al 20 dic", "Semana del 7 al 13 dic", "Semana del 30 nov al 6 dic"), semanas.map { it.titulo })
        assertEquals(listOf("2026-12-15", "2026-12-14"), semanas[0].jornadas.map { it.fecha })
        assertEquals(listOf("2026-12-13", "2026-12-07"), semanas[1].jornadas.map { it.fecha })
        assertEquals(listOf(SemanaJornadas("", listOf(j("x")))), agruparPorSemana(listOf(j("x"))))
    }
}

class AccionAvisoTest {
    @Test
    fun accionSegunElDestino() {
        assertEquals(null, mx.avantcode.control.avisos.accionAviso(null))
        assertEquals("Ver", mx.avantcode.control.avisos.accionAviso(mx.avantcode.control.avisos.DestinoAviso.Registros))
        assertEquals("Abrir en la web", mx.avantcode.control.avisos.accionAviso(mx.avantcode.control.avisos.DestinoAviso.Web("https://x")))
    }
}
