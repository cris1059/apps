package mx.avantcode.control.jornada

import kotlin.test.Test
import kotlin.test.assertEquals

class TextosJornadaTest {
    private val base = Hoy(ahora = "2026-12-06T15:00:00.000Z", fecha = "2026-12-06", zona = "America/Mexico_City", registraJornada = true, aceptoUbicacion = true)
    private fun m(tipo: TipoMarcaje, hora: String) =
        Marcaje(1, tipo, "x", hora, "2026-12-06", "validado", "web")

    @Test
    fun duraciones() {
        assertEquals("0 min", duracion(0))
        assertEquals("45 min", duracion(45))
        assertEquals("2 h", duracion(120))
        assertEquals("7 h 30 min", duracion(450))
        assertEquals("0 min", duracion(-5))
        assertEquals("07:30:05", reloj(27_005))
    }

    @Test
    fun fechaEnEspanol() {
        assertEquals("domingo, 6 de diciembre", fechaLarga("2026-12-06"))
        assertEquals("lunes, 1 de junio", fechaLarga("2026-06-01"))
        assertEquals("no-es-fecha", fechaLarga("no-es-fecha"))
    }

    @Test
    fun horaEnLaZonaDeLaSucursal() {
        // 2026-12-06T15:00:05Z = 09:00:05 en Ciudad de México (UTC-6, sin horario de verano)
        assertEquals("09:00:05", horaEn("America/Mexico_City", 1_796_569_205_000))
        assertEquals("15:00:05", horaEn("UTC", 1_796_569_205_000))
    }

    @Test
    fun estadosDelDia() {
        assertEquals("Aún no registras tu entrada", estadoJornada(base).texto)

        val trabajando = base.copy(marcajes = listOf(m(TipoMarcaje.ENTRADA, "09:02")), resumen = Resumen(minutosTrabajados = 60, abierta = true))
        assertEquals("Trabajando desde las 09:02 · llevas 1 h 5 min", estadoJornada(trabajando, minutosDesdeCarga = 5).texto)

        val descanso = base.copy(
            marcajes = listOf(m(TipoMarcaje.ENTRADA, "09:02"), m(TipoMarcaje.INICIO_DESCANSO, "13:00")),
            resumen = Resumen(minutosTrabajados = 238, abierta = true, enDescanso = true),
        )
        assertEquals("En descanso desde las 13:00", estadoJornada(descanso).texto)

        val terminada = base.copy(terminada = JornadaTerminada("09:02", "18:01", 479))
        assertEquals("Tu jornada de hoy terminó: de 09:02 a 18:01, trabajaste 7 h 59 min", estadoJornada(terminada).texto)
    }

    @Test
    fun lugarYTurno() {
        assertEquals("Aún no tienes sucursal asignada", textoLugar(base))
        assertEquals("Matriz · dentro de 150 m", textoLugar(base.copy(lugar = Lugar("Matriz", 150, conGeocerca = true))))
        assertEquals("Matriz · sin geocerca", textoLugar(base.copy(lugar = Lugar("Matriz", 150, conGeocerca = false))))
        assertEquals("De viaje (desde cualquier lugar)", textoLugar(base.copy(modalidad = "viaje")))
        assertEquals("Sin turno asignado", textoTurno(base))
        assertEquals("Matutino · 09:00 a 18:00 (tolerancia 10 min)", textoTurno(base.copy(turno = Turno("Matutino", "09:00", "18:00", 10))))
        assertEquals("Hoy no te toca trabajar", textoTurno(base.copy(turno = Turno("Matutino", "09:00", "18:00", 10, hoy = false))))
    }
}
