package mx.avantcode.control.avisos

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import mx.avantcode.core.common.Resultado
import mx.avantcode.core.network.llamar

/** La campana del panel (`/api/avisos`). */
internal class AvisosApi(private val cliente: HttpClient) {

    suspend fun lista(): Resultado<ListaAvisos> = llamar { cliente.get("avisos") }

    suspend fun marcarLeidos(ids: List<Long>): Resultado<JsonObject> = llamar {
        cliente.post("avisos/leidos") {
            setBody(buildJsonObject { putJsonArray("ids") { ids.forEach { add(JsonPrimitive(it)) } } })
        }
    }

    suspend fun marcarTodos(): Resultado<JsonObject> =
        llamar { cliente.post("avisos/leidos") { setBody(buildJsonObject { put("todos", true) }) } }

    suspend fun preferencias(): Resultado<PreferenciasAvisos> = llamar { cliente.get("avisos/preferencias") }

    suspend fun cambiarPreferencia(tipo: String, activo: Boolean): Resultado<RespuestaPreferencias> =
        llamar { cliente.put("avisos/preferencias") { setBody(buildJsonObject { put(tipo, activo) }) } }
}
