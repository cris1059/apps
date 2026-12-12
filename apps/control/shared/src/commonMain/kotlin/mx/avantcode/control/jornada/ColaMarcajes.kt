package mx.avantcode.control.jornada

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import mx.avantcode.core.auth.AlmacenSeguro
import mx.avantcode.core.common.AppError
import mx.avantcode.core.common.Resultado
import mx.avantcode.core.network.jsonApi
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Un marcaje hecho sin red, guardado en el teléfono hasta poder enviarlo (C2/C3, decisión P7).
 * Lleva la ubicación del momento: por eso la cola vive en [AlmacenSeguro] (cifrada), no en Preferencias.
 */
@Serializable
data class MarcajePendiente(
    /** UUID: el mismo del primer intento en línea, así el servidor no lo duplica si sí le había llegado. */
    val idCliente: String,
    val idUsuario: Int,
    val tipo: TipoMarcaje,
    val latitud: Double,
    val longitud: Double,
    val precision: Double? = null,
    /** Hora del teléfono al marcar (ISO): es la hora del marcaje. */
    val horaDispositivo: String,
    /** «HH:mm» y «AAAA-MM-DD» en la zona de su sucursal, para mostrarlo mientras espera. */
    val horaLocal: String,
    val fechaLocal: String,
    val simulada: Boolean = false,
) {
    internal fun cuerpo() = CuerpoMarcar(
        tipo = tipo,
        latitud = latitud,
        longitud = longitud,
        precision = precision,
        horaDispositivo = horaDispositivo,
        qr = null,
        idCliente = idCliente,
        origen = ORIGEN_SIN_CONEXION,
        ubicacionSimulada = if (simulada) true else null,
    )

    /** Para mostrarlo en Hoy con los demás registros, como «Pendiente de enviar». */
    fun comoMarcaje(indice: Int) = Marcaje(
        id = -(indice + 1),
        tipo = tipo,
        hora = horaDispositivo,
        horaLocal = horaLocal,
        fechaLocal = fechaLocal,
        estado = ESTADO_PENDIENTE,
        metodo = "app",
        latitud = latitud,
        longitud = longitud,
        precision = precision,
        ubicacionSimulada = simulada,
        idCliente = idCliente,
    )
}

/** Lo que pasó al enviar la cola. */
data class ResumenEnvio(val enviados: Int, val rechazados: Int, val quedan: Int)

/**
 * Cola persistente de marcajes sin conexión. Se envía **en orden y de uno en uno** con `origen: 'sin_conexion'`;
 * un reintento reusa el mismo `id_cliente` (el servidor responde lo mismo sin duplicar).
 *
 * - Sin red, falla del servidor (5xx, 429) o sesión vencida/suspendida: se detiene y se reintenta después.
 * - Rechazo definitivo (`MARCAJE_POSTERIOR`, `SIN_CONEXION_VENCIDO`, `HORA_INVALIDA`, `ORDEN`, `JORNADA_TERMINADA` y
 *   cualquier otro 4xx con código): sale de la cola y [aviso] le pide a la persona una corrección.
 */
