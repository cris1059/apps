package mx.avantcode.control.jornada

import com.russhwolf.settings.MapSettings
import mx.avantcode.core.storage.Preferencias
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RelojTest {
    private fun turno(entrada: String, salida: String, hoy: Boolean = true) = Turno("Matutino", entrada, salida, hoy = hoy)

    @Test
    fun partesEn24Horas() {
        assertEquals(PartesHora("09", "41", "07", null), partesHora("09:41:07", de24 = true))
        assertEquals("Hora: 9:41", partesHora("09:41:07", de24 = true)!!.accesible)
    }

    @Test
    fun partesEn12HorasConSufijo() {
        assertEquals(PartesHora("9", "41", "00", "a. m."), partesHora("09:41", de24 = false))
        assertEquals(PartesHora("12", "05", "30", "a. m."), partesHora("00:05:30", de24 = false))
        assertEquals(PartesHora("12", "00", "00", "p. m."), partesHora("12:00:00", de24 = false))
        assertEquals("Hora: 3:20 p. m.", partesHora("15:20:00", de24 = false)!!.accesible)
    }

    @Test
    fun horaInvalidaDaNull() {
        assertNull(partesHora("", de24 = true))
        assertNull(partesHora("25:00:00", de24 = true))
        assertNull(partesHora("9:4", de24 = false))
    }

    @Test
    fun progresoDeUnTurnoDeDia() {
        val p = progresoJornada(turno("09:00", "18:00"), registraJornada = true, segundosTrabajados = 200 * 60L)!!
        assertEquals("3 h 20 min de 9 h", p.texto)
        assertEquals(200f / 540f, p.fraccion)
        assertEquals("37 % de la jornada: 3 h 20 min de 9 h", p.accesible)
    }

    @Test
    fun turnoNocturnoCruzaLaMedianoche() {
        val p = progresoJornada(turno("22:00", "06:00:00"), registraJornada = true, segundosTrabajados = 4 * 3600L)!!
        assertEquals("4 h de 8 h", p.texto)
        assertEquals(0.5f, p.fraccion)
    }

    @Test
    fun masDelTurnoSeTopaPeroElTextoDiceLaVerdad() {
        val p = progresoJornada(turno("09:00", "17:00"), registraJornada = true, segundosTrabajados = 9 * 3600L)!!
        assertEquals(1f, p.fraccion)
        assertEquals("9 h de 8 h", p.texto)
        assertTrue(p.accesible.startsWith("113 %"))
    }

    @Test
    fun sinTurnoDescansoOSinJornadaNoHayBarra() {
        assertNull(progresoJornada(null, registraJornada = true, segundosTrabajados = 60))
        assertNull(progresoJornada(turno("09:00", "18:00", hoy = false), registraJornada = true, segundosTrabajados = 60))
        assertNull(progresoJornada(turno("09:00", "18:00"), registraJornada = false, segundosTrabajados = 60))
        assertNull(progresoJornada(turno("x", "18:00"), registraJornada = true, segundosTrabajados = 60))
    }

    @Test
    fun antesDeEntrarLaBarraEmpiezaEnCero() {
        val p = progresoJornada(turno("09:00", "18:00"), registraJornada = true, segundosTrabajados = 0)!!
        assertEquals(0f, p.fraccion)
        assertEquals("0 min de 9 h", p.texto)
    }

    @Test
    fun ajustesPorOmisionYGuardados() {
        val settings = MapSettings()
        val a = AjustesReloj(Preferencias(settings))
        assertEquals(PreferenciaReloj(EstiloReloj.CARATULA, barra = true), a.estado.value)
        a.cambiarEstilo(EstiloReloj.RODILLO)
        a.cambiarBarra(false)
        assertEquals(PreferenciaReloj(EstiloReloj.RODILLO, barra = false), a.estado.value)
        // Otra instancia (la app se volvió a abrir) lee lo guardado.
        val b = AjustesReloj(Preferencias(settings))
        assertEquals(EstiloReloj.RODILLO, b.estado.value.estilo)
        assertFalse(b.estado.value.barra)
    }

    @Test
    fun claveDesconocidaVuelveAlEstiloPorOmision() {
        assertEquals(EstiloReloj.CARATULA, EstiloReloj.deClave("otro"))
        assertEquals(EstiloReloj.CARATULA, EstiloReloj.deClave(null))
        assertEquals(EstiloReloj.ANILLO, EstiloReloj.deClave("anillo"))
    }

    @Test
    fun quienYaEligioContrasteLoConserva() {
        val settings = MapSettings()
        Preferencias(settings).guardar("reloj_estilo", "contraste")
        assertEquals(EstiloReloj.CONTRASTE, AjustesReloj(Preferencias(settings)).estado.value.estilo)
    }

    @Test
    fun sieteEstilosEnElOrdenDePerfil() {
        assertEquals(
            listOf("caratula", "matriz", "flip", "tinta", "contraste", "anillo", "rodillo"),
            EstiloReloj.entries.map { it.clave },
        )
        assertEquals(EstiloReloj.CARATULA, EstiloReloj.POR_OMISION)
    }

    @Test
    fun segmentosDeCadaDigito() {
        assertEquals("abcdefg", segmentosDe('8'))
        assertEquals("bc", segmentosDe('1'))
        assertEquals("", segmentosDe(' '))
        assertTrue(segmentoEncendido('7', 'a'))
        assertFalse(segmentoEncendido('7', 'g'))
        // Cada dígito enciende solo segmentos válidos y sin repetir.
        ('0'..'9').forEach { c -> assertTrue(segmentosDe(c).all { it in SEGMENTOS } && segmentosDe(c).toSet().size == segmentosDe(c).length) }
    }

    @Test
    fun puntosDeCadaDigito() {
        ('0'..'9').forEach { c ->
            val p = puntosDe(c)
            assertEquals(MATRIZ_FILAS, p.size)
            assertTrue(p.all { it.length == MATRIZ_COLUMNAS && it.all { x -> x == '0' || x == '1' } })
            assertTrue(p.any { '1' in it })
        }
        assertTrue(puntosDe(' ').none { '1' in it })
        assertTrue(puntoEncendido('1', 0, 2))
        assertFalse(puntoEncendido('1', 0, 0))
        assertFalse(puntoEncendido('1', 9, 0))
    }

    @Test
    fun digitosParaLosRelojesDeCifras() {
        assertEquals("0941", partesHora("09:41:05", de24 = true)!!.digitos)
        assertEquals(" 941", partesHora("09:41:05", de24 = false)!!.digitos)
        assertEquals("1205", partesHora("00:05:00", de24 = false)!!.digitos)
        assertEquals("1736", partesHora("17:36:00", de24 = true)!!.digitos)
    }
}
