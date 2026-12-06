plugins {
    `kotlin-dsl`
}

kotlin { jvmToolchain(17) }

dependencies {
    compileOnly(libs.gradlePlugin.kotlin)
    compileOnly(libs.gradlePlugin.android)
    compileOnly(libs.gradlePlugin.compose)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "avantcode.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("androidApp") {
            id = "avantcode.android.app"
            implementationClass = "AndroidAppConventionPlugin"
        }
    }
}
