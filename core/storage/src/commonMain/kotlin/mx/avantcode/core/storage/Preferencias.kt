package mx.avantcode.core.storage

import com.russhwolf.settings.Settings

/**
 * Preferencias no sensibles (último ambiente, onboarding visto, etc.).
 * Los secretos van en `core:auth` → `AlmacenSeguro`, nunca aquí.
 */
class Preferencias(private val settings: Settings) {
    var onboardingVisto: Boolean
        get() = settings.getBoolean(ONBOARDING, false)
        set(v) = settings.putBoolean(ONBOARDING, v)

    /** Pedir huella / rostro al volver a abrir la app. */
    var biometriaActiva: Boolean
        get() = settings.getBoolean(BIOMETRIA, false)
        set(v) = settings.putBoolean(BIOMETRIA, v)

    fun leer(clave: String): String? = settings.getStringOrNull(clave)
    fun guardar(clave: String, valor: String) = settings.putString(clave, valor)
    fun borrar(clave: String) = settings.remove(clave)

    private companion object {
        const val ONBOARDING = "onboarding_visto"
        const val BIOMETRIA = "biometria_activa"
    }
}
