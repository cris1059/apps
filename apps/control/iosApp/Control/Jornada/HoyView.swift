import SwiftUI
import ControlKit

/// Pestaña Hoy (SP-03): reloj del servidor, estado del día y marcaje con GPS o con el QR del kiosco.
/// Toda la lógica está en `HoyViewModel` (compartido con Android).
struct HoyView: View {
    let nombre: String
    /// «Pedir corrección» de un rechazado: Inicio abre la hoja de Registros con ese marcaje.
    var alCorregirRechazado: (Marcaje) -> Void = { _ in }
    @StateObject private var p = Pantalla(ControlViewModels.shared.hoy()) { $0.ui }
    @StateObject private var enlace = ObservadoOpcional(ControlViewModels.shared.buzon().qr)
    @StateObject private var permiso = PermisoUbicacion()
    @State private var escaneando = false
    @Environment(\.scenePhase) private var fase
    @Environment(\.openURL) private var abrir
    @ScaledMetric(relativeTo: .largeTitle) private var tamanoReloj: CGFloat = 48

    var body: some View {
        let ui = p.ui
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.l) {
                if let d = ui.datos {
                    contenido(ui, d)
                } else if let error = ui.errorCarga {
                    AvisoTono(t: TextoConTono(texto: error, tono: .error))
                    BotonReintentar(alPulsar: p.vm.reintentar)
                } else {
                    // Indicador y texto en un solo elemento para VoiceOver.
                    HStack(spacing: Espacio.m) { ProgressView(); Text(TextosHoyKt.HOY_CARGANDO).foregroundStyle(Color.acTexto3) }
                        .accessibilityElement(children: .combine)
                }
            }
            .padding(Espacio.xl)
        }
        .background(Color.acFondo)
        .navigationTitle(TextosHoyKt.saludoHoy(nombre: nombre))
        .refreshable { try? await p.vm.recargar() }
        .sheet(isPresented: $escaneando) { HojaLectorQR(alLeer: p.vm.alLeerQR(texto:)) }
        .onAppear { permiso.alNegar = { p.vm.permisoUbicacionNegado() } }
        // Recarga al volver a la app y cada minuto; el resultado del último marcaje no sigue a la vista horas después.
        .onChange(of: fase) { _, f in
            if f == .active { p.vm.cargar() }
            if f == .background { p.vm.descartarAviso() }
        }
        .task {
            while !Task.isCancelled {
                try? await Task.sleep(for: .seconds(60))
                p.vm.cargar()
            }
        }
        // El QR del kiosco escaneado con la cámara normal abrió la app.
        // Sin aceptar antes el aviso de ubicación no se usa: el enlace espera a que lo acepte.
        .onChange(of: EnlaceListo(enlace: enlace.valor as String?, cargado: ui.datos?.aceptoUbicacion == true), initial: true) { _, e in
            if e.enlace != nil, e.cargado { permiso.conUbicacion { p.vm.usarEnlace() } }
        }
        .onChange(of: ui.aviso?.texto) { _, _ in
            switch ui.aviso?.tono {
            case .ok: UINotificationFeedbackGenerator().notificationOccurred(.success)
            case .error: UINotificationFeedbackGenerator().notificationOccurred(.error)
            default: break
            }
        }
    }

    @ViewBuilder
    private func contenido(_ ui: HoyUi, _ d: Hoy) -> some View {
        Text(TextosJornadaKt.fechaLarga(fecha: d.fecha).capitalizandoPrimera).foregroundStyle(Color.acTexto3)

        if let errorRecarga = ui.errorRecarga {
            AvisoTono(t: TextoConTono(texto: errorRecarga, tono: .error))
        }

        if !d.registraJornada {
            AvisoTono(t: TextoConTono(texto: ui.textoSinJornada, tono: .info))
        } else {
            // Reloj y estado
            TimelineView(.periodic(from: .now, by: 1)) { ctx in
                let ahora = Int64(ctx.date.timeIntervalSince1970 * 1000)
                VStack(spacing: Espacio.s) {
                    // Formato del sistema (12 o 24 h); la letra crece con el tamaño de texto.
                    Text(TextosJornadaKt.formatoHora(hhmm: ui.horaServidor(ahoraMs: ahora), de24: usa24Horas))
                        .font(.ac(tamano: tamanoReloj, .bold, titulo: true).monospacedDigit())
                        .lineLimit(1)
                        .minimumScaleFactor(0.5)
                    if let e = ui.estado(ahoraMs: ahora, de24: usa24Horas) { Etiqueta(t: e) }
                    if ui.qr != nil {
                        Etiqueta(t: TextoConTono(texto: TextosHoyKt.HOY_MARCANDO_CON_QR, tono: .info))
                        BotonTexto(texto: TextosHoyKt.HOY_BOTON_CANCELAR_QR, alPulsar: p.vm.cancelarQR)
                    }
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, Espacio.l)
                .background(Color.acTarjeta, in: RoundedRectangle(cornerRadius: Radio.grande))
            }

            if !d.aceptoUbicacion {
                Tarjeta {
                    VStack(alignment: .leading, spacing: Espacio.s) {
                        Text(TextosJornadaKt.TITULO_AVISO_UBICACION).font(.ac(.body, .semibold))
                        Text(TextosJornadaKt.TEXTO_AVISO_UBICACION).font(.ac(.callout)).foregroundStyle(Color.acTexto3)
                        BotonTexto(texto: TextosHoyKt.HOY_BOTON_AVISO_PRIVACIDAD) { abrir(URL(string: TextosJornadaKt.URL_AVISO_PRIVACIDAD)!) }
                        BotonPrincipal(texto: TextosHoyKt.HOY_BOTON_ACEPTO_AVISO, cargando: ui.aceptandoAviso, alPulsar: p.vm.aceptarAvisoUbicacion)
                    }
                    .padding(.vertical, Espacio.s)
                }
            } else {
                VStack(spacing: Espacio.s) {
                    ForEach(ui.botones, id: \.self) { tipo in
                        BotonMarcar(
                            texto: ui.marcando == tipo ? (ui.paso?.texto ?? tipo.accion) : tipo.accion,
                            icono: icono(tipo),
                            principal: ui.esPrincipal(tipo: tipo),
                            cargando: ui.marcando == tipo,
                            habilitado: ui.marcando == nil
                        ) { permiso.conUbicacion { p.vm.marcar(tipo: tipo) } }
                    }
                    if ui.puedeEscanearQR {
                        BotonMarcar(texto: TextosHoyKt.HOY_BOTON_MARCAR_CON_QR, icono: "qrcode.viewfinder", principal: ui.botones.isEmpty,
                                    cargando: false, habilitado: ui.marcando == nil) {
                            // Primero el permiso: tras leer el QR se marca de inmediato.
                            permiso.conUbicacion {
                                if LectorQR.disponible { escaneando = true } else { p.vm.mostrarError(mensaje: TextosHoyKt.HOY_SIN_LECTOR_QR) }
                            }
                        }
                    }
                    if let nota = ui.notaKiosco { Nota(texto: nota) }
                    if let t = d.terminada {
                        Nota(texto: TextosHoyKt.notaJornadaTerminada(entrada: t.entrada, salida: t.salida, de24: usa24Horas))
                    }
                }
            }

            if let aviso = ui.aviso {
                AvisoTono(t: aviso)
                if ui.permisoNegado {
                    BotonTexto(texto: TextosHoyKt.HOY_BOTON_ABRIR_AJUSTES) { abrir(URL(string: UIApplication.openSettingsURLString)!) }
                }
            }

            TimelineView(.periodic(from: .now, by: 1)) { ctx in
                Tarjeta {
                    Dato(etiqueta: TextosHoyKt.HOY_ETIQUETA_LUGAR, valor: TextosJornadaKt.textoLugar(d: d))
                    Divider()
                    Dato(etiqueta: TextosHoyKt.HOY_ETIQUETA_TURNO, valor: TextosJornadaKt.textoTurno(d: d, de24: usa24Horas))
                    Divider()
                    Dato(etiqueta: TextosHoyKt.HOY_ETIQUETA_TIEMPO_TRABAJADO,
                         valor: TextosJornadaKt.reloj(segundos: ui.segundosTrabajados(ahoraMs: Int64(ctx.date.timeIntervalSince1970 * 1000))))
                }
            }

            Text(TextosHoyKt.HOY_TITULO_REGISTROS).font(.ac(.headline, .semibold)).accessibilityAddTraits(.isHeader)
            // Lo más reciente arriba, como la web.
            let registros = ui.registrosRecientesPrimero
            if registros.isEmpty {
                Text(TextosHoyKt.HOY_SIN_REGISTROS).foregroundStyle(Color.acTexto3)
            } else {
                Tarjeta {
                    ForEach(Array(registros.enumerated()), id: \.offset) { i, m in
                        if i > 0 { Divider() }
                        Registro(m: m)
                    }
                }
            }
            // Rechazados por quien administra (C8): no cuentan en la jornada; se puede pedir una corrección.
            if !ui.rechazadosDeHoy.isEmpty { ListaRechazados(rechazados: ui.rechazadosDeHoy, alCorregir: alCorregirRechazado) }
            // Marcajes hechos sin red que esperan en el teléfono (se envían solos al volver la señal).
            if let pendientes = ui.notaPendientes {
                Label(pendientes, systemImage: "icloud.slash")
                    .font(.ac(.footnote, .semibold))
                    .foregroundStyle(Color.acTexto3)
            }
            Text(TextosHoyKt.HOY_NOTA_REGISTROS).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
        }
    }

    private func icono(_ tipo: TipoMarcaje) -> String? {
        switch tipo {
        case .entrada: "play.fill"
        case .salida: "rectangle.portrait.and.arrow.right"
        default: nil
        }
    }
}

