import SwiftUI
import ControlKit

/// Pestaña Avisos (SP-04). `alIr` cambia de pestaña cuando el aviso lleva a Hoy o a Registros.
struct AvisosView: View {
    @ObservedObject var p: Pantalla<AvisosViewModel, AvisosUi>
    let alIr: (DestinoAviso) -> Void
    @Environment(\.openURL) private var abrir

    var body: some View {
        let ui = p.ui
        // Es una `List` (no un `ScrollView`) porque `swipeActions` solo existe en filas de lista (E4).
        List {
            // Avisos y botón fuera de las tarjetas: filas sin fondo ni separador.
            Group {
                if let aviso = ui.aviso { AvisoTono(t: aviso) }
                if let error = ui.errorRecarga { AvisoTono(t: TextoConTono(texto: error, tono: .error)) }
                // «Marcar todo como leído» va en el contenido (no en la barra) para llevar el patrón lima (D9).
                if ui.noLeidos > 0 {
                    Button(action: p.vm.marcarTodos) {
                        Text(TextosAvisosKt.AVISOS_MARCAR_TODOS).font(.ac(.subheadline, .semibold)).padding(.horizontal, Espacio.l).frame(minHeight: Altura.tactil)
                    }
                    .buttonStyle(EstiloBotonAC(variante: .secundario))
                    .frame(maxWidth: .infinity, alignment: .trailing)
                }
            }
            .filaLibre()

            if let avisos = ui.avisos {
                if avisos.isEmpty {
                    Tarjeta { Vacio(titulo: TextosAvisosKt.AVISOS_VACIO_TITULO, texto: TextosAvisosKt.AVISOS_VACIO_TEXTO) }
                        .filaLibre()
                } else {
                    // «Hoy» y «Anteriores» (E5).
                    ForEach(p.vm.grupos(avisos: avisos), id: \.titulo) { g in
                        Section {
                            ForEach(g.avisos, id: \.id) { a in
                                FilaAviso(
                                    a: a,
                                    texto: p.vm.texto(aviso: a, de24: usa24Horas),
                                    cuando: p.vm.hace(aviso: a),
                                    accion: TextosAvisosKt.accionAviso(destino: p.vm.destino(aviso: a)),
                                    alMarcarLeido: { p.vm.marcarLeido(aviso: a) }
                                ) { tocar(a) }
                            }
                        } header: {
                            Text(g.titulo).font(.ac(.subheadline, .semibold)).foregroundStyle(Color.acTexto3)
                                .textCase(nil)
                                .accessibilityAddTraits(.isHeader)
                        }
                    }
                }
            } else if let error = ui.errorCarga {
                Group {
                    AvisoTono(t: TextoConTono(texto: error, tono: .error))
                    BotonReintentar(alPulsar: p.vm.reintentar)
                }
                .filaLibre()
            } else {
                // Esqueleto con brillo (E3).
                EsqueletoLista(descripcion: TextosAvisosKt.AVISOS_CARGANDO).filaLibre()
            }

            if ui.esAdministrador, let pref = ui.preferencias {
                Section {
                    ForEach(Array(pref.tipos.enumerated()), id: \.offset) { _, t in
                        Toggle(isOn: Binding(get: { t.activo }, set: { p.vm.cambiarPreferencia(tipo: t.id, activo: $0) })) {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(t.titulo)
                                Text(t.cuando).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                            }
                        }
                        .tint(Color.acNegro)
                        .disabled(ui.guardando != nil)
                        .padding(.vertical, Espacio.s)
                        .listRowBackground(Color.acTarjeta)
                    }
                } header: {
                    VStack(alignment: .leading, spacing: Espacio.xs) {
                        Text(TextosAvisosKt.AVISOS_AUTOMATICOS_TITULO).font(.ac(.headline, .semibold)).foregroundStyle(Color.acTexto)
                            .accessibilityAddTraits(.isHeader)
                        Text(pref.canales.correo ? TextosAvisosKt.AVISOS_CANALES_CON_CORREO : TextosAvisosKt.AVISOS_CANALES_SIN_CORREO)
                            .font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                    }
                    .textCase(nil)
                }
            }
        }
        .listStyle(.insetGrouped)
        .scrollContentBackground(.hidden)
        .background(Color.acFondo)
        .entradaPantalla()
        .navigationTitle(TextosAvisosKt.AVISOS_TITULO)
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

private extension View {
    /// Fila de lista sin fondo, sin separador y con el margen de la pantalla (para avisos y tarjetas sueltas).
    func filaLibre() -> some View {
        listRowBackground(Color.clear)
            .listRowSeparator(.hidden)
            .listRowInsets(EdgeInsets(top: Espacio.xs, leading: 0, bottom: Espacio.xs, trailing: 0))
    }
}

private struct FilaAviso: View {
    let a: ControlKit.Aviso
    /// Texto con fechas en formato local (E12).
    let texto: String
    let cuando: String
    /// Adónde lleva tocar el aviso (B3): «Ver» o «Abrir en la web»; `nil` si no lleva a ningún lado.
    let accion: String?
    let alMarcarLeido: () -> Void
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
                    Text(texto).font(.acEtiqueta()).foregroundStyle(Color.acTexto3).multilineTextAlignment(.leading)
                    if let accion {
                        HStack(spacing: 2) {
                            Text(accion).font(.ac(.subheadline, .semibold))
                            Image(systemName: "chevron.right").font(.ac(.caption, .semibold))
                        }
                        .padding(.top, Espacio.xs)
                    }
                }
            }
            .padding(.vertical, Espacio.m)
            .frame(maxWidth: .infinity, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(EstiloFilaAC())
        .foregroundStyle(Color.acTexto)
        // Lo no leído lleva lima al 20 % además del punto (A4).
        .listRowBackground(ZStack { Color.acTarjeta; if !a.leido { Color.acLimaNoLeido } })
        .listRowInsets(EdgeInsets(top: 0, leading: Espacio.l, bottom: 0, trailing: Espacio.l))
        // E4: deslizar a la izquierda marca leído (solo no leídos). La fila no sale de la lista.
        .swipeActions(edge: .trailing, allowsFullSwipe: true) {
            if !a.leido {
                Button(action: alMarcarLeido) { Label(TextosAvisosKt.AVISO_MARCAR_LEIDO, systemImage: "checkmark") }
                    .tint(Color.acNegro)
            }
        }
        .accessibilityElement(children: .combine)
        .accessibilityValue(a.leido ? TextosAvisosKt.AVISO_LEIDO : TextosAvisosKt.AVISO_NO_LEIDO)
        // Misma acción para el lector de pantalla.
        .modifier(AccionMarcarLeido(activa: !a.leido, alMarcarLeido: alMarcarLeido))
    }
}

/// Acción personalizada de VoiceOver «Marcar como leído», solo en avisos no leídos (E4).
private struct AccionMarcarLeido: ViewModifier {
    let activa: Bool
    let alMarcarLeido: () -> Void
    func body(content: Content) -> some View {
        if activa {
            content.accessibilityAction(named: Text(TextosAvisosKt.AVISO_MARCAR_LEIDO), alMarcarLeido)
        } else {
            content
        }
    }
}
