import java.util.Properties

plugins {
    alias(libs.plugins.avantcode.android.app)
}

/**
 * Llave de subida a Play (SP-06). Vive fuera del repo (es público): se lee de `keystore.properties`
 * en la raíz (ignorado por git) o de variables de entorno. Sin datos, `prodRelease` sale sin firmar
 * y no falla. Claves: `archivo`, `contrasena`, `alias`, `contrasenaAlias`.
 */
val firmaSubida: Map<String, String>? = run {
    val archivo = rootProject.file("keystore.properties")
    val props = Properties().apply { if (archivo.exists()) archivo.inputStream().use(::load) }
    fun dato(clave: String, env: String) = props.getProperty(clave) ?: System.getenv(env)
    val datos = mapOf(
        "archivo" to dato("archivo", "AC_FIRMA_ARCHIVO"),
        "contrasena" to dato("contrasena", "AC_FIRMA_CONTRASENA"),
        "alias" to dato("alias", "AC_FIRMA_ALIAS"),
        "contrasenaAlias" to dato("contrasenaAlias", "AC_FIRMA_CONTRASENA_ALIAS"),
    )
    if (datos.values.all { !it.isNullOrBlank() }) datos.mapValues { it.value!! } else null
}

android {
    namespace = "mx.avantcode.control.android"
    defaultConfig {
        applicationId = "mx.avantcode.control"
        // Versión de la app: solo aquí (P24). El build entero solo sube; Play rechaza uno repetido.
        versionCode = 1
        versionName = "1.0.0"
    }
    signingConfigs {
        if (firmaSubida != null) {
            create("subida") {
                storeFile = file(firmaSubida.getValue("archivo"))
                storePassword = firmaSubida.getValue("contrasena")
                keyAlias = firmaSubida.getValue("alias")
                keyPassword = firmaSubida.getValue("contrasenaAlias")
            }
        }
    }
    productFlavors {
        // localRelease: R8 con la llave de depuración, para probar el build optimizado contra el backend local.
        getByName("local") { signingConfig = signingConfigs.getByName("debug") }
        getByName("prod") { if (firmaSubida != null) signingConfig = signingConfigs.getByName("subida") }
    }
}

dependencies {
    implementation(projects.apps.control.shared)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.fragment)
    implementation(libs.play.services.code.scanner)
    implementation(libs.zxing.core) // dibuja el QR del modo kiosco
    implementation(libs.osmdroid.android) // mapa de «Mi ubicación» y del detalle de un marcaje (SP-06B, D1)
}
