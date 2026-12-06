import SwiftUI
import ControlKit

@main
struct ControlApp: App {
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
                // QR del kiosco escaneado con la cámara normal (https://control.avantcode.mx/panel/marcar?k=…).
                // Requiere Associated Domains + apple-app-site-association (pendiente B1 del SP-03).
                .onOpenURL { url in _ = ControlViewModels.shared.recibirEnlace(url: url.absoluteString) }
        }
    }
}
