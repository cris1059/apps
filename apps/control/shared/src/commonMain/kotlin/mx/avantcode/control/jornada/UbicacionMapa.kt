package mx.avantcode.control.jornada

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/*
  Lógica de «Mi ubicación» (C1) y del detalle de un marcaje (C3), común a Android e iOS.
  Replica `MiUbicacion.jsx` y `VerUbicacion.jsx` de la web: la distancia con haversine (igual que el
  servidor) y «dentro» con la misma holgura: la precisión del teléfono cuenta hasta 75 m.
*/

/** Radio de una geocerca cuando el servidor no lo manda (`radio_metros` tiene 150 por omisión). */
const val RADIO_GEOCERCA_POR_OMISION = 150

/** La precisión del teléfono cuenta a favor hasta estos metros, igual que el servidor y la web. */
const val HOLGURA_PRECISION_METROS = 75

/** Con esta precisión o peor no se puede saber si está dentro: la lectura viene de la red, no del GPS. */
const val PRECISION_APROXIMADA_METROS = 1000

/** El círculo de precisión se dibuja solo si pasa de estos metros (con menos, el punto ya lo dice). */
const val PRECISION_SIN_CIRCULO_METROS = 15

/** El círculo de precisión no crece más que esto (como la web). */
const val PRECISION_CIRCULO_MAXIMO_METROS = 30_000

/** `geocerca` de un marcaje (`formatear()` del backend): la de su sucursal, para verla junto al punto. */
@Serializable
data class Geocerca(
    val latitud: Double,
    val longitud: Double,
    val radio: Int? = null,
    val nombre: String? = null,
) {
    val radioMetros: Int get() = radio ?: RADIO_GEOCERCA_POR_OMISION
}

