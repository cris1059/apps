import SwiftUI
import ControlKit

struct PerfilView: View {
    let perfil: Perfil
    @ObservedObject var p: Pantalla<PerfilViewModel, KotlinBoolean>
    let alCambiarContrasena: () -> Void
    /// Resultado de cambiar la contraseña: se muestra al volver y se descarta al salir de Perfil.
    @StateObject private var aviso: ObservadoOpcional<String>
    @State private var error: String?
    @State private var pin = false
    /// Marcajes sin enviar: pregunta antes de salir (`PerfilViewModel.pedirCerrarSesion`).
    @StateObject private var confirmacion: ObservadoOpcional<ConfirmacionSalida>
    @StateObject private var comprobando: Observado<KotlinBoolean>

    init(perfil: Perfil, p: Pantalla<PerfilViewModel, KotlinBoolean>, alCambiarContrasena: @escaping () -> Void) {
        self.perfil = perfil
        self.p = p
        self.alCambiarContrasena = alCambiarContrasena
        _aviso = StateObject(wrappedValue: ObservadoOpcional(p.vm.aviso))
        _confirmacion = StateObject(wrappedValue: ObservadoOpcional(p.vm.confirmacionSalida))
        _comprobando = StateObject(wrappedValue: Observado(p.vm.comprobandoSalida))
    }

    var body: some View {
        let u = perfil.usuario
        ScrollView {
            VStack(spacing: Espacio.l) {
                if let texto = aviso.valor { AvisoTono(t: TextoConTono(texto: texto, tono: .ok)) }
                Tarjeta {
                    Dato(etiqueta: TextosPerfilKt.ETIQUETA_NOMBRE, valor: u.nombre)
                    if let c = u.correo { Dato(etiqueta: TextosSesionKt.ETIQUETA_CORREO, valor: c) }
                    Dato(etiqueta: TextosPerfilKt.ETIQUETA_ROL, valor: TextosPerfilKt.nombreRol(rol: u.rol))
                    if let pu = u.puesto { Dato(etiqueta: TextosPerfilKt.ETIQUETA_PUESTO, valor: pu) }
                    if let n = u.numeroEmpleado { Dato(etiqueta: TextosPerfilKt.ETIQUETA_NUMERO_EMPLEADO, valor: n) }
                    Dato(etiqueta: TextosPerfilKt.ETIQUETA_EMPRESA, valor: perfil.empresa.nombre)
                }
                Tarjeta {
                    Button(action: alCambiarContrasena) {
                        Text(TextosPerfilKt.FILA_CAMBIAR_CONTRASENA).frame(maxWidth: .infinity, minHeight: Altura.tactil, alignment: .leading).padding(.vertical, Espacio.s).contentShape(Rectangle())
                    }
                    .foregroundStyle(Color.acTexto)
                    Divider()
                    if u.registraJornada {
                        Button { pin = true } label: {
                            Text(TextosPerfilKt.FILA_PIN_KIOSCO).frame(maxWidth: .infinity, minHeight: Altura.tactil, alignment: .leading).padding(.vertical, Espacio.s).contentShape(Rectangle())
                        }
                        .foregroundStyle(Color.acTexto)
                        Divider()
                    }
                    if Biometria.disponible {
                        Toggle(isOn: Binding(get: { p.ui.boolValue }, set: cambiar)) {
                            VStack(alignment: .leading) {
                                Text(TextosPerfilKt.ETIQUETA_BIOMETRIA)
                                Text(TextosPerfilKt.AYUDA_BIOMETRIA).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                            }
                        }
                        .tint(Color.acNegro)
                        .padding(.vertical, Espacio.s)
                        .frame(minHeight: Altura.tactil)
                    } else {
                        Text(TextosPerfilKt.TEXTO_SIN_BIOMETRIA)
                            .font(.ac(.footnote)).foregroundStyle(Color.acTexto3).padding(.vertical, Espacio.s)
                    }
                }
                MensajeError(texto: error)
                Button(action: p.vm.pedirCerrarSesion) {
                    Text(TextosPerfilKt.BOTON_CERRAR_SESION).frame(maxWidth: .infinity, minHeight: Altura.boton)
                }
                .disabled(comprobando.valor.boolValue)
                .foregroundStyle(Color.acTexto)
                .overlay(Capsule().stroke(Color.acBorde))
                Text("Versión \(version)").font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
            }
            .padding(Espacio.xl)
        }
        .background(Color.acFondo)
        .navigationTitle(TextosPerfilKt.TITULO_PERFIL)
        .onDisappear { p.vm.descartarAviso() }
        .alert(
            confirmacion.valor?.titulo ?? "",
            isPresented: Binding(get: { confirmacion.valor != nil }, set: { if !$0 { p.vm.cancelarSalida() } }),
            presenting: confirmacion.valor
        ) { c in
            Button(c.confirmar, role: .destructive) { p.vm.confirmarSalida() }
            Button(c.cancelar, role: .cancel) { p.vm.cancelarSalida() }
        } message: { c in
            Text(c.texto)
        }
        .sheet(isPresented: $pin) {
            PinView(sinContrasena: u.conContrasena?.boolValue == false, alCrearContrasena: {
                pin = false
                alCambiarContrasena()
            })
        }
    }

    /// Para activarlo se confirma primero que funciona en este equipo.
    private func cambiar(_ activar: Bool) {
        error = nil
        guard activar else { p.vm.cambiarBiometria(activa: false); return }
        Task {
            let r = await Biometria.pedir(TextosPerfilKt.TITULO_ACTIVAR_BIOMETRIA)
            if r.ok { p.vm.cambiarBiometria(activa: true) } else { error = r.error }
        }
    }

    private var version: String {
        let i = Bundle.main.infoDictionary
        return "\(i?["CFBundleShortVersionString"] as? String ?? "") · \(i?["AMBIENTE"] as? String ?? "")"
    }
}
