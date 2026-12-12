package mx.avantcode.control.android

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import mx.avantcode.control.android.tema.TemaAC
import mx.avantcode.control.jornada.BuzonEnlaces
import org.koin.android.ext.android.inject

/** `FragmentActivity` (y no `ComponentActivity`) porque `BiometricPrompt` la necesita. */
class MainActivity : FragmentActivity() {
    private val enlaces: BuzonEnlaces by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Solo tema claro en la beta (decisión P11): las barras no siguen el modo oscuro del sistema.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // Privacidad: la vista de apps recientes y las capturas no muestran datos de la persona.
        // En las compilaciones de depuración se omite para poder verificar con capturas (mobile-mcp, adb).
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        }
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
