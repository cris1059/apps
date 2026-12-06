package mx.avantcode.core.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Cifra cada valor con una llave AES-256-GCM que vive en el Android Keystore (no se puede extraer)
 * y guarda el resultado en SharedPreferences como `iv:cifrado` en Base64.
 * Si la llave se invalida (p. ej. al restaurar en otro equipo), el valor se descarta y la persona vuelve a entrar.
 */
class AlmacenSeguroAndroid(contexto: Context, archivo: String = "avantcode_seguro") : AlmacenSeguro {
    private val prefs = contexto.applicationContext.getSharedPreferences(archivo, Context.MODE_PRIVATE)
    private val alias = "avantcode.$archivo"

    @Synchronized
    override fun leer(clave: String): String? {
        val guardado = prefs.getString(clave, null) ?: return null
        return runCatching {
            val (iv, cifrado) = guardado.split(':').map { Base64.decode(it, Base64.NO_WRAP) }
            val cipher = Cipher.getInstance(TRANSFORMACION)
            cipher.init(Cipher.DECRYPT_MODE, llave(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cifrado), Charsets.UTF_8)
        }.getOrElse {
            borrar(clave)
            null
        }
    }

    @Synchronized
    override fun guardar(clave: String, valor: String) {
        val cipher = Cipher.getInstance(TRANSFORMACION)
        cipher.init(Cipher.ENCRYPT_MODE, llave())
        val cifrado = cipher.doFinal(valor.toByteArray(Charsets.UTF_8))
        val texto = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(cifrado, Base64.NO_WRAP)
        prefs.edit().putString(clave, texto).apply()
    }

    @Synchronized
    override fun borrar(clave: String) {
        prefs.edit().remove(clave).apply()
    }

    private fun llave(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply { init(spec) }.generateKey()
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMACION = "AES/GCM/NoPadding"
    }
}
