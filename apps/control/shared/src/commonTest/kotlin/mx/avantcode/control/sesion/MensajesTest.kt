package mx.avantcode.control.sesion

import mx.avantcode.core.common.AppError
import kotlin.test.Test
import kotlin.test.assertEquals

class MensajesTest {
    @Test
    fun pruebaTerminadaUsaTextoPropioYNoElDelServidor() {
        val e = AppError.Servidor(403, "PRUEBA_TERMINADA", "Tu prueba terminó. El dueño puede contratarlo desde Mi AvantCode (mi.avantcode.mx).")
        assertEquals(TEXTO_PRUEBA_TERMINADA, mensajeDe(e))
        assertEquals(
            "La prueba de AvantCode Control de tu empresa terminó. Para seguir usándolo, habla con quien administra tu empresa.",
            mensajeDe(e),
        )
    }

    @Test
    fun empresaSuspendidaUsaTextoPropio() {
        val e = AppError.Servidor(403, "EMPRESA_SUSPENDIDA", "Tu empresa está suspendida.")
        assertEquals(
            "El acceso de tu empresa a AvantCode Control está suspendido. Habla con quien administra tu empresa.",
            mensajeDe(e),
        )
    }

    @Test
    fun otroCodigoConservaElTextoDelServidor() {
        assertEquals("No tienes permiso.", mensajeDe(AppError.Servidor(403, "SIN_PERMISO", "No tienes permiso.")))
        assertEquals("Texto sin código.", mensajeDe(AppError.Servidor(403, null, "Texto sin código.")))
        assertEquals("Datos mal.", mensajeDe(AppError.NoAutorizado("DATOS_INCORRECTOS", "Datos mal.")))
    }

    @Test
    fun textoDelServidorDevuelveNuloSinMensajeNiCodigoPropio() {
        assertEquals(null, textoDelServidor("OTRO", null))
        assertEquals(TEXTO_PRUEBA_TERMINADA, textoDelServidor("PRUEBA_TERMINADA", null))
    }
}
