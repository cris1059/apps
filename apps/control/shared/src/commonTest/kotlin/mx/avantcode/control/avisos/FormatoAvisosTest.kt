package mx.avantcode.control.avisos

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** E5 (grupos «Hoy» / «Anteriores») y E12 (fechas del servidor en formato local). */
class FormatoAvisosTest {
    // 2026-12-15 21:30 en la Ciudad de México (UTC-6) = 2026-12-16 03:30 UTC.
    private val ahora = 1_797_391_800_000L

    private fun aviso(id: Long, creadoEn: String?) = Aviso(id = id, tipo = "x", titulo = "t", texto = "x", creadoEn = creadoEn)

    @Test
    fun agrupaPorDiaDeLaEmpresaYConservaElOrden() {
        val avisos = listOf(
            aviso(1, "2026-12-16T02:00:00.000Z"), // 15 dic 20:00 local: hoy
            aviso(2, "2026-12-15T05:00:00.000Z"), // 14 dic 23:00 local: anterior aunque en UTC sea el 15
            aviso(3, "2026-12-15T07:00:00.000Z"), // 15 dic 01:00 local: hoy
            aviso(4, null),
        )
        val g = agruparAvisos(avisos, ahora)
        assertEquals(listOf("Hoy", "Anteriores"), g.map { it.titulo })
        assertEquals(listOf(1L, 3L), g[0].avisos.map { it.id })
        assertEquals(listOf(2L, 4L), g[1].avisos.map { it.id })
    }

    @Test
    fun sinGruposVacios() {
        assertEquals(listOf("Anteriores"), agruparAvisos(listOf(aviso(1, "2026-12-01T15:00:00Z")), ahora).map { it.titulo })
        assertEquals(listOf("Hoy"), agruparAvisos(listOf(aviso(1, "2026-12-15T18:00:00Z")), ahora).map { it.titulo })
        assertTrue(agruparAvisos(emptyList(), ahora).isEmpty())
    }

    @Test
    fun fechaYHoraEn12Horas() {
        assertEquals(
            "Tu corrección (salida del lun 14 dic a las 6:00 p. m.) fue aprobada.",
            textoAviso("Tu corrección (salida del 2026-12-14 a las 18:00) fue aprobada.", de24 = false, anioActual = 2026),
        )
    }

    @Test
    fun en24HorasLaHoraQuedaIgual() {
        assertEquals(
            "Tu registro sin conexión (entrada del dom 13 dic a las 09:02) fue validado.",
            textoAviso("Tu registro sin conexión (entrada del 2026-12-13 a las 09:02) fue validado.", de24 = true, anioActual = 2026),
        )
    }

    @Test
    fun horaSolaYConSegundos() {
        assertEquals("Aún no registras tu entrada: tu turno empezó a las 9:00 a. m.", textoAviso("Aún no registras tu entrada: tu turno empezó a las 09:00.", false))
        assertEquals("registró su entrada a las 12:05 p. m., a 240 m", textoAviso("registró su entrada a las 12:05:33, a 240 m", false))
    }

    @Test
    fun otroAnioLlevaElAnio() {
        assertEquals("para el jue 31 dic 2026.", textoAviso("para el 2026-12-31.", false, anioActual = 2027))
    }

    @Test
    fun loQueNoCoincideSeDejaTalCual() {
        val raros = listOf(
            "Sin fechas ni horas.",
            "Fecha imposible 2026-13-45 a las 25:00.",
            "Llevas 11 h trabajando hoy: el máximo es 12 h.",
            "«Motivo: llegué 10:30» sin «a las».",
        )
        raros.forEach { assertEquals(it, textoAviso(it, false, 2026)) }
    }
}
