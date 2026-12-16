package mx.avantcode.control.equipo

import mx.avantcode.control.avisos.DestinoAviso
import mx.avantcode.control.avisos.destinoDe
import mx.avantcode.control.jornada.Correccion
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.PersonaRef
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.sesion.Usuario
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TextosEquipoTest {
    private val panel = "https://control.avantcode.mx"

    @Test
    fun rolesQueGestionan() {
        listOf("dueno", "administrador", "rh", "supervisor").forEach { assertTrue(Usuario(1, "X", rol = it).gestiona, it) }
        assertFalse(Usuario(1, "X", rol = "empleado").gestiona)
        // Lo propio lo resuelve otra persona, salvo el dueño.
        assertFalse(Usuario(5, "X", rol = "administrador").puedeResolverDe(5))
        assertTrue(Usuario(5, "X", rol = "administrador").puedeResolverDe(6))
        assertTrue(Usuario(5, "X", rol = "dueno").puedeResolverDe(5))
    }

    @Test
    fun avisosDeGestionAbrenLaPestanaEquipo() {
        assertEquals(DestinoAviso.PorResolver, destinoDe("/panel/solicitudes", panel, "correccion", gestiona = true))
        assertEquals(DestinoAviso.PorResolver, destinoDe("/panel/entradas-y-salidas", panel, "marcaje_en_revision", gestiona = true))
        assertEquals(DestinoAviso.EquipoHoy, destinoDe("/panel/ubicacion", panel, "fuera_de_zona", gestiona = true))
        assertEquals(DestinoAviso.EquipoHoy, destinoDe("/panel/ubicacion", panel, "ubicacion_simulada", gestiona = true))
        // Horas extra siguen en la web (F3 diferido).
        assertEquals(DestinoAviso.Web("$panel/panel/solicitudes"), destinoDe("/panel/solicitudes", panel, "horas_extra", gestiona = true))
        // Sin la pestaña (empleado), los mismos tipos van a la web como antes.
        assertEquals(DestinoAviso.Web("$panel/panel/solicitudes"), destinoDe("/panel/solicitudes", panel, "correccion", gestiona = false))
        assertEquals(DestinoAviso.Registros, destinoDe("/panel/mis-registros", panel, "correccion_resuelta", gestiona = true))
    }

    private fun persona(estado: String, retardo: Int = 0, fuera: Boolean = false) =
        PersonaEquipo(id = 1, nombre = "Empleado Uno", estado = estado, retardo = retardo, fueraDeZona = fuera)

    @Test
    fun estadosComoLaWeb() {
        assertEquals("Trabajando" to Tono.OK, estadoPersona("trabajando").let { it.texto to it.tono })
        assertEquals("En descanso" to Tono.INFO, estadoPersona("descanso").let { it.texto to it.tono })
        assertEquals("Salió", estadoPersona("salio").texto)
        assertEquals("Sin entrada" to Tono.AVISO, estadoPersona("sin_entrada").let { it.texto to it.tono })
        assertEquals("Sin salida", estadoPersona("sin_salida").texto)
        assertEquals("Descansa hoy", estadoPersona("descansa").texto)
        assertEquals(
            listOf("Trabajando", "Retardo 20 min", "Fuera de zona"),
            insigniasPersona(persona("trabajando", retardo = 20, fuera = true)).map { it.texto },
        )
    }

    @Test
    fun lineasDeUnaPersona() {
        val p = PersonaEquipo(
            id = 1, nombre = "Empleado Uno", puesto = "Ventas", sucursal = "Matriz", modalidad = "sucursal",
            turno = TurnoEquipo("Matutino", "09:00", "18:00"), estado = "trabajando", entrada = "09:20", minutos = 95,
        )
        assertEquals("Ventas · Matriz · 09:00 a 18:00", subtituloPersona(p))
        assertEquals("Entrada 09:20 · 1 h 35 min", lineaPersona(p))
        assertEquals("Home office · sin turno", subtituloPersona(persona("sin_entrada").copy(modalidad = "home_office")))
        assertNull(lineaPersona(persona("sin_entrada")))
        assertEquals("De 1 persona", detallePersonas(1))
        assertEquals("Nadie con retardo", detalleRetardos(0))
        assertEquals("2 con retardo", detalleRetardos(2))
    }

    private val revision = Marcaje(
        id = 9, tipo = TipoMarcaje.SALIDA, hora = "2026-12-13T18:05:00Z", horaLocal = "18:05", fechaLocal = "2026-12-13",
        estado = "revision", metodo = "app", lugar = "Matriz", distancia = 15.0, ubicacionSimulada = true, persona = "Empleado Uno",
    )

    @Test
    fun tarjetaDeRevision() {
        assertEquals("Salida · dom 13 dic, 18:05", tituloRevision(revision))
        assertEquals("Matriz · a 15 m", lugarRevision(revision))
        assertEquals(listOf(SIN_CONEXION, GPS_FALSO), insigniasRevision(revision).map { it.texto })
        assertEquals(Tono.ERROR, insigniasRevision(revision).last().tono)
        assertEquals("Validar salida de Empleado Uno, dom 13 dic, 18:05", etiquetaDecisionRevision(Decision.VALIDAR, revision))
    }

    @Test
    fun tarjetaDeCorreccion() {
        val c = Correccion(
            id = 3, tipo = TipoMarcaje.ENTRADA, horaPropuesta = "x", horaLocal = "09:00", fechaLocal = "2026-12-14",
            motivo = "Olvidé marcar", persona = PersonaRef(101, "Empleado Uno"),
        )
        assertEquals("Pide registrar entrada el lun 14 dic a las 09:00", textoPideCorreccion(c))
        assertNull(textoReemplaza(c))
        assertEquals("Reemplaza su registro de las 18:05 (salida).", textoReemplaza(c.copy(original = revision)))
        assertEquals("«Olvidé marcar»", textoMotivoCorreccion(c))
        assertEquals("Rechazar la corrección de Empleado Uno", etiquetaDecisionCorreccion(Decision.RECHAZAR, c))
    }

    @Test
    fun contadores() {
        assertNull(insigniaPendientes(0))
        assertEquals("3", insigniaPendientes(3))
        assertEquals("99+", insigniaPendientes(120))
        assertEquals("Equipo, 3 por resolver", etiquetaPestanaEquipo(3))
        assertEquals("Equipo", etiquetaPestanaEquipo(0))
        assertEquals("Por resolver, 1 pendiente", etiquetaPorResolver(1))
    }
}
