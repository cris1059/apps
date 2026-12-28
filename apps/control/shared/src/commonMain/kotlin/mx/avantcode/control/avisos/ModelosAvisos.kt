package mx.avantcode.control.avisos

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `GET /api/avisos`: los últimos 40 avisos de la persona y cuántos no ha leído. */
@Serializable
data class ListaAvisos(
    @SerialName("no_leidos") val noLeidos: Int = 0,
    val avisos: List<Aviso> = emptyList(),
)

@Serializable
data class Aviso(
    val id: Long,
    /** entrada_no_registrada, salida_pendiente, correccion_resuelta, extra_resuelta… */
    val tipo: String,
    val titulo: String,
    val texto: String,
    /** Ruta del panel web (p. ej. «/panel/mis-registros»). */
    val enlace: String? = null,
    @SerialName("por_correo") val porCorreo: Boolean = false,
    val leido: Boolean = false,
    @SerialName("creado_en") val creadoEn: String? = null,
)

/** `GET /api/avisos/preferencias` (solo dueño y administradores): qué avisos automáticos manda la empresa. */
@Serializable
data class PreferenciasAvisos(
    val plan: String? = null,
    val canales: Canales = Canales(),
    val tipos: List<TipoAviso> = emptyList(),
)

/** Por dónde llegan. WhatsApp («en camino») no se muestra todavía. */
@Serializable
data class Canales(val sistema: Boolean = true, val correo: Boolean = false)

@Serializable
data class TipoAviso(val id: String, val titulo: String, val cuando: String, val activo: Boolean)

/** `PUT /api/avisos/preferencias` responde sin el plan. */
@Serializable
internal data class RespuestaPreferencias(val canales: Canales = Canales(), val tipos: List<TipoAviso> = emptyList())

/** A dónde lleva un aviso en la app. */
sealed interface DestinoAviso {
    data object Registros : DestinoAviso
    data object Hoy : DestinoAviso
    /** Pestaña Equipo › Por resolver (quien gestiona, F5). */
    data object PorResolver : DestinoAviso
    /** Pestaña Equipo › Equipo hoy (quien gestiona, F5). */
    data object EquipoHoy : DestinoAviso
    /** Lo que solo existe en el panel web (solicitudes, calendario, actividades…). */
    data class Web(val url: String) : DestinoAviso
}
