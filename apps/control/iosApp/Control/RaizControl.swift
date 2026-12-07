import SwiftUI
import ControlKit

/// Navegación por estado de sesión: no hay pila de pantallas entre login y app (igual que en Android).
struct RaizControl: View {
    @StateObject private var p = Pantalla(ControlViewModels.shared.raiz()) { $0.estado }

    var body: some View {
        VersionYKiosco(raiz: p.vm) { sesion }
    }

    private var sesion: some View {
        Group {
            switch onEnum(of: p.ui) {
            case .iniciando:
                Cargando()
            case .sinSesion(let e):
                EntrarView(aviso: e.aviso)
            case .desafio2FA:
                DosPasosView()
            case .debeCrearContrasena:
                ContrasenaView(alCerrarSesion: p.vm.cerrarSesion)
            case .activa(let e):
                SesionActiva(perfil: e.perfil, alCerrarSesion: p.vm.cerrarSesion)
            }
        }
        .animation(.easeInOut(duration: 0.2), value: String(describing: type(of: p.ui)))
    }
}

/// Antes que la sesión: el modo kiosco (sin sesión de persona ni versión mínima) y la versión mínima (`/app-config`).
private struct VersionYKiosco<Sesion: View>: View {
    @StateObject private var actualizar: ObservadoOpcional<String>
    @StateObject private var kiosco = Pantalla(ControlViewModels.shared.kiosco()) { $0.ui }
    @StateObject private var modo = Observado(ControlViewModels.shared.modoKiosco().estado)
    let sesion: () -> Sesion

    init(raiz: RaizViewModel, @ViewBuilder sesion: @escaping () -> Sesion) {
        _actualizar = StateObject(wrappedValue: ObservadoOpcional(raiz.actualizar))
        self.sesion = sesion
    }

    var body: some View {
        // El kiosco no está sujeto a la versión mínima (como en la web): va primero.
        if modo.valor != .apagado {
            KioscoView(p: kiosco, modo: modo.valor)
        } else if let mensaje = actualizar.valor {
            ActualizarView(mensaje: mensaje)
        } else {
            sesion()
        }
    }
}

/// Sesión activa: bloqueo biométrico y cambio de contraseña encima de las pestañas.
private struct SesionActiva: View {
    let perfil: Perfil
    let alCerrarSesion: () -> Void
    @StateObject private var perfilVm = Pantalla(ControlViewModels.shared.perfil()) { $0.biometriaActiva }
    @Environment(\.scenePhase) private var fase
    @State private var bloqueada: Bool?
    @State private var cambiando = 0  // 0 = no; >0 = número de apertura (ViewModel nuevo cada vez)

    var body: some View {
        Group {
            if bloqueada ?? false {
                BloqueoView(nombre: perfil.usuario.nombre, alDesbloquear: { bloqueada = false }, alCerrarSesion: alCerrarSesion)
            } else {
                InicioView(perfil: perfil, perfilVm: perfilVm, alCambiarContrasena: { cambiando += 1 })
                    .id(perfil.usuario.id)
                    .fullScreenCover(isPresented: Binding(get: { cambiando > 0 }, set: { if !$0 { cambiando = 0 } })) {
                        ContrasenaView(alTerminar: { aviso in
                            if let aviso { perfilVm.vm.mostrarAviso(texto: aviso) }
                            cambiando = 0
                        }).id(cambiando)
                    }
            }
        }
        .onAppear { if bloqueada == nil { bloqueada = debeBloquear() } }
        // Se bloquea cada vez que la app pasa a segundo plano.
        .onChange(of: fase) { _, f in if f == .background, debeBloquear() { bloqueada = true } }
    }

    /// Si el equipo ya no tiene Face ID, Touch ID ni código, no se bloquea (no habría cómo desbloquear) y se apaga.
    private func debeBloquear() -> Bool {
        guard perfilVm.ui.boolValue else { return false }
        if Biometria.disponible { return true }
        perfilVm.vm.cambiarBiometria(activa: false)
        return false
    }
}
