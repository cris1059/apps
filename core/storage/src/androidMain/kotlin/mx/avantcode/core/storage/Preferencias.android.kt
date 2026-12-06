package mx.avantcode.core.storage

import android.content.Context
import com.russhwolf.settings.SharedPreferencesSettings

fun crearPreferencias(contexto: Context, nombre: String): Preferencias =
    Preferencias(SharedPreferencesSettings(contexto.applicationContext.getSharedPreferences(nombre, Context.MODE_PRIVATE)))
