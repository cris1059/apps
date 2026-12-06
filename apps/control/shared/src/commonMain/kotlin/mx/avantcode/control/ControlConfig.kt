package mx.avantcode.control

import mx.avantcode.core.common.Ambiente
import mx.avantcode.core.common.hostLocal

object ControlConfig {
    /** Puerto del backend de Control en la Mac (`npm run dev`). */
    private const val PUERTO_LOCAL = 5200

    fun urlBase(ambiente: Ambiente): String = when (ambiente) {
        Ambiente.LOCAL -> "http://$hostLocal:$PUERTO_LOCAL/api"
        Ambiente.PROD -> "https://control.avantcode.mx/api"
    }
}
