package mx.avantcode.control.android.seguridad

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricPrompt.ERROR_CANCELED
import androidx.biometric.BiometricPrompt.ERROR_NEGATIVE_BUTTON
import androidx.biometric.BiometricPrompt.ERROR_USER_CANCELED
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/** Huella / rostro con respaldo del PIN del equipo. */
object Biometria {
    // Antes de Android 11, STRONG + DEVICE_CREDENTIAL no se puede combinar.
    private val autenticadores =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) BIOMETRIC_STRONG or DEVICE_CREDENTIAL else BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    fun disponible(contexto: Context): Boolean =
        BiometricManager.from(contexto).canAuthenticate(autenticadores) == BiometricManager.BIOMETRIC_SUCCESS

    /** Cancelar el diálogo no es un error: no se avisa nada. */
    private fun esCancelacion(codigo: Int) = codigo == ERROR_USER_CANCELED || codigo == ERROR_NEGATIVE_BUTTON || codigo == ERROR_CANCELED

    fun pedir(actividad: FragmentActivity, titulo: String, alExito: () -> Unit, alFallo: (String) -> Unit = {}) {
        val prompt = BiometricPrompt(
            actividad,
            ContextCompat.getMainExecutor(actividad),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = alExito()
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (!esCancelacion(errorCode)) alFallo(errString.toString())
                }
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(titulo)
                .setAllowedAuthenticators(autenticadores)
                .build(),
        )
    }
}
