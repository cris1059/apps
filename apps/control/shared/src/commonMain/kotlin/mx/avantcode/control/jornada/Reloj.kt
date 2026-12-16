package mx.avantcode.control.jornada

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import mx.avantcode.core.storage.Preferencias
import kotlin.math.roundToInt

/*
  Reloj de Hoy (SP-06B, D8 y D10): siete estilos a elegir en Perfil y la barra con el avance de la jornada.
  Aquí va lo que se calcula y lo que se lee (igual en las dos plataformas); cada una lo dibuja.
*/

const val PERFIL_SECCION_APARIENCIA = "Apariencia"
const val ETIQUETA_ESTILO_RELOJ = "Estilo del reloj"
const val AYUDA_ESTILO_RELOJ = "Cómo se ve la hora en Hoy."
const val ETIQUETA_BARRA_JORNADA = "Barra de jornada"
const val AYUDA_BARRA_JORNADA = "Muestra en Hoy cuánto llevas de tu turno."

/** Estilo del reloj de Hoy. [clave] es lo que se guarda en el equipo. */
enum class EstiloReloj(val clave: String, val nombre: String, val descripcion: String) {
    CARATULA("caratula", "Carátula gris", "Dígitos blancos de 7 segmentos sobre una carátula gris."),
    MATRIZ("matriz", "Matriz lima", "Puntos lima encendidos sobre negro."),
    FLIP("flip", "Flip", "Tarjetas que caen al cambiar el minuto."),
    TINTA("tinta", "Tinta", "Papel gris claro, horas en negrita y minutos ligeros."),
    CONTRASTE("contraste", "Contraste", "Horas en negrita y minutos ligeros."),
    ANILLO("anillo", "Anillo de segundos", "Un anillo que avanza con los segundos."),
    RODILLO("rodillo", "Rodillo", "Los números se deslizan al cambiar el minuto."),
    ;

    companion object {
        /** El de omisión (D10). Una clave guardada antes (por ejemplo «contraste») se respeta. */
        val POR_OMISION = CARATULA
        fun deClave(clave: String?): EstiloReloj = entries.firstOrNull { it.clave == clave } ?: POR_OMISION
    }
}

/** Lo que eligió la persona para el reloj de Hoy. */
data class PreferenciaReloj(val estilo: EstiloReloj = EstiloReloj.POR_OMISION, val barra: Boolean = true)

/** Leyenda del estilo Tinta, debajo de la regla. */
const val RELOJ_TINTA_LEYENDA = "HORA DE LA SUCURSAL"

/*
  Mapas de los dígitos (D10): datos puros para que Android e iOS dibujen exactamente lo mismo.
  7 segmentos: a arriba, b arriba a la derecha, c abajo a la derecha, d abajo, e abajo a la izquierda,
  f arriba a la izquierda, g en medio. Un espacio (hora de una cifra con 12 h) no enciende ninguno.
*/
const val SEGMENTOS = "abcdefg"

/** Segmentos encendidos de [c] («8» → «abcdefg»). Cualquier otra cosa → «» (todos apagados). */
fun segmentosDe(c: Char): String = when (c) {
    '0' -> "abcdef"
    '1' -> "bc"
    '2' -> "abged"
    '3' -> "abgcd"
    '4' -> "fgbc"
    '5' -> "afgcd"
    '6' -> "afgedc"
    '7' -> "abc"
    '8' -> "abcdefg"
    '9' -> "abcdfg"
    else -> ""
}

/** Matriz de puntos de cada dígito: 7 filas de 5 columnas, «1» encendido. */
const val MATRIZ_COLUMNAS = 5
const val MATRIZ_FILAS = 7

private val PUNTOS = mapOf(
    '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    '2' to listOf("01110", "10001", "00001", "00010", "00100", "01000", "11111"),
    '3' to listOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
    '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    '6' to listOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
    '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    '9' to listOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
)
private val PUNTOS_APAGADOS = List(MATRIZ_FILAS) { "0".repeat(MATRIZ_COLUMNAS) }

/** Puntos de [c] (7 cadenas de 5 «0»/«1»). Cualquier otra cosa → todos apagados. */
fun puntosDe(c: Char): List<String> = PUNTOS[c] ?: PUNTOS_APAGADOS

/** ¿Está encendido el punto ([fila], [columna]) de [c]? (Para iOS, que no recorre listas de Kotlin con comodidad.) */
fun puntoEncendido(c: Char, fila: Int, columna: Int): Boolean = puntosDe(c).getOrNull(fila)?.getOrNull(columna) == '1'

/** ¿Está encendido el [segmento] («a»…«g») de [c]? */
fun segmentoEncendido(c: Char, segmento: Char): Boolean = segmento in segmentosDe(c)

/**
 * Ajustes del reloj guardados en el equipo (no son de la cuenta). Una sola instancia para la app: Perfil los cambia
 * y Hoy los ve al instante. Sin [preferencias] (pruebas) solo viven en memoria.
 */
