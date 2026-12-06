plugins {
    alias(libs.plugins.avantcode.android.app)
}

android {
    namespace = "mx.avantcode.control.android"
    defaultConfig {
        applicationId = "mx.avantcode.control"
        versionCode = 1
        versionName = "0.1.0"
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
}
