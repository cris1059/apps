package mx.avantcode.control.equipo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import mx.avantcode.control.jornada.Correccion
import mx.avantcode.control.jornada.Marcaje

/** `GET /api/jornada/registros?estado=revision&desde&hasta` (rango de hasta 62 días). Cada marcaje trae `persona`. */
@Serializable
internal data class RegistrosEquipo(
    val desde: String,
    val hasta: String,
    /** Del más reciente al más antiguo. */
    val registros: List<Marcaje> = emptyList(),
)

/** `GET /api/jornada/correcciones?estado=pendiente` (las 200 más antiguas primero). */
@Serializable
internal data class CorreccionesEquipo(val correcciones: List<Correccion> = emptyList())

/** `POST /api/jornada/marcajes/:id/revisar`. */
@Serializable
internal data class CuerpoRevisar(val decision: String, val motivo: String? = null)

/** `POST /api/jornada/correcciones/:id/resolver`. */
@Serializable
internal data class CuerpoResolver(val decision: String, val comentario: String? = null)

/** `GET /api/jornada/equipo`: cómo va el equipo hoy (un supervisor ve solo su sucursal). */
@Serializable
data class EquipoDia(
    val fecha: String,
    val resumen: ResumenEquipo = ResumenEquipo(),
    val personas: List<PersonaEquipo> = emptyList(),
)

@Serializable
data class ResumenEquipo(
    val personas: Int = 0,
    val trabajando: Int = 0,
    val descanso: Int = 0,
    val salieron: Int = 0,
    @SerialName("sin_entrada") val sinEntrada: Int = 0,
    val retardos: Int = 0,
    @SerialName("fuera_de_zona") val fueraDeZona: Int = 0,
)

@Serializable
data class PersonaEquipo(
    val id: Int,
    val nombre: String,
    val puesto: String? = null,
    val sucursal: String? = null,
    val modalidad: String? = null,
    val turno: TurnoEquipo? = null,
    /** trabajando · descanso · salio · sin_entrada · sin_salida · descansa */
    val estado: String,
    /** «HH:mm» de la primera entrada del día. */
    val entrada: String? = null,
    /** Su último marcaje del día; `hora` viene como «HH:mm». */
    val ultima: Marcaje? = null,
    val minutos: Int = 0,
    /** Minutos de retardo (0 si llegó a tiempo o no tiene turno ese día). */
    val retardo: Int = 0,
    @SerialName("fuera_de_zona") val fueraDeZona: Boolean = false,
)

@Serializable
data class TurnoEquipo(val nombre: String, val entrada: String, val salida: String)
