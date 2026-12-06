package mx.avantcode.control.kiosco

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.core.common.Resultado
import mx.avantcode.core.network.llamar

/** `/api/kiosco`: [cliente] manda `Authorization: Kiosco <llave>` (ver [ModoKiosco]), no la sesión de una persona. */
internal class KioscoApi(private val cliente: HttpClient) {
    suspend fun activar(codigo: String): Resultado<KioscoActivado> =
        llamar { cliente.post("kiosco/activar") { setBody(CuerpoActivar(codigo)) } }

    suspend fun estado(): Resultado<EstadoKiosco> = llamar { cliente.get("kiosco/estado") }

    suspend fun identificar(numero: String, pin: String): Resultado<PersonaKiosco> =
        llamar { cliente.post("kiosco/identificar") { setBody(CuerpoKiosco(numero, pin)) } }

    suspend fun marcar(numero: String, pin: String, tipo: TipoMarcaje): Resultado<MarcajeKiosco> =
        llamar { cliente.post("kiosco/marcar") { setBody(CuerpoKiosco(numero, pin, tipo)) } }
}
