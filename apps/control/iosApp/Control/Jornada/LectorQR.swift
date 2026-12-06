import SwiftUI
import VisionKit

/// Lector de QR con la cámara (VisionKit). No guarda imágenes; devuelve el primer QR que ve.
struct LectorQR: UIViewControllerRepresentable {
    let alLeer: (String) -> Void

    /// En el simulador y en equipos sin cámara compatible no está disponible.
    @MainActor static var disponible: Bool { DataScannerViewController.isSupported && DataScannerViewController.isAvailable }

    func makeUIViewController(context: Context) -> DataScannerViewController {
        let vc = DataScannerViewController(
            recognizedDataTypes: [.barcode(symbologies: [.qr])],
            qualityLevel: .fast,
            isHighFrameRateTrackingEnabled: false,
            isHighlightingEnabled: true
        )
        vc.delegate = context.coordinator
        try? vc.startScanning()
        return vc
    }

    func updateUIViewController(_ vc: DataScannerViewController, context: Context) {}

    func makeCoordinator() -> Coordinador { Coordinador(alLeer: alLeer) }

    final class Coordinador: NSObject, DataScannerViewControllerDelegate {
        let alLeer: (String) -> Void
        private var leido = false
        init(alLeer: @escaping (String) -> Void) { self.alLeer = alLeer }

        func dataScanner(_ scanner: DataScannerViewController, didAdd items: [RecognizedItem], allItems: [RecognizedItem]) {
            guard !leido else { return }
            for item in items {
                if case .barcode(let codigo) = item, let texto = codigo.payloadStringValue {
                    leido = true
                    scanner.stopScanning()
                    UINotificationFeedbackGenerator().notificationOccurred(.success)
                    alLeer(texto)
                    return
                }
            }
        }
    }
}

/// Hoja con el lector y su explicación.
struct HojaLectorQR: View {
    let alLeer: (String) -> Void
    @Environment(\.dismiss) private var cerrar

    var body: some View {
        NavigationStack {
            LectorQR { texto in
                cerrar()
                alLeer(texto)
            }
            .ignoresSafeArea()
            .navigationTitle("QR del kiosco")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Cancelar") { cerrar() } } }
            .safeAreaInset(edge: .bottom) {
                Text("Apunta al código que muestra la tableta de tu sucursal.")
                    .font(.callout).padding().frame(maxWidth: .infinity).background(.ultraThinMaterial)
            }
        }
    }
}
