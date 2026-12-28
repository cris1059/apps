package mx.avantcode.control.equipo

import mx.avantcode.control.jornada.Correccion
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.duracion
import mx.avantcode.control.jornada.fechaCorta
import mx.avantcode.control.jornada.formatoHora

/* Textos de la pestaña «Equipo» de quien administra (D7), los mismos en Android e iOS. Vienen de la web. */

const val PESTANA_EQUIPO = "Equipo"
const val EQUIPO_TITULO = "Equipo"
const val SECCION_POR_RESOLVER = "Por resolver"
const val SECCION_EQUIPO_HOY = "Equipo hoy"

const val EQUIPO_CARGANDO = "Cargando…"
const val MAS_EN_LA_WEB = "Más en la web"

/* Por resolver (F1 + F2) */
const val POR_RESOLVER_REVISIONES = "Registros sin conexión"
const val POR_RESOLVER_REVISIONES_AYUDA = "Se hicieron sin señal en la app. Valídalos para que cuenten o recházalos."
const val POR_RESOLVER_CORRECCIONES = "Correcciones"
const val POR_RESOLVER_CORRECCIONES_AYUDA = "Lo que pide tu equipo cuando olvidó marcar o marcó mal."
const val POR_RESOLVER_VACIO_TITULO = "Nada por resolver"
const val POR_RESOLVER_VACIO_TEXTO = "Cuando alguien marque sin conexión o pida una corrección, aparece aquí."
const val BOTON_VALIDAR = "Validar"
const val BOTON_APROBAR = "Aprobar"
const val BOTON_RECHAZAR = "Rechazar"
const val BOTON_CANCELAR_DECISION = "Cancelar"
const val PROPIO_REVISION = "Es tuyo: lo revisa otra persona que administre."
const val PROPIA_CORRECCION = "Es tuya: la resuelve otra persona que administre."
const val GPS_FALSO = "GPS falso"
const val SIN_CONEXION = "Sin conexión"
const val VER_UBICACION = "Ver ubicación"

const val VALIDAR_TITULO = "Validar este registro"
const val VALIDAR_TEXTO = "Se hizo sin conexión. Al validarlo cuenta en su jornada como cualquier otro."
const val RECHAZAR_REGISTRO_TITULO = "Rechazar este registro"
const val RECHAZAR_REGISTRO_TEXTO =
    "No contará en su jornada ni en las horas; se conserva con la etiqueta «Rechazado». Si falta un registro, la persona puede pedir una corrección."
const val MOTIVO_OPCIONAL = "Motivo (opcional)"
const val MOTIVO_EJEMPLO = "Ej. Ese día no tenía turno en esa sucursal."
const val APROBAR_TITULO = "Aprobar la corrección"
const val APROBAR_TEXTO = "Se crea el registro con la hora correcta y el original queda como «corregido»: nunca se borra."
const val RECHAZAR_CORRECCION_TITULO = "Rechazar la corrección"
const val RECHAZAR_CORRECCION_TEXTO = "Sus registros se quedan como están. La persona recibe un aviso con tu comentario."
const val COMENTARIO_OPCIONAL = "Comentario (opcional)"
const val COMENTARIO_EJEMPLO = "Ej. Ese día sí marcaste a tiempo."

/* Equipo hoy (F4) */
const val CIFRA_TRABAJANDO = "Trabajando ahora"
const val CIFRA_DESCANSO = "En descanso"
const val CIFRA_SIN_ENTRADA = "Sin entrada"
const val CIFRA_FUERA_DE_ZONA = "Fuera de su zona"
const val FUERA_DE_ZONA_DETALLE = "Marcaron lejos de su lugar"
const val EQUIPO_VACIO_TITULO = "Nadie registra jornada todavía"
const val EQUIPO_VACIO_TEXTO = "Da de alta a tu equipo en Empleados, en la web, y asígnales su sucursal y su turno."
const val EQUIPO_FILTRO_VACIO = "Nadie en este filtro."
const val EQUIPO_NOTA = "La sucursal, el turno y dónde marca cada quien se ajustan en Empleados, en la web."
const val ETIQUETA_FILTROS = "Filtrar"
const val FUERA_DE_ZONA = "Fuera de zona"