class AjustesReloj(private val preferencias: Preferencias? = null) {
    private val _estado = MutableStateFlow(
        PreferenciaReloj(
            estilo = EstiloReloj.deClave(preferencias?.leer(CLAVE_ESTILO)),
            barra = preferencias?.leer(CLAVE_BARRA) != "no",
        ),
    )
    val estado: StateFlow<PreferenciaReloj> = _estado.asStateFlow()

    fun cambiarEstilo(estilo: EstiloReloj) {
        preferencias?.guardar(CLAVE_ESTILO, estilo.clave)
        _estado.value = _estado.value.copy(estilo = estilo)
    }

    fun cambiarBarra(visible: Boolean) {
        preferencias?.guardar(CLAVE_BARRA, if (visible) "si" else "no")
        _estado.value = _estado.value.copy(barra = visible)
    }

    private companion object {
        const val CLAVE_ESTILO = "reloj_estilo"
        const val CLAVE_BARRA = "reloj_barra_jornada"
    }
}

/** La hora partida para dibujarla: «09», «41» y, solo con 12 h, «a. m.» / «p. m.». [segundos] siempre en dos cifras. */
data class PartesHora(val horas: String, val minutos: String, val segundos: String, val sufijo: String?) {
    /** Lo que lee VoiceOver / TalkBack, una sola vez (no cada minuto): «Hora: 9:41 a. m.». */
    val accesible: String get() = "Hora: ${horas.trimStart('0').ifEmpty { "0" }}:$minutos${sufijo?.let { " $it" } ?: ""}"

    /**
     * Las cuatro cifras de los relojes de dígitos (Carátula, Matriz, Flip): «0941», o « 941» con 12 h y una hora de
     * una cifra (el espacio deja ese dígito apagado, como un reloj de verdad).
     */
    val digitos: String get() = horas.takeLast(2).padStart(2, ' ') + minutos
}

/**
 * «HH:mm:ss» del servidor → partes en el formato del sistema. Con 24 h las horas van en dos cifras («09»);
 * con 12 h, sin cero a la izquierda («9») y con sufijo. Si no tiene la forma esperada, devuelve null.
 */
fun partesHora(hhmmss: String, de24: Boolean): PartesHora? {
    val p = hhmmss.split(':')
    val h = p.getOrNull(0)?.toIntOrNull()?.takeIf { it in 0..23 } ?: return null
    val m = p.getOrNull(1)?.takeIf { it.length == 2 && it.all(Char::isDigit) } ?: return null
    val s = p.getOrNull(2)?.takeIf { it.length == 2 && it.all(Char::isDigit) } ?: "00"
    if (de24) return PartesHora(h.toString().padStart(2, '0'), m, s, null)
    val h12 = if (h % 12 == 0) 12 else h % 12
    return PartesHora(h12.toString(), m, s, if (h < 12) "a. m." else "p. m.")
}

/** Avance de la jornada frente al turno: [fraccion] va de 0 a 1 (para dibujar); [texto] dice la verdad aunque pase del turno. */
data class ProgresoJornada(val fraccion: Float, val texto: String, val accesible: String)

/**
 * Barra de jornada: lo trabajado hoy ([segundosTrabajados]) frente a la duración del turno (salida − entrada; si la
 * salida es antes, cruza la medianoche). Null si no registra jornada, no tiene turno, hoy no le toca o el turno no se
 * entiende. «3 h 20 min de 9 h» · «41 % de la jornada».
 */
fun progresoJornada(turno: Turno?, registraJornada: Boolean, segundosTrabajados: Long): ProgresoJornada? {
    if (!registraJornada || turno == null || !turno.hoy) return null
    val entrada = minutosDelDia(turno.entrada) ?: return null
    val salida = minutosDelDia(turno.salida) ?: return null
    val duracionTurno = (salida - entrada).let { if (it <= 0) it + 24 * 60 else it }
    val trabajados = (segundosTrabajados.coerceAtLeast(0) / 60).toInt()
    val real = trabajados.toFloat() / duracionTurno
    val porcentaje = (real * 100).roundToInt()
    return ProgresoJornada(
        fraccion = real.coerceIn(0f, 1f),
        texto = "${duracion(trabajados)} de ${duracion(duracionTurno)}",
        accesible = "$porcentaje % de la jornada: ${duracion(trabajados)} de ${duracion(duracionTurno)}",
    )
}

/** «09:00» o «09:00:00» → 540. */
private fun minutosDelDia(hora: String): Int? {
    val p = hora.split(':')
    val h = p.getOrNull(0)?.toIntOrNull()?.takeIf { it in 0..23 } ?: return null
    val m = p.getOrNull(1)?.toIntOrNull()?.takeIf { it in 0..59 } ?: return null
    return h * 60 + m
}
