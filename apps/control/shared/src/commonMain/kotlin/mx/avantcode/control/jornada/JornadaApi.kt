package mx.avantcode.control.jornada

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.json.JsonObject
import mx.avantcode.core.common.Resultado
import mx.avantcode.core.common.map
import mx.avantcode.core.network.llamar

/** Endpoints del registro de jornada del empleado (`/api/jornada/…`). */
internal class JornadaApi(private val cliente: HttpClient) {

    suspend fun hoy(): Resultado<Hoy> = llamar { cliente.get("jornada/hoy") }

    suspend fun marcar(cuerpo: CuerpoMarcar): Resultado<RespuestaMarcar> =
        llamar { cliente.post("jornada/marcar") { setBody(cuerpo) } }

    suspend fun aceptarAvisoUbicacion(): Resultado<JsonObject> =
        llamar { cliente.post("jornada/aviso-ubicacion") { setBody(JsonObject(emptyMap())) } }

    suspend fun misRegistros(desde: String, hasta: String): Resultado<MisRegistros> =
        llamar {
            cliente.get("jornada/mis-registros") {
                parameter("desde", desde)
                parameter("hasta", hasta)
            }
        }

    suspend fun misCorrecciones(): Resultado<List<Correccion>> =
        llamar<ListaCorrecciones> { cliente.get("jornada/correcciones/mias") }.map { it.correcciones }

    suspend fun pedirCorreccion(cuerpo: CuerpoCorreccion): Resultado<JsonObject> =
        llamar { cliente.post("jornada/correcciones") { setBody(cuerpo) } }
}