/* Más en la web (F6) */
const val MAS_WEB_TITULO = "Más funciones en la web"
const val MAS_WEB_TEXTO = "En la app resuelves lo del día. Lo demás está en el panel, desde la computadora:"
val MAS_WEB_FUNCIONES = listOf(
    "Horas extra por autorizar",
    "Reportes, entradas y salidas por rango y registros históricos",
    "Costos y nómina",
    "Empleados, turnos, sucursales y geocercas",
    "Calendario, cumplimiento y bitácora",
    "Kioscos, suscripción y configuración",
)
const val MAS_WEB_ABRIR = "Abrir el panel"
const val MAS_WEB_CERRAR = "Ahora no"

/** Decisión que se manda al servidor. */
enum class Decision(val clave: String) { VALIDAR("validar"), APROBAR("aprobar"), RECHAZAR("rechazar") }

/** Filtros de «Equipo hoy», como en la web. */
enum class FiltroEquipo(val texto: String) {
    TODOS("Todos"),
    TRABAJANDO("Trabajando"),
    DESCANSO("Descanso"),
    SIN_ENTRADA("Sin entrada"),
    SALIERON("Salieron"),
    RETARDOS("Retardos"),
    FUERA("Fuera de zona"),
}

fun filtrar(personas: List<PersonaEquipo>, filtro: FiltroEquipo): List<PersonaEquipo> = when (filtro) {
    FiltroEquipo.TODOS -> personas
    FiltroEquipo.TRABAJANDO -> personas.filter { it.estado == "trabajando" }
    FiltroEquipo.DESCANSO -> personas.filter { it.estado == "descanso" }
    FiltroEquipo.SIN_ENTRADA -> personas.filter { it.estado == "sin_entrada" }
    FiltroEquipo.SALIERON -> personas.filter { it.estado == "salio" }
    FiltroEquipo.RETARDOS -> personas.filter { it.retardo > 0 }
    FiltroEquipo.FUERA -> personas.filter { it.fueraDeZona }
}

/** Estado de una persona hoy, con el tono de la web (`ESTADOS` de Equipo.jsx). */
fun estadoPersona(estado: String): TextoConTono = when (estado) {
    "trabajando" -> TextoConTono("Trabajando", Tono.OK)
    "descanso" -> TextoConTono("En descanso", Tono.INFO)
    "salio" -> TextoConTono("Salió", Tono.NEUTRO)
    "sin_entrada" -> TextoConTono("Sin entrada", Tono.AVISO)
    "sin_salida" -> TextoConTono("Sin salida", Tono.AVISO)
    "descansa" -> TextoConTono("Descansa hoy", Tono.NEUTRO)
    else -> TextoConTono(estado, Tono.NEUTRO)
}

/** Insignias de una persona: su estado, el retardo y si marcó fuera de zona. */
fun insigniasPersona(p: PersonaEquipo): List<TextoConTono> = buildList {
    add(estadoPersona(p.estado))
    if (p.retardo > 0) add(TextoConTono("Retardo ${duracion(p.retardo)}", Tono.ERROR))
    if (p.fueraDeZona) add(TextoConTono(FUERA_DE_ZONA, Tono.AVISO))
}

private fun modalidadCorta(m: String?): String? = when (m) {
    "home_office" -> "Home office"
    "viaje" -> "De viaje"
    else -> null
}

/** «Matriz · 9:00 a 18:00» o «Home office · sin turno». */
fun subtituloPersona(p: PersonaEquipo, de24: Boolean = true): String {
    val lugar = modalidadCorta(p.modalidad) ?: p.sucursal ?: "Sin sucursal"
    val turno = p.turno?.let { "${formatoHora(it.entrada, de24)} a ${formatoHora(it.salida, de24)}" } ?: "sin turno"
    return listOfNotNull(p.puesto?.takeIf { it.isNotBlank() }, lugar, turno).joinToString(" · ")
}

/** «Entrada 9:02 · último: Salida 18:05 · 8 h 30 min»; `null` si aún no marca. */
fun lineaPersona(p: PersonaEquipo, de24: Boolean = true): String? {
    if (p.entrada == null && p.ultima == null) return null
    return listOfNotNull(
        p.entrada?.let { "Entrada ${formatoHora(it, de24)}" },
        p.ultima?.takeIf { it.tipo.clave != "entrada" || p.entrada == null }?.let { "${it.tipo.texto} ${formatoHora(it.hora.take(5), de24)}" },
        p.minutos.takeIf { it > 0 }?.let { duracion(it) },
    ).joinToString(" · ")
}

/** Lo que lee el lector de pantalla de una persona: nombre, estado, retardo, zona y su día. */
fun descripcionPersona(p: PersonaEquipo, de24: Boolean = true): String =
    (listOf(p.nombre) + insigniasPersona(p).map { it.texto } + listOfNotNull(lineaPersona(p, de24), subtituloPersona(p, de24))).joinToString(", ")

