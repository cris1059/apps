package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import mx.avantcode.control.jornada.BuzonEnlaces
import mx.avantcode.control.jornada.ColaMarcajes
import mx.avantcode.control.jornada.CuerpoMarcar
import mx.avantcode.control.jornada.HOY_QR_SIN_CONEXION
import mx.avantcode.control.jornada.LecturaUbicacion
import mx.avantcode.control.jornada.MarcajePendiente
import mx.avantcode.control.jornada.ZONA_EMPRESA
import mx.avantcode.control.jornada.notaPendientes
import mx.avantcode.control.jornada.textoGuardadoSinConexion
import mx.avantcode.control.jornada.FalloUbicacion
import mx.avantcode.control.jornada.HOY_ACEPTA_AVISO_PRIMERO
import mx.avantcode.control.jornada.HOY_SIN_JORNADA
import mx.avantcode.control.jornada.HOY_SIN_JORNADA_DUENO
import mx.avantcode.control.jornada.HOY_SIN_PERMISO_UBICACION
import mx.avantcode.control.jornada.Hoy
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.JornadaApi
import mx.avantcode.control.jornada.MetodoMarcaje
import mx.avantcode.control.jornada.OpcionesUbicacion
import mx.avantcode.control.jornada.ProveedorUbicacion
import mx.avantcode.control.jornada.ResultadoUbicacion
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.claveDelQR
import mx.avantcode.control.jornada.estadoJornada
import mx.avantcode.control.jornada.horaEn
import mx.avantcode.control.jornada.AjustesReloj
import mx.avantcode.control.jornada.PreferenciaReloj
import mx.avantcode.control.jornada.ProgresoJornada
import mx.avantcode.control.jornada.progresoJornada
import mx.avantcode.control.jornada.AvisoFueraDeZona
import mx.avantcode.control.jornada.EstadoMiUbicacion
import mx.avantcode.control.jornada.evaluarUbicacion
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.sesion.mensajeDe
import mx.avantcode.core.auth.AlmacenEnMemoria
import mx.avantcode.core.common.AppError
import mx.avantcode.core.common.Resultado
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

enum class PasoMarcaje(val texto: String) {
    UBICANDO("Obteniendo tu ubicación…"),
    GUARDANDO("Guardando…"),
}

