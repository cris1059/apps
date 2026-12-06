import SwiftUI
import ControlKit

/// Vista de empleado (Plan Maestro §3): Hoy · Registros · Avisos · Perfil.
struct InicioView: View {
    let perfil: Perfil
    @ObservedObject var perfilVm: Pantalla<PerfilViewModel, KotlinBoolean>
    let alCambiarContrasena: () -> Void
    @State private var pestana = 0
    @StateObject private var enlace = ObservadoOpcional(ControlViewModels.shared.buzon().qr)
    // Avisos vive aquí: la pestaña muestra cuántos no ha leído. Sin push todavía (SP-05): se recarga
    // al volver a la app y cada 2 minutos. InicioView se crea de nuevo para cada persona (`.id` en RaizControl).
    @StateObject private var avisos = Pantalla(ControlViewModels.shared.avisos()) { $0.ui }
    @Environment(\.scenePhase) private var fase

    var body: some View {
        TabView(selection: $pestana) {
            NavigationStack {
                // Un ViewModel por persona: si cierra sesión y entra otra, no ve el día de la anterior.
                HoyView(nombre: primerNombre).id(perfil.usuario.id)
            }
            .tabItem { Label("Hoy", systemImage: "house.fill") }
            .tag(0)
            NavigationStack { RegistrosView() }
                .tabItem { Label("Registros", systemImage: "calendar") }
                .tag(1)
            NavigationStack {
                AvisosView(p: avisos) { destino in
                    if case .registros = onEnum(of: destino) { pestana = 1 } else { pestana = 0 }
                }
            }
            .tabItem { Label("Avisos", systemImage: "bell.fill") }
            .badge(avisos.ui.insignia.map { Text($0) })
            .tag(2)
            NavigationStack { PerfilView(perfil: perfil, p: perfilVm, alCambiarContrasena: alCambiarContrasena) }
                .tabItem { Label("Perfil", systemImage: "person.fill") }
                .tag(3)
        }
        // Llegó el QR del kiosco por enlace: a la pestaña Hoy, que es la que marca.
        .onChange(of: enlace.valor) { _, v in if v != nil { pestana = 0 } }
        .onChange(of: fase) { _, f in if f == .active { avisos.vm.cargar() } }
        .task {
            while !Task.isCancelled {
                try? await Task.sleep(for: .seconds(120))
                avisos.vm.cargar()
            }
        }
    }

    private var primerNombre: String { perfil.usuario.nombre.split(separator: " ").first.map(String.init) ?? perfil.usuario.nombre }
}
