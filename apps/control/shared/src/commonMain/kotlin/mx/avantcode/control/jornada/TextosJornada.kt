package mx.avantcode.control.jornada

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/*
  Textos de la pantalla Hoy: los mismos de la web (`MiJornada.jsx`, `comun.js`), aquí una sola vez
  para Android e iOS.
*/

const val URL_AVISO_PRIVACIDAD = "https://avantcode.mx/legal/sistemas/aviso-de-privacidad"

/** Aviso del uso de la ubicación (versión 2026.1 del servidor). Igual al de la web. */
const val TITULO_AVISO_UBICACION = "Antes de tu primer registro: cómo se usa tu ubicación"
const val TEXTO_AVISO_UBICACION =
    "Cada vez que marcas tu entrada, un descanso o tu salida, se guarda la hora y la ubicación de tu celular en ese momento, " +
        "con su precisión. Se guarda solo cuando marcas: no te sigue durante el día. La ven quienes administran tu empresa, " +
        "para saber si marcaste en tu lugar de trabajo."

/** 450 → «7 h 30 min». */
fun duracion(minutos: Int): String {
    val m = minutos.coerceAtLeast(0)
    val h = m / 60
    val r = m % 60
    return when {
        h == 0 -> "$r min"
        r == 0 -> "$h h"
        else -> "$h h $r min"
    }
}

/** 27_000 → «07:30:00» (tiempo trabajado). */
fun reloj(segundos: Long): String {
    val s = segundos.coerceAtLeast(0)
    return "${dos(s / 3600)}:${dos(s % 3600 / 60)}:${dos(s % 60)}"
}

private val DIAS = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")
private val MESES = listOf("enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre")

/** «2026-12-06» → «sábado, 6 de diciembre» (como `toLocaleDateString("es-MX")` de la web). */
fun fechaLarga(fecha: String): String = runCatching {
    val d = LocalDate.parse(fecha)
    "${DIAS[d.dayOfWeek.ordinal]}, ${d.day} de ${MESES[d.month.ordinal]}"
}.getOrDefault(fecha)

/** Hora del servidor «HH:mm:ss» en la zona de su sucursal. */
@OptIn(ExperimentalTime::class)
fun horaEn(zona: String, epochMs: Long): String {
    val tz = runCatching { TimeZone.of(zona) }.getOrDefault(TimeZone.of("America/Mexico_City"))
    val t = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(tz)
    return "${dos(t.hour.toLong())}:${dos(t.minute.toLong())}:${dos(t.second.toLong())}"
}

enum class Tono { OK, AVISO, ERROR, INFO }

data class TextoConTono(val texto: String, val tono: Tono)

/** La frase principal del día. [minutosDesdeCarga] mantiene «llevas …» al día entre recargas. */
fun estadoJornada(d: Hoy, minutosDesdeCarga: Int = 0): TextoConTono {
    val r = d.resumen
    val ultima = d.marcajes.lastOrNull()
    val terminada = d.terminada
    return when {
        terminada != null -> TextoConTono(
            "Tu jornada de hoy terminó: de ${terminada.entrada} a ${terminada.salida}, trabajaste ${duracion(terminada.minutos)}",
            Tono.OK,
        )
        r != null && r.abierta && r.enDescanso -> TextoConTono("En descanso desde las ${ultima?.horaLocal.orEmpty()}", Tono.INFO)
        r != null && r.abierta -> TextoConTono(
            "Trabajando desde las ${d.marcajes.firstOrNull()?.horaLocal.orEmpty()} · llevas ${duracion(r.minutosTrabajados + minutosDesdeCarga)}",
            Tono.OK,
        )
        r?.salida != null && d.hoy.isNotEmpty() -> TextoConTono(
            "Terminaste a las ${ultima?.horaLocal.orEmpty()}: trabajaste ${duracion(r.minutosTrabajados)}",
            Tono.OK,
        )
        else -> TextoConTono("Aún no registras tu entrada", Tono.INFO)
    }
}

/** Dónde le toca marcar. */
fun textoLugar(d: Hoy): String = when (d.modalidad) {
    "sucursal" -> d.lugar?.let { "${it.nombre}${if (it.conGeocerca && it.radio != null) " · dentro de ${it.radio} m" else " · sin geocerca"}" }
        ?: "Aún no tienes sucursal asignada"
    "home_office" -> "Home office"
    "viaje" -> "De viaje (desde cualquier lugar)"
    else -> d.lugar?.nombre ?: d.modalidad
}

fun textoTurno(d: Hoy): String = d.turno?.let {
    if (it.hoy) "${it.entrada} a ${it.salida}${it.tolerancia?.let { t -> " (tolerancia $t min)" }.orEmpty()}" else "Hoy no te toca trabajar"
} ?: "Sin turno asignado"

/** Texto corto del estado de un marcaje (como `ESTADOS_MARCAJE` de la web). */
fun textoEstadoMarcaje(estado: String): String = when (estado) {
    "validado" -> "En su zona"
    "registrado" -> "Registrado"
    "fuera_de_zona" -> "Fuera de zona"
    "corregido" -> "Corregido"
    "sincronizado_tarde" -> "Llegó después"
    else -> estado
}

/** Lugar del marcaje, con «ubicación aproximada» si aplica. */
fun lugarDe(m: Marcaje): String = listOfNotNull(m.lugar, if (m.aproximada) "ubicación aproximada" else null).joinToString(" · ")

private fun dos(n: Long) = n.toString().padStart(2, '0')
