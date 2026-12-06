package mx.avantcode.control.di

import mx.avantcode.control.ControlConfig
import mx.avantcode.control.avisos.AvisosApi
import mx.avantcode.control.config.AppConfigApi
import mx.avantcode.control.config.RevisarVersion
import mx.avantcode.control.kiosco.KioscoApi
import mx.avantcode.control.kiosco.ModoKiosco
import mx.avantcode.control.jornada.BuzonEnlaces
import mx.avantcode.control.jornada.JornadaApi
import mx.avantcode.control.sesion.AuthApi
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.ui.ContrasenaViewModel
import mx.avantcode.control.ui.DosPasosViewModel
import mx.avantcode.control.ui.EntrarViewModel
import mx.avantcode.control.ui.AvisosViewModel
import mx.avantcode.control.ui.HoyViewModel
import mx.avantcode.control.ui.KioscoViewModel
import mx.avantcode.control.ui.PerfilViewModel
import mx.avantcode.control.ui.PinViewModel
import mx.avantcode.control.ui.RaizViewModel
import mx.avantcode.control.ui.RegistrosViewModel
import mx.avantcode.core.auth.AlmacenSesion
import mx.avantcode.core.common.Ambiente
import mx.avantcode.core.network.ConfigRed
import mx.avantcode.core.network.EsquemaAutorizacion
import mx.avantcode.core.network.SaludApi
import mx.avantcode.core.network.crearClienteHttp
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Módulo de Koin de Control. La plataforma aporta [plataforma] con lo nativo:
 * `AlmacenSeguro` (Keystore / Keychain), `Preferencias`, `ProveedorUbicacion` (GPS) y, más adelante, push.
 */
fun modulosControl(ambiente: Ambiente, version: String): Module = module {
    single { ambiente }
    single {
        ConfigRed(
            urlBase = ControlConfig.urlBase(ambiente),
            agente = "AvantCodeControl/$version",
            registrarPeticiones = ambiente == Ambiente.LOCAL,
        )
    }
    single { AlmacenSesion(get(), clave = "control.token") }
    single { crearClienteHttp(get(), proveedorToken = get<AlmacenSesion>()) }
    single { SaludApi(get()) }
    single { AuthApi(get()) }
    single { SesionControl(get(), get(), get()) }
    single { JornadaApi(get()) }
    single { BuzonEnlaces() }
    single { AvisosApi(get()) }
    single { AppConfigApi(get()) }
    single { RevisarVersion(get(), version) }
    // El kiosco usa su propio cliente: manda la llave del equipo («Kiosco …»), no la sesión de una persona.
    single { ModoKiosco(get()) }
    single(named("kiosco")) { crearClienteHttp(get(), proveedorToken = get<ModoKiosco>(), esquema = EsquemaAutorizacion.Kiosco) }
    single { KioscoApi(get(named("kiosco"))) }

    viewModel { RaizViewModel(get(), get(), get()) }
    viewModelOf(::EntrarViewModel)
    viewModelOf(::DosPasosViewModel)
    viewModelOf(::ContrasenaViewModel)
    viewModelOf(::PerfilViewModel)
    viewModel { HoyViewModel(get(), get(), get(), get()) }
    viewModel { RegistrosViewModel(get(), get()) }
    viewModel { AvisosViewModel(get(), get(), urlPanel = get<ConfigRed>().urlBase.removeSuffix("/api")) }
    viewModel { PinViewModel(get(), get()) }
    viewModel { KioscoViewModel(get(), get(), urlPanel = get<ConfigRed>().urlBase.removeSuffix("/api")) }
}

fun iniciarControl(
    ambiente: Ambiente,
    version: String,
    plataforma: Module,
    configurar: KoinApplication.() -> Unit = {},
): KoinApplication = startKoin {
    configurar()
    modules(plataforma, modulosControl(ambiente, version))
}
