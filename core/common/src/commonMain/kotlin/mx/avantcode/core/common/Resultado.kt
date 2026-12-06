package mx.avantcode.core.common

/**
 * Resultado de cualquier operación que puede fallar (red, disco, reglas).
 * Se prefiere sobre excepciones para que Swift (vía SKIE) lo reciba como `enum` y haga `switch` exhaustivo.
 */
sealed interface Resultado<out T> {
    data class Exito<T>(val valor: T) : Resultado<T>
    data class Fallo(val error: AppError) : Resultado<Nothing>
}

inline fun <T, R> Resultado<T>.map(transform: (T) -> R): Resultado<R> = when (this) {
    is Resultado.Exito -> Resultado.Exito(transform(valor))
    is Resultado.Fallo -> this
}

inline fun <T> Resultado<T>.onExito(accion: (T) -> Unit): Resultado<T> = also { if (it is Resultado.Exito) accion(it.valor) }
inline fun <T> Resultado<T>.onFallo(accion: (AppError) -> Unit): Resultado<T> = also { if (it is Resultado.Fallo) accion(it.error) }

fun <T> Resultado<T>.valorOrNull(): T? = (this as? Resultado.Exito)?.valor
