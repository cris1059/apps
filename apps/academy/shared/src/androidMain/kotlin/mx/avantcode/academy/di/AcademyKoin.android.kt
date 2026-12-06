package mx.avantcode.academy.di

import android.app.Application
import mx.avantcode.core.auth.AlmacenSeguro
import mx.avantcode.core.auth.AlmacenSeguroAndroid
import mx.avantcode.core.common.Ambiente
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Llamar en `Application.onCreate()`. */
fun Application.iniciarAcademyAndroid(ambiente: String, version: String) {
    val plataforma = module {
        single<AlmacenSeguro> { AlmacenSeguroAndroid(get(), archivo = "academy_seguro") }
    }
    iniciarAcademy(Ambiente.desde(ambiente), version, plataforma) { androidContext(this@iniciarAcademyAndroid) }
}
