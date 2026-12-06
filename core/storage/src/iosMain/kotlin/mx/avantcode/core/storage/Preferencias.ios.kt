package mx.avantcode.core.storage

import com.russhwolf.settings.NSUserDefaultsSettings
import platform.Foundation.NSUserDefaults

fun crearPreferencias(nombre: String): Preferencias =
    Preferencias(NSUserDefaultsSettings(NSUserDefaults(suiteName = nombre)))
