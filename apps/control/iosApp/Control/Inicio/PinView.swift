import SwiftUI
import ControlKit

/// PIN del kiosco: con su número de empleado y este PIN marca en la tableta de la sucursal.
/// Quien entra solo desde Mi AvantCode (`sinContrasena`) primero crea una contraseña.
struct PinView: View {
    var sinContrasena = false
    var alCrearContrasena: () -> Void = {}
    @StateObject private var p = Pantalla(ControlViewModels.shared.pin()) { $0.ui }
    @Environment(\.dismiss) private var cerrar

    var body: some View {
        let ui = p.ui
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: Espacio.l) {
                    if sinContrasena {
                        Text(TextosPerfilKt.TITULO_PIN_SIN_CONTRASENA).font(.ac(.title3, .bold)).accessibilityAddTraits(.isHeader)
                        Text(TextosPerfilKt.TEXTO_PIN_SIN_CONTRASENA).foregroundStyle(Color.acTexto3)
                        BotonPrincipal(texto: TextosPerfilKt.BOTON_CREAR_CONTRASENA, alPulsar: alCrearContrasena)
                    } else if let listo = ui.listo {
                        AvisoTono(t: TextoConTono(texto: TextosPerfilKt.textoPinListo(numeroEmpleado: listo), tono: .ok))
                    } else {
                        Text(TextosPerfilKt.TEXTO_PIN).foregroundStyle(Color.acTexto3)
                        Campo(etiqueta: TextosPerfilKt.ETIQUETA_PIN_NUEVO, valor: ui.pin, alCambiar: p.vm.cambiarPin(v:), secreto: true, teclado: .numberPad)
                        Campo(etiqueta: TextosPerfilKt.ETIQUETA_PIN_CONFIRMAR, valor: ui.confirmacion, alCambiar: p.vm.cambiarConfirmacion(v:), secreto: true, teclado: .numberPad)
                        Campo(etiqueta: TextosPerfilKt.ETIQUETA_PIN_CONTRASENA, valor: ui.contrasena, alCambiar: p.vm.cambiarContrasena(v:), secreto: true,
                              contenido: .password, alEnviar: p.vm.guardar)
                    }
                }
                .padding(Espacio.xl)
            }
            .scrollDismissesKeyboard(.interactively)
            // El botón queda fijo abajo, siempre visible sobre el teclado.
            .safeAreaInset(edge: .bottom) {
                if !sinContrasena {
                    VStack(spacing: Espacio.s) {
                        if ui.listo != nil {
                            BotonPrincipal(texto: TextosPerfilKt.BOTON_CERRAR) { cerrar() }
                        } else {
                            MensajeError(texto: ui.error)
                            BotonPrincipal(texto: TextosPerfilKt.BOTON_GUARDAR_PIN, cargando: ui.enviando, alPulsar: p.vm.guardar)
                        }
                    }
                    .padding(.horizontal, Espacio.xl)
                    .padding(.vertical, Espacio.m)
                    .background(Color.acFondo)
                }
            }
            .background(Color.acFondo)
            .navigationTitle(TextosPerfilKt.TITULO_PIN)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(TextosSesionKt.BOTON_CANCELAR) { cerrar() }.foregroundStyle(Color.acTexto)
                }
            }
        }
    }
}
