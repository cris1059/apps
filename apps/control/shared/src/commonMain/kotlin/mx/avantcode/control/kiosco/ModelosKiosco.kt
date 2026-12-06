package mx.avantcode.control.kiosco

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.ZONA_EMPRESA

/* Respuestas de `/api/kiosco` (`routes/kiosco.js`). */

@Serializable
data class KioscoActivado(val llave: String, val kiosco: DatosKiosco? = null)

@Serializable
data class DatosKiosco(val nombre: String? = null, val sucursal: String? = null, val empresa: String? = null)

@Serializable
data class ConNombre(val nombre: String? = null)

@Serializable
data class SucursalKiosco(val nombre: String? = null, val zona: String = ZONA_EMPRESA)

@Serializable
data class EstadoKiosco(
    val kiosco: ConNombre = ConNombre(),
    val sucursal: SucursalKiosco = SucursalKiosco(),
    val empresa: ConNombre = ConNombre(),
    /** Hora del servidor (ISO): la pantalla muestra esta hora, no la del equipo. */
    val ahora: String,
    /** Código QR temporal `id.ventana.firma`; cambia cada [qrCadaMs]. */
    val qr: String,
    @SerialName("qr_cada_ms") val qrCadaMs: Long = 30_000,
)

@Serializable
data class PersonaKiosco(val persona: ConNombre = ConNombre(), val siguientes: List<TipoMarcaje> = emptyList())

@Serializable
data class MarcajeKiosco(val mensaje: String)

@Serializable
internal data class CuerpoActivar(val codigo: String)

@Serializable
internal data class CuerpoKiosco(val numero: String, val pin: String, val tipo: TipoMarcaje? = null)
