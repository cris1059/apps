package mx.avantcode.control.di

import mx.avantcode.control.ControlConfig
import mx.avantcode.control.avisos.AvisosApi
import mx.avantcode.control.actividades.ActividadesApi
import mx.avantcode.control.equipo.EquipoApi
import mx.avantcode.control.config.AppConfigApi
import mx.avantcode.control.config.RevisarVersion
import mx.avantcode.control.kiosco.KioscoApi
import mx.avantcode.control.kiosco.ModoKiosco
import mx.avantcode.control.jornada.BuzonEnlaces
import mx.avantcode.control.jornada.ColaMarcajes
import mx.avantcode.control.jornada.JornadaApi
import mx.avantcode.control.push.PushApi
import mx.avantcode.control.push.RegistroPush
import mx.avantcode.control.sesion.AuthApi
import mx.avantcode.control.sesion.ClavesSesion
import mx.avantcode.control.sesion.RenovacionApi
import mx.avantcode.control.sesion.RenovacionSesion
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.ui.ContrasenaViewModel
import mx.avantcode.control.ui.CuentaDosPasosViewModel
import mx.avantcode.control.ui.DosPasosViewModel
import mx.avantcode.control.ui.EntrarViewModel
import mx.avantcode.control.ui.AvisosViewModel
import mx.avantcode.control.ui.ActividadesViewModel
import mx.avantcode.control.jornada.AjustesReloj
import mx.avantcode.control.ui.HoyViewModel
import mx.avantcode.control.ui.KioscoViewModel
import mx.avantcode.control.ui.PerfilViewModel
import mx.avantcode.control.ui.PinViewModel
import mx.avantcode.control.ui.RaizViewModel
import mx.avantcode.control.ui.RegistrosViewModel
import mx.avantcode.control.ui.PorResolverViewModel
import mx.avantcode.control.ui.EquipoHoyViewModel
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
 * `AlmacenSeguro` (Keystore / Keychain), `Preferencias`, `ProveedorUbicacion` (GPS), `MonitorRed` y
 * `ProveedorTokenPush` (hoy `SinPush`: falta Firebase / APNs, P10).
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
    single { AlmacenSesion(get(), clave = ClavesSesion.TOKEN) }
    // Sin token ni renovación: solo para `/auth/renovar` y `/auth/salir` (así renovar nunca se llama a sí mismo).
    single(named("libre")) { crearClienteHttp(get()) }
    single { RenovacionApi(get(named("libre"))) }
    single { RenovacionSesion(get(), get(), get()) }
    // El de la persona: pone el token (y lo renueva si está por vencer) y reintenta una vez tras un 401 (C1).
    single { crearClienteHttp(get(), proveedorToken = get<RenovacionSesion>(), renovador = get<RenovacionSesion>()) }
    single { SaludApi(get()) }
    single { AuthApi(get()) }
    single { PushApi(get()) }
    single { RegistroPush(get(), get(), get()) }
    single { SesionControl(get(), get(), get(), renovacion = get(), push = get()) }
    single { JornadaApi(get()) }
    single { ColaMarcajes(get(), get()) }
    single { BuzonEnlaces() }
    single { AvisosApi(get()) }
    single { EquipoApi(get()) }
    single { ActividadesApi(get()) }
    single { AppConfigApi(get()) }
    single { RevisarVersion(get(), version) }
    // El kiosco usa su propio cliente: manda la llave del equipo («Kiosco …»), no la sesión de una persona.
    single { ModoKiosco(get()) }
    single(named("kiosco")) { crearClienteHttp(get(), proveedorToken = get<ModoKiosco>(), esquema = EsquemaAutorizacion.Kiosco) }
    single { KioscoApi(get(named("kiosco"))) }

    viewModel { RaizViewModel(get(), get(), get(), registroPush = get(), cola = get(), red = get()) }
    viewModelOf(::EntrarViewModel)
    viewModelOf(::DosPasosViewModel)
    viewModelOf(::ContrasenaViewModel)
    single { AjustesReloj(get()) }
    viewModel { PerfilViewModel(get(), get(), cola = get(), red = get(), ajustesReloj = get()) }
    viewModel { HoyViewModel(get(), get(), get(), get(), cola = get(), ajustesReloj = get()) }
    viewModel { RegistrosViewModel(get(), get()) }
    viewModel { ActividadesViewModel(get(), get()) }
    viewModel { AvisosViewModel(get(), get(), urlPanel = get<ConfigRed>().urlBase.removeSuffix("/api")) }
    viewModel { PinViewModel(get(), get()) }
    // Pestaña Equipo de quien gestiona la jornada (D7).
    viewModel { PorResolverViewModel(get(), get()) }
    viewModel { EquipoHoyViewModel(get(), get(), urlPanel = get<ConfigRed>().urlBase.removeSuffix("/api")) }
    viewModel { CuentaDosPasosViewModel(get(), get()) }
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
