package mx.avantcode.control.actividades

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `GET /api/actividades?vista=mias` (C5). Las completadas hace más de 30 días ya no llegan. */
@Serializable
internal data class ListaActividades(
    val vista: String = "mias",
    val actividades: List<Actividad> = emptyList(),
)

/** `PATCH /api/actividades/:id` → la actividad ya con su estado nuevo. */
@Serializable
internal data class RespuestaActividad(val actividad: Actividad)

@Serializable
internal data class CuerpoEstado(val estado: String)

/** Una tarea asignada a la persona (`formatear()` de `routes/actividades.js`). */
@Serializable
data class Actividad(
    val id: Int,
    val titulo: String,
    val descripcion: String? = null,
    /** baja · media · alta · urgente */
    val prioridad: String = "media",
    /** pendiente · en_progreso · en_revision · completada */
    val estado: String,
    /** «AAAA-MM-DD» o `null`. */
    @SerialName("fecha_limite") val fechaLimite: String? = null,
    /** Ya pasó la fecha límite y no está completada (lo calcula el servidor). */
    val vencida: Boolean = false,
    @SerialName("creada_por") val creadaPor: String? = null,
) {
    val estadoActividad: EstadoActividad get() = EstadoActividad.desde(estado)
    /** Lo que puede hacer la persona con ella: «Empezar», «Enviar a revisión» o nada. */
    val siguiente: EstadoActividad? get() = estadoActividad.siguienteDeLaPersona
}

/** Los cuatro estados de la web, en orden (`Actividades.jsx` → `ESTADOS`). */
enum class EstadoActividad(val clave: String, val texto: String) {
    PENDIENTE("pendiente", "Pendiente"),
    EN_PROGRESO("en_progreso", "En progreso"),
    EN_REVISION("en_revision", "En revisión"),
    COMPLETADA("completada", "Completada");

    /**
     * La persona la avanza hasta «En revisión»; quien se la asignó la da por completada
     * (el servidor responde 403 `REVISION` si la persona intenta completarla).
     */
    val siguienteDeLaPersona: EstadoActividad?
        get() = when (this) {
            PENDIENTE -> EN_PROGRESO
            EN_PROGRESO -> EN_REVISION
            else -> null
        }

    companion object {
        fun desde(clave: String): EstadoActividad = entries.firstOrNull { it.clave == clave } ?: PENDIENTE
    }
}
