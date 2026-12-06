package mx.avantcode.core.auth

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

/**
 * Keychain (`kSecClassGenericPassword`), accesible después del primer desbloqueo y solo en este equipo
 * (no viaja en respaldos de iCloud).
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class AlmacenSeguroIos(private val servicio: String) : AlmacenSeguro {

    override fun leer(clave: String): String? = memScoped {
        val resultado = alloc<CFTypeRefVar>()
        val estado = conConsulta(clave) { q ->
            CFDictionaryAddValue(q, kSecReturnData, kCFBooleanTrue)
            CFDictionaryAddValue(q, kSecMatchLimit, kSecMatchLimitOne)
            SecItemCopyMatching(q, resultado.ptr)
        }
        if (estado != errSecSuccess) return null
        val datos = CFBridgingRelease(resultado.value) as? NSData ?: return null
        NSString.create(data = datos, encoding = NSUTF8StringEncoding)?.toString()
    }

    override fun guardar(clave: String, valor: String) {
        borrar(clave)
        @Suppress("CAST_NEVER_SUCCEEDS")
        val datos = (valor as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return
        val datosCF = CFBridgingRetain(datos)
        try {
            conConsulta(clave) { q ->
                CFDictionaryAddValue(q, kSecValueData, datosCF)
                CFDictionaryAddValue(q, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
                SecItemAdd(q, null)
            }
        } finally {
            CFRelease(datosCF)
        }
    }

    override fun borrar(clave: String) {
        conConsulta(clave) { q -> SecItemDelete(q) }
    }

    /** Arma la consulta base (clase + servicio + cuenta), deja que [bloque] la complete y libera todo. */
    private inline fun <T> conConsulta(clave: String, bloque: (CFMutableDictionaryRef?) -> T): T {
        val q = CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        val servicioCF: CFTypeRef? = CFBridgingRetain(servicio)
        val claveCF: CFTypeRef? = CFBridgingRetain(clave)
        try {
            CFDictionaryAddValue(q, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(q, kSecAttrService, servicioCF)
            CFDictionaryAddValue(q, kSecAttrAccount, claveCF)
            return bloque(q)
        } finally {
            CFRelease(servicioCF)
            CFRelease(claveCF)
            CFRelease(q)
        }
    }
}
