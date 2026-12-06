plugins {
    alias(libs.plugins.avantcode.android.app)
}

android {
    namespace = "mx.avantcode.academy.android"
    defaultConfig {
        applicationId = "mx.avantcode.academy"
        versionCode = 1
        versionName = "0.1.0"
    }
}

dependencies {
    implementation(projects.apps.academy.shared)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
}
