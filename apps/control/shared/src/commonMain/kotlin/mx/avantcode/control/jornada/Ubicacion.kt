package mx.avantcode.control.jornada

/** Una lectura del GPS: grados y precisión en metros. */
data class LecturaUbicacion(
    val latitud: Double,
    val longitud: Double,
    val precision: Double?,
    /** El sistema avisó que la lectura viene de una app de GPS falso (Android `isMock`, iOS `isSimulatedBySoftware`). */
    val simulada: Boolean = false,
)

/** Por qué no se pudo obtener la ubicación. */
enum class FalloUbicacion(val mensaje: String) {
    SIN_PERMISO("Para marcar, permite que AvantCode Control use tu ubicación."),
    APAGADA("Tu ubicación está apagada. Enciéndela en los ajustes del teléfono e intenta de nuevo."),
    TARDO("Tu ubicación tardó demasiado. Sal a un lugar con mejor señal e intenta de nuevo."),
}

sealed interface ResultadoUbicacion {
    data class Lista(val lectura: LecturaUbicacion) : ResultadoUbicacion
    data class Fallo(val motivo: FalloUbicacion) : ResultadoUbicacion
}

/**
 * La ubicación del momento, lo más exacta posible (lo implementa cada plataforma).
 * Igual que la web: escucha varias lecturas y se queda con la mejor; termina en cuanto una llega a
 * [objetivoMetros] o menos, si no [despuesDeLaPrimeraMs] después de la primera, y como máximo [maximoMs].
 * Pedir el permiso es cosa de la pantalla; aquí solo se informa [FalloUbicacion.SIN_PERMISO].
 */
fun interface ProveedorUbicacion {
    suspend fun actual(opciones: OpcionesUbicacion): ResultadoUbicacion
}

data class OpcionesUbicacion(
    val objetivoMetros: Double = 30.0,
    val despuesDeLaPrimeraMs: Long = 4_000,
    val maximoMs: Long = 12_000,
) {
    companion object {
        val NORMAL = OpcionesUbicacion()

        /** Con el QR del kiosco no hace falta que el GPS se afine: el kiosco ya dice dónde está. */
        val RAPIDA = OpcionesUbicacion(despuesDeLaPrimeraMs = 300, maximoMs = 8_000)
    }
}