@OptIn(ExperimentalTime::class)
class ColaMarcajes internal constructor(
    private val api: JornadaApi,
    private val almacen: AlmacenSeguro,
    private val ahoraMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private val serializador = ListSerializer(MarcajePendiente.serializer())
    private val candado = Mutex()

    private val _pendientes = MutableStateFlow(leer())
    val pendientes: StateFlow<List<MarcajePendiente>> = _pendientes.asStateFlow()

    /** Resultado del último envío para mostrarlo en Hoy (se queda hasta que alguien lo muestre). */
    private val _aviso = MutableStateFlow<TextoConTono?>(null)
    val aviso: StateFlow<TextoConTono?> = _aviso.asStateFlow()

    fun de(idUsuario: Int): List<MarcajePendiente> = _pendientes.value.filter { it.idUsuario == idUsuario }

    fun agregar(m: MarcajePendiente) {
        _pendientes.update { lista -> if (lista.any { it.idCliente == m.idCliente }) lista else lista + m }
        guardar()
    }

    fun descartarAviso() {
        _aviso.value = null
    }

    /** Envía los pendientes de [idUsuario]. Una sola vez a la vez: si ya hay un envío, espera a que termine. */
    suspend fun enviar(idUsuario: Int): ResumenEnvio = candado.withLock {
        purgarAjenos(idUsuario)
        var enviados = 0
        val mensajes = mutableListOf<String>()
        val rechazos = mutableListOf<String>()
        for (m in de(idUsuario)) {
            when (val r = api.marcar(m.cuerpo())) {
                is Resultado.Exito -> {
                    quitar(m)
                    enviados++
                    mensajes += r.valor.mensaje
                }
                is Resultado.Fallo -> {
                    if (!esDefinitivo(r.error)) break
                    quitar(m)
                    val e = r.error as AppError.Servidor
                    rechazos += textoRechazoSinConexion(m.tipo, m.horaLocal, e.codigo, e.mensaje)
                }
            }
        }
        val aviso = when {
            rechazos.isNotEmpty() -> TextoConTono(
                (rechazos + listOfNotNull(if (enviados > 0) textoEnviadosSinConexion(enviados) else null)).joinToString("\n"),
                Tono.ERROR,
            )
            enviados == 1 -> TextoConTono(mensajes.single(), Tono.AVISO)
            enviados > 1 -> TextoConTono(textoEnviadosSinConexion(enviados), Tono.AVISO)
            else -> null
        }
        if (aviso != null) _aviso.value = aviso
        ResumenEnvio(enviados, rechazos.size, de(idUsuario).size)
    }

    /** Lo de otra persona que entró antes en este teléfono ya no se puede enviar después de [HORAS_MAXIMAS]. */
    private fun purgarAjenos(idUsuario: Int) {
        val limite = ahoraMs() - HORAS_MAXIMAS * 3_600_000L
        val antes = _pendientes.value
        val despues = antes.filter { it.idUsuario == idUsuario || (horaMs(it) ?: 0) >= limite }
        if (despues.size != antes.size) {
            _pendientes.value = despues
            guardar()
        }
    }

    private fun quitar(m: MarcajePendiente) {
        _pendientes.update { lista -> lista.filterNot { it.idCliente == m.idCliente } }
        guardar()
    }

    private fun leer(): List<MarcajePendiente> =
        almacen.leer(CLAVE)?.let { runCatching { jsonApi.decodeFromString(serializador, it) }.getOrNull() }.orEmpty()

    private fun guardar() {
        val lista = _pendientes.value
        if (lista.isEmpty()) almacen.borrar(CLAVE) else almacen.guardar(CLAVE, jsonApi.encodeToString(serializador, lista))
    }

    private fun horaMs(m: MarcajePendiente) = runCatching { Instant.parse(m.horaDispositivo).toEpochMilliseconds() }.getOrNull()

    internal companion object {
        const val CLAVE = "control.cola_marcajes"

        /** `MARCAJE_SIN_CONEXION_HORAS` del servidor (72 h por omisión). */
        const val HORAS_MAXIMAS = 72

        /** 403 que no son culpa del marcaje: cuando la empresa se reactive (o cree su contraseña) se puede enviar. */
        private val CONSERVAN_403 = setOf("EMPRESA_SUSPENDIDA", "PRUEBA_TERMINADA", "DEBE_CAMBIAR_CONTRASENA")

        /** ¿El servidor lo rechazó para siempre? Entonces sale de la cola y se pide una corrección. */
        fun esDefinitivo(error: AppError): Boolean = when (error) {
            is AppError.Servidor -> when {
                error.estado == 408 || error.estado == 429 -> false
                error.estado == 403 && error.codigo in CONSERVAN_403 -> false
                else -> error.estado in 400..499
            }
            else -> false
        }
    }
}