/** «De 6 personas». */
fun detallePersonas(n: Int) = "De $n ${if (n == 1) "persona" else "personas"}"

/** «2 con retardo» o «Nadie con retardo». */
fun detalleRetardos(n: Int) = if (n > 0) "$n con retardo" else "Nadie con retardo"

/* Tarjetas de Por resolver */

/** «Salida · dom 13 dic, 6:05 p. m.» */
fun tituloRevision(m: Marcaje, de24: Boolean = true): String =
    "${m.tipo.texto} · ${fechaCorta(m.fechaLocal)}, ${formatoHora(m.horaLocal, de24)}"

/** «Matriz · a 15 m» (sin «sin conexión»: ya va en su insignia); `null` si no hay lugar ni distancia. */
fun lugarRevision(m: Marcaje): String? = listOfNotNull(
    m.lugar?.takeIf { it.isNotBlank() },
    if (m.aproximada) "ubicación aproximada" else null,
    m.distancia?.let { "a ${kotlin.math.round(it).toLong()} m" },
).joinToString(" · ").ifBlank { null }

/** Insignias de un registro sin conexión: «Sin conexión» y, si el celular avisó, «GPS falso» en rojo. */
fun insigniasRevision(m: Marcaje): List<TextoConTono> = buildList {
    add(TextoConTono(SIN_CONEXION, Tono.AVISO))
    if (m.ubicacionSimulada) add(TextoConTono(GPS_FALSO, Tono.ERROR))
    if (m.estado == "fuera_de_zona") add(TextoConTono(FUERA_DE_ZONA, Tono.AVISO))
}

/** «Pide registrar entrada el lun 14 dic a las 9:00 a. m.» */
fun textoPideCorreccion(c: Correccion, de24: Boolean = true): String =
    "Pide registrar ${c.tipo.texto.lowercase()} el ${fechaCorta(c.fechaLocal)} a las ${formatoHora(c.horaLocal, de24)}"

/** «Reemplaza su registro de las 9:12 a. m. (entrada).»; `null` si olvidó marcar. */
fun textoReemplaza(c: Correccion, de24: Boolean = true): String? =
    c.original?.let { "Reemplaza su registro de las ${formatoHora(it.horaLocal, de24)} (${it.tipo.texto.lowercase()})." }

/** El motivo entre comillas, como en la web. */
fun textoMotivoCorreccion(c: Correccion): String = "«${c.motivo}»"

/** Etiqueta de un botón para el lector: «Validar salida de Empleado Uno, dom 13 dic, 6:05 p. m.». */
fun etiquetaDecisionRevision(decision: Decision, m: Marcaje, de24: Boolean = true): String =
    "${if (decision == Decision.VALIDAR) BOTON_VALIDAR else BOTON_RECHAZAR} ${m.tipo.texto.lowercase()} de ${m.persona ?: "esta persona"}, ${fechaCorta(m.fechaLocal)}, ${formatoHora(m.horaLocal, de24)}"

fun etiquetaDecisionCorreccion(decision: Decision, c: Correccion): String =
    "${if (decision == Decision.APROBAR) BOTON_APROBAR else BOTON_RECHAZAR} la corrección de ${c.persona?.nombre ?: "esta persona"}"

/** Confirmación tras decidir. */
fun textoResuelto(decision: Decision, esCorreccion: Boolean, persona: String?): String {
    val quien = persona?.let { " de $it" }.orEmpty()
    return when {
        esCorreccion && decision == Decision.APROBAR -> "Corrección$quien aprobada."
        esCorreccion -> "Corrección$quien rechazada."
        decision == Decision.VALIDAR -> "Registro$quien validado."
        else -> "Registro$quien rechazado."
    }
}

/** «Por resolver, 3 pendientes» para la pestaña y el segmento. */
fun etiquetaPorResolver(n: Int): String = if (n > 0) "$SECCION_POR_RESOLVER, $n ${if (n == 1) "pendiente" else "pendientes"}" else SECCION_POR_RESOLVER

/** Insignia del contador (99+ como Avisos); `null` si no hay pendientes. */
fun insigniaPendientes(n: Int): String? = when {
    n <= 0 -> null
    n > 99 -> "99+"
    else -> n.toString()
}

/** Etiqueta de la pestaña para el lector: «Equipo, 3 por resolver». */
fun etiquetaPestanaEquipo(n: Int): String = if (n > 0) "$PESTANA_EQUIPO, $n por resolver" else PESTANA_EQUIPO
