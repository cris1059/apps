package mx.avantcode.academy

import mx.avantcode.core.common.Ambiente
import mx.avantcode.core.common.hostLocal

object AcademyConfig {
    /** Puerto del backend de Academy en la Mac (`npm run dev`). */
    private const val PUERTO_LOCAL = 5100

    fun urlBase(ambiente: Ambiente): String = when (ambiente) {
        Ambiente.LOCAL -> "http://$hostLocal:$PUERTO_LOCAL/api"
        Ambiente.PROD -> "https://api-academy.avantcode.mx/api"
    }
}
