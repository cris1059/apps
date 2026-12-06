package mx.avantcode.control.jornada

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Enlaces que abren la app desde fuera: hoy, el QR del kiosco escaneado con la cámara normal
 * (`https://control.avantcode.mx/panel/marcar?k=…`). La plataforma deja aquí el enlace y la pantalla
 * Hoy lo toma cuando está lista (con sesión y la jornada cargada).
 */
class BuzonEnlaces {
    private val _qr = MutableStateFlow<String?>(null)
    val qr: StateFlow<String?> = _qr.asStateFlow()

    /** Devuelve true si el enlace era de un kiosco. */
    fun recibir(enlace: String?): Boolean {
        val clave = claveDelQR(enlace) ?: return false
        _qr.value = clave
        return true
    }

    fun tomarQR(): String? = _qr.value.also { _qr.value = null }
}
