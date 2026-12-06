import SwiftUI
import ControlKit

/// Primer acceso (obligatorio, sin «Cancelar») o cambio desde Perfil. Un ViewModel nuevo cada vez.
struct ContrasenaView: View {
    var alCerrarSesion: (() -> Void)? = nil
    var alTerminar: (() -> Void)? = nil
    @StateObject private var p = Pantalla(ControlViewModels.shared.contrasena()) { $0.ui }

    var body: some View {
        let ui = p.ui
        PantallaFormulario(
            titulo: ui.primerAcceso ? "Crea tu contraseña" : "Cambiar contraseña",
            subtitulo: ui.primerAcceso ? "Entraste con una contraseña temporal. Crea la tuya para continuar." : "Se cerrará tu sesión en los demás equipos."
        ) {
            MensajeError(texto: ui.error)
            if ui.pideActual {
                Campo(etiqueta: "Contraseña actual", valor: ui.actual, alCambiar: p.vm.cambiarActual(v:),
                      secreto: true, contenido: .password)
            }
            Campo(etiqueta: "Nueva contraseña", valor: ui.nueva, alCambiar: p.vm.cambiarNueva(v:),
                  secreto: true, contenido: .newPassword,
                  ayuda: ui.problema ?? "Al menos 8 caracteres, con letras y números.", esError: ui.problema != nil)
            Campo(etiqueta: "Confirma la contraseña", valor: ui.confirmar, alCambiar: p.vm.cambiarConfirmar(v:),
                  secreto: true, contenido: .newPassword,
                  ayuda: ui.noCoinciden ? "No coincide con la nueva contraseña." : nil, esError: ui.noCoinciden,
                  alEnviar: p.vm.guardar)
            BotonPrincipal(texto: "Guardar contraseña", habilitado: ui.puedeEnviar, cargando: ui.enviando, alPulsar: p.vm.guardar)
            if ui.primerAcceso {
                if let alCerrarSesion { BotonTexto(texto: "Salir", alPulsar: alCerrarSesion) }
            } else if let alTerminar {
                BotonTexto(texto: "Cancelar", alPulsar: alTerminar)
            }
        }
        .onChange(of: ui.guardada) { _, guardada in if guardada { alTerminar?() } }
    }
}
