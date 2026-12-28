import CoreLocation
import SwiftUI

/// Corre una acción solo con permiso de ubicación: si falta, lo pide primero («Al usar la app») y,
/// al concederlo, la corre. Ubicación aproximada también vale (el servidor la guarda como aproximada).
@MainActor
final class PermisoUbicacion: NSObject, ObservableObject, CLLocationManagerDelegate {
    private let gestor = CLLocationManager()
    private var pendiente: (() -> Void)?
    var alNegar: () -> Void = {}
    /// Ya hay permiso (exacto o aproximado): el mapa de Hoy puede leer la ubicación (C1).
    @Published private(set) var concedido = false
    /// El permiso se negó (o está restringido): Hoy muestra el banner con «Abrir ajustes» (E6).
    @Published private(set) var negado = false

    override init() {
        super.init()
        gestor.delegate = self
        concedido = Self.esConcedido(gestor.authorizationStatus)
        negado = Self.esNegado(gestor.authorizationStatus)
    }

    private static func esNegado(_ e: CLAuthorizationStatus) -> Bool { e == .denied || e == .restricted }

    private static func esConcedido(_ e: CLAuthorizationStatus) -> Bool { e == .authorizedWhenInUse || e == .authorizedAlways }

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
        concedido = Self.esConcedido(gestor.authorizationStatus)
        negado = Self.esNegado(gestor.authorizationStatus)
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
