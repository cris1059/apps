import SwiftUI
import ControlKit

/// PIN del kiosco: con su número de empleado y este PIN marca en la tableta de la sucursal.
struct PinView: View {
    @StateObject private var p = Pantalla(ControlViewModels.shared.pin()) { $0.ui }
    @Environment(\.dismiss) private var cerrar

    var body: some View {
        let ui = p.ui
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: Espacio.l) {
                    if let listo = ui.listo {
                        AvisoTono(t: TextoConTono(
                            texto: listo.isEmpty ? "Listo. Tu PIN nuevo ya funciona en el kiosco."
                                : "Listo. En el kiosco escribe tu número de empleado (\(listo)) y tu PIN nuevo.",
                            tono: .ok))
                        BotonPrincipal(texto: "Cerrar") { cerrar() }
                    } else {
                        Text("Con tu número de empleado y este PIN marcas en la tableta de tu sucursal. Son 4 a 6 números, ni repetidos ni seguidos.")
                            .foregroundStyle(Color.acTexto3)
                        Campo(etiqueta: "PIN nuevo", valor: ui.pin, alCambiar: p.vm.cambiarPin(v:), secreto: true, teclado: .numberPad)
                        Campo(etiqueta: "Confirma el PIN", valor: ui.confirmacion, alCambiar: p.vm.cambiarConfirmacion(v:), secreto: true, teclado: .numberPad)
                        Campo(etiqueta: "Tu contraseña", valor: ui.contrasena, alCambiar: p.vm.cambiarContrasena(v:), secreto: true,
                              contenido: .password, alEnviar: p.vm.guardar)
                        MensajeError(texto: ui.error)
                        BotonPrincipal(texto: "Guardar PIN", cargando: ui.enviando, alPulsar: p.vm.guardar)
                    }
                }
                .padding(Espacio.xl)
            }
            .background(Color.acFondo)
            .navigationTitle("PIN del kiosco")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Cancelar") { cerrar() }.foregroundStyle(Color.acTexto) } }
        }
    }
}
