package mx.avantcode.academy.di

import mx.avantcode.academy.AcademyConfig
import mx.avantcode.academy.hola.HolaViewModel
import mx.avantcode.core.auth.AlmacenSesion
import mx.avantcode.core.common.Ambiente
import mx.avantcode.core.network.ConfigRed
import mx.avantcode.core.network.SaludApi
import mx.avantcode.core.network.crearClienteHttp
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Módulo de Koin de Academy. La plataforma aporta [plataforma] con lo nativo:
 * `AlmacenSeguro` (Keystore / Keychain) y, más adelante, ubicación, cámara, push.
 */
fun modulosAcademy(ambiente: Ambiente, version: String): Module = module {
    single { ambiente }
    single {
        ConfigRed(
            urlBase = AcademyConfig.urlBase(ambiente),
            agente = "AvantCodeAcademy/$version",
            registrarPeticiones = ambiente == Ambiente.LOCAL,
        )
    }
    single { AlmacenSesion(get(), clave = "academy.token") }
    single { crearClienteHttp(get(), proveedorToken = get<AlmacenSesion>()) }
    single { SaludApi(get()) }
    viewModelOf(::HolaViewModel)
}

fun iniciarAcademy(
    ambiente: Ambiente,
    version: String,
    plataforma: Module,
    configurar: KoinApplication.() -> Unit = {},
): KoinApplication = startKoin {
    configurar()
    modules(plataforma, modulosAcademy(ambiente, version))
}
