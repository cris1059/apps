package mx.avantcode.control.avisos

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DestinoTest {
    private val panel = "https://control.avantcode.mx"

    @Test
    fun rutasDelPanel() {
        assertEquals(DestinoAviso.Registros, destinoDe("/panel/mis-registros", panel))
        assertEquals(DestinoAviso.Registros, destinoDe("/panel/mis-registros/?corregir=1", panel))
        assertEquals(DestinoAviso.Hoy, destinoDe("/panel/marcar", panel))
        assertEquals(DestinoAviso.Web("https://control.avantcode.mx/panel/solicitudes"), destinoDe("/panel/solicitudes", "$panel/"))
        assertNull(destinoDe(null, panel))
        assertNull(destinoDe("https://otro.sitio/x", panel))
    }
}
