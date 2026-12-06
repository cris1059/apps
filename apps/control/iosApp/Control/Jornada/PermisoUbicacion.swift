import CoreLocation
import SwiftUI

/// Corre una acción solo con permiso de ubicación: si falta, lo pide primero («Al usar la app») y,
/// al concederlo, la corre. Ubicación aproximada también vale (el servidor la guarda como aproximada).
@MainActor
final class PermisoUbicacion: NSObject, ObservableObject, CLLocationManagerDelegate {
    private let gestor = CLLocationManager()
    private var pendiente: (() -> Void)?
    var alNegar: () -> Void = {}

    override init() {
        super.init()
        gestor.delegate = self
    }

    func conUbicacion(_ accion: @escaping () -> Void) {
        switch gestor.authorizationStatus {
        case .authorizedWhenInUse, .authorizedAlways:
            accion()
        case .notDetermined:
            pendiente = accion
            gestor.requestWhenInUseAuthorization()
        default:
            alNegar()
        }
    }

    nonisolated func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        Task { @MainActor in self.resolver() }
    }

    private func resolver() {
        guard let accion = pendiente else { return }
        switch gestor.authorizationStatus {
        case .notDetermined:
            return
        case .authorizedWhenInUse, .authorizedAlways:
            pendiente = nil
            accion()
        default:
            pendiente = nil
            alNegar()
        }
    }
}
