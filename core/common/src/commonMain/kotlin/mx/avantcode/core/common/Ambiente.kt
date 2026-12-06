package mx.avantcode.core.common

/** Ambiente al que apunta la app. Android lo elige por flavor; iOS, por scheme de Xcode. */
enum class Ambiente {
    LOCAL,
    PROD;

    companion object {
        fun desde(nombre: String): Ambiente = entries.firstOrNull { it.name.equals(nombre, ignoreCase = true) } ?: PROD
    }
}

/**
 * Host del backend local visto desde el equipo de pruebas: siempre `localhost`.
 * - Simulador iOS: comparte la red de la Mac.
 * - Android (emulador o teléfono por USB): `scripts/backend-local.sh` hace `adb reverse` de los puertos.
 *   No se usa `10.0.2.2` porque desde la API 37 es «red local» y exige el permiso ACCESS_LOCAL_NETWORK.
 */
const val hostLocal: String = "localhost"
