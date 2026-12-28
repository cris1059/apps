import SwiftUI
import ControlKit

/// Verificación en dos pasos desde Perfil (C2). `activar`: QR de la app autenticadora → código → códigos de respaldo.
/// Si no, pide contraseña (si la tiene) y un código para desactivarla.
struct DosPasosCuentaView: View {
    let activar: Bool
    @StateObject private var p = Pantalla(ControlViewModels.shared.cuentaDosPasos()) { $0.ui }
    @Environment(\.dismiss) private var cerrar
    @State private var copiado = false

    var body: some View {
        let ui = p.ui
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: Espacio.l) { contenido(ui) }
                    .padding(Espacio.xl)
            }
            .scrollDismissesKeyboard(.interactively)
            // Botones fijos abajo, siempre visibles sobre el teclado; el error junto a ellos.
            .safeAreaInset(edge: .bottom) {
                VStack(spacing: Espacio.s) { botones(ui) }
                    .padding(.horizontal, Espacio.xl)
                    .padding(.vertical, Espacio.m)
                    .background(Color.acFondo)
            }
            .background(Color.acFondo)
            .navigationTitle(ui.paso == .desactivar ? TextosSeguridadKt.TITULO_DESACTIVAR_DOS_PASOS : TextosSeguridadKt.TITULO_ACTIVAR_DOS_PASOS)
            .navigationBarTitleDisplayMode(.inline)
        }
        // Con los códigos a la vista no se cierra deslizando: hay que confirmar «Ya los guardé».
        .interactiveDismissDisabled(ui.paso == .respaldo || ui.enviando)
        .onAppear { if activar { p.vm.empezarActivar() } else { p.vm.empezarDesactivar() } }
        .onChange(of: ui.paso) { _, paso in if paso == .listo { cerrar() } }
    }

    @ViewBuilder
    private func contenido(_ ui: CuentaDosPasosUi) -> some View {
        switch ui.paso {
        case .cargando, .listo:
            ProgressView().frame(maxWidth: .infinity, minHeight: 160)
        case .error:
            MensajeError(texto: ui.error)
        case .escanear:
            Text(TextosSeguridadKt.TEXTO_ACTIVAR_DOS_PASOS).foregroundStyle(Color.acTexto3)
            VStack(alignment: .leading, spacing: Espacio.xs) {
                Text(TextosSeguridadKt.DOS_PASOS_PASO_1)
                Text(TextosSeguridadKt.DOS_PASOS_PASO_2)
                Text(TextosSeguridadKt.DOS_PASOS_PASO_3)
            }
            // QR negro sobre blanco con margen: lo lee la cámara de la app autenticadora.
            CodigoQR(valor: ui.enlace, descripcion: TextosSeguridadKt.DOS_PASOS_ETIQUETA_QR)
                .frame(width: 200, height: 200)
                .padding(Espacio.l)
                .background(Color.acBlanco, in: RoundedRectangle(cornerRadius: Radio.medio))
                .frame(maxWidth: .infinity)
            Text(TextosSeguridadKt.DOS_PASOS_CLAVE).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
            Text(ui.secreto).font(.ac(.body).monospaced()).textSelection(.enabled)
            Button { copiar(ui.secreto) } label: {
                Text(TextosSeguridadKt.BOTON_COPIAR_CLAVE).font(.ac(.subheadline, .semibold)).padding(.horizontal, Espacio.l).frame(minHeight: Altura.tactil)
            }
            .buttonStyle(EstiloBotonAC(variante: .secundario))
            Campo(etiqueta: TextosSeguridadKt.ETIQUETA_CODIGO_6, valor: ui.codigo, alCambiar: p.vm.cambiarCodigo(v:),
                  teclado: .numberPad, contenido: .oneTimeCode, tecla: .done, alEnviar: p.vm.confirmar)
            if copiado { Text(TextosSeguridadKt.TEXTO_COPIADO).font(.ac(.footnote)).foregroundStyle(Color.acTexto3) }
        case .respaldo:
            Text(TextosSeguridadKt.TITULO_DOS_PASOS_ACTIVADA).font(.ac(.title3, .bold)).accessibilityAddTraits(.isHeader)
            Text(TextosSeguridadKt.TEXTO_CODIGOS_RESPALDO).foregroundStyle(Color.acTexto3)
            VStack(alignment: .leading, spacing: Espacio.xs) {
                ForEach(ui.codigos, id: \.self) { Text($0).font(.ac(.body).monospaced()) }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(Espacio.l)
            .background(Color.acTexto.opacity(Opacidad.superficieTenue), in: RoundedRectangle(cornerRadius: Radio.medio))
            .textSelection(.enabled)
            .accessibilityElement(children: .combine)
            let texto = TextosSeguridadKt.textoCodigosRespaldo(codigos: ui.codigos)
            Button { copiar(texto) } label: {
                Text(TextosSeguridadKt.BOTON_COPIAR_CODIGOS).font(.ac(.body, .semibold)).frame(maxWidth: .infinity, minHeight: Altura.boton)
            }
            .buttonStyle(EstiloBotonAC(variante: .secundario))
            ShareLink(item: texto) {
                Text(TextosSeguridadKt.BOTON_COMPARTIR_CODIGOS).font(.ac(.body, .semibold)).frame(maxWidth: .infinity, minHeight: Altura.boton)
            }
            .buttonStyle(EstiloBotonAC(variante: .secundario))
            if copiado { Text(TextosSeguridadKt.TEXTO_COPIADO).font(.ac(.footnote)).foregroundStyle(Color.acTexto3) }
        case .desactivar:
            Text(ui.pideContrasena ? TextosSeguridadKt.TEXTO_DESACTIVAR_DOS_PASOS : TextosSeguridadKt.TEXTO_DESACTIVAR_DOS_PASOS_SIN_CONTRASENA)
                .foregroundStyle(Color.acTexto3)
            if ui.pideContrasena {
                Campo(etiqueta: TextosSesionKt.ETIQUETA_CONTRASENA, valor: ui.contrasena, alCambiar: p.vm.cambiarContrasena(v:),
                      secreto: true, contenido: .password)
            }
            Campo(etiqueta: TextosSeguridadKt.ETIQUETA_CODIGO_6, valor: ui.codigo, alCambiar: p.vm.cambiarCodigo(v:),
                  teclado: .numberPad, contenido: .oneTimeCode, tecla: .done, alEnviar: p.vm.desactivar)
        }
    }

    @ViewBuilder
    private func botones(_ ui: CuentaDosPasosUi) -> some View {
        switch ui.paso {
        case .escanear:
            MensajeError(texto: ui.error)
            BotonPrincipal(texto: TextosSeguridadKt.BOTON_ACTIVAR, habilitado: ui.puedeConfirmar, cargando: ui.enviando, alPulsar: p.vm.confirmar)
            BotonTexto(texto: TextosSeguridadKt.BOTON_AHORA_NO, alPulsar: terminar)
        case .respaldo:
            BotonPrincipal(texto: TextosSeguridadKt.BOTON_YA_LOS_GUARDE, alPulsar: terminar)
        case .desactivar:
            MensajeError(texto: ui.error)
            BotonPrincipal(texto: TextosSeguridadKt.BOTON_DESACTIVAR, habilitado: ui.puedeDesactivar, cargando: ui.enviando, alPulsar: p.vm.desactivar)
            BotonTexto(texto: TextosSesionKt.BOTON_CANCELAR, alPulsar: terminar)
        case .error:
            BotonPrincipal(texto: TextosComunesKt.BOTON_REINTENTAR, alPulsar: p.vm.empezarActivar)
            BotonTexto(texto: TextosPerfilKt.BOTON_CERRAR, alPulsar: terminar)
        default:
            EmptyView()
        }
    }

    private func terminar() {
        p.vm.terminar()
        cerrar()
    }

    private func copiar(_ texto: String) {
        UIPasteboard.general.string = texto
        copiado = true
    }
}
