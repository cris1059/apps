plugins {
    alias(libs.plugins.avantcode.kmp.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.skie)
}

kotlin {
    // Un solo framework iOS por app: re-exporta core/* para que Swift vea todos los tipos desde `import ControlKit`.
    listOf(iosArm64(), iosSimulatorArm64()).forEach { destino ->
        destino.binaries.framework {
            baseName = "ControlKit"
            isStatic = true
            export(projects.core.common)
            export(projects.core.network)
            export(projects.core.auth)
            export(projects.core.storage)
            export(projects.core.designsystem)
            export(libs.androidx.lifecycle.viewmodel)
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            api(projects.core.network)
            api(projects.core.auth)
            api(projects.core.storage)
            api(projects.core.designsystem)
            api(libs.androidx.lifecycle.viewmodel)
            api(libs.koin.core)
            implementation(libs.koin.core.viewmodel)
        }
        androidMain.dependencies { implementation(libs.koin.android) }
        commonTest.dependencies {
            implementation(libs.turbine)
            implementation(libs.ktor.client.mock)
            implementation(libs.multiplatform.settings.test)
        }
    }
}
