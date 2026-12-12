package mx.avantcode.control.jornada

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/* Textos de Registros y Avisos: los mismos de la web (`MisRegistros.jsx`, `comun.js`). */

/** Zona de la empresa (`utils/jornada.js` → `ZONA`). */
const val ZONA_EMPRESA = "America/Mexico_City"

private val DIAS_CORTOS = listOf("lun", "mar", "mié", "jue", "vie", "sáb", "dom")
private val MESES_CORTOS = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

/** «2026-12-06» → «sáb 6 dic». */
fun fechaCorta(fecha: String): String = runCatching {
    val d = LocalDate.parse(fecha)
    "${DIAS_CORTOS[d.dayOfWeek.ordinal]} ${d.day} ${MESES_CORTOS[d.month.ordinal]}"
}.getOrDefault(fecha)

/** «2026-11-23», «2026-12-06» → «23 nov – 6 dic». */
fun textoRango(desde: String, hasta: String): String = runCatching {
    val a = LocalDate.parse(desde)
    val b = LocalDate.parse(hasta)
    val anio = if (a.year != b.year) " ${a.year}" else ""
    "${a.day} ${MESES_CORTOS[a.month.ordinal]}$anio – ${b.day} ${MESES_CORTOS[b.month.ordinal]}"
}.getOrDefault("$desde – $hasta")

/** «09:00 a 18:05 · 8 h 35 min · descanso 30 min» (horas en 24 h). */
fun textoJornada(j: JornadaDia): String = textoJornada(j, de24 = true)

/** Igual que [textoJornada], con las horas en el formato del sistema ([de24] `false` = «9:00 a. m.»). */
fun textoJornada(j: JornadaDia, de24: Boolean): String {
    val primera = formatoHora(j.marcajes.firstOrNull()?.horaLocal.orEmpty(), de24)
    val hasta = if (j.resumen.salida != null) " a ${formatoHora(j.marcajes.lastOrNull()?.horaLocal.orEmpty(), de24)}" else ""
    val descanso = if (j.resumen.minutosDescanso > 0) " · descanso ${duracion(j.resumen.minutosDescanso)}" else ""
    return "$primera$hasta · ${duracion(j.resumen.minutosTrabajados)}$descanso"
}

/** Etiquetas de la jornada: en curso, sin salida, fuera de zona. */
fun etiquetasJornada(j: JornadaDia): List<TextoConTono> = buildList {
    if (j.abierta) add(TextoConTono("En curso", Tono.INFO))
    if (j.sinSalida) add(TextoConTono("Sin salida", Tono.AVISO))
    if (j.resumen.fueraDeZona) add(TextoConTono("Fuera de zona", Tono.AVISO))
    if (j.resumen.enRevision || j.marcajes.any { it.estado == ESTADO_REVISION }) add(TextoConTono("En revisión", Tono.AVISO))
}

/** Tono de la etiqueta de un marcaje. */
fun tonoMarcaje(estado: String): Tono = when (estado) {
    "validado" -> Tono.OK
    ESTADO_RECHAZADO -> Tono.ERROR
    "fuera_de_zona", ESTADO_REVISION, ESTADO_PENDIENTE -> Tono.AVISO
    else -> Tono.INFO
}

/** «hace 5 min», «hace 3 h», «ayer», «sáb 6 dic». */
@OptIn(ExperimentalTime::class)
fun haceCuanto(iso: String?, ahoraMs: Long): String {
    val t = iso?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return ""
    val min = (ahoraMs - t.toEpochMilliseconds()) / 60_000
    val tz = TimeZone.of(ZONA_EMPRESA)
    val dia = t.toLocalDateTime(tz).date
    val hoy = Instant.fromEpochMilliseconds(ahoraMs).toLocalDateTime(tz).date
    return when {
        min < 1 -> "ahora"
        min < 60 -> "hace $min min"
        dia == hoy -> "hace ${min / 60} h"
        dia.toEpochDays() == hoy.toEpochDays() - 1 -> "ayer"
        else -> fechaCorta(dia.toString())
    }
}

// ---------- Corrección: regla del servidor ----------

private const val DIAS_CORREGIBLES = 31
private const val DIA_EN_MS = 86_400_000L

