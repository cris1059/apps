package mx.avantcode.control.jornada

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `GET /api/jornada/mis-registros?desde&hasta` (rango de hasta 62 días; por omisión, los últimos 14). */
@Serializable
data class MisRegistros(
    val desde: String,
    val hasta: String,
    /** De la más reciente a la más antigua. */
    val jornadas: List<JornadaDia> = emptyList(),
    /** Marcajes rechazados por quien administra en el rango (C8), del más reciente al más antiguo. No cuentan en las jornadas. */
    val rechazados: List<Marcaje> = emptyList(),
)

/** Una jornada: empieza en una entrada y termina en la salida (puede cruzar medianoche). */
@Serializable
data class JornadaDia(
    val fecha: String,
    /** Sin salida y dentro de la ventana de 20 h: sigue en curso. */
    val abierta: Boolean = false,
    /** Sin salida y fuera de la ventana: se olvidó marcar la salida. */
    @SerialName("sin_salida") val sinSalida: Boolean = false,
    val resumen: Resumen = Resumen(),
    val marcajes: List<Marcaje> = emptyList(),
)

/** Estado de una corrección, con los textos de la web (`ESTADO_CORRECCION`). */
@Serializable
enum class EstadoCorreccion(val texto: String, val tono: Tono) {
    @SerialName("pendiente") PENDIENTE("Por revisar", Tono.AVISO),
    @SerialName("aprobada") APROBADA("Aprobada", Tono.OK),
    @SerialName("rechazada") RECHAZADA("Rechazada", Tono.ERROR),
}

/** `GET /api/jornada/correcciones/mias` (las últimas 50). */
@Serializable
data class Correccion(
    val id: Int,
    val tipo: TipoMarcaje,
    @SerialName("hora_propuesta") val horaPropuesta: String,
    @SerialName("hora_local") val horaLocal: String,
    @SerialName("fecha_local") val fechaLocal: String,
    val motivo: String,
    val estado: EstadoCorreccion = EstadoCorreccion.PENDIENTE,
    /** Respuesta de quien la resolvió. */
    val comentario: String? = null,
    @SerialName("resuelta_en") val resueltaEn: String? = null,
    @SerialName("creada_en") val creadaEn: String? = null,
    val original: Marcaje? = null,
    /** Quién la pidió: solo en `GET /jornada/correcciones` (vista de quien administra, D7). */
    val persona: PersonaRef? = null,
)

/** `{id, nombre}` de una persona del equipo. */
@Serializable
data class PersonaRef(val id: Int, val nombre: String)

@Serializable
internal data class ListaCorrecciones(val correcciones: List<Correccion> = emptyList())

/** `POST /api/jornada/correcciones`. */
@Serializable
internal data class CuerpoCorreccion(
    val tipo: TipoMarcaje,
    /** «AAAA-MM-DD» */
    val fecha: String,
    /** «HH:mm» */
    val hora: String,
    val motivo: String,
    @SerialName("id_marcaje_original") val idMarcajeOriginal: Int? = null,
)
