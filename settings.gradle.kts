rootProject.name = "avantcode-native"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

// Núcleo compartido por ambas apps
include(":core:common")
include(":core:network")
include(":core:auth")
include(":core:storage")
include(":core:designsystem")

// Control (primera app)
include(":apps:control:shared")
include(":apps:control:androidApp")

// Academy
include(":apps:academy:shared")
include(":apps:academy:androidApp")
