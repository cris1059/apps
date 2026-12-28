import AVFoundation
import CoreLocation
import SwiftUI
import ControlKit

/// Perfil › Permisos (C7): estado de la ubicación y de la cámara, con «Abrir ajustes» cuando hace falta.
/// Se vuelve a leer al regresar a la app (por ejemplo, de Ajustes).
struct PermisosView: View {
    @Environment(\.scenePhase) private var fase
    @Environment(\.openURL) private var abrir
    @State private var ubicacion = PermisosView.leerUbicacion()
    @State private var camara = PermisosView.leerCamara()

    var body: some View {
        VStack(alignment: .leading, spacing: Espacio.s) {
            fila(TextosSeguridadKt.PERMISO_UBICACION, TextosSeguridadKt.textoPermiso(estado: ubicacion), ayuda: TextosSeguridadKt.ayudaPermisoUbicacion(estado: ubicacion))
            Divider()
            fila(TextosSeguridadKt.PERMISO_CAMARA, TextosSeguridadKt.textoPermisoCamara(estado: camara), ayuda: TextosSeguridadKt.ayudaPermisoCamara(estado: camara))
            if TextosSeguridadKt.pideAjustes(estado: ubicacion) || TextosSeguridadKt.pideAjustes(estado: camara) {
                Button { abrir(URL(string: UIApplication.openSettingsURLString)!) } label: {
                    Text(TextosSeguridadKt.BOTON_ABRIR_AJUSTES_PERMISO).font(.ac(.body, .semibold)).frame(maxWidth: .infinity, minHeight: Altura.boton)
                }
                .buttonStyle(EstiloBotonAC(variante: .secundario))
            }
            Text(TextosSeguridadKt.AYUDA_PERMISOS).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
        }
        .padding(.vertical, Espacio.s)
        .onChange(of: fase) { _, nueva in
            if nueva == .active {
                ubicacion = PermisosView.leerUbicacion()
                camara = PermisosView.leerCamara()
            }
        }
    }

    @ViewBuilder
    private func fila(_ nombre: String, _ estado: String, ayuda: String?) -> some View {
        VStack(alignment: .leading, spacing: Espacio.xs) {
            HStack {
                Text(nombre)
                Spacer()
                Text(estado).font(.ac(.body, .semibold))
            }
            .frame(minHeight: Altura.tactil)
            .accessibilityElement(children: .combine)
            if let ayuda { Text(ayuda).font(.ac(.footnote)).foregroundStyle(Color.acTexto3) }
        }
    }

    static func leerUbicacion() -> EstadoPermiso {
        let gestor = CLLocationManager()
        switch gestor.authorizationStatus {
        case .authorizedWhenInUse, .authorizedAlways:
            return gestor.accuracyAuthorization == .reducedAccuracy ? .aproximado : .permitido
        case .denied, .restricted: return .negado
        default: return .sinPreguntar
        }
    }

    static func leerCamara() -> EstadoPermiso {
        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized: return .permitido
        case .denied, .restricted: return .negado
        default: return .sinPreguntar
        }
    }
}
