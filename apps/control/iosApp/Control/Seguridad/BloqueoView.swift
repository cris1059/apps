import SwiftUI
import ControlKit

/// Se muestra al volver a la app si la persona activó el desbloqueo en Perfil.
struct BloqueoView: View {
    let nombre: String
    let alDesbloquear: () -> Void
    let alCerrarSesion: () -> Void
    @State private var error: String?
    @State private var pedidoAutomatico = false
    @Environment(\.scenePhase) private var fase

    var body: some View {
        // Con letra grande el contenido se desplaza; si cabe, queda centrado.
        ViewThatFits(in: .vertical) {
            contenido.frame(maxHeight: .infinity)
            ScrollView { contenido }
        }
        .padding(Espacio.xl)
        .background(Color.acFondo.ignoresSafeArea())
        // Una sola vez automática, ya en primer plano; después con el botón (evita reabrirlo en bucle si cancela).
        .onChange(of: fase, initial: true) { _, f in
            if f == .active, !pedidoAutomatico { pedidoAutomatico = true; pedir() }
        }
    }

    private var contenido: some View {
        VStack(spacing: Espacio.l) {
            Image(systemName: "lock.fill").font(.largeTitle).imageScale(.large).accessibilityHidden(true)
            Text(TextosPerfilKt.saludoBloqueo(nombre: nombre)).font(.ac(.title, .bold)).multilineTextAlignment(.center)
            Text(TextosPerfilKt.TEXTO_BLOQUEO).foregroundStyle(Color.acTexto3).multilineTextAlignment(.center)
            MensajeError(texto: error)
            BotonPrincipal(texto: TextosPerfilKt.BOTON_DESBLOQUEAR) { pedir() }
            BotonTexto(texto: TextosPerfilKt.BOTON_CERRAR_SESION, alPulsar: alCerrarSesion)
        }
        .frame(maxWidth: .infinity)
    }

    private func pedir() {
        error = nil
        Task {
            let r = await Biometria.pedir(TextosPerfilKt.TITULO_DESBLOQUEAR)
            if r.ok { alDesbloquear() } else { error = r.error }
        }
    }
}
