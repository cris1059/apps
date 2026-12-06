import SwiftUI
import AcademyKit

@main
struct AcademyApp: App {
    init() {
        let info = Bundle.main.infoDictionary
        AcademyKoin_iosKt.iniciarAcademyIos(
            ambiente: info?["AMBIENTE"] as? String ?? "PROD",
            version: info?["CFBundleShortVersionString"] as? String ?? "0"
        )
    }

    var body: some Scene {
        WindowGroup { HolaView() }
    }
}

/// Pantalla «hola» del SP-01: comprueba que la app llega al API. Se reemplaza por el login en SP-07.
struct HolaView: View {
    @StateObject private var p = Estado(AcademyViewModels.shared.hola())

    var body: some View {
        VStack(spacing: 16) {
            Text("AvantCode Academy").font(.title.bold())
            Text("Ambiente: \(p.estado.ambiente)").foregroundStyle(.secondary)
            VStack(alignment: .leading, spacing: 8) {
                switch onEnum(of: p.estado) {
                case .cargando:
                    HStack(spacing: 12) { ProgressView(); Text("Conectando con el servidor…") }
                case .conectado(let e):
                    Indicador(color: Color(argb: ColoresAC.shared.exito), texto: "Conectado")
                    Text(e.servicio).font(.headline)
                    Text("Hora del servidor: \(e.fechaServidor)").font(.footnote).foregroundStyle(.secondary)
                case .error(let e):
                    Indicador(color: Color(argb: ColoresAC.shared.error), texto: "Sin conexión")
                    Text(e.mensaje)
                }
            }
            .padding(24)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(.white, in: RoundedRectangle(cornerRadius: 20))
            if !(p.estado is HolaUiStateCargando) {
                Button("Volver a probar", action: p.vm.consultar).buttonStyle(.borderedProminent).tint(Color(argb: ColoresAC.shared.negro))
            }
        }
        .padding(24)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color(argb: ColoresAC.shared.gris100).ignoresSafeArea())
    }
}

private struct Indicador: View {
    let color: Color
    let texto: String
    var body: some View {
        HStack(spacing: 8) { Circle().fill(color).frame(width: 10, height: 10); Text(texto).fontWeight(.semibold) }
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

extension Color {
    init(argb: Int64) {
        let v = UInt32(truncatingIfNeeded: argb)
        self.init(.sRGB, red: Double((v >> 16) & 0xFF) / 255, green: Double((v >> 8) & 0xFF) / 255,
                  blue: Double(v & 0xFF) / 255, opacity: Double((v >> 24) & 0xFF) / 255)
    }
}
