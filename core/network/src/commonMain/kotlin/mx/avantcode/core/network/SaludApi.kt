package mx.avantcode.core.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import kotlinx.serialization.Serializable
import mx.avantcode.core.common.Resultado

/** Respuesta de `GET /api/salud` (igual en Control y Academy). */
@Serializable
data class Salud(val ok: Boolean, val servicio: String, val fecha: String)

class SaludApi(private val cliente: HttpClient) {
    suspend fun consultar(): Resultado<Salud> = llamar { cliente.get("salud") }
}
