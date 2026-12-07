package mx.avantcode.control.jornada

import kotlin.test.Test
import kotlin.test.assertEquals

/** Formato de hora del sistema, distancia y lectura de la fila de marcaje (Hoy y Registros). */
class FilaMarcajeTest {
    private fun m(lugar: String? = null, aproximada: Boolean = false, distancia: Double? = null) =
        Marcaje(1, TipoMarcaje.ENTRADA, "x", "09:05", "2026-12-06", "validado", "web", lugar = lugar, aproximada = aproximada, distancia = distancia)

    @Test
    fun horaEn24y12() {
        assertEquals("09:05", formatoHora("09:05", de24 = true))
        assertEquals("9:05 a. m.", formatoHora("09:05", de24 = false))
        assertEquals("12:30 a. m.", formatoHora("00:30", de24 = false))
        assertEquals("12:00 p. m.", formatoHora("12:00", de24 = false))
        assertEquals("5:45 p. m.", formatoHora("17:45", de24 = false))
        assertEquals("—", formatoHora("—", de24 = false))
    }

    @Test
    fun lugarConDistancia() {
        assertEquals("", lugarDe(m()))
        assertEquals("Sucursal Centro · a 35 m", lugarDe(m("Sucursal Centro", distancia = 34.6)))
        assertEquals("Sucursal Centro · ubicación aproximada", lugarDe(m("Sucursal Centro", aproximada = true)))
    }

    @Test
    fun lecturaDeLaFila() {
        assertEquals("9:05 a. m., Entrada, En su zona", descripcionMarcaje(m(), "9:05 a. m."))
        assertEquals("09:05, Entrada, Sucursal Centro · a 12 m, En su zona", descripcionMarcaje(m("Sucursal Centro", distancia = 12.0), "09:05"))
    }
}
