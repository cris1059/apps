package mx.avantcode.control.avisos

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import mx.avantcode.control.jornada.ZONA_EMPRESA
import mx.avantcode.control.jornada.fechaCorta
import mx.avantcode.control.jornada.formatoHora
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/* Presentación de los avisos (E5 y E12): grupos «Hoy» / «Anteriores» y fechas del servidor en formato local. */

const val AVISOS_GRUPO_HOY = "Hoy"
const val AVISOS_GRUPO_ANTERIORES = "Anteriores"

/** Un grupo de avisos con su encabezado. */
data class GrupoAvisos(val titulo: String, val avisos: List<Aviso>)

/**
 * Separa los avisos en «Hoy» y «Anteriores» (E5) según el día de [Aviso.creadoEn] en la zona de la empresa.
 * Conserva el orden del servidor; un aviso sin fecha va a «Anteriores» y un grupo vacío no se devuelve.
 */
@OptIn(ExperimentalTime::class)
fun agruparAvisos(avisos: List<Aviso>, ahoraMs: Long): List<GrupoAvisos> {
    val tz = TimeZone.of(ZONA_EMPRESA)
    val hoy = Instant.fromEpochMilliseconds(ahoraMs).toLocalDateTime(tz).date
    val (deHoy, antes) = avisos.partition { a ->
        a.creadoEn?.let { runCatching { Instant.parse(it).toLocalDateTime(tz).date }.getOrNull() } == hoy
    }
    return buildList {
        if (deHoy.isNotEmpty()) add(GrupoAvisos(AVISOS_GRUPO_HOY, deHoy))
        if (antes.isNotEmpty()) add(GrupoAvisos(AVISOS_GRUPO_ANTERIORES, antes))
    }
}

private val FECHA_ISO = Regex("""\b(\d{4})-(\d{2})-(\d{2})\b""")
private val DOBLE_PUNTO = Regex("""\b([ap])\. m\.\.""")
private val A_LAS = Regex("""\ba las (\d{1,2}:\d{2})(?::\d{2})?\b""")

/**
 * El texto de un aviso con las fechas y horas del servidor en formato local (E12):
 * «salida del 2026-12-14 a las 18:00» → «salida del lun 14 dic a las 6:00 p. m.» (con [de24], «… a las 18:00»).
 * Una fecha de otro año que [anioActual] lleva el año. Lo que no coincide se deja tal cual.
 */
fun textoAviso(texto: String, de24: Boolean, anioActual: Int? = null): String {
    val conFechas = FECHA_ISO.replace(texto) { m ->
        val fecha = runCatching { LocalDate.parse(m.value) }.getOrNull() ?: return@replace m.value
        val corta = fechaCorta(m.value)
        if (anioActual != null && fecha.year != anioActual) "$corta ${fecha.year}" else corta
    }
    // «… a las 9:00 a. m..»: el punto final de la frase se funde con el de «a. m.».
    return A_LAS.replace(conFechas) { m -> "a las ${formatoHora(m.groupValues[1], de24)}" }.replace(DOBLE_PUNTO, "$1. m.")
}
