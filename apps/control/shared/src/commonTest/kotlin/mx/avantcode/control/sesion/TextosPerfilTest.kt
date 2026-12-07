package mx.avantcode.control.sesion

import kotlin.test.Test
import kotlin.test.assertEquals

class TextosPerfilTest {
    @Test
    fun nombresDeRolComoEnLaWeb() {
        assertEquals("Dueño", nombreRol("dueno"))
        assertEquals("Administrador", nombreRol("administrador"))
        assertEquals("Recursos Humanos", nombreRol("rh"))
        assertEquals("Supervisor", nombreRol("supervisor"))
        assertEquals("Empleado", nombreRol("empleado"))
        assertEquals("otro", nombreRol("otro"))
    }

    @Test
    fun textoDePinListoConYSinNumeroDeEmpleado() {
        assertEquals("Listo. Tu PIN nuevo ya funciona en el kiosco.", textoPinListo(""))
        assertEquals("Listo. En el kiosco escribe tu número de empleado (E-104) y tu PIN nuevo.", textoPinListo("E-104"))
    }

    @Test
    fun saludoUsaSoloElPrimerNombre() {
        assertEquals("Hola, Ana", saludoBloqueo("Ana María Pérez"))
    }
}
