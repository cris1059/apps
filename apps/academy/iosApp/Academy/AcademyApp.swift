import SwiftUI
import AcademyKit

@main
struct AcademyApp: App {
    init() {
        AparienciaBarras.configurar()
        let info = Bundle.main.infoDictionary
        AcademyKoin_iosKt.iniciarAcademyIos(
            ambiente: info?["AMBIENTE"] as? String ?? "PROD",
            version: info?["CFBundleShortVersionString"] as? String ?? "0"
        )
    }

    var body: some Scene {
        WindowGroup { HolaView().font(.ac(.body)) }
    }
}

/// Pantalla «hola» del SP-01: comprueba que la app llega al API. Se reemplaza por el login en SP-07.
struct HolaView: View {
    @StateObject private var p = Estado(AcademyViewModels.shared.hola())

    var body: some View {
        VStack(spacing: Espacio.l) {
            Marca().accessibilityAddTraits(.isHeader)
            Text("Ambiente: \(p.estado.ambiente)").foregroundStyle(.secondary)
            VStack(alignment: .leading, spacing: Espacio.s) {
                switch onEnum(of: p.estado) {
                case .cargando:
                    HStack(spacing: Espacio.m) { ProgressView(); Text("Conectando con el servidor…") }
                case .conectado(let e):
                    Indicador(color: Color.acExito, texto: "Conectado")
                    Text(e.servicio).font(.ac(.headline, .semibold))
                    Text("Hora del servidor: \(e.fechaServidor)").font(.ac(.footnote)).foregroundStyle(.secondary)
                case .error(let e):
                    Indicador(color: Color.acError, texto: "Sin conexión")
                    Text(e.mensaje)
                }
            }
            .padding(Espacio.xl)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color.acTarjeta, in: RoundedRectangle(cornerRadius: Radio.grande))
            if !(p.estado is HolaUiStateCargando) {
                Button("Volver a probar", action: p.vm.consultar).buttonStyle(.borderedProminent).tint(Color.acNegro)
            }
        }
        .padding(Espacio.xl)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color.acFondo.ignoresSafeArea())
    }
}

private struct Indicador: View {
    let color: Color
    let texto: String
    var body: some View {
        HStack(spacing: Espacio.s) { Circle().fill(color).frame(width: 10, height: 10); Text(texto).font(.ac(.body, .semibold)) }
    }
}

@MainActor
final class Estado: ObservableObject {
    let vm: HolaViewModel
    @Published private(set) var estado: HolaUiState
    private var tarea: Task<Void, Never>?

    init(_ vm: HolaViewModel) {
        self.vm = vm
        estado = vm.estado.value
        tarea = Task { [weak self] in for await v in vm.estado { self?.estado = v } }
    }

    deinit { tarea?.cancel() }
}
