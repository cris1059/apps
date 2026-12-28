package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import mx.avantcode.control.equipo.APROBAR_TEXTO
import mx.avantcode.control.equipo.APROBAR_TITULO
import mx.avantcode.control.equipo.BOTON_APROBAR
import mx.avantcode.control.equipo.BOTON_RECHAZAR
import mx.avantcode.control.equipo.BOTON_VALIDAR
import mx.avantcode.control.equipo.COMENTARIO_EJEMPLO
import mx.avantcode.control.equipo.COMENTARIO_OPCIONAL
import mx.avantcode.control.equipo.Decision
import mx.avantcode.control.equipo.EquipoApi
import mx.avantcode.control.equipo.MOTIVO_EJEMPLO
import mx.avantcode.control.equipo.MOTIVO_OPCIONAL
import mx.avantcode.control.equipo.RECHAZAR_CORRECCION_TEXTO
import mx.avantcode.control.equipo.RECHAZAR_CORRECCION_TITULO
import mx.avantcode.control.equipo.RECHAZAR_REGISTRO_TEXTO
import mx.avantcode.control.equipo.RECHAZAR_REGISTRO_TITULO
import mx.avantcode.control.equipo.VALIDAR_TEXTO
import mx.avantcode.control.equipo.VALIDAR_TITULO
import mx.avantcode.control.equipo.insigniaPendientes
import mx.avantcode.control.equipo.textoPideCorreccion
import mx.avantcode.control.equipo.textoResuelto
import mx.avantcode.control.equipo.tituloRevision
import mx.avantcode.control.jornada.Correccion
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.ZONA_EMPRESA
import mx.avantcode.control.sesion.EstadoControl
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.sesion.mensajeDe
import mx.avantcode.core.common.AppError
import mx.avantcode.core.common.Resultado
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Validar / rechazar un registro sin conexión, o aprobar / rechazar una corrección.
 * Validar y aprobar se confirman con un diálogo; rechazar abre una hoja con el motivo o comentario (opcional).
 */
data class ConfirmacionDecision(
    val id: Int,
    val esCorreccion: Boolean,
    val decision: Decision,
    val persona: String?,
    val titulo: String,
    val texto: String,
    /** El registro del que se trata: «Salida · dom 13 dic, 18:05» o «Pide registrar entrada el…». */
    val registro: String,
    val boton: String,
    /** Rechazar pide motivo (registro) o comentario (corrección); los dos son opcionales. */
    val pideTexto: Boolean,
    val etiquetaTexto: String? = null,
    val ejemploTexto: String? = null,
    val textoLibre: String = "",
    val enviando: Boolean = false,
    val error: String? = null,
)

data class PorResolverUi(
    /** Registros «en revisión» de los últimos 62 días (lo que acepta el servidor), del más reciente al más antiguo. */
    val revisiones: List<Marcaje>? = null,
    /** Correcciones pendientes, de la más antigua a la más nueva (como las ordena el servidor). */
    val correcciones: List<Correccion>? = null,
    val errorCarga: String? = null,
    val errorRecarga: String? = null,
    val recargando: Boolean = false,
    val confirmacion: ConfirmacionDecision? = null,
    val aviso: TextoConTono? = null,
) {
    val cargando: Boolean get() = (revisiones == null || correcciones == null) && errorCarga == null
    val total: Int get() = (revisiones?.size ?: 0) + (correcciones?.size ?: 0)
    val vacio: Boolean get() = revisiones?.isEmpty() == true && correcciones?.isEmpty() == true
    val insignia: String? get() = insigniaPendientes(total)
}

/**
 * «Por resolver» de la pestaña Equipo (D7: F1 + F2): registros sin conexión en revisión y correcciones pendientes.
 * Lo propio no se resuelve (salvo el dueño): se muestra con la nota «lo revisa otra persona».
 */
