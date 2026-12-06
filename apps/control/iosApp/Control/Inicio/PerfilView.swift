import SwiftUI
import ControlKit

struct PerfilView: View {
    let perfil: Perfil
    @ObservedObject var p: Pantalla<PerfilViewModel, KotlinBoolean>
    let alCambiarContrasena: () -> Void
    @State private var error: String?
    @State private var pin = false

    var body: some View {
        let u = perfil.usuario
        ScrollView {
            VStack(spacing: Espacio.l) {
                Tarjeta {
                    Dato(etiqueta: "Nombre", valor: u.nombre)
                    if let c = u.correo { Dato(etiqueta: "Correo", valor: c) }
                    if let pu = u.puesto { Dato(etiqueta: "Puesto", valor: pu) }
                    if let n = u.numeroEmpleado { Dato(etiqueta: "Número de empleado", valor: n) }
                    Dato(etiqueta: "Empresa", valor: perfil.empresa.nombre)
                }
                Tarjeta {
                    Button(action: alCambiarContrasena) {
                        Text("Cambiar contraseña").frame(maxWidth: .infinity, alignment: .leading).padding(.vertical, Espacio.m)
                    }
                    .foregroundStyle(Color.acTexto)
                    Divider()
                    if u.registraJornada {
                        Button { pin = true } label: {
                            Text("PIN del kiosco").frame(maxWidth: .infinity, alignment: .leading).padding(.vertical, Espacio.m)
                        }
                        .foregroundStyle(Color.acTexto)
                        Divider()
                    }
                    if Biometria.disponible {
                        Toggle(isOn: Binding(get: { p.ui.boolValue }, set: cambiar)) {
                            VStack(alignment: .leading) {
                                Text("Desbloquear con Face ID o código")
                                Text("Se pide al volver a abrir la app.").font(.footnote).foregroundStyle(Color.acTexto3)
                            }
                        }
                        .tint(Color.acNegro)
                        .padding(.vertical, Espacio.s)
                    } else {
                        Text("Este equipo no tiene Face ID, Touch ID ni código configurados.")
                            .font(.footnote).foregroundStyle(Color.acTexto3).padding(.vertical, Espacio.s)
                    }
                }
                MensajeError(texto: error)
                Button(action: p.vm.cerrarSesion) {
                    Text("Cerrar sesión").frame(maxWidth: .infinity, minHeight: 48)
                }
                .foregroundStyle(Color.acTexto)
                .overlay(Capsule().stroke(Color.acBorde))
                Text("Versión \(version)").font(.footnote).foregroundStyle(Color.acTexto3)
            }
            .padding(Espacio.xl)
        }
        .background(Color.acFondo)
        .navigationTitle("Perfil")
        .sheet(isPresented: $pin) { PinView() }
    }

    /// Para activarlo se confirma primero que funciona en este equipo.
    private func cambiar(_ activar: Bool) {
        guard activar else { p.vm.cambiarBiometria(activa: false); return }
        Task {
            let r = await Biometria.pedir("Activar el desbloqueo")
            if r.ok { p.vm.cambiarBiometria(activa: true) } else { error = r.error }
        }
    }

    private var version: String {
        let i = Bundle.main.infoDictionary
        return "\(i?["CFBundleShortVersionString"] as? String ?? "") · \(i?["AMBIENTE"] as? String ?? "")"
    }
}
