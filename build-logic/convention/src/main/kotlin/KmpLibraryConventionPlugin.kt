import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * `avantcode.kmp.library` — módulo KMP con destinos Android + iOS (dispositivo y simulador Apple Silicon).
 * Usa el plugin `com.android.kotlin.multiplatform.library` de AGP 9 (el `com.android.library` clásico ya no
 * se combina con KMP).
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        pluginManager.apply("com.android.kotlin.multiplatform.library")

        extensions.configure<KotlinMultiplatformExtension> {
            jvmToolchain(17)

            extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
                namespace = avantcodeNamespace()
                compileSdk = libs.versionInt("android-compileSdk")
                minSdk = libs.versionInt("android-minSdk")
                compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
                // Pruebas de commonTest corriendo en la JVM: ./gradlew testAndroidHostTest
                withHostTest { }
            }

            iosArm64()
            iosSimulatorArm64()

            compilerOptions {
                freeCompilerArgs.add("-Xexpect-actual-classes")
            }

            sourceSets.getByName("commonTest").dependencies {
                implementation(kotlin("test"))
                implementation(libs.findLibrary("kotlinx-coroutines-test").get())
            }
        }
    }
}
