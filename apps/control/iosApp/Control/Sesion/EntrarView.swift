import SwiftUI
import ControlKit

struct EntrarView: View {
    let aviso: String?
    @StateObject private var p = Pantalla(ControlViewModels.shared.entrar()) { $0.ui }
    @FocusState private var foco: Int?
    @State private var olvide = false

    var body: some View {
        let ui = p.ui
        PantallaFormulario(titulo: TextosSesionKt.TITULO_ENTRAR, subtitulo: TextosSesionKt.SUBTITULO_ENTRAR, panel: true) {
            Campo(etiqueta: TextosSesionKt.ETIQUETA_CORREO, valor: ui.correo, alCambiar: p.vm.cambiarCorreo(v:),
                  teclado: .emailAddress, contenido: .username, foco: $foco, id: 0, alEnviar: { foco = 1 })
            Campo(etiqueta: TextosSesionKt.ETIQUETA_CONTRASENA, valor: ui.contrasena, alCambiar: p.vm.cambiarContrasena(v:),
                  secreto: true, contenido: .password, foco: $foco, id: 1, tecla: .go, alEnviar: p.vm.entrar)
            // El error va junto al botón que lo provoca, igual en Android e iOS.
            MensajeError(texto: ui.error ?? aviso)
            BotonPrincipal(texto: TextosSesionKt.BOTON_ENTRAR, habilitado: ui.puedeEnviar, cargando: ui.enviando, alPulsar: p.vm.entrar)
            BotonTexto(texto: TextosSesionKt.BOTON_OLVIDE) { olvide = true }
            // Tableta de la sucursal: se activa con el código de «Kioscos y dispositivos».
            BotonTexto(texto: TextosSesionKt.BOTON_USAR_KIOSCO, alPulsar: ControlViewModels.shared.modoKiosco().empezarActivacion)
            EnlacesLegales()
        }
        .sheet(isPresented: $olvide) { HojaOlvide() }
    }
}

/// «¿Olvidaste tu contraseña?»: los dos casos de la web (equipo o dueño).
private struct HojaOlvide: View {
    @Environment(\.dismiss) private var cerrar
    @Environment(\.openURL) private var abrir

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.l) {
                Text(TextosSesionKt.TITULO_OLVIDE).font(.ac(.title2, .bold)).foregroundStyle(Color.acTexto)
                    .accessibilityAddTraits(.isHeader)
                Text(TextosSesionKt.TEXTO_OLVIDE_EQUIPO).foregroundStyle(Color.acTexto)
                Text(TextosSesionKt.TEXTO_OLVIDE_DUENO).foregroundStyle(Color.acTexto)
                if let correo = URL(string: "mailto:\(TextosSesionKt.CORREO_CONTACTO)") {
                    Button { abrir(correo) } label: {
                        Text(TextosSesionKt.BOTON_ESCRIBIR_CONTACTO).font(.ac(.body, .semibold))
                            .frame(maxWidth: .infinity, minHeight: Altura.boton)
                    }
                    .buttonStyle(EstiloBotonAC(variante: .secundario))
                }
                BotonPrincipal(texto: TextosSesionKt.BOTON_VOLVER_ENTRAR) { cerrar() }
            }
            .padding(Espacio.xl)
        }
        .background(Color.acFondo.ignoresSafeArea())
        .presentationDetents([.medium, .large])
        .presentationCornerRadius(Radio.hoja)
    }
}
