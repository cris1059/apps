import SwiftUI
import ControlKit

struct EntrarView: View {
    let aviso: String?
    @StateObject private var p = Pantalla(ControlViewModels.shared.entrar()) { $0.ui }

    var body: some View {
        let ui = p.ui
        PantallaFormulario(titulo: "Inicia sesión", subtitulo: "Con el correo y la contraseña que te dio tu empresa.") {
            MensajeError(texto: aviso)
            Campo(etiqueta: "Correo", valor: ui.correo, alCambiar: p.vm.cambiarCorreo(v:),
                  teclado: .emailAddress, contenido: .username)
            Campo(etiqueta: "Contraseña", valor: ui.contrasena, alCambiar: p.vm.cambiarContrasena(v:),
                  secreto: true, contenido: .password, alEnviar: p.vm.entrar)
            MensajeError(texto: ui.error)
            BotonPrincipal(texto: "Entrar", habilitado: ui.puedeEnviar, cargando: ui.enviando, alPulsar: p.vm.entrar)
            Text("¿Olvidaste tu contraseña? Pídele al administrador de tu empresa que te envíe una temporal.")
                .font(.footnote).foregroundStyle(Color.acTexto3)
            // Tableta de la sucursal: se activa con el código de «Kioscos y dispositivos».
            BotonTexto(texto: "Usar este equipo como kiosco", alPulsar: ControlViewModels.shared.modoKiosco().empezarActivacion)
        }
    }
}
