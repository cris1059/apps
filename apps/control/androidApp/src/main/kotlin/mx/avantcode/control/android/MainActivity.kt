package mx.avantcode.control.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import mx.avantcode.control.android.tema.TemaAC
import mx.avantcode.control.jornada.BuzonEnlaces
import org.koin.android.ext.android.inject

/** `FragmentActivity` (y no `ComponentActivity`) porque `BiometricPrompt` la necesita. */
class MainActivity : FragmentActivity() {
    private val enlaces: BuzonEnlaces by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Solo la primera vez: al rotar, el intent es el mismo y el QR ya se usó.
        if (savedInstanceState == null) recibir(intent)
        setContent { TemaAC { RaizControl() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        recibir(intent)
    }

    /** El QR del kiosco que abrió la app: lo toma la pestaña Hoy (tras el bloqueo y con sesión). */
    private fun recibir(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) enlaces.recibir(intent.dataString)
    }
}
