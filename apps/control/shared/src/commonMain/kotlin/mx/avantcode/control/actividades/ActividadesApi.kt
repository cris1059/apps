package mx.avantcode.control.actividades

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import mx.avantcode.core.common.Resultado
import mx.avantcode.core.common.map
import mx.avantcode.core.network.llamar

/** Las actividades de la persona (C5, `routes/actividades.js`). */
internal class ActividadesApi(private val cliente: HttpClient) {

    /** Siempre «mías», también para quien gestiona: en Hoy cada quien ve lo que le toca. */
    suspend fun mias(): Resultado<List<Actividad>> =
        llamar<ListaActividades> { cliente.get("actividades") { parameter("vista", "mias") } }.map { it.actividades }

    suspend fun cambiarEstado(id: Int, estado: EstadoActividad): Resultado<Actividad> =
        llamar<RespuestaActividad> { cliente.patch("actividades/$id") { setBody(CuerpoEstado(estado.clave)) } }.map { it.actividad }
}
