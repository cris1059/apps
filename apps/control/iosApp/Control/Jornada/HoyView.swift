import SwiftUI
import ControlKit

private let sinPermiso =
    "Para marcar, AvantCode Control necesita tu ubicación. Actívala en Ajustes › AvantCode Control › Ubicación › Al usar la app."
private let sinLector =
    "Este equipo no puede leer códigos QR con la cámara. Usa tu número y PIN en el kiosco, o marca con tu ubicación."

/// Pestaña Hoy (SP-03): reloj del servidor, estado del día y marcaje con GPS o con el QR del kiosco.
/// Toda la lógica está en `HoyViewModel` (compartido con Android).
struct HoyView: View {
    let nombre: String
    @StateObject private var p = Pantalla(ControlViewModels.shared.hoy()) { $0.ui }
    @StateObject private var enlace = ObservadoOpcional(ControlViewModels.shared.buzon().qr)
    @StateObject private var permiso = PermisoUbicacion()
    @State private var escaneando = false
    @Environment(\.scenePhase) private var fase
    @Environment(\.openURL) private var abrir

    var body: some View {
        let ui = p.ui
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.l) {
                if let d = ui.datos {
                    contenido(ui, d)
                } else if let error = ui.errorCarga {
                    AvisoTono(t: TextoConTono(texto: error, tono: .error))
                    Button("Reintentar", action: p.vm.reintentar).buttonStyle(.bordered)
                } else {
                    HStack(spacing: Espacio.m) { ProgressView(); Text("Cargando tu jornada…").foregroundStyle(Color.acTexto3) }
                }
            }
            .padding(Espacio.xl)
        }
        .background(Color.acFondo)
        .navigationTitle("Hola, \(nombre)")
        .refreshable { p.vm.cargar() }
        .sheet(isPresented: $escaneando) { HojaLectorQR(alLeer: p.vm.alLeerQR(texto:)) }
        .onAppear { permiso.alNegar = { p.vm.mostrarError(mensaje: sinPermiso) } }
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
        .onChange(of: EnlaceListo(enlace: enlace.valor as String?, cargado: ui.datos != nil), initial: true) { _, e in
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

        if !d.registraJornada {
            AvisoTono(t: TextoConTono(texto: "Tu empresa no te pidió registrar jornada. Si crees que es un error, avísale a quien administra.", tono: .info))
        } else {
            // Reloj y estado
            TimelineView(.periodic(from: .now, by: 1)) { ctx in
                let ahora = Int64(ctx.date.timeIntervalSince1970 * 1000)
                VStack(spacing: Espacio.s) {
                    Text(ui.horaServidor(ahoraMs: ahora))
                        .font(.system(size: 48, weight: .bold).monospacedDigit())
                    if let e = ui.estado(ahoraMs: ahora) { Etiqueta(t: e) }
                    if ui.qr != nil {
                        Etiqueta(t: TextoConTono(texto: "Marcando con el código QR del kiosco", tono: .info))
                        Button("Cancelar QR", action: p.vm.cancelarQR).foregroundStyle(Color.acTexto)
                    }
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, Espacio.l)
                .background(Color.acTarjeta, in: RoundedRectangle(cornerRadius: Radio.grande))
            }

            if !d.aceptoUbicacion {
                Tarjeta {
                    VStack(alignment: .leading, spacing: Espacio.s) {
                        Text(TextosJornadaKt.TITULO_AVISO_UBICACION).fontWeight(.semibold)
                        Text(TextosJornadaKt.TEXTO_AVISO_UBICACION).font(.callout).foregroundStyle(Color.acTexto3)
                        Button("Aviso de privacidad") { abrir(URL(string: TextosJornadaKt.URL_AVISO_PRIVACIDAD)!) }
                            .foregroundStyle(Color.acTexto)
                        BotonPrincipal(texto: "Entendido, acepto", cargando: ui.aceptandoAviso, alPulsar: p.vm.aceptarAvisoUbicacion)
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
                        BotonMarcar(texto: "Marcar con QR del kiosco", icono: "qrcode.viewfinder", principal: ui.botones.isEmpty,
                                    cargando: false, habilitado: ui.marcando == nil) {
                            // Primero el permiso: tras leer el QR se marca de inmediato.
                            permiso.conUbicacion {
                                if LectorQR.disponible { escaneando = true } else { p.vm.mostrarError(mensaje: sinLector) }
                            }
                        }
                    }
                    if let nota = ui.notaKiosco { Nota(texto: nota) }
                    if let t = d.terminada {
                        Nota(texto: "Tu jornada de hoy quedó registrada (de \(t.entrada) a \(t.salida)). Mañana podrás registrar tu entrada. Si marcaste tu salida por error, pide una corrección en Registros.")
                    }
                }
            }

            if let aviso = ui.aviso {
                AvisoTono(t: aviso)
                if aviso.texto == sinPermiso {
                    Button("Abrir ajustes") { abrir(URL(string: UIApplication.openSettingsURLString)!) }
                        .foregroundStyle(Color.acTexto)
                }
            }

            TimelineView(.periodic(from: .now, by: 1)) { ctx in
                Tarjeta {
                    Dato(etiqueta: "Lugar", valor: TextosJornadaKt.textoLugar(d: d))
                    Divider()
                    Dato(etiqueta: "Mi turno", valor: TextosJornadaKt.textoTurno(d: d))
                    Divider()
                    Dato(etiqueta: "Tiempo trabajado hoy",
                         valor: TextosJornadaKt.reloj(segundos: ui.segundosTrabajados(ahoraMs: Int64(ctx.date.timeIntervalSince1970 * 1000))))
                }
            }

            Text("Tus registros de hoy").font(.headline).accessibilityAddTraits(.isHeader)
            let registros = d.marcajes.isEmpty ? d.hoy : d.marcajes
            if registros.isEmpty {
                Text("Todavía no hay registros.").foregroundStyle(Color.acTexto3)
            } else {
                Tarjeta {
                    ForEach(Array(registros.enumerated()), id: \.offset) { i, m in
                        if i > 0 { Divider() }
                        Registro(m: m)
                    }
                }
            }
            Text("Cada registro guarda la hora y tu ubicación del momento.").font(.footnote).foregroundStyle(Color.acTexto3)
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
                Text(texto).fontWeight(.semibold)
            }
            .frame(maxWidth: .infinity, minHeight: 56)
        }
        .foregroundStyle(principal ? Color.acBlanco : Color.acTexto)
        .background(principal ? Color.acNegro : Color.clear, in: Capsule())
        .overlay(Capsule().stroke(principal ? Color.clear : Color.acBorde))
        .opacity(habilitado || cargando ? 1 : 0.5)
        .disabled(!habilitado)
    }
}

extension String {
    var capitalizandoPrimera: String { prefix(1).uppercased() + dropFirst() }
}
