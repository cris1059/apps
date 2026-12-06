package mx.avantcode.control.sesion

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Mismos casos que `problemaContrasena()` en backend/utils/claves.js. */
class ReglasContrasenaTest {
    private fun p(c: String) = ReglasContrasena.problema(c, correo = "maria.lopez@empresa.mx", nombre = "Mariana López")

    @Test fun corta() = assertEquals("Usa al menos 8 caracteres.", p("abc123"))
    @Test fun larga() = assertEquals("Usa como máximo 128 caracteres.", p("a1".repeat(65)))
    @Test fun soloLetras() = assertEquals("Combina letras y números.", p("solamenteletras"))
    @Test fun soloNumeros() = assertEquals("Combina letras y números.", p("9876543210"))
    @Test fun conCorreo() = assertEquals("No uses tu correo en la contraseña.", p("xx.maria.lopez99"))
    @Test fun conNombre() = assertEquals("No uses tu nombre en la contraseña.", p("Mariana2026"))
    @Test fun obvia() = assertEquals("Esa contraseña es muy fácil de adivinar.", p("a12345678"))
    @Test fun valida() = assertNull(p("Tlacuache7Verde"))
    @Test fun acentosCuentanComoLetra() = assertNull(p("ñandú20262026"))
}
