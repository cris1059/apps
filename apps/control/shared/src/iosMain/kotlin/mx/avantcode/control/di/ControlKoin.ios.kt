package mx.avantcode.control.di

import mx.avantcode.control.jornada.BuzonEnlaces
import mx.avantcode.control.kiosco.ModoKiosco
import mx.avantcode.control.jornada.ProveedorUbicacion
import mx.avantcode.control.jornada.UbicacionIos
import mx.avantcode.control.push.ProveedorTokenPush
import mx.avantcode.control.push.SinPush
import mx.avantcode.control.red.MonitorRed
import mx.avantcode.control.red.MonitorRedIos
import mx.avantcode.control.ui.ContrasenaViewModel
import mx.avantcode.control.ui.DosPasosViewModel
import mx.avantcode.control.ui.EntrarViewModel
import mx.avantcode.control.ui.AvisosViewModel
import mx.avantcode.control.ui.ActividadesViewModel
import mx.avantcode.control.ui.HoyViewModel
import mx.avantcode.control.ui.KioscoViewModel
import mx.avantcode.control.ui.PerfilViewModel
import mx.avantcode.control.ui.PinViewModel
import mx.avantcode.control.ui.CuentaDosPasosViewModel
import mx.avantcode.control.ui.RaizViewModel
import mx.avantcode.control.ui.RegistrosViewModel
import mx.avantcode.control.ui.PorResolverViewModel
import mx.avantcode.control.ui.EquipoHoyViewModel
import mx.avantcode.core.auth.AlmacenSeguro
import mx.avantcode.core.auth.AlmacenSeguroIos
import mx.avantcode.core.common.Ambiente
import mx.avantcode.core.storage.crearPreferencias
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.dsl.module

/** Llamar una vez al iniciar la app SwiftUI: `ControlKoin_iosKt.iniciarControlIos(ambiente: "PROD", version: "0.1.0")`. */
fun iniciarControlIos(ambiente: String, version: String) {
    val plataforma = module {
        single<AlmacenSeguro> { AlmacenSeguroIos(servicio = "mx.avantcode.control") }
        single { crearPreferencias("mx.avantcode.control") }
        single<ProveedorUbicacion> { UbicacionIos() }
        single<MonitorRed> { MonitorRedIos() }
        // APNs necesita la capacidad Push Notifications y el Team ID (P4/P10); mientras, no hay token que registrar.
        single<ProveedorTokenPush> { SinPush("ios") }
    }
    iniciarControl(Ambiente.desde(ambiente), version, plataforma)
}

/** Acceso a los ViewModels compartidos desde Swift (Koin no tiene API de Swift). */
object ControlViewModels : KoinComponent {
    fun raiz(): RaizViewModel = get()
    fun entrar(): EntrarViewModel = get()
    fun dosPasos(): DosPasosViewModel = get()
    fun contrasena(): ContrasenaViewModel = get()
    fun perfil(): PerfilViewModel = get()
    fun hoy(): HoyViewModel = get()
    fun registros(): RegistrosViewModel = get()
    fun actividades(): ActividadesViewModel = get()
    fun avisos(): AvisosViewModel = get()
    fun porResolver(): PorResolverViewModel = get()
    fun equipoHoy(): EquipoHoyViewModel = get()
    fun pin(): PinViewModel = get()
    fun cuentaDosPasos(): CuentaDosPasosViewModel = get()
    fun kiosco(): KioscoViewModel = get()
    fun buzon(): BuzonEnlaces = get()
    fun modoKiosco(): ModoKiosco = get()

    /** Enlace universal del kiosco (`…/panel/marcar?k=…`): llamar desde `.onOpenURL`. */
    fun recibirEnlace(url: String): Boolean = get<BuzonEnlaces>().recibir(url)
}
