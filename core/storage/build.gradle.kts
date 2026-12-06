plugins {
    alias(libs.plugins.avantcode.kmp.library)
}

// SQLDelight (cola offline de marcajes, caché de cursos) entra en SP-05; por ahora solo preferencias.
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            api(libs.multiplatform.settings)
        }
        commonTest.dependencies { implementation(libs.multiplatform.settings.test) }
    }
}
