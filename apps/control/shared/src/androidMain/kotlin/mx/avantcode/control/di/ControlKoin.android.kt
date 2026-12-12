package mx.avantcode.control.di

import android.app.Application
import mx.avantcode.control.jornada.ProveedorUbicacion
import mx.avantcode.control.jornada.UbicacionAndroid
import mx.avantcode.control.push.ProveedorTokenPush
import mx.avantcode.control.push.SinPush
import mx.avantcode.control.red.MonitorRed
import mx.avantcode.control.red.MonitorRedAndroid
import mx.avantcode.core.auth.AlmacenSeguro
import mx.avantcode.core.auth.AlmacenSeguroAndroid
import mx.avantcode.core.common.Ambiente
import mx.avantcode.core.storage.crearPreferencias
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Llamar en `Application.onCreate()`. */
fun Application.iniciarControlAndroid(ambiente: String, version: String) {
    val plataforma = module {
        single<AlmacenSeguro> { AlmacenSeguroAndroid(get(), archivo = "control_seguro") }
        single { crearPreferencias(get(), "control") }
        single<ProveedorUbicacion> { UbicacionAndroid(get()) }
        single<MonitorRed> { MonitorRedAndroid(get()) }
        // FCM llega con P10 (Firebase); mientras, no hay token que registrar.
        single<ProveedorTokenPush> { SinPush("android") }
    }
    iniciarControl(Ambiente.desde(ambiente), version, plataforma) { androidContext(this@iniciarControlAndroid) }
}
