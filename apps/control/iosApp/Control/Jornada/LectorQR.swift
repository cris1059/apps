import SwiftUI
import AVFoundation
import VisionKit
import ControlKit

/// Lector de QR con la cámara (VisionKit). No guarda imágenes; devuelve el primer QR que ve.
struct LectorQR: UIViewControllerRepresentable {
    let alLeer: (String) -> Void

    /// Cámara negada o restringida en Ajustes: el lector no arranca y la hoja lo explica.
    static var camaraNegada: Bool {
        let estado = AVCaptureDevice.authorizationStatus(for: .video)
        return estado == .denied || estado == .restricted
    }

    /// Se puede abrir la hoja del lector. En el simulador y en equipos sin cámara compatible no está disponible.
    /// Con la cámara negada `isAvailable` es falso, pero la hoja sí abre para mandar a Ajustes.
    @MainActor static var disponible: Bool {
        DataScannerViewController.isSupported && (DataScannerViewController.isAvailable || camaraNegada)
    }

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

/// Hoja con el lector y su explicación. Con la cámara negada muestra cómo activarla en vez de una pantalla negra.
struct HojaLectorQR: View {
    let alLeer: (String) -> Void
    @Environment(\.dismiss) private var cerrar
    @Environment(\.openURL) private var abrir
    @State private var sinCamara = LectorQR.camaraNegada

    var body: some View {
        NavigationStack {
            Group {
                if sinCamara {
                    VStack(spacing: Espacio.l) {
                        Image(systemName: "camera.fill").font(.largeTitle).foregroundStyle(Color.acTexto3).accessibilityHidden(true)
                        Text(TextosHoyKt.HOY_SIN_PERMISO_CAMARA).multilineTextAlignment(.center).foregroundStyle(Color.acTexto)
                        BotonPrincipal(texto: TextosHoyKt.HOY_BOTON_ABRIR_AJUSTES) {
                            abrir(URL(string: UIApplication.openSettingsURLString)!)
                        }
                    }
                    .padding(Espacio.xl)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(Color.acFondo)
                } else {
                    LectorQR { texto in
                        cerrar()
                        alLeer(texto)
                    }
                    .ignoresSafeArea()
                    .safeAreaInset(edge: .bottom) {
                        Text(TextosHoyKt.HOY_INDICACION_LECTOR_QR)
                            .font(.ac(.callout)).padding().frame(maxWidth: .infinity).background(.ultraThinMaterial)
                    }
                }
            }
            .navigationTitle(TextosHoyKt.HOY_TITULO_LECTOR_QR)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(TextosHoyKt.HOY_BOTON_CANCELAR_LECTOR) { cerrar() } } }
        }
    }
}
