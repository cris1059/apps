package mx.avantcode.core.storage

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PreferenciasTest {
    @Test
    fun guardaYLee() {
        val p = Preferencias(MapSettings())
        assertFalse(p.onboardingVisto)
        p.onboardingVisto = true
        assertTrue(p.onboardingVisto)
        p.guardar("x", "1"); assertEquals("1", p.leer("x"))
        p.borrar("x"); assertNull(p.leer("x"))
    }
}
