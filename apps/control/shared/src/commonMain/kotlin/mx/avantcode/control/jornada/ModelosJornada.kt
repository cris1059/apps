package mx.avantcode.control.jornada

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Tipos de marcaje, con los textos que usa la web (`paginas/jornada/comun.js`). */
@Serializable
enum class TipoMarcaje(val clave: String, val texto: String, val accion: String) {
    @SerialName("entrada") ENTRADA("entrada", "Entrada", "Registrar entrada"),
    @SerialName("inicio_descanso") INICIO_DESCANSO("inicio_descanso", "Inicio de descanso", "Iniciar descanso"),
    @SerialName("fin_descanso") FIN_DESCANSO("fin_descanso", "Fin de descanso", "Terminar descanso"),
    @SerialName("salida") SALIDA("salida", "Salida", "Registrar salida"),
}

/** Cómo le pide su empresa marcar (`usuarios.metodo_marcaje`). */
@Serializable
enum class MetodoMarcaje {
    @SerialName("app") APP,
    @SerialName("kiosco") KIOSCO,
    @SerialName("ambos") AMBOS,
}

/** `GET /api/jornada/hoy`: todo lo que necesita la pantalla Hoy. */
@Serializable
data class Hoy(
    /** Hora del servidor (ISO), para el reloj sin depender de la hora del teléfono. */
    val ahora: String,
    /** «AAAA-MM-DD» en la zona de su sucursal. */
    val fecha: String,
    val zona: String,
    @SerialName("registra_jornada") val registraJornada: Boolean,
    @SerialName("metodo_marcaje") val metodoMarcaje: MetodoMarcaje = MetodoMarcaje.AMBOS,
    @SerialName("hay_kiosco") val hayKiosco: Boolean = false,
    @SerialName("acepto_ubicacion") val aceptoUbicacion: Boolean = false,
    val terminada: JornadaTerminada? = null,
    /** sucursal · home_office · viaje */
    val modalidad: String = "sucursal",
    val lugar: Lugar? = null,
    val turno: Turno? = null,
    val siguientes: List<TipoMarcaje> = emptyList(),
    /** Marcajes de la jornada actual (puede empezar ayer si cruza medianoche). */
    val marcajes: List<Marcaje> = emptyList(),
    /** Marcajes con fecha de hoy. */
    val hoy: List<Marcaje> = emptyList(),
    val resumen: Resumen? = null,
)

@Serializable
data class JornadaTerminada(val entrada: String, val salida: String, val minutos: Int)

@Serializable
data class Lugar(
    val nombre: String,
    val radio: Int? = null,
    @SerialName("con_geocerca") val conGeocerca: Boolean = false,
    val latitud: Double? = null,
    val longitud: Double? = null,
)

@Serializable
data class Turno(
    val nombre: String,
    val entrada: String,
    val salida: String,
    val tolerancia: Int? = null,
    /** ¿Le toca trabajar hoy según su turno? */
    val hoy: Boolean = true,
)

@Serializable
data class Marcaje(
    val id: Int,
    val tipo: TipoMarcaje,
    val hora: String,
    @SerialName("hora_local") val horaLocal: String,
    @SerialName("fecha_local") val fechaLocal: String,
    /** registrado · validado · fuera_de_zona · corregido · sincronizado_tarde */
    val estado: String,
    val metodo: String,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val precision: Double? = null,
    val distancia: Double? = null,
    val lugar: String? = null,
    val aproximada: Boolean = false,
)

/** Resumen de la jornada (las claves vienen en camelCase desde `utils/jornada.js`). */
@Serializable
data class Resumen(
    val entrada: String? = null,
    val salida: String? = null,
    val minutosTrabajados: Int = 0,
    val minutosDescanso: Int = 0,
    val enDescanso: Boolean = false,
    val fueraDeZona: Boolean = false,
    /** Jornada sin salida y dentro de la ventana de 20 h. */
    val abierta: Boolean = false,
)

/** `POST /api/jornada/marcar` → 201. */
@Serializable
data class RespuestaMarcar(
    val marcaje: Marcaje,
    val ubicacion: UbicacionMarcaje,
    val mensaje: String,
    val siguientes: List<TipoMarcaje> = emptyList(),
)

@Serializable
data class UbicacionMarcaje(
    val estado: String,
    val distancia: Double? = null,
    val zona: String? = null,
    val aproximada: Boolean = false,
) {
    val fueraDeZona: Boolean get() = estado == "fuera_de_zona"
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
internal data class CuerpoMarcar(
    val tipo: TipoMarcaje,
    val latitud: Double,
    val longitud: Double,
    val precision: Double?,
    @SerialName("hora_dispositivo") val horaDispositivo: String?,
    val qr: String?,
    /** Siempre «celular»: la app nativa usa el GPS del teléfono. Se envía aunque sea el valor por omisión. */
    @EncodeDefault val equipo: String = "celular",
)