data class HoyUi(
    val datos: Hoy? = null,
    /** Error al cargar sin datos previos (con datos, una recarga fallida no tapa la pantalla). */
    val errorCarga: String? = null,
    /** Jalar para recargar en curso (la pantalla muestra su indicador). */
    val recargando: Boolean = false,
    /** Una recarga manual falló con datos en pantalla: se muestra encima de ellos y se limpia al recargar bien. */
    val errorRecarga: String? = null,
    /** El [aviso] es «sin permiso de ubicación»: la pantalla ofrece abrir los ajustes. */
    val permisoNegado: Boolean = false,
    /** La persona es dueña de la empresa (la web le explica distinto que no registra jornada). */
    val esDueno: Boolean = false,
    val marcando: TipoMarcaje? = null,
    val paso: PasoMarcaje? = null,
    /** Resultado del último marcaje o error a mostrar. */
    val aviso: TextoConTono? = null,
    val aceptandoAviso: Boolean = false,
    /** Clave del QR del kiosco leída y aún sin usar (vence en ~1 minuto). */
    val qr: String? = null,
    /** Hora del servidor menos la del teléfono, en ms. */
    val desfaseMs: Long = 0,
    /** Hora del teléfono (ms) cuando llegaron [datos]. */
    val cargadoEnMs: Long = 0,
    /** Marcajes hechos sin red que esperan en el teléfono (los de esta persona, en orden). */
    val pendientes: List<MarcajePendiente> = emptyList(),
    /**
     * Cuántos marcajes confirmó el servidor desde que se abrió la pantalla (los guardados sin conexión no cuentan).
     * La plataforma anima el destello (A3) cuando sube. Es la misma señal que dispara la háptica de éxito.
     */
    val marcajesConfirmados: Int = 0,
    /** Mi ubicación del momento (C1): se lee solo con Hoy a la vista. No se envía ni se guarda. */
    val miUbicacion: LecturaUbicacion? = null,
    /** Hora del teléfono (ms) de [miUbicacion]. */
    val miUbicacionMs: Long = 0,
    /** Se pidió marcar estando fuera de zona: la pantalla pregunta antes (C1). */
    val confirmarFuera: AvisoFueraDeZona? = null,
) {
    /** «Mi ubicación» (C1): mapa, insignia de precisión y si está dentro de su zona. */
    val ubicacion: EstadoMiUbicacion? get() = datos?.let { evaluarUbicacion(miUbicacion, it) }

    val cargando: Boolean get() = datos == null && errorCarga == null

    /** Por qué la persona no ve botones de marcaje cuando [Hoy.registraJornada] es falso. */
    val textoSinJornada: String get() = if (esDueno) HOY_SIN_JORNADA_DUENO else HOY_SIN_JORNADA

    /** Marcajes del día con el más reciente arriba, como la web. Los pendientes de enviar van primero. */
    val registrosRecientesPrimero: List<Marcaje>
        get() = (datos?.let { d -> d.marcajes.ifEmpty { d.hoy } }.orEmpty() + pendientes.mapIndexed { i, m -> m.comoMarcaje(i) }).reversed()

    /** Rechazados de hoy (C8), el más reciente primero. No cuentan en la jornada: van en su propia lista. */
    val rechazadosDeHoy: List<Marcaje> get() = datos?.rechazadosDeHoy.orEmpty().reversed()

    /**
     * Lo que sigue: lo del servidor o, si hay marcajes en la cola, lo que sigue al último de ellos
     * (con una salida pendiente, el día ya terminó).
     */
    val siguientes: List<TipoMarcaje>
        get() = pendientes.lastOrNull()?.let { siguientesTras(it.tipo) } ?: datos?.siguientes.orEmpty()

    /** «1 registro pendiente de enviar…» mientras haya cola. */
    val notaPendientes: String? get() = notaPendientes(pendientes.size)

    /** Cambia el [aviso] (o lo quita) y apaga [permisoNegado]. */
    fun conAviso(nuevo: TextoConTono?): HoyUi = copy(aviso = nuevo, permisoNegado = false)

    /** Botones de marcaje. «Solo kiosco»: salen hasta leer el QR (el servidor también lo exige). */
    val botones: List<TipoMarcaje>
        get() {
            val d = datos ?: return emptyList()
            if (!d.registraJornada || !d.aceptoUbicacion) return emptyList()
            if (d.metodoMarcaje == MetodoMarcaje.KIOSCO && qr == null) return emptyList()
            return siguientes
        }

    fun esPrincipal(tipo: TipoMarcaje): Boolean =
        tipo == TipoMarcaje.ENTRADA || tipo == TipoMarcaje.SALIDA || siguientes.size == 1

    val puedeEscanearQR: Boolean
        get() {
            val d = datos ?: return false
            return d.registraJornada && d.aceptoUbicacion && siguientes.isNotEmpty() && qr == null &&
                d.metodoMarcaje != MetodoMarcaje.APP && d.hayKiosco
        }

    /** Nota para quien solo puede marcar en el kiosco. */
    val notaKiosco: String?
        get() {
            val d = datos ?: return null
            if (!d.aceptoUbicacion || d.metodoMarcaje != MetodoMarcaje.KIOSCO || qr != null || siguientes.isEmpty()) return null
            return if (d.hayKiosco) {
                "Tu empresa te pide marcar en el kiosco de tu sucursal: escanea su QR o usa tu número y tu PIN en la tableta."
            } else {
                "Tu empresa te pide marcar en el kiosco, pero aún no hay uno activo. Avísale a quien administra."
            }
        }

    private fun corriendo(): Boolean = datos?.resumen?.let { it.abierta && !it.enDescanso } == true

    fun estado(ahoraMs: Long, de24: Boolean = true): TextoConTono? = datos?.let {
        estadoJornada(it, if (corriendo()) ((ahoraMs - cargadoEnMs) / 60_000).toInt() else 0, de24)
    }

    fun horaServidor(ahoraMs: Long): String = datos?.let { horaEn(it.zona, ahoraMs + desfaseMs) }.orEmpty()

    /** Tiempo trabajado, al segundo, mientras la jornada corre. */
    fun segundosTrabajados(ahoraMs: Long): Long {
        val d = datos ?: return 0
        d.terminada?.let { return it.minutos * 60L }
        val base = (d.resumen?.minutosTrabajados ?: 0) * 60L
        return if (corriendo()) base + (ahoraMs - cargadoEnMs).coerceAtLeast(0) / 1000 else base
    }

    /** Barra de jornada del reloj (D8): null si no tiene turno, hoy no le toca o no registra jornada. */
    fun progreso(ahoraMs: Long): ProgresoJornada? =
        datos?.let { progresoJornada(it.turno, it.registraJornada, segundosTrabajados(ahoraMs)) }
}

