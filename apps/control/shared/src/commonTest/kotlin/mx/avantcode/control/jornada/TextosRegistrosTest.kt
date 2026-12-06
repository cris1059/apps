package mx.avantcode.control.jornada

import kotlin.test.Test
import kotlin.test.assertEquals

class TextosRegistrosTest {
    private fun m(id: Int, tipo: TipoMarcaje, hora: String) = Marcaje(id, tipo, "", hora, "2026-12-05", "validado", "app")

    @Test
    fun fechas() {
        assertEquals("sáb 5 dic", fechaCorta("2026-12-05"))
        assertEquals("23 nov – 6 dic", textoRango("2026-11-23", "2026-12-06"))
        assertEquals("24 dic 2026 – 6 ene", textoRango("2026-12-24", "2027-01-06"))
        assertEquals("x", fechaCorta("x"))
    }

    @Test
    fun resumenDeUnaJornada() {
        val cerrada = JornadaDia(
            fecha = "2026-12-05",
            resumen = Resumen(salida = "s", minutosTrabajados = 480, minutosDescanso = 30, fueraDeZona = true),
            marcajes = listOf(m(1, TipoMarcaje.ENTRADA, "09:00"), m(2, TipoMarcaje.SALIDA, "17:30")),
        )
        assertEquals("09:00 a 17:30 · 8 h · descanso 30 min", textoJornada(cerrada))
        assertEquals(listOf("Fuera de zona"), etiquetasJornada(cerrada).map { it.texto })
        val sinSalida = JornadaDia(fecha = "2026-12-04", sinSalida = true, resumen = Resumen(minutosTrabajados = 60), marcajes = listOf(m(3, TipoMarcaje.ENTRADA, "09:10")))
        assertEquals("09:10 · 1 h", textoJornada(sinSalida))
        assertEquals(Tono.AVISO, etiquetasJornada(sinSalida).single().tono)
    }
}