/**
 * ¿Se puede pedir corrección de este marcaje? El servidor rechaza (`MUY_ANTIGUO`) las horas con más de
 * 31 días de antigüedad (`routes/jornada.js`, `POST /correcciones`), y un marcaje que ya es una corrección no se corrige.
 * [ahoraMs]: milisegundos desde 1970 (en Swift, `Int64`).
 */
@OptIn(ExperimentalTime::class)
fun esCorregible(m: Marcaje, ahoraMs: Long): Boolean {
    if (m.metodo == "correccion") return false
    val t = runCatching { Instant.parse(m.hora) }.getOrNull() ?: return true
    return ahoraMs - t.toEpochMilliseconds() <= DIAS_CORREGIBLES * DIA_EN_MS
}

// ---------- Textos de la pantalla Registros (los ven iOS y Android) ----------

const val TITULO_REGISTROS = "Mis registros"
const val BOTON_PEDIR_CORRECCION = "Pedir una corrección"
const val PERIODO_ANTERIOR = "Periodo anterior"
const val PERIODO_SIGUIENTE = "Periodo siguiente"
const val MIS_CORRECCIONES = "Mis correcciones"
const val SIN_REGISTROS = "Sin registros en estas fechas"
const val CARGANDO_REGISTROS = "Cargando…"
const val CORRECCION_EXPLICACION =
    "Tu administrador la revisa. Si la aprueba, el registro queda con la hora correcta y el original se conserva."
const val CORRECCION_REGISTRO = "Registro"
const val CORRECCION_FECHA = "Fecha"
const val CORRECCION_HORA = "Hora correcta"
const val CORRECCION_ELEGIR_HORA = "Elegir"
const val CORRECCION_MOTIVO = "¿Qué pasó?"
const val CORRECCION_MOTIVO_EJEMPLO = "Ej. Llegué a las 8:58 pero no tenía señal para marcar."
const val CORRECCION_CANCELAR = "Cancelar"
const val CORRECCION_ENVIAR = "Enviar"
const val CORRECCION_ENVIANDO = "Enviando…"
const val CORRECCION_ACEPTAR = "Aceptar"

/** Hora inicial del formulario cuando no se corrige un marcaje: la que muestra el selector y la que se envía. */
const val HORA_INICIAL_CORRECCION = "09:00"

/** «Respuesta: No coincide». */
fun textoRespuesta(comentario: String): String = "Respuesta: $comentario"

/** «Entrada · sáb 5 dic 9:00 a. m.» */
fun tituloCorreccion(c: Correccion, de24: Boolean): String =
    "${c.tipo.texto} · ${fechaCorta(c.fechaLocal)} ${formatoHora(c.horaLocal, de24)}"

/** Etiqueta del lápiz: «Corregir salida de las 5:30 p. m.». */
fun etiquetaCorregir(m: Marcaje, de24: Boolean): String =
    "Corregir ${m.tipo.texto.lowercase()} de las ${formatoHora(m.horaLocal, de24)}"

// ---------- Marcajes rechazados (C8) ----------

const val ETIQUETA_RECHAZADO = "Rechazado"
const val TITULO_RECHAZADOS = "Registros rechazados"
const val RECHAZADO_NO_CUENTA = "No cuenta en tu jornada. Si es un error, pide una corrección con la hora correcta."
const val BOTON_CORREGIR_RECHAZADO = "Pedir corrección"

/** «Motivo: ubicación inválida», o `null` si quien lo rechazó no escribió ninguno. */
fun textoMotivoRechazo(m: Marcaje): String? =
    m.revision?.motivo?.trim()?.takeIf { it.isNotEmpty() }?.let { "Motivo: $it" }

/** Etiqueta del botón de un rechazado: «Pedir corrección de la salida de las 5:30 p. m.». */
fun etiquetaCorregirRechazado(m: Marcaje, de24: Boolean): String =
    "Pedir corrección de ${m.tipo.texto.lowercase()} de las ${formatoHora(m.horaLocal, de24)}"

/** Lo que dice un marcaje en la lista de rechazados: «Entrada · sáb 5 dic 9:00 a. m.». */
fun tituloRechazado(m: Marcaje, de24: Boolean): String =
    "${m.tipo.texto} · ${fechaCorta(m.fechaLocal)} ${formatoHora(m.horaLocal, de24)}"
