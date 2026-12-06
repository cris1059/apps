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

/** «09:00 a 18:05 · 8 h 35 min · descanso 30 min». */
fun textoJornada(j: JornadaDia): String {
    val primera = j.marcajes.firstOrNull()?.horaLocal.orEmpty()
    val hasta = if (j.resumen.salida != null) " a ${j.marcajes.lastOrNull()?.horaLocal.orEmpty()}" else ""
    val descanso = if (j.resumen.minutosDescanso > 0) " · descanso ${duracion(j.resumen.minutosDescanso)}" else ""
    return "$primera$hasta · ${duracion(j.resumen.minutosTrabajados)}$descanso"
}

/** Etiquetas de la jornada: en curso, sin salida, fuera de zona. */
fun etiquetasJornada(j: JornadaDia): List<TextoConTono> = buildList {
    if (j.abierta) add(TextoConTono("En curso", Tono.INFO))
    if (j.sinSalida) add(TextoConTono("Sin salida", Tono.AVISO))
    if (j.resumen.fueraDeZona) add(TextoConTono("Fuera de zona", Tono.AVISO))
}

/** Tono de la etiqueta de un marcaje. */
fun tonoMarcaje(estado: String): Tono = when (estado) {
    "validado" -> Tono.OK
    "fuera_de_zona" -> Tono.AVISO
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
