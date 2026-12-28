package mx.avantcode.control.equipo

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.json.JsonObject
import mx.avantcode.control.jornada.Correccion
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.core.common.Resultado
import mx.avantcode.core.common.map
import mx.avantcode.core.network.llamar

/** Endpoints de quien gestiona la jornada del equipo (D7). Todos responden 403 `SIN_PERMISO` a un empleado. */
internal class EquipoApi(private val cliente: HttpClient) {

    /** Marcajes «en revisión» (sin conexión) del rango; el servidor acepta hasta 62 días. */
    suspend fun enRevision(desde: String, hasta: String): Resultado<List<Marcaje>> =
        llamar<RegistrosEquipo> {
            cliente.get("jornada/registros") {
                parameter("estado", "revision")
                parameter("desde", desde)
                parameter("hasta", hasta)
            }
        }.map { it.registros }

    suspend fun correccionesPendientes(): Resultado<List<Correccion>> =
        llamar<CorreccionesEquipo> { cliente.get("jornada/correcciones") { parameter("estado", "pendiente") } }.map { it.correcciones }

    suspend fun revisar(id: Int, decision: Decision, motivo: String?): Resultado<JsonObject> =
        llamar { cliente.post("jornada/marcajes/$id/revisar") { setBody(CuerpoRevisar(decision.clave, motivo)) } }

    suspend fun resolver(id: Int, decision: Decision, comentario: String?): Resultado<JsonObject> =
        llamar { cliente.post("jornada/correcciones/$id/resolver") { setBody(CuerpoResolver(decision.clave, comentario)) } }

    suspend fun equipoHoy(): Resultado<EquipoDia> = llamar { cliente.get("jornada/equipo") }
}
