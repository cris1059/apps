import SwiftUI
import ControlKit

struct DosPasosView: View {
    @StateObject private var p = Pantalla(ControlViewModels.shared.dosPasos()) { $0.ui }

    var body: some View {
        let ui = p.ui
        PantallaFormulario(titulo: "Verificación en dos pasos",
                           subtitulo: "Escribe el código de 6 dígitos de tu app autenticadora, o uno de tus códigos de respaldo.") {
            Campo(etiqueta: "Código", valor: ui.codigo, alCambiar: p.vm.cambiarCodigo(v:),
                  teclado: .numberPad, contenido: .oneTimeCode, esError: ui.error != nil, alEnviar: p.vm.verificar)
            MensajeError(texto: ui.error)
            BotonPrincipal(texto: "Verificar", habilitado: ui.puedeEnviar, cargando: ui.enviando, alPulsar: p.vm.verificar)
            BotonTexto(texto: "Volver", alPulsar: p.vm.cancelar)
        }
    }
}
