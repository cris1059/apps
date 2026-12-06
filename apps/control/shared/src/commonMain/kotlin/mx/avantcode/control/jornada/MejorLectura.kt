package mx.avantcode.control.jornada

import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.withTimeoutOrNull

/**
 * La lógica de «la mejor lectura» de la web, común a Android e iOS: recibe lecturas de [lecturas]
 * y se queda con la de mejor precisión. Termina en cuanto una llega a [OpcionesUbicacion.objetivoMetros],
 * si no [OpcionesUbicacion.despuesDeLaPrimeraMs] después de la primera, y como máximo [OpcionesUbicacion.maximoMs].
 */
internal suspend fun mejorLectura(lecturas: ReceiveChannel<LecturaUbicacion>, op: OpcionesUbicacion): LecturaUbicacion? {
    var mejor: LecturaUbicacion? = null
    fun buena(l: LecturaUbicacion) = (l.precision ?: Double.MAX_VALUE) <= op.objetivoMetros
    fun mejorQue(l: LecturaUbicacion, m: LecturaUbicacion?) = m == null || (l.precision ?: Double.MAX_VALUE) < (m.precision ?: Double.MAX_VALUE)
    withTimeoutOrNull(op.maximoMs) {
        val primera = lecturas.receive()
        mejor = primera
        if (buena(primera)) return@withTimeoutOrNull
        withTimeoutOrNull(op.despuesDeLaPrimeraMs) {
            for (l in lecturas) {
                if (mejorQue(l, mejor)) mejor = l
                if (buena(l)) break
            }
        }
    }
    return mejor
}
