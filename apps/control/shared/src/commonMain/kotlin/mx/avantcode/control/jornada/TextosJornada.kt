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

/**
 * Tono de una etiqueta o mensaje. [INFO] es el violeta de la web («En curso», «Llegó después»);
 * [NEUTRO] es la insignia gris (registrado, corregido, avisos informativos).
 */
enum class Tono { OK, AVISO, ERROR, INFO, NEUTRO }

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
        r != null && r.abierta && r.enDescanso -> TextoConTono("En descanso desde las ${h(ultima?.horaLocal)}", Tono.NEUTRO)
        r != null && r.abierta -> TextoConTono(
            "Trabajando desde las ${h(d.marcajes.firstOrNull()?.horaLocal)} · llevas ${duracion(r.minutosTrabajados + minutosDesdeCarga)}",
            Tono.OK,
        )
        r?.salida != null && d.hoy.isNotEmpty() -> TextoConTono(
            "Terminaste a las ${h(ultima?.horaLocal)}: trabajaste ${duracion(r.minutosTrabajados)}",
            Tono.OK,
        )
        else -> TextoConTono("Aún no registras tu entrada", Tono.NEUTRO)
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

/** «Matutino · 09:00 a 18:00 (tolerancia 10 min)», con el nombre del turno como la web (C6). */
fun textoTurno(d: Hoy, de24: Boolean = true): String = d.turno?.let {
    if (it.hoy) {
        val nombre = it.nombre.trim().takeIf { n -> n.isNotEmpty() }?.let { n -> "$n · " }.orEmpty()
        "$nombre${formatoHora(it.entrada, de24)} a ${formatoHora(it.salida, de24)}${it.tolerancia?.let { t -> " (tolerancia $t min)" }.orEmpty()}"
    } else {
        "Hoy no te toca trabajar"
    }
} ?: "Sin turno asignado"

/** Valor grande y detalle de una cifra (p. ej. «Mi turno» en Hoy). */
data class CifraTexto(val valor: String, val detalle: String?)

/**
 * La cifra «Mi turno» de Hoy: el nombre del turno como valor y las horas como detalle (con la hora en 12 h
 * el horario no cabe a 28 pt en media pantalla). Sin turno: «Sin turno».
 */
fun cifraTurno(d: Hoy, de24: Boolean = true): CifraTexto {
    val t = d.turno ?: return CifraTexto("Sin turno", "Pídelo a quien administra")
    val nombre = t.nombre.trim().ifEmpty { "Turno" }
    if (!t.hoy) return CifraTexto(nombre, "Hoy no te toca trabajar")
    val tolerancia = t.tolerancia?.let { " · tolerancia $it min" }.orEmpty()
    return CifraTexto(nombre, "${formatoHora(t.entrada, de24)} a ${formatoHora(t.salida, de24)}$tolerancia")
}

/** Una corrección aprobada no guarda ubicación: no se comparó con la zona (P28). */
fun esCorreccionSinUbicacion(m: Marcaje): Boolean = m.metodo == METODO_CORRECCION && (m.latitud == null || m.longitud == null)

/** Etiqueta de estado de un marcaje en las listas; `null` en una corrección sin ubicación (no dice «En su zona», P28). */
fun etiquetaEstadoMarcaje(m: Marcaje): TextoConTono? =
    if (esCorreccionSinUbicacion(m)) null else TextoConTono(textoEstadoMarcaje(m.estado), tonoMarcaje(m.estado))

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

private val MESES_NOTA = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

/**
 * Notas de un marcaje de la app, como `notasMarcaje` de la web (`comun.js`): GPS falso, cómo lo revisó quien
 * administra y, si se hizo sin conexión, cuándo llegó al servidor (en la zona [zona] y el formato de hora [de24]).
 */
@OptIn(ExperimentalTime::class)
fun notasMarcaje(m: Marcaje, de24: Boolean = true, zona: String = ZONA_EMPRESA): List<String> = buildList {
    if (m.ubicacionSimulada) add("Ubicación simulada (GPS falso)")
    m.revision?.let { r ->
        if (r.resultado == ESTADO_RECHAZADO) {
            add(r.motivo?.trim()?.takeIf { it.isNotEmpty() }?.let { "Rechazado: «$it»" } ?: "Rechazado")
        } else {
            add("Validado por quien administra")
        }
    }
    if (m.sinConexion) {
        val llegada = m.recibido?.let { iso ->
            runCatching {
                val tz = runCatching { TimeZone.of(zona) }.getOrDefault(TimeZone.of(ZONA_EMPRESA))
                val t = Instant.parse(iso).toLocalDateTime(tz)
                val hhmm = "${dos(t.hour.toLong())}:${dos(t.minute.toLong())}"
                "${t.day} ${MESES_NOTA[t.month.ordinal]} a las ${formatoHora(hhmm, de24)}"
            }.getOrNull()
        }
        add(llegada?.let { "Sin conexión · llegó el $it" } ?: "Sin conexión")
    }
}

/**
 * Segunda línea de una fila de marcaje: lugar, ubicación aproximada y distancia, más las [notasMarcaje].
 * «sin conexión» ya va en las notas (con la hora en que llegó), así que no se repite.
 */
fun detalleMarcaje(m: Marcaje, de24: Boolean = true, zona: String = ZONA_EMPRESA): String = (
    listOfNotNull(
        m.lugar,
        if (m.aproximada) "ubicación aproximada" else null,
        m.distancia?.let { "a ${kotlin.math.round(it).toLong()} m" },
    ) + notasMarcaje(m, de24, zona)
    ).joinToString(" · ")

/** Lo que lee el lector de pantalla para una fila de marcaje, de una sola vez. */
fun descripcionMarcaje(m: Marcaje, hora: String, de24: Boolean = true): String =
    listOf(hora, m.tipo.texto, detalleMarcaje(m, de24), etiquetaEstadoMarcaje(m)?.texto.orEmpty()).filter { it.isNotEmpty() }.joinToString(", ")

private fun dos(n: Long) = n.toString().padStart(2, '0')
