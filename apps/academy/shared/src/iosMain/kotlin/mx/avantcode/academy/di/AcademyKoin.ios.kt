package mx.avantcode.academy.di

import mx.avantcode.academy.hola.HolaViewModel
import mx.avantcode.core.auth.AlmacenSeguro
import mx.avantcode.core.auth.AlmacenSeguroIos
import mx.avantcode.core.common.Ambiente
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.dsl.module

/** Llamar una vez al iniciar la app SwiftUI: `AcademyKoinIosKt.iniciarAcademyIos(ambiente: "PROD", version: "0.1.0")`. */
fun iniciarAcademyIos(ambiente: String, version: String) {
    val plataforma = module {
        single<AlmacenSeguro> { AlmacenSeguroIos(servicio = "mx.avantcode.academy") }
    }
    iniciarAcademy(Ambiente.desde(ambiente), version, plataforma)
}

/** Acceso a los ViewModels compartidos desde Swift (Koin no tiene API de Swift). */
object AcademyViewModels : KoinComponent {
    fun hola(): HolaViewModel = get()
}
