import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.versionInt(alias: String): Int =
    findVersion(alias).get().requiredVersion.toInt()

/**
 * Namespace Android derivado de la ruta del módulo:
 *   :core:network          → mx.avantcode.core.network
 *   :apps:control:shared   → mx.avantcode.control.shared
 */
internal fun Project.avantcodeNamespace(): String =
    "mx.avantcode." + path.removePrefix(":").removePrefix("apps:").replace(':', '.').lowercase()
