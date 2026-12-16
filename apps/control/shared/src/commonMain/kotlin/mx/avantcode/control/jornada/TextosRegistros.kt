package mx.avantcode.control.jornada

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/* Textos de Registros y Avisos: los mismos de la web (`MisRegistros.jsx`, `comun.js`). */

/** Etiquetas de las cifras del periodo en Registros (A4). */
const val CIFRA_JORNADAS = "Jornadas"
const val CIFRA_HORAS_TRABAJADAS = "Horas trabajadas"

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

/** Máximo de días de un rango libre en Registros (C8): el servidor no da más (`rango()` de `routes/jornada.js`). */
const val MAXIMO_DIAS_RANGO = 62

const val TITULO_ELEGIR_RANGO = "Elegir fechas"
const val RANGO_AYUDA = "Hasta $MAXIMO_DIAS_RANGO días."
const val RANGO_DESDE = "Desde"
const val RANGO_HASTA = "Hasta"
const val RANGO_APLICAR = "Ver estas fechas"
const val RANGO_CANCELAR = "Cancelar"
const val RANGO_VOLVER = "Últimos 14 días"
const val RANGO_ABRIR = "Elegir fechas del periodo"

/**
 * Valida un rango libre («AAAA-MM-DD»): fechas reales, que no pase de hoy y de hasta
 * [MAXIMO_DIAS_RANGO] días contando los dos extremos. `null` si es válido (en cualquier orden).
 */
fun validarRango(desde: String, hasta: String, hoy: LocalDate): String? {
    val a = runCatching { LocalDate.parse(desde) }.getOrNull()
    val b = runCatching { LocalDate.parse(hasta) }.getOrNull()
    if (a == null || b == null) return "Elige las dos fechas."
    val (inicio, fin) = if (a <= b) a to b else b to a
    if (fin > hoy) return "Elige fechas que ya pasaron."
    val dias = inicio.daysUntil(fin) + 1
    if (dias > MAXIMO_DIAS_RANGO) return "Elige un rango de hasta $MAXIMO_DIAS_RANGO días (elegiste $dias)."
    return null
}

/** «09:00 a 18:05 · 8 h 35 min · descanso 30 min» (horas en 24 h). */
fun textoJornada(j: JornadaDia): String = textoJornada(j, de24 = true)

/** Igual que [textoJornada], con las horas en el formato del sistema ([de24] `false` = «9:00 a. m.»). */
fun textoJornada(j: JornadaDia, de24: Boolean): String {
    val primera = formatoHora(j.marcajes.firstOrNull()?.horaLocal.orEmpty(), de24)
    val hasta = if (j.resumen.salida != null) " a ${formatoHora(j.marcajes.lastOrNull()?.horaLocal.orEmpty(), de24)}" else ""
    val descanso = if (j.resumen.minutosDescanso > 0) " · descanso ${duracion(j.resumen.minutosDescanso)}" else ""
    return "$primera$hasta · ${duracion(j.resumen.minutosTrabajados)}$descanso"
}

/** Jornadas de una semana (lunes a domingo) para Registros (B2). */
data class SemanaJornadas(val titulo: String, val jornadas: List<JornadaDia>)

/** «Semana del 8 al 14 dic», o «Semana del 29 dic al 4 ene» si cambia de mes. [lunes] es el primer día. */
fun tituloSemana(lunes: LocalDate): String {
    val domingo = lunes.plus(6, DateTimeUnit.DAY)
    val mesLunes = if (lunes.month != domingo.month) " ${MESES_CORTOS[lunes.month.ordinal]}" else ""
    return "Semana del ${lunes.day}$mesLunes al ${domingo.day} ${MESES_CORTOS[domingo.month.ordinal]}"
}

/**
 * Agrupa las jornadas por semana (lunes a domingo), conservando su orden (de la más reciente a la más antigua).
 * Una fecha que no se puede leer queda en un grupo sin título.
 */
fun agruparPorSemana(jornadas: List<JornadaDia>): List<SemanaJornadas> {
    val grupos = LinkedHashMap<String, MutableList<JornadaDia>>()
    for (j in jornadas) {
        val titulo = runCatching {
            val d = LocalDate.parse(j.fecha)
            tituloSemana(d.minus(d.dayOfWeek.ordinal, DateTimeUnit.DAY))
        }.getOrDefault("")
        grupos.getOrPut(titulo) { mutableListOf() }.add(j)
    }
    return grupos.map { (titulo, lista) -> SemanaJornadas(titulo, lista) }
}

/** Compartir el periodo de Registros como texto (C9, D5). */
const val COMPARTIR_PERIODO = "Compartir el periodo"

/**
 * El periodo como texto plano para la hoja de compartir del teléfono (D5): rango, resumen y una línea por jornada,
 * agrupadas por semana. Sin nombre ni datos de la persona: los agrega ella si quiere.
 */
fun textoCompartirPeriodo(desde: String, hasta: String, jornadas: List<JornadaDia>, de24: Boolean): String = buildString {
    val total = jornadas.sumOf { it.resumen.minutosTrabajados }
    append("Mis registros · ").append(textoRango(desde, hasta)).append('\n')
    append("${jornadas.size} ${if (jornadas.size == 1) "jornada" else "jornadas"} · ${duracion(total)} trabajadas")
    for (semana in agruparPorSemana(jornadas)) {
        append("\n\n")
        if (semana.titulo.isNotEmpty()) append(semana.titulo).append('\n')
        semana.jornadas.forEachIndexed { i, j ->
            if (i > 0) append('\n')
            val etiquetas = etiquetasJornada(j).joinToString(", ") { it.texto }
            append("• ").append(fechaCorta(j.fecha)).append(": ").append(textoJornada(j, de24))
            if (etiquetas.isNotEmpty()) append(" (").append(etiquetas).append(')')
        }
    }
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
    "sincronizado_tarde" -> Tono.INFO
    else -> Tono.NEUTRO // registrado, corregido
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
    if (m.metodo == METODO_CORRECCION) return false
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