@OptIn(ExperimentalTime::class)
class PorResolverViewModel internal constructor(
    private val api: EquipoApi,
    private val sesion: SesionControl,
    private val hoy: () -> LocalDate = { Clock.System.todayIn(TimeZone.of(ZONA_EMPRESA)) },
) : ViewModel() {
    private val _ui = MutableStateFlow(PorResolverUi())
    val ui: StateFlow<PorResolverUi> = _ui.asStateFlow()

    private var carga: Job? = null

    init {
        cargar()
    }

    fun cargar() {
        lanzarCarga()
    }

    /** Para jalar para recargar: regresa cuando termina. */
    suspend fun recargar() {
        lanzarCarga().join()
    }

    fun reintentar() {
        _ui.update { it.copy(errorCarga = null, errorRecarga = null) }
        cargar()
    }

    private fun lanzarCarga(): Job {
        carga?.takeIf { it.isActive }?.let { return it }
        _ui.update { it.copy(recargando = true) }
        val trabajo = viewModelScope.launch {
            try {
                val hasta = hoy()
                // El servidor acepta hasta 62 días: es la ventana más amplia que se puede pedir sin un endpoint nuevo.
                val desde = hasta.minus(DatePeriod(days = DIAS_REVISION))
                val r = async { api.enRevision(desde.toString(), hasta.toString()) }
                val c = async { api.correccionesPendientes() }
                val revisiones = r.await()
                val correcciones = c.await()
                val fallo = (revisiones as? Resultado.Fallo)?.error ?: (correcciones as? Resultado.Fallo)?.error
                if (fallo != null) {
                    sesion.manejarVencida(fallo)
                    val texto = mensajeDe(fallo)
                    _ui.update { if (it.revisiones == null || it.correcciones == null) it.copy(errorCarga = texto) else it.copy(errorRecarga = texto) }
                } else {
                    _ui.update {
                        it.copy(
                            revisiones = (revisiones as Resultado.Exito).valor.filter { m -> m.estado == ESTADO_REVISION },
                            correcciones = (correcciones as Resultado.Exito).valor,
                            errorCarga = null,
                            errorRecarga = null,
                        )
                    }
                }
            } finally {
                _ui.update { it.copy(recargando = false) }
            }
        }
        carga = trabajo
        return trabajo
    }

    private val yo get() = (sesion.estado.value as? EstadoControl.Activa)?.perfil?.usuario

    /** `false` si es suyo y no es el dueño: lo resuelve otra persona (el servidor responde `PROPIA`). */
    fun puedeResolver(m: Marcaje): Boolean = yo?.puedeResolverDe(m.idUsuario) ?: false

    fun puedeResolverCorreccion(c: Correccion): Boolean = yo?.puedeResolverDe(c.persona?.id) ?: false

    /** [de24]: formato de hora del sistema, para que la confirmación diga la hora igual que la tarjeta. */
    fun pedirRevision(m: Marcaje, decision: Decision, de24: Boolean = true) {
        if (!puedeResolver(m) || _ui.value.confirmacion?.enviando == true) return
        val rechazar = decision == Decision.RECHAZAR
        _ui.update {
            it.copy(
                aviso = null,
                confirmacion = ConfirmacionDecision(
                    id = m.id,
                    esCorreccion = false,
                    decision = if (rechazar) Decision.RECHAZAR else Decision.VALIDAR,
                    persona = m.persona,
                    titulo = if (rechazar) RECHAZAR_REGISTRO_TITULO else VALIDAR_TITULO,
                    texto = if (rechazar) RECHAZAR_REGISTRO_TEXTO else VALIDAR_TEXTO,
                    registro = listOfNotNull(m.persona, tituloRevision(m, de24)).joinToString(" · "),
                    boton = if (rechazar) BOTON_RECHAZAR else BOTON_VALIDAR,
                    pideTexto = rechazar,
                    etiquetaTexto = if (rechazar) MOTIVO_OPCIONAL else null,
                    ejemploTexto = if (rechazar) MOTIVO_EJEMPLO else null,
                ),
            )
        }
    }

    fun pedirCorreccion(c: Correccion, decision: Decision, de24: Boolean = true) {
        if (!puedeResolverCorreccion(c) || _ui.value.confirmacion?.enviando == true) return
        val rechazar = decision == Decision.RECHAZAR
        _ui.update {
            it.copy(
                aviso = null,
                confirmacion = ConfirmacionDecision(
                    id = c.id,
                    esCorreccion = true,
                    decision = if (rechazar) Decision.RECHAZAR else Decision.APROBAR,
                    persona = c.persona?.nombre,
                    titulo = if (rechazar) RECHAZAR_CORRECCION_TITULO else APROBAR_TITULO,
                    texto = if (rechazar) RECHAZAR_CORRECCION_TEXTO else APROBAR_TEXTO,
                    registro = listOfNotNull(c.persona?.nombre, textoPideCorreccion(c, de24)).joinToString(" · "),
                    boton = if (rechazar) BOTON_RECHAZAR else BOTON_APROBAR,
                    pideTexto = rechazar,
                    etiquetaTexto = if (rechazar) COMENTARIO_OPCIONAL else null,
                    ejemploTexto = if (rechazar) COMENTARIO_EJEMPLO else null,
                ),
            )
        }
    }

    /** Guarda el texto crudo; se recorta solo al enviar. */
    fun cambiarTexto(texto: String) {
        _ui.update { s -> s.confirmacion?.let { s.copy(confirmacion = it.copy(textoLibre = texto.take(MAX_TEXTO), error = null)) } ?: s }
    }

    fun cancelar() {
        if (_ui.value.confirmacion?.enviando == true) return
        _ui.update { it.copy(confirmacion = null) }
    }

    fun descartarAviso() {
        _ui.update { it.copy(aviso = null) }
    }

    fun confirmar() {
        val c = _ui.value.confirmacion ?: return
        if (c.enviando) return
        _ui.update { it.copy(confirmacion = c.copy(enviando = true, error = null)) }
        viewModelScope.launch {
            val texto = c.textoLibre.trim().ifEmpty { null }
            val r = if (c.esCorreccion) api.resolver(c.id, c.decision, texto) else api.revisar(c.id, c.decision, texto)
            when (r) {
                is Resultado.Exito -> _ui.update {
                    quitar(it, c).copy(confirmacion = null, aviso = TextoConTono(textoResuelto(c.decision, c.esCorreccion, c.persona), Tono.OK))
                }
                is Resultado.Fallo -> {
                    sesion.manejarVencida(r.error)
                    val mensaje = mensajeDe(r.error)
                    if (yaNoAplica(r.error)) {
                        // Otra persona lo resolvió antes (o ya no existe): se quita de la lista y se recarga.
                        _ui.update { quitar(it, c).copy(confirmacion = null, aviso = TextoConTono(mensaje, Tono.AVISO)) }
                        cargar()
                    } else {
                        _ui.update { s -> s.copy(confirmacion = s.confirmacion?.copy(enviando = false, error = mensaje)) }
                    }
                }
            }
        }
    }

    private fun quitar(s: PorResolverUi, c: ConfirmacionDecision): PorResolverUi =
        if (c.esCorreccion) s.copy(correcciones = s.correcciones?.filterNot { it.id == c.id })
        else s.copy(revisiones = s.revisiones?.filterNot { it.id == c.id })

    private fun yaNoAplica(e: AppError) = e is AppError.Servidor && e.codigo in CODIGOS_YA_RESUELTO

    private companion object {
        const val DIAS_REVISION = 62
        const val ESTADO_REVISION = "revision"
        const val MAX_TEXTO = 255
        val CODIGOS_YA_RESUELTO = setOf("NO_EN_REVISION", "RESUELTA", "NO_EXISTE")
    }
}
