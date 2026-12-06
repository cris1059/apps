import SwiftUI

/// Se muestra al volver a la app si la persona activó el desbloqueo en Perfil.
struct BloqueoView: View {
    let nombre: String
    let alDesbloquear: () -> Void
    let alCerrarSesion: () -> Void
    @State private var error: String?
    @State private var pedidoAutomatico = false
    @Environment(\.scenePhase) private var fase

    var body: some View {
        VStack(spacing: Espacio.l) {
            Spacer()
            Image(systemName: "lock.fill").font(.system(size: 44))
            Text("Hola, \(nombre.split(separator: " ").first.map(String.init) ?? nombre)").font(.title.bold())
            Text("Desbloquea para continuar.").foregroundStyle(Color.acTexto3)
            MensajeError(texto: error)
            BotonPrincipal(texto: "Desbloquear") { pedir() }
            BotonTexto(texto: "Cerrar sesión", alPulsar: alCerrarSesion)
            Spacer()
        }
        .padding(Espacio.xl)
        .background(Color.acFondo.ignoresSafeArea())
        // Una sola vez automática, ya en primer plano; después con el botón (evita reabrirlo en bucle si cancela).
        .onChange(of: fase, initial: true) { _, f in
            if f == .active, !pedidoAutomatico { pedidoAutomatico = true; pedir() }
        }
    }

    private func pedir() {
        error = nil
        Task {
            let r = await Biometria.pedir("Desbloquear AvantCode Control")
            if r.ok { alDesbloquear() } else { error = r.error }
        }
    }
}
