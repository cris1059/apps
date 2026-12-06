package mx.avantcode.core.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ResultadoTest {
    @Test
    fun mapTransformaSoloElExito() {
        assertEquals(Resultado.Exito(4), Resultado.Exito(2).map { it * 2 })
        val fallo: Resultado<Int> = Resultado.Fallo(AppError.SinConexion)
        assertEquals(fallo, fallo.map { it * 2 })
        assertNull(fallo.valorOrNull())
    }

    @Test
    fun ambienteDesconocidoCaeEnProd() {
        assertEquals(Ambiente.LOCAL, Ambiente.desde("local"))
        assertEquals(Ambiente.PROD, Ambiente.desde("staging"))
    }
}