private struct EnlaceListo: Equatable {
    let enlace: String?
    let cargado: Bool
}

private struct BotonMarcar: View {
    let texto: String
    let icono: String?
    let principal: Bool
    let cargando: Bool
    let habilitado: Bool
    let alPulsar: () -> Void

    var body: some View {
        Button(action: alPulsar) {
            HStack(spacing: Espacio.s) {
                if cargando { ProgressView().tint(principal ? Color.acBlanco : Color.acTexto) }
                else if let icono { Image(systemName: icono) }
                Text(texto).font(.ac(.body, .semibold))
            }
            .frame(maxWidth: .infinity, minHeight: Altura.boton)
        }
        .foregroundStyle(principal ? Color.acBlanco : Color.acTexto)
        .background(principal ? Color.acNegro : Color.clear, in: Capsule())
        .overlay(Capsule().stroke(principal ? Color.clear : Color.acBorde))
        .opacity(habilitado || cargando ? 1 : Opacidad.deshabilitado)
        .disabled(!habilitado)
        // Mientras marca, VoiceOver anuncia el paso en curso («Obteniendo tu ubicación…», «Guardando…»).
        .onChange(of: texto) { _, nuevo in
            if cargando { UIAccessibility.post(notification: .announcement, argument: nuevo) }
        }
    }
}

extension String {
    var capitalizandoPrimera: String { prefix(1).uppercased() + dropFirst() }
}