/** Metros entre dos puntos (haversine), redondeados, igual que el servidor y la web. */
fun distanciaMetros(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Int {
    fun rad(g: Double) = g * kotlin.math.PI / 180.0
    val dLat = rad(lat2 - lat1)
    val dLon = rad(lng2 - lng1)
    val s1 = sin(dLat / 2)
    val s2 = sin(dLon / 2)
    val h = s1 * s1 + cos(rad(lat1)) * cos(rad(lat2)) * s2 * s2
    return (2 * 6_371_000 * asin(sqrt(h))).roundToInt()
}

/** ¿Está dentro de la geocerca? La precisión cuenta a favor hasta [HOLGURA_PRECISION_METROS]. */
fun dentroDeZona(distancia: Int, precision: Double?, radio: Int): Boolean =
    distancia - minOf(precision ?: 0.0, HOLGURA_PRECISION_METROS.toDouble()) <= radio

/** La geocerca del lugar de Hoy (sucursal o casa), si tiene punto en el mapa. */
fun Lugar.geocerca(): Geocerca? {
    val lat = latitud ?: return null
    val lng = longitud ?: return null
    if (!conGeocerca) return null
    return Geocerca(lat, lng, radio, nombre)
}

/**
 * La geocerca para el mapa de un marcaje: la que manda el servidor o, si no viene (en `/jornada/hoy` la
 * sucursal llega solo con su nombre), la del lugar de Hoy cuando el marcaje se hizo en ese mismo lugar.
 */
fun geocercaDe(m: Marcaje, lugar: Lugar?): Geocerca? =
    m.geocerca ?: lugar?.takeIf { m.lugar != null && it.nombre == m.lugar }?.geocerca()

/** «±12 m» o «±2 km», como `textoPrecision` de la web. */
fun textoPrecision(metros: Double): String =
    if (metros >= 1000) "±${(metros / 1000).roundToLong()} km" else "±${metros.roundToLong()} m"

/** Qué tan exacta es la lectura (insignia de «Mi ubicación»). */
enum class CalidadUbicacion(val texto: String, val tono: Tono) {
    EXACTA("Exacta", Tono.OK),
    BUENA("Buena", Tono.INFO),
    APROXIMADA("Aproximada", Tono.AVISO),
}

fun calidadUbicacion(precision: Double?): CalidadUbicacion = when {
    precision == null -> CalidadUbicacion.APROXIMADA
    precision <= 30 -> CalidadUbicacion.EXACTA
    precision <= 150 -> CalidadUbicacion.BUENA
    else -> CalidadUbicacion.APROXIMADA
}

/** Insignia «Exacta · ±12 m». */
fun insigniaPrecision(precision: Double?): TextoConTono {
    val c = calidadUbicacion(precision)
    return TextoConTono(precision?.let { "${c.texto} · ${textoPrecision(it)}" } ?: c.texto, c.tono)
}

/** Antes de marcar fuera de zona se pregunta (C1). */
data class AvisoFueraDeZona(
    val tipo: TipoMarcaje,
    val distancia: Int,
    val lugar: String,
    val radio: Int,
) {
    val titulo: String get() = UBICACION_TITULO_FUERA
    val texto: String get() = textoAvisoFueraDeZona(distancia, lugar, radio)
}

/** Un círculo del mapa: la geocerca o la precisión de la lectura. */
data class CirculoMapa(val latitud: Double, val longitud: Double, val radio: Double, val esGeocerca: Boolean)

/** Lo que muestra «Mi ubicación» en Hoy con la lectura del momento. */
data class EstadoMiUbicacion(
    /** Mi punto (null mientras no hay lectura). */
    val lectura: LecturaUbicacion?,
    val geocerca: Geocerca?,
    /** «Exacta · ±12 m». */
    val insignia: TextoConTono?,
    /** Dentro, fuera o sin geocerca (null sin lectura o con lectura muy imprecisa). */
    val aviso: TextoConTono?,
    /** La lectura aún no es exacta o viene de la red: cómo afinarla. */
    val notaPrecision: String?,
    /** Distancia y zona, si se puede saber: así se decide si preguntar antes de marcar. */
    val distancia: Int?,
    val fueraDeZona: Boolean,
    val etiquetaMapa: String,
) {
    val circulos: List<CirculoMapa>
        get() = buildList {
            geocerca?.let { add(CirculoMapa(it.latitud, it.longitud, it.radioMetros.toDouble(), esGeocerca = true)) }
            lectura?.precision?.takeIf { it > PRECISION_SIN_CIRCULO_METROS }?.let {
                add(CirculoMapa(lectura.latitud, lectura.longitud, minOf(it, PRECISION_CIRCULO_MAXIMO_METROS.toDouble()), esGeocerca = false))
            }
        }

    /** Hay algo que dibujar: mi punto o la geocerca. */
    val hayMapa: Boolean get() = lectura != null || geocerca != null
}

/**
 * Evalúa la lectura del momento contra el lugar de Hoy, como `MiUbicacion.jsx`:
 * de viaje no hay zona, sin sucursal o sin punto no se compara, con 1 km o más de precisión no se sabe.
 */
fun evaluarUbicacion(lectura: LecturaUbicacion?, d: Hoy): EstadoMiUbicacion {
    val viaje = d.modalidad == "viaje"
    val lugar = d.lugar
    val geocerca = if (viaje) null else lugar?.geocerca()
    val precision = lectura?.precision
    var aviso: TextoConTono? = null
    var distancia: Int? = null
    var fuera = false
    if (lectura != null && (precision ?: 0.0) < PRECISION_APROXIMADA_METROS) {
        aviso = when {
            viaje -> TextoConTono(UBICACION_DE_VIAJE, Tono.OK)
            lugar == null -> TextoConTono(UBICACION_SIN_SUCURSAL, Tono.NEUTRO)
            geocerca == null -> TextoConTono(textoSinPuntoEnMapa(lugar.nombre), Tono.NEUTRO)
            else -> {
                val dist = distanciaMetros(lectura.latitud, lectura.longitud, geocerca.latitud, geocerca.longitud)
                distancia = dist
                val nombre = geocerca.nombre ?: lugar.nombre
                if (dentroDeZona(dist, precision, geocerca.radioMetros)) {
                    TextoConTono(textoDentroDeZona(nombre, dist), Tono.OK)
                } else {
                    fuera = true
                    TextoConTono(textoFueraDeZona(dist, nombre, geocerca.radioMetros), Tono.AVISO)
                }
            }
        }
    }
    val nota = precision?.takeIf { it > 150 }?.let {
        if (it >= PRECISION_APROXIMADA_METROS) textoUbicacionAproximada(textoPrecision(it)) else textoUbicacionAunNoExacta(textoPrecision(it))
    }
    return EstadoMiUbicacion(
        lectura = lectura,
        geocerca = geocerca,
        insignia = lectura?.let { insigniaPrecision(it.precision) },
        aviso = aviso,
        notaPrecision = nota,
        distancia = distancia,
        fueraDeZona = fuera,
        etiquetaMapa = etiquetaMapaMiUbicacion(lectura != null, geocerca, distancia, fuera),
    )
}

/** Una fila «Etiqueta: valor» del detalle de un marcaje. */
data class DatoDetalle(val etiqueta: String, val valor: String)

/** El detalle de un marcaje (C3), como `VerUbicacion.jsx`. */
data class DetalleUbicacion(
    /** Null si el marcaje no tiene coordenadas: no hay mapa, solo [sinMapa]. */
    val latitud: Double?,
    val longitud: Double?,
    val geocerca: Geocerca?,
    val circulos: List<CirculoMapa>,
    val datos: List<DatoDetalle>,
    /** Marcó con ubicación aproximada: no se comparó con la geocerca. */
    val notaAproximada: String?,
    val etiquetaMapa: String,
) {
    val hayMapa: Boolean get() = latitud != null && longitud != null
    val sinMapa: String get() = DETALLE_SIN_UBICACION
}

/**
 * [deOtraPersona]: quien administra abre el marcaje de otra persona desde Equipo (P27).
 * Una corrección aprobada sin punto no muestra estado de zona ni distancia: no se comparó con nada (P28).
 */
fun detalleUbicacion(m: Marcaje, lugar: Lugar? = null, deOtraPersona: Boolean = false): DetalleUbicacion {
    val geocerca = geocercaDe(m, lugar)
    val lat = m.latitud
    val lng = m.longitud
    val conPunto = lat != null && lng != null
    // La distancia del servidor manda; si no viene (un pendiente de la cola), se calcula con la geocerca.
    val distancia = m.distancia?.roundToInt()
        ?: if (conPunto && geocerca != null && !m.aproximada) distanciaMetros(lat, lng, geocerca.latitud, geocerca.longitud) else null
    val circulos = buildList {
        geocerca?.let { add(CirculoMapa(it.latitud, it.longitud, it.radioMetros.toDouble(), esGeocerca = true)) }
        // Aproximada: el círculo muestra todo lo que puede estar equivocada (como la web).
        if (conPunto && m.aproximada) m.precision?.let { add(CirculoMapa(lat, lng, minOf(it, PRECISION_CIRCULO_MAXIMO_METROS.toDouble()), esGeocerca = false)) }
    }
    val datos = buildList {
        add(DatoDetalle(DETALLE_LUGAR, m.lugar ?: "—"))
        if (!esCorreccionSinUbicacion(m)) {
            add(DatoDetalle(DETALLE_ESTADO, textoEstadoMarcaje(m.estado)))
            add(DatoDetalle(if (deOtraPersona) DETALLE_DISTANCIA_OTRA else DETALLE_DISTANCIA, textoDistanciaDetalle(distancia, geocerca)))
        }
        if (conPunto) {
            add(DatoDetalle(DETALLE_COORDENADAS, "${decimales(lat, 5)}, ${decimales(lng, 5)}${m.precision?.let { " · ${textoPrecision(it)}" }.orEmpty()}"))
        }
    }
    return DetalleUbicacion(
        latitud = lat,
        longitud = lng,
        geocerca = geocerca,
        circulos = circulos,
        datos = datos,
        notaAproximada = if (m.aproximada) textoDetalleAproximada(m.precision) else null,
        etiquetaMapa = etiquetaMapaDetalle(distancia, geocerca, m.estado, deOtraPersona),
    )
}

/** «19.43260» con [n] decimales, sin `String.format` (no existe en común). */
internal fun decimales(valor: Double, n: Int): String {
    var factor = 1L
    repeat(n) { factor *= 10 }
    val total = (abs(valor) * factor).roundToLong()
    val entero = total / factor
    val fraccion = (total % factor).toString().padStart(n, '0')
    val signo = if (valor < 0 && total != 0L) "-" else ""
    return if (n == 0) "$signo$entero" else "$signo$entero.$fraccion"
}

/** `geo:` para «Abrir en Mapas» en Android: el sistema ofrece la app de mapas que tenga la persona. */
fun uriGeo(latitud: Double, longitud: Double, etiqueta: String?): String {
    val ll = "${decimales(latitud, 6)},${decimales(longitud, 6)}"
    val nombre = etiqueta?.trim()?.takeIf { it.isNotEmpty() }?.let { "(${codificar(it)})" }.orEmpty()
    return "geo:$ll?q=$ll$nombre"
}

/** Enlace de Apple Maps para «Abrir en Mapas» en iOS. */
fun enlaceAppleMaps(latitud: Double, longitud: Double, etiqueta: String?): String {
    val ll = "${decimales(latitud, 6)},${decimales(longitud, 6)}"
    val nombre = etiqueta?.trim()?.takeIf { it.isNotEmpty() }?.let { "&q=${codificar(it)}" }.orEmpty()
    return "https://maps.apple.com/?ll=$ll$nombre"
}

/** Codificación mínima para la parte de consulta (letras, números y `-._~` quedan igual). */
internal fun codificar(texto: String): String = buildString {
    texto.encodeToByteArray().forEach { b ->
        val c = b.toInt().toChar()
        if (b >= 0 && (c.isLetterOrDigit() || c in "-._~")) append(c)
        else append('%').append((b.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0'))
    }
}
