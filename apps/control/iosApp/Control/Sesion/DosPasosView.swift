import SwiftUI
import ControlKit

/// Código de la app autenticadora (6 dígitos, teclado numérico) o código de respaldo
/// (`ABCD-EF23`, letras y números): el botón cambia el teclado.
struct DosPasosView: View {
    @StateObject private var p = Pantalla(ControlViewModels.shared.dosPasos()) { $0.ui }
    @FocusState private var foco: Int?
    @State private var respaldo = false

    var body: some View {
        let ui = p.ui
        PantallaFormulario(titulo: TextosSesionKt.TITULO_DOS_PASOS, subtitulo: TextosSesionKt.SUBTITULO_DOS_PASOS) {
            Campo(etiqueta: respaldo ? TextosSesionKt.ETIQUETA_CODIGO_RESPALDO : TextosSesionKt.ETIQUETA_CODIGO,
                  valor: ui.codigo, alCambiar: p.vm.cambiarCodigo(v:),
                  teclado: respaldo ? .asciiCapable : .numberPad, contenido: respaldo ? nil : .oneTimeCode,
                  mayusculas: respaldo, ayuda: respaldo ? TextosSesionKt.AYUDA_CODIGO_RESPALDO : nil, esError: ui.error != nil,
                  foco: $foco, id: 0, tecla: .done, alEnviar: p.vm.verificar)
                .id(respaldo) // recrea el campo para que el sistema tome el teclado nuevo
            MensajeError(texto: ui.error)
            BotonPrincipal(texto: TextosSesionKt.BOTON_VERIFICAR, habilitado: ui.puedeEnviar, cargando: ui.enviando, alPulsar: p.vm.verificar)
            BotonTexto(texto: respaldo ? TextosSesionKt.BOTON_USAR_APP : TextosSesionKt.BOTON_USAR_RESPALDO) {
                p.vm.cambiarCodigo(v: "")
                respaldo.toggle()
            }
            BotonTexto(texto: TextosSesionKt.BOTON_VOLVER, alPulsar: p.vm.cancelar)
        }
        // Al abrir y al cambiar de modo se enfoca el campo: el teclado aparece de inmediato.
        // La espera corta deja que el campo recreado aparezca antes de enfocarlo.
        .task(id: respaldo) {
            try? await Task.sleep(for: .milliseconds(150))
            foco = 0
        }
    }
}
