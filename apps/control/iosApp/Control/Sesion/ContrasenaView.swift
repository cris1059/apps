import SwiftUI
import ControlKit

/// Primer acceso (obligatorio, sin «Cancelar») o cambio desde Perfil. Un ViewModel nuevo cada vez.
struct ContrasenaView: View {
    var alCerrarSesion: (() -> Void)? = nil
    /// Al guardar recibe el aviso para Perfil; al cancelar, `nil`.
    var alTerminar: ((String?) -> Void)? = nil
    @StateObject private var p = Pantalla(ControlViewModels.shared.contrasena()) { $0.ui }
    @FocusState private var foco: Int?

    var body: some View {
        let ui = p.ui
        PantallaFormulario(
            titulo: TextosSesionKt.tituloContrasena(primerAcceso: ui.primerAcceso, pideActual: ui.pideActual),
            subtitulo: TextosSesionKt.subtituloContrasena(primerAcceso: ui.primerAcceso, pideActual: ui.pideActual)
        ) {
            if ui.pideActual {
                Campo(etiqueta: TextosSesionKt.ETIQUETA_CONTRASENA_ACTUAL, valor: ui.actual, alCambiar: p.vm.cambiarActual(v:),
                      secreto: true, contenido: .password, foco: $foco, id: 0, alEnviar: { foco = 1 })
            }
            Campo(etiqueta: TextosSesionKt.ETIQUETA_CONTRASENA_NUEVA, valor: ui.nueva, alCambiar: p.vm.cambiarNueva(v:),
                  secreto: true, contenido: .newPassword,
                  ayuda: ui.problema ?? TextosSesionKt.AYUDA_CONTRASENA_NUEVA, esError: ui.problema != nil,
                  foco: $foco, id: 1, alEnviar: { foco = 2 })
            Campo(etiqueta: TextosSesionKt.ETIQUETA_CONTRASENA_CONFIRMAR, valor: ui.confirmar, alCambiar: p.vm.cambiarConfirmar(v:),
                  secreto: true, contenido: .newPassword,
                  ayuda: ui.noCoinciden ? TextosSesionKt.ERROR_NO_COINCIDE : nil, esError: ui.noCoinciden,
                  foco: $foco, id: 2, tecla: .done, alEnviar: p.vm.guardar)
            MensajeError(texto: ui.error)
            BotonPrincipal(texto: TextosSesionKt.BOTON_GUARDAR_CONTRASENA, habilitado: ui.puedeEnviar, cargando: ui.enviando, alPulsar: p.vm.guardar)
            if ui.primerAcceso {
                if let alCerrarSesion { BotonTexto(texto: TextosSesionKt.BOTON_SALIR, alPulsar: alCerrarSesion) }
            } else if let alTerminar {
                BotonTexto(texto: TextosSesionKt.BOTON_CANCELAR, alPulsar: { alTerminar(nil) })
            }
        }
        .onChange(of: ui.guardada) { _, guardada in if guardada { alTerminar?(ui.aviso) } }
    }
}
