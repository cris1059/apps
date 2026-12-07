import SwiftUI
import ControlKit

/// Pestaña Avisos (SP-04). `alIr` cambia de pestaña cuando el aviso lleva a Hoy o a Registros.
struct AvisosView: View {
    @ObservedObject var p: Pantalla<AvisosViewModel, AvisosUi>
    let alIr: (DestinoAviso) -> Void
    @Environment(\.openURL) private var abrir

    var body: some View {
        let ui = p.ui
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.l) {
                if let aviso = ui.aviso { AvisoTono(t: aviso) }
                if let error = ui.errorRecarga { AvisoTono(t: TextoConTono(texto: error, tono: .error)) }
                if let avisos = ui.avisos {
                    if avisos.isEmpty {
                        Tarjeta {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(TextosAvisosKt.AVISOS_VACIO_TITULO).font(.ac(.body, .semibold))
                                Text(TextosAvisosKt.AVISOS_VACIO_TEXTO)
                                    .font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                            }
                            .padding(.vertical, Espacio.m)
                        }
                    } else {
                        Tarjeta {
                            ForEach(Array(avisos.enumerated()), id: \.element.id) { i, a in
                                if i > 0 { Divider() }
                                FilaAviso(a: a, cuando: p.vm.hace(aviso: a)) { tocar(a) }
                            }
                        }
                    }
                } else if let error = ui.errorCarga {
                    AvisoTono(t: TextoConTono(texto: error, tono: .error))
                    BotonReintentar(alPulsar: p.vm.reintentar)
                } else {
                    HStack(spacing: Espacio.m) { ProgressView(); Text(TextosAvisosKt.AVISOS_CARGANDO).foregroundStyle(Color.acTexto3) }
                }

                if ui.esAdministrador, let pref = ui.preferencias {
                    Text(TextosAvisosKt.AVISOS_AUTOMATICOS_TITULO).font(.ac(.headline, .semibold)).accessibilityAddTraits(.isHeader)
                    Text(pref.canales.correo ? TextosAvisosKt.AVISOS_CANALES_CON_CORREO : TextosAvisosKt.AVISOS_CANALES_SIN_CORREO)
                        .font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                    Tarjeta {
                        ForEach(Array(pref.tipos.enumerated()), id: \.offset) { i, t in
                            if i > 0 { Divider() }
                            Toggle(isOn: Binding(get: { t.activo }, set: { p.vm.cambiarPreferencia(tipo: t.id, activo: $0) })) {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(t.titulo)
                                    Text(t.cuando).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                                }
                            }
                            .tint(Color.acNegro)
                            .disabled(ui.guardando != nil)
                            .padding(.vertical, Espacio.s)
                        }
                    }
                }
            }
            .padding(Espacio.xl)
        }
        .background(Color.acFondo)
        .navigationTitle(TextosAvisosKt.AVISOS_TITULO)
        .toolbar {
            if ui.noLeidos > 0 {
                ToolbarItem(placement: .topBarTrailing) { Button(TextosAvisosKt.AVISOS_MARCAR_TODOS, action: p.vm.marcarTodos).foregroundStyle(Color.acTexto) }
            }
        }
        .refreshable { try? await p.vm.recargar() }
        .onAppear { p.vm.cargar() }
    }

    private func tocar(_ a: ControlKit.Aviso) {
        p.vm.abrir(aviso: a)
        guard let d = p.vm.destino(aviso: a) else { return }
        switch onEnum(of: d) {
        case .web(let w): if let url = URL(string: w.url) { abrir(url) }
        default: alIr(d)
        }
    }
}

private struct FilaAviso: View {
    let a: ControlKit.Aviso
    let cuando: String
    let alPulsar: () -> Void
    var body: some View {
        Button(action: alPulsar) {
            HStack(alignment: .top, spacing: Espacio.m) {
                Circle().fill(a.leido ? Color.clear : Color.acNegro).frame(width: 8, height: 8).padding(.top, 7)
                VStack(alignment: .leading, spacing: 2) {
                    HStack(alignment: .firstTextBaseline) {
                        Text(a.titulo).font(.ac(.body, a.leido ? .regular : .bold))
                        Spacer()
                        if a.porCorreo {
                            Image(systemName: "envelope")
                                .font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                                .accessibilityLabel(TextosAvisosKt.AVISO_POR_CORREO)
                        }
                        Text(cuando).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                    }
                    Text(a.texto).font(.ac(.callout)).foregroundStyle(Color.acTexto3).multilineTextAlignment(.leading)
                }
            }
            .padding(.vertical, Espacio.m)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .foregroundStyle(Color.acTexto)
        .accessibilityElement(children: .combine)
        .accessibilityValue(a.leido ? TextosAvisosKt.AVISO_LEIDO : TextosAvisosKt.AVISO_NO_LEIDO)
    }
}
