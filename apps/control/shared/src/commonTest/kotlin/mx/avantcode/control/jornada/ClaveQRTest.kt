package mx.avantcode.control.jornada

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ClaveQRTest {
    private val clave = "12.59012345.AbCdEfGh_jKlMn-p"

    @Test
    fun enlaceDelKiosco() = assertEquals(clave, claveDelQR("https://control.avantcode.mx/panel/marcar?k=$clave"))

    @Test
    fun enlaceConOtrosParametrosYCodificado() =
        assertEquals(clave, claveDelQR("https://control.avantcode.mx/panel/marcar?x=1&k=${clave.replace(".", "%2E")}#arriba"))

    @Test
    fun claveSolaConEspacios() = assertEquals(clave, claveDelQR("  $clave\n"))

    @Test
    fun rechazaLoQueNoEsDeUnKiosco() {
        assertNull(claveDelQR(null))
        assertNull(claveDelQR(""))
        assertNull(claveDelQR("https://ejemplo.com"))
        assertNull(claveDelQR("https://control.avantcode.mx/panel/marcar?k=hola"))
        assertNull(claveDelQR("12.59012345.corta"))
        assertNull(claveDelQR("WIFI:S:red;T:WPA;P:clave;;"))
    }

    @Test
    fun buzonGuardaSoloEnlacesDeKiosco() {
        val b = BuzonEnlaces()
        assertEquals(false, b.recibir("https://avantcode.mx"))
        assertNull(b.qr.value)
        assertEquals(true, b.recibir("https://control.avantcode.mx/panel/marcar?k=$clave"))
        assertEquals(clave, b.tomarQR())
        assertNull(b.qr.value)
    }
}
