package mx.avantcode.control.actividades

import mx.avantcode.control.jornada.Tono
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TextosActividadesTest {
    private fun a(estado: String, fecha: String? = null, vencida: Boolean = false, prioridad: String = "media", creo: String? = "Administrador Demo") =
        Actividad(id = 1, titulo = "Inventario", prioridad = prioridad, estado = estado, fechaLimite = fecha, vencida = vencida, creadaPor = creo)

    @Test
    fun siguientePasoDeLaPersona() {
        assertEquals(EstadoActividad.EN_PROGRESO, a("pendiente").siguiente)
        assertEquals(EstadoActividad.EN_REVISION, a("en_progreso").siguiente)
        assertNull(a("en_revision").siguiente)
        assertNull(a("completada").siguiente)
        assertEquals("Empezar", textoAvanzar(EstadoActividad.EN_PROGRESO))
        assertEquals("Enviar a revisión", textoAvanzar(EstadoActividad.EN_REVISION))
        assertEquals(EstadoActividad.PENDIENTE, EstadoActividad.desde("desconocido"))
    }

    @Test
    fun insigniasYFechas() {
        assertEquals(Tono.AVISO, insigniaEstado(EstadoActividad.PENDIENTE).tono)
        assertEquals(Tono.OK, insigniaEstado(EstadoActividad.COMPLETADA).tono)
        assertEquals("Urgente", insigniaPrioridad("urgente").texto)
        assertEquals("Media", insigniaPrioridad("rara").texto)
        assertEquals("Para el mié 16 dic", textoFechaLimite(a("pendiente", "2026-12-16"))?.texto)
        assertEquals(Tono.AVISO, textoFechaLimite(a("pendiente", "2026-12-14", vencida = true))?.tono)
        assertEquals("Venció el lun 14 dic", textoFechaLimite(a("pendiente", "2026-12-14", vencida = true))?.texto)
        assertNull(textoFechaLimite(a("pendiente")))
        assertEquals("Te la asignó tu empresa", textoAsignada(a("pendiente", creo = null)))
        assertEquals("En revisión: falta que la aprueben", textoSinAccion(a("en_revision")))
        assertNull(textoSinAccion(a("pendiente")))
        assertEquals("Inventario. Estado: Pendiente. Prioridad alta. Para el mié 16 dic", etiquetaActividad(a("pendiente", "2026-12-16", prioridad = "alta")))
    }

    @Test
    fun resumenDeLaTarjeta() {
        assertEquals("2 por hacer · 1 en revisión", resumenActividades(listOf(a("pendiente"), a("en_progreso"), a("en_revision"), a("completada"))))
        assertNull(resumenActividades(listOf(a("completada"))))
    }
}
