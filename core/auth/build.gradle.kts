plugins {
    alias(libs.plugins.avantcode.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            api(projects.core.network)
        }
        commonTest.dependencies { implementation(libs.turbine) }
    }
}
