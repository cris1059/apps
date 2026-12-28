import SwiftUI
import ControlKit

/// Vista de empleado (Plan Maestro §3): Hoy · Registros · Avisos · Perfil.
/// Quien gestiona la jornada (dueño, administrador, RH o supervisor) ve además «Equipo» (D7).
private enum Pestana: Hashable { case hoy, registros, equipo, avisos, perfil }

struct InicioView: View {
    let perfil: Perfil
    @ObservedObject var perfilVm: Pantalla<PerfilViewModel, KotlinBoolean>
    let alCambiarContrasena: () -> Void
    @State private var pestana = Pestana.hoy
    @StateObject private var enlace = ObservadoOpcional(ControlViewModels.shared.buzon().qr)
    // Avisos vive aquí: la pestaña muestra cuántos no ha leído. Sin push todavía (SP-05): se recarga
    // al volver a la app y cada 2 minutos. InicioView se crea de nuevo para cada persona (`.id` en RaizControl).
    @StateObject private var avisos = Pantalla(ControlViewModels.shared.avisos()) { $0.ui }
    // Registros vive aquí para que Hoy pueda abrir su hoja de corrección con un marcaje rechazado.
    @StateObject private var registros = Pantalla(ControlViewModels.shared.registros()) { $0.ui }
    // Por resolver vive aquí (como Avisos): la pestaña muestra cuántos pendientes hay. Solo existe para quien gestiona.
    @StateObject private var porResolver: PantallaOpcional<PorResolverViewModel, PorResolverUi>
    @State private var seccionEquipo = SeccionEquipo.porResolver
    @Environment(\.scenePhase) private var fase

    init(perfil: Perfil, perfilVm: Pantalla<PerfilViewModel, KotlinBoolean>, alCambiarContrasena: @escaping () -> Void) {
        self.perfil = perfil
        self.perfilVm = perfilVm
        self.alCambiarContrasena = alCambiarContrasena
        let gestiona = perfil.usuario.gestiona
        _porResolver = StateObject(wrappedValue: PantallaOpcional(gestiona ? ControlViewModels.shared.porResolver() : nil) { $0.ui })
    }

    var body: some View {
        TabView(selection: $pestana) {
            NavigationStack {
                // Un ViewModel por persona: si cierra sesión y entra otra, no ve el día de la anterior.
                HoyView(nombre: primerNombre, empresa: perfil.empresa.nombre) { m in
                    registros.vm.abrirCorreccion(marcaje: m)
                    pestana = .registros
                }
                .id(perfil.usuario.id)
            }
            .tabItem { Label(TextosAvisosKt.PESTANA_HOY, systemImage: "house.fill") }
            .tag(Pestana.hoy)
            NavigationStack { RegistrosView(p: registros) }
                .tabItem { Label(TextosAvisosKt.PESTANA_REGISTROS, systemImage: "calendar") }
                .tag(Pestana.registros)
            if let vm = porResolver.vm, let ui = porResolver.ui {
                NavigationStack { EquipoView(porResolver: vm, pendientes: ui, seccion: $seccionEquipo) }
                    .tabItem { Label(TextosEquipoKt.PESTANA_EQUIPO, systemImage: "person.2.fill") }
                    .badge(ui.insignia.map { Text($0) })
                    .tag(Pestana.equipo)
            }
            NavigationStack {
                AvisosView(p: avisos) { destino in
                    switch onEnum(of: destino) {
                    case .registros: pestana = .registros
                    // Avisos de gestión (F5): a la pestaña Equipo, en la sección que toca.
                    case .porResolver where porResolver.vm != nil: seccionEquipo = .porResolver; pestana = .equipo
                    case .equipoHoy where porResolver.vm != nil: seccionEquipo = .equipoHoy; pestana = .equipo
                    default: pestana = .hoy
                    }
                }
            }
            .tabItem { Label(TextosAvisosKt.PESTANA_AVISOS, systemImage: "bell.fill") }
            .badge(avisos.ui.insignia.map { Text($0) })
            .tag(Pestana.avisos)
            NavigationStack { PerfilView(perfil: perfil, p: perfilVm, alCambiarContrasena: alCambiarContrasena) }
                .tabItem { Label(TextosAvisosKt.PESTANA_PERFIL, systemImage: "person.fill") }
                .tag(Pestana.perfil)
        }
        // Pestaña activa: negro (el lima va de fondo, ver `AparienciaBarras`).
        .tint(Color.acNegro)
        // Llegó el QR del kiosco por enlace: a la pestaña Hoy, que es la que marca.
        .onChange(of: enlace.valor) { _, v in if v != nil { pestana = .hoy } }
        .onChange(of: fase) { _, f in
            if f == .active {
                avisos.vm.cargar()
                porResolver.vm?.cargar()
            }
        }
        .task {
            while !Task.isCancelled {
                try? await Task.sleep(for: .seconds(120))
                avisos.vm.cargar()
                porResolver.vm?.cargar()
            }
        }
    }

    private var primerNombre: String { perfil.usuario.nombre.split(separator: " ").first.map(String.init) ?? perfil.usuario.nombre }
}
