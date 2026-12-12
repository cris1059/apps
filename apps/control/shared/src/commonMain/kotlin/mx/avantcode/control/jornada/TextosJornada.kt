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
/** [de24]: formato de hora del sistema (ver [formatoHora]). */
fun estadoJornada(d: Hoy, minutosDesdeCarga: Int = 0, de24: Boolean = true): TextoConTono {
    fun h(x: String?) = formatoHora(x.orEmpty(), de24)
    val r = d.resumen
    val ultima = d.marcajes.lastOrNull()
    val terminada = d.terminada
    return when {
        terminada != null -> TextoConTono(
            "Tu jornada de hoy terminó: de ${h(terminada.entrada)} a ${h(terminada.salida)}, trabajaste ${duracion(terminada.minutos)}",
            Tono.OK,
        )
        r != null && r.abierta && r.enDescanso -> TextoConTono("En descanso desde las ${h(ultima?.horaLocal)}", Tono.INFO)
        r != null && r.abierta -> TextoConTono(
            "Trabajando desde las ${h(d.marcajes.firstOrNull()?.horaLocal)} · llevas ${duracion(r.minutosTrabajados + minutosDesdeCarga)}",
            Tono.OK,
        )
        r?.salida != null && d.hoy.isNotEmpty() -> TextoConTono(
            "Terminaste a las ${h(ultima?.horaLocal)}: trabajaste ${duracion(r.minutosTrabajados)}",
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

fun textoTurno(d: Hoy, de24: Boolean = true): String = d.turno?.let {
    if (it.hoy) "${formatoHora(it.entrada, de24)} a ${formatoHora(it.salida, de24)}${it.tolerancia?.let { t -> " (tolerancia $t min)" }.orEmpty()}" else "Hoy no te toca trabajar"
} ?: "Sin turno asignado"

/** Texto corto del estado de un marcaje (como `ESTADOS_MARCAJE` de la web). */
fun textoEstadoMarcaje(estado: String): String = when (estado) {
    "validado" -> "En su zona"
    "registrado" -> "Registrado"
    "fuera_de_zona" -> "Fuera de zona"
    "corregido" -> "Corregido"
    "sincronizado_tarde" -> "Llegó después"
    ESTADO_REVISION -> "En revisión"
    ESTADO_PENDIENTE -> "Pendiente de enviar"
    ESTADO_RECHAZADO -> ETIQUETA_RECHAZADO
    else -> estado
}

/** Lugar del marcaje, con «ubicación aproximada» y la distancia a la zona («a 35 m») como en la web. */
fun lugarDe(m: Marcaje): String = listOfNotNull(
    m.lugar,
    if (m.sinConexion) "sin conexión" else null,
    if (m.aproximada) "ubicación aproximada" else null,
    m.distancia?.let { "a ${kotlin.math.round(it).toLong()} m" },
).joinToString(" · ")

/**
 * Hora «HH:mm» del servidor en el formato del sistema: igual si el equipo usa 24 h, o «9:05 a. m.» si usa 12 h.
 * Si no tiene la forma esperada, se devuelve tal cual.
 */
fun formatoHora(hhmm: String, de24: Boolean): String {
    if (de24) return hhmm
    val partes = hhmm.split(':')
    val h = partes.getOrNull(0)?.toIntOrNull() ?: return hhmm
    val resto = partes.drop(1).joinToString(":")
    if (resto.isEmpty() || h !in 0..23) return hhmm
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "$h12:$resto ${if (h < 12) "a. m." else "p. m."}"
}

/** Lo que lee el lector de pantalla para una fila de marcaje, de una sola vez. */
fun descripcionMarcaje(m: Marcaje, hora: String): String =
    listOf(hora, m.tipo.texto, lugarDe(m), textoEstadoMarcaje(m.estado)).filter { it.isNotEmpty() }.joinToString(", ")

private fun dos(n: Long) = n.toString().padStart(2, '0')
