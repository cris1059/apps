import SwiftUI
import ControlKit

/// Tapa todo (también las hojas) con la marca cuando la app pasa a segundo plano: la vista de apps recientes
/// no debe mostrar datos de la persona. Usa una ventana propia para quedar por encima de las hojas.
@MainActor
private final class CortinaPrivacidad {
    static let compartida = CortinaPrivacidad()
    private var ventana: UIWindow?

    func mostrar(_ tapar: Bool) {
        if tapar {
            guard ventana == nil,
                  let escena = UIApplication.shared.connectedScenes.compactMap({ $0 as? UIWindowScene }).first else { return }
            let v = UIWindow(windowScene: escena)
            v.windowLevel = .alert + 1
            v.rootViewController = UIHostingController(rootView: CortinaView())
            v.isHidden = false
            ventana = v
        } else {
            ventana?.isHidden = true
            ventana = nil
        }
    }
}

private struct CortinaView: View {
    var body: some View {
        ZStack {
            Color.acFondo.ignoresSafeArea()
            Text(TextosSesionKt.MARCA_CONTROL).font(.title2.bold()).foregroundStyle(Color.acTexto)
        }
        .accessibilityHidden(true)
    }
}

@main
struct ControlApp: App {
    @Environment(\.scenePhase) private var fase

    init() {
        let info = Bundle.main.infoDictionary
        ControlKoin_iosKt.iniciarControlIos(
            ambiente: info?["AMBIENTE"] as? String ?? "PROD",
            version: info?["CFBundleShortVersionString"] as? String ?? "0"
        )
    }

    var body: some Scene {
        WindowGroup {
            RaizControl()
                .tint(.acTexto)
                // Solo al pasar a segundo plano (antes de la captura de apps recientes): en `.inactive` taparía
                // los avisos del sistema (Face ID, «¿Guardar contraseña?») y estorbaría a las pruebas de interfaz.
                .onChange(of: fase) { _, f in
                    if f == .background { CortinaPrivacidad.compartida.mostrar(true) }
                    if f == .active { CortinaPrivacidad.compartida.mostrar(false) }
                }
                // QR del kiosco escaneado con la cámara normal (https://control.avantcode.mx/panel/marcar?k=…).
                // Requiere Associated Domains + apple-app-site-association (pendiente B1 del SP-03).
                .onOpenURL { url in _ = ControlViewModels.shared.recibirEnlace(url: url.absoluteString) }
        }
    }
}
