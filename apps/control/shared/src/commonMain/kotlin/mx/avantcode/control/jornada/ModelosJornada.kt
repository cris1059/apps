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
    /** Rechazados por quien administra (C8): no cuentan en la jornada y no vienen en [marcajes]. Pueden ser de ayer. */
    val rechazados: List<Marcaje> = emptyList(),
) {
    /** Los rechazados con fecha de hoy, para mostrarlos con los registros del día. */
    val rechazadosDeHoy: List<Marcaje> get() = rechazados.filter { it.fechaLocal == fecha }
}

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
    /**
     * registrado · validado · fuera_de_zona · corregido · sincronizado_tarde · revision (sin conexión, C3) · rechazado (C8).
     * En la app, [ESTADO_PENDIENTE] es un marcaje que sigue en la cola del teléfono.
     */
    val estado: String,
    val metodo: String,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val precision: Double? = null,
    val distancia: Double? = null,
    val lugar: String? = null,
    val aproximada: Boolean = false,
    /** en_linea · sin_conexion (se marcó sin señal y llegó después). */
    val origen: String = ORIGEN_EN_LINEA,
    /** Sin conexión: cuándo lo recibió el servidor (ISO). [hora] es la del teléfono al marcar. */
    val recibido: String? = null,
    @SerialName("ubicacion_simulada") val ubicacionSimulada: Boolean = false,
    @SerialName("id_cliente") val idCliente: String? = null,
    @SerialName("id_usuario") val idUsuario: Int? = null,
    /** Lo que decidió quien revisó un marcaje «en revisión» (C8); `null` si nadie lo ha revisado. */
    val revision: RevisionMarcaje? = null,
    /** La geocerca de su sucursal (C3), para verla junto al punto. `null` si la sucursal no tiene punto o no vino. */
    val geocerca: Geocerca? = null,
    /** Nombre de la persona: solo lo manda `GET /jornada/registros` (vista de quien administra, D7). */
    val persona: String? = null,
) {
    val sinConexion: Boolean get() = origen == ORIGEN_SIN_CONEXION

    /** Quien administra lo rechazó: no cuenta en la jornada y se muestra aparte, con su motivo. */
    val rechazado: Boolean get() = estado == ESTADO_RECHAZADO || revision?.resultado == "rechazado"
}

/** `revision` de un marcaje (C8): `resultado` es `validado` o `rechazado`; [motivo] solo al rechazar. */
@Serializable
data class RevisionMarcaje(
    val resultado: String,
    val en: String? = null,
    val motivo: String? = null,
)

/** Estado de un marcaje que quien administra rechazó (C8). */
const val ESTADO_RECHAZADO = "rechazado"

const val ORIGEN_EN_LINEA = "en_linea"
const val ORIGEN_SIN_CONEXION = "sin_conexion"

/** `metodo` de un marcaje creado al aprobar una corrección: no guarda ubicación. */
const val METODO_CORRECCION = "correccion"

/** Estado del servidor para un marcaje sin conexión aceptado (decisión P7). */
const val ESTADO_REVISION = "revision"

/** Estado solo de la app: el marcaje sigue en la cola del teléfono, aún sin enviar. */
const val ESTADO_PENDIENTE = "pendiente"

/** Resumen de la jornada (las claves vienen en camelCase desde `utils/jornada.js`). */
@Serializable
data class Resumen(
    val entrada: String? = null,
    val salida: String? = null,
    val minutosTrabajados: Int = 0,
    val minutosDescanso: Int = 0,
    val enDescanso: Boolean = false,
    val fueraDeZona: Boolean = false,
    /** Algún marcaje hecho sin conexión que espera revisión. */
    val enRevision: Boolean = false,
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
    /** UUID del marcaje: un reintento (o el envío desde la cola) reusa el mismo y el servidor no duplica (C2). */
    @SerialName("id_cliente") val idCliente: String? = null,
    /** `sin_conexion` al enviar desde la cola; en línea no se manda (el servidor asume `en_linea`). */
    val origen: String? = null,
    /** Solo se manda cuando el teléfono detectó una app de GPS falso (B3). */
    @SerialName("ubicacion_simulada") val ubicacionSimulada: Boolean? = null,
    /** Siempre «app»: así el servidor guarda `metodo = 'app'` (B2) y la ubicación como exacta. Se envía aunque sea el valor por omisión. */
    @EncodeDefault val equipo: String = "app",
)