/** Lo que permite el servidor después de [tipo] (`SIGUIENTES` de `utils/jornada.js`); tras la salida, nada por hoy. */
internal fun siguientesTras(tipo: TipoMarcaje): List<TipoMarcaje> = when (tipo) {
    TipoMarcaje.ENTRADA, TipoMarcaje.FIN_DESCANSO -> listOf(TipoMarcaje.INICIO_DESCANSO, TipoMarcaje.SALIDA)
    TipoMarcaje.INICIO_DESCANSO -> listOf(TipoMarcaje.FIN_DESCANSO)
    TipoMarcaje.SALIDA -> emptyList()
}

/**
 * Pantalla Hoy: el día de la persona y sus marcajes con GPS o con el QR del kiosco.
 * La plataforma pide el permiso de ubicación antes de [marcar] / [alLeerQR]; aquí se usa [ProveedorUbicacion].
 *
 * Sin red, el marcaje con GPS se guarda en [cola] y se envía solo después (queda «en revisión»); el del QR no,
 * porque el código caduca.
 */
@OptIn(ExperimentalTime::class, ExperimentalUuidApi::class)
class HoyViewModel internal constructor(
    private val api: JornadaApi,
    private val sesion: SesionControl,
    private val ubicacion: ProveedorUbicacion,
    private val buzon: BuzonEnlaces,
    private val ahoraMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val cola: ColaMarcajes = ColaMarcajes(api, AlmacenEnMemoria()),
    ajustesReloj: AjustesReloj = AjustesReloj(),
    private val nuevoId: () -> String = { Uuid.random().toString() },
) : ViewModel() {
    /** Estilo del reloj y barra de jornada que eligió la persona en Perfil (D8); cambia al instante. */
    val reloj: StateFlow<PreferenciaReloj> = ajustesReloj.estado

    private val _ui = MutableStateFlow(
        HoyUi(esDueno = (sesion.estado.value as? EstadoControl.Activa)?.perfil?.usuario?.rol == "dueno"),
    )
    val ui: StateFlow<HoyUi> = _ui.asStateFlow()

    /** Enlace del kiosco que llegó de fuera (la pantalla pide el permiso y llama [usarEnlace]). */
    val enlacePendiente: StateFlow<String?> = buzon.qr

    private var cargando = false
    private var trabajoCarga: Job? = null

    init {
        cola.pendientes.onEach { _ -> _ui.update { it.copy(pendientes = pendientesPropios()) } }.launchIn(viewModelScope)
        // La cola se envió (aquí, al volver la red o al abrir la app): se muestra el resultado y se recarga el día.
        cola.aviso.filterNotNull().onEach { aviso ->
            cola.descartarAviso()
            _ui.update { it.conAviso(aviso) }
            cargar()
        }.launchIn(viewModelScope)
        cargar()
    }

    private fun pendientesPropios(): List<MarcajePendiente> = sesion.idUsuario?.let(cola::de).orEmpty()

    /** Carga o recarga el día (al entrar, al volver a la app y cada minuto). Antes, envía lo que haya en la cola. */
    fun cargar() {
        if (cargando) return
        cargando = true
        trabajoCarga = viewModelScope.launch {
            enviarCola()
            when (val r = api.hoy()) {
                is Resultado.Exito -> {
                    val local = ahoraMs()
                    val servidor = runCatching { Instant.parse(r.valor.ahora).toEpochMilliseconds() }.getOrNull()
                    _ui.update {
                        it.copy(
                            datos = r.valor,
                            errorCarga = null,
                            errorRecarga = null,
                            desfaseMs = servidor?.let { s -> s - local } ?: 0,
                            cargadoEnMs = local,
                        )
                    }
                }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    _ui.update {
                        when {
                            it.datos == null -> it.copy(errorCarga = mensajeDe(r.error))
                            // Solo una recarga que pidió la persona avisa del fallo; las automáticas son silenciosas.
                            it.recargando -> it.copy(errorRecarga = mensajeDe(r.error))
                            else -> it
                        }
                    }
                }
            }
            cargando = false
        }
    }

    /**
     * Jalar para recargar: regresa cuando termina la carga (SKIE la expone como `async`).
     * Si falla con datos en pantalla, deja [HoyUi.errorRecarga].
     */
    suspend fun recargar() {
        _ui.update { it.copy(recargando = true, errorRecarga = null) }
        cargar()
        trabajoCarga?.join()
        _ui.update { it.copy(recargando = false) }
    }

    fun reintentar() {
        _ui.update { it.copy(errorCarga = null) }
        cargar()
    }

    fun aceptarAvisoUbicacion() {
        if (_ui.value.aceptandoAviso) return
        _ui.update { it.conAviso(null).copy(aceptandoAviso = true) }
        viewModelScope.launch {
            when (val r = api.aceptarAvisoUbicacion()) {
                is Resultado.Exito -> _ui.update { s -> s.copy(aceptandoAviso = false, datos = s.datos?.copy(aceptoUbicacion = true)) }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    _ui.update { it.conAviso(TextoConTono(mensajeDe(r.error), Tono.ERROR)).copy(aceptandoAviso = false) }
                }
            }
            cargar()
        }
    }

    /**
     * Marca con el GPS (o con el QR leído). Si la ubicación del momento dice que está fuera de su zona,
     * primero deja [HoyUi.confirmarFuera] para que la pantalla pregunte (C1); con el QR no se pregunta,
     * porque el kiosco ya dice dónde está.
     */
    fun marcar(tipo: TipoMarcaje) {
        val s = _ui.value
        if (s.marcando != null) return
        val u = s.ubicacion
        val geocerca = u?.geocerca
        val distancia = u?.distancia
        if (s.qr == null && u != null && u.fueraDeZona && geocerca != null && distancia != null) {
            val nombre = geocerca.nombre ?: s.datos?.lugar?.nombre.orEmpty()
            _ui.update { it.copy(confirmarFuera = AvisoFueraDeZona(tipo, distancia, nombre, geocerca.radioMetros)) }
            return
        }
        marcarCon(tipo, s.qr)
    }

    /** «Marcar de todos modos»: marca aunque esté fuera de zona (el servidor lo guarda como fuera de zona). */
    fun confirmarMarcarFuera() {
        val a = _ui.value.confirmarFuera ?: return
        _ui.update { it.copy(confirmarFuera = null) }
        marcarCon(a.tipo, _ui.value.qr)
    }

    fun cancelarMarcarFuera() = _ui.update { it.copy(confirmarFuera = null) }

    private var seguimiento: Job? = null

    /** Cuántas pantallas siguen la ubicación: la composición puede tener dos a la vez un instante. */
    private var siguiendo = 0

    /**
     * Empieza a leer mi ubicación para el mapa de Hoy (C1), cada [CADA_MS] mientras la pantalla esté a la vista
     * (la plataforma la llama al reanudarse y la detiene con [dejarDeSeguirUbicacion] al pausarse).
     * Antes de cargar el día o de aceptar el aviso de ubicación no lee nada; el permiso no se pide aquí: sin él,
     * [ProveedorUbicacion] responde `SIN_PERMISO` y se vuelve a revisar en la siguiente vuelta (se concede al marcar).
     * Igual que la web, una lectura peor no reemplaza a una buena reciente (menos de 30 s).
     * Cada llamada se empareja con un [dejarDeSeguirUbicacion]; se detiene cuando ya nadie la sigue.
     */
    fun seguirUbicacion() {
        siguiendo++
        if (seguimiento?.isActive == true) return
        seguimiento = viewModelScope.launch {
            while (true) {
                val s = _ui.value
                if (s.datos?.aceptoUbicacion != true || s.marcando != null) {
                    delay(ESPERA_MS)
                    continue
                }
                val r = ubicacion.actual(OpcionesUbicacion.NORMAL)
                if (r is ResultadoUbicacion.Lista) guardarMiUbicacion(r.lectura)
                delay(CADA_MS)
            }
        }
    }

    fun dejarDeSeguirUbicacion() {
        siguiendo = (siguiendo - 1).coerceAtLeast(0)
        if (siguiendo > 0) return
        seguimiento?.cancel()
        seguimiento = null
    }

    private fun guardarMiUbicacion(l: LecturaUbicacion) {
        val ahora = ahoraMs()
        _ui.update { s ->
            val actual = s.miUbicacion
            val mejorOIgual = actual == null || (l.precision ?: Double.MAX_VALUE) <= (actual.precision ?: Double.MAX_VALUE) * 1.5
            if (mejorOIgual || ahora - s.miUbicacionMs > 30_000) s.copy(miUbicacion = l, miUbicacionMs = ahora) else s
        }
    }

    /** Texto leído por la cámara. Si solo hay una opción (o es la entrada) marca de una vez; si no, la persona elige. */
    fun alLeerQR(texto: String?) {
        val clave = claveDelQR(texto)
        if (clave == null) {
            _ui.update {
                it.conAviso(TextoConTono("Ese código no es de un kiosco de AvantCode Control. Apunta al QR que muestra la tableta de tu sucursal.", Tono.ERROR))
            }
            return
        }
        if (!avisoAceptado()) return
        usarClave(clave)
    }

    /** Toma el enlace del kiosco que abrió la app. Sin aceptar el aviso de ubicación se queda pendiente. */
    fun usarEnlace() {
        if (_ui.value.datos == null || !avisoAceptado()) return
        buzon.tomarQR()?.let(::usarClave)
    }

    /** Antes de aceptar el aviso de ubicación nada marca: la pantalla ya lo muestra y aquí se explica por qué. */
    private fun avisoAceptado(): Boolean {
        if (_ui.value.datos?.aceptoUbicacion != false) return true
        _ui.update { it.conAviso(TextoConTono(HOY_ACEPTA_AVISO_PRIMERO, Tono.NEUTRO)) }
        return false
    }

    fun cancelarQR() = _ui.update { it.conAviso(null).copy(qr = null) }

    fun descartarAviso() = _ui.update { it.conAviso(null) }

    /** Un error de la plataforma (lector de QR no disponible…). */
    fun mostrarError(mensaje: String) = _ui.update { it.conAviso(TextoConTono(mensaje, Tono.ERROR)) }

    /** La persona negó el permiso de ubicación: mensaje con acceso a los ajustes ([HoyUi.permisoNegado]). */
    fun permisoUbicacionNegado() = _ui.update { it.conAviso(TextoConTono(HOY_SIN_PERMISO_UBICACION, Tono.ERROR)).copy(permisoNegado = true) }

    private fun usarClave(clave: String) {
        val s = _ui.value.siguientes
        _ui.update { it.copy(qr = clave) }
        when {
            TipoMarcaje.ENTRADA in s -> marcarCon(TipoMarcaje.ENTRADA, clave)
            s.size == 1 -> marcarCon(s.single(), clave)
            s.isEmpty() -> _ui.update { it.conAviso(TextoConTono("Por hoy no tienes nada que registrar.", Tono.NEUTRO)).copy(qr = null) }
            else -> _ui.update { it.conAviso(TextoConTono("Código del kiosco leído: elige qué registrar.", Tono.NEUTRO)) }
        }
    }

    private fun marcarCon(tipo: TipoMarcaje, codigo: String?) {
        if (_ui.value.marcando != null) return
        _ui.update { it.conAviso(null).copy(marcando = tipo, paso = PasoMarcaje.UBICANDO) }
        viewModelScope.launch {
            val lectura = when (val u = ubicacion.actual(if (codigo != null) OpcionesUbicacion.RAPIDA else OpcionesUbicacion.NORMAL)) {
                is ResultadoUbicacion.Lista -> u.lectura
                is ResultadoUbicacion.Fallo -> {
                    terminar(TextoConTono(u.motivo.mensaje, Tono.ERROR), permisoNegado = u.motivo == FalloUbicacion.SIN_PERMISO)
                    return@launch
                }
            }
            // La lectura del marcaje también actualiza el mapa de Hoy.
            _ui.update { it.copy(paso = PasoMarcaje.GUARDANDO, miUbicacion = lectura, miUbicacionMs = ahoraMs()) }
            val idCliente = nuevoId()
            val hora = Instant.fromEpochMilliseconds(ahoraMs())
            // Con marcajes en la cola, primero van ellos (el servidor los acepta solo en orden).
            if (enviarCola() > 0) {
                if (codigo == null) {
                    encolar(tipo, lectura, idCliente, hora)
                } else {
                    _ui.update { it.copy(qr = null) }
                    terminar(TextoConTono(HOY_QR_SIN_CONEXION, Tono.ERROR))
                }
                return@launch
            }
            val cuerpo = CuerpoMarcar(
                tipo = tipo,
                latitud = lectura.latitud,
                longitud = lectura.longitud,
                precision = lectura.precision,
                horaDispositivo = hora.toString(),
                qr = codigo,
                idCliente = idCliente,
                ubicacionSimulada = if (lectura.simulada) true else null,
            )
            when (val r = api.marcar(cuerpo)) {
                is Resultado.Exito -> {
                    val tono = if (r.valor.ubicacion.fueraDeZona) Tono.AVISO else Tono.OK
                    _ui.update { s ->
                        s.copy(
                            qr = if (codigo != null) null else s.qr,
                            datos = s.datos?.copy(siguientes = r.valor.siguientes),
                            marcajesConfirmados = s.marcajesConfirmados + 1,
                        )
                    }
                    terminar(TextoConTono(r.valor.mensaje, tono))
                    cargar()
                }
                // Sin red: el de GPS se guarda para después (mismo id_cliente: si sí llegó, el servidor no lo duplica).
                is Resultado.Fallo if r.error == AppError.SinConexion && codigo == null -> encolar(tipo, lectura, idCliente, hora)
                is Resultado.Fallo if r.error == AppError.SinConexion -> {
                    _ui.update { it.copy(qr = null) }
                    terminar(TextoConTono(HOY_QR_SIN_CONEXION, Tono.ERROR))
                }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    val codigoError = (r.error as? AppError.Servidor)?.codigo
                    if (codigoError == "QR") _ui.update { it.copy(qr = null) }
                    terminar(TextoConTono(mensajeDe(r.error), Tono.ERROR))
                    if (codigoError in RECARGAN) cargar()
                }
            }
        }
    }

    /** Envía la cola de esta persona (si hay). Devuelve cuántos quedan sin enviar. */
    private suspend fun enviarCola(): Int {
        val id = sesion.idUsuario ?: return 0
        if (cola.de(id).isEmpty()) return 0
        return cola.enviar(id).quedan
    }

    private fun encolar(tipo: TipoMarcaje, lectura: LecturaUbicacion, idCliente: String, hora: Instant) {
        val id = sesion.idUsuario ?: return terminar(TextoConTono(mensajeDe(AppError.SinConexion), Tono.ERROR))
        val local = hora.toLocalDateTime(runCatching { TimeZone.of(_ui.value.datos?.zona ?: ZONA_EMPRESA) }.getOrDefault(TimeZone.of(ZONA_EMPRESA)))
        val horaLocal = "${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}"
        cola.agregar(
            MarcajePendiente(
                idCliente = idCliente,
                idUsuario = id,
                tipo = tipo,
                latitud = lectura.latitud,
                longitud = lectura.longitud,
                precision = lectura.precision,
                horaDispositivo = hora.toString(),
                horaLocal = horaLocal,
                fechaLocal = local.date.toString(),
                simulada = lectura.simulada,
            ),
        )
        terminar(TextoConTono(textoGuardadoSinConexion(tipo, horaLocal), Tono.AVISO))
        // El aviso «quedó guardado» ya explica la falta de señal: el error rojo de la recarga sobra.
        _ui.update { it.copy(errorRecarga = null) }
    }

    private fun terminar(aviso: TextoConTono, permisoNegado: Boolean = false) =
        _ui.update { it.conAviso(aviso).copy(marcando = null, paso = null, permisoNegado = permisoNegado) }

    private companion object {
        /** Cada cuánto se relee mi ubicación para el mapa de Hoy. */
        const val CADA_MS = 20_000L

        /** Mientras carga el día o falta aceptar el aviso, se revisa seguido para leer en cuanto se pueda. */
        const val ESPERA_MS = 1_000L

        /** Con estos códigos lo que muestra la pantalla ya no es cierto: se recarga el día. */
        val RECARGAN = setOf("ORDEN", "JORNADA_TERMINADA", "AVISO_UBICACION", "SIN_REGISTRO", "SOLO_KIOSCO", "SOLO_APP")
    }
}
