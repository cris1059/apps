import SwiftUI
import ControlKit
import CoreImage.CIFilterBuiltins

/// Modo kiosco: la activación (con código) o la pantalla de la sucursal. Igual que `control.avantcode.mx/kiosco`.
struct KioscoView: View {
    @ObservedObject var p: Pantalla<KioscoViewModel, KioscoUi>
    let modo: ModoKiosco.Estado

    var body: some View {
        if modo == .activo { KioscoActivo(p: p) } else { ActivarKiosco(p: p) }
    }
}

private struct ActivarKiosco: View {
    @ObservedObject var p: Pantalla<KioscoViewModel, KioscoUi>

    var body: some View {
        let ui = p.ui
        PantallaFormulario(
            titulo: "Activar este kiosco",
            subtitulo: "Escribe el código que te dio quien administra AvantCode Control en «Kioscos y dispositivos». Vale 24 horas y una sola vez."
        ) {
            if let m = ui.mensaje { AvisoTono(t: m) }
            Campo(etiqueta: "Código de activación", valor: ui.codigo, alCambiar: p.vm.cambiarCodigo(v:),
                  teclado: .asciiCapable, alEnviar: p.vm.activar)
            BotonPrincipal(texto: "Activar", habilitado: ui.puedeActivar, cargando: ui.activando, alPulsar: p.vm.activar)
            BotonTexto(texto: "Volver a iniciar sesión", alPulsar: p.vm.cancelarActivacion)
            Text("En modo kiosco este equipo queda en la sucursal: cada persona marca con su número de empleado y su PIN, o escanea el QR con su celular.")
                .font(.footnote).foregroundStyle(Color.acTexto3)
        }
    }
}

private struct KioscoActivo: View {
    @ObservedObject var p: Pantalla<KioscoViewModel, KioscoUi>
    @Environment(\.horizontalSizeClass) private var clase
    @State private var confirmarSalida = false

    var body: some View {
        Group {
            if clase == .regular {
                HStack(spacing: Espacio.l) {
                    TarjetaKiosco { Encabezado(p: p, tamanoHora: 72, alSalir: { confirmarSalida = true }); QrKiosco(ui: p.ui, tamano: 260) }
                    TarjetaKiosco { Marcar(p: p) }
                }
                .padding(Espacio.l)
            } else {
                // Teléfono: el teclado primero (a la vista sin desplazar) y el QR al final.
                ScrollView {
                    VStack(spacing: Espacio.m) {
                        Encabezado(p: p, tamanoHora: 44, alSalir: { confirmarSalida = true })
                        TarjetaKiosco { Marcar(p: p) }
                        TarjetaKiosco { QrKiosco(ui: p.ui, tamano: 220) }
                    }
                    .padding(Espacio.l)
                }
            }
        }
        .background(Color.acFondo.ignoresSafeArea())
        // La pantalla no se apaga mientras sea kiosco.
        .onAppear { UIApplication.shared.isIdleTimerDisabled = true }
        .onDisappear { UIApplication.shared.isIdleTimerDisabled = false }
        // QR nuevo cada 25 s (cambia cada 30).
        .task {
            while !Task.isCancelled {
                p.vm.cargarEstado()
                try? await Task.sleep(for: .seconds(25))
            }
        }
        .onChange(of: p.ui.mensaje?.texto) { _, _ in
            switch p.ui.mensaje?.tono {
            case .ok: UINotificationFeedbackGenerator().notificationOccurred(.success)
            case .error: UINotificationFeedbackGenerator().notificationOccurred(.error)
            default: break
            }
        }
        .alert("¿Sacar este equipo del modo kiosco?", isPresented: $confirmarSalida) {
            Button("Salir del modo kiosco", role: .destructive) { p.vm.salirDelModo() }
            Button("Cancelar", role: .cancel) {}
        } message: {
            Text("Se borra la llave de este kiosco. Para volver a usarlo como kiosco vas a necesitar un código nuevo de «Kioscos y dispositivos».")
        }
    }
}

private struct TarjetaKiosco<Contenido: View>: View {
    @ViewBuilder let contenido: () -> Contenido
    var body: some View {
        VStack(spacing: Espacio.l) { contenido() }
            .padding(Espacio.xl)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Color.acTarjeta, in: RoundedRectangle(cornerRadius: Radio.grande))
    }
}

private struct Encabezado: View {
    @ObservedObject var p: Pantalla<KioscoViewModel, KioscoUi>
    let tamanoHora: CGFloat
    let alSalir: () -> Void

    var body: some View {
        VStack(spacing: 4) {
            // Mantener presionada la marca saca del modo kiosco (con confirmación): no está a la vista del personal.
            Text("AvantCode Control").font(.subheadline.weight(.medium)).foregroundStyle(Color.acTexto3)
                .padding(.horizontal, Espacio.m).padding(.vertical, 4)
                .contentShape(Capsule())
                // Simultáneo: dentro del ScrollView un `onLongPressGesture` normal no llega a dispararse.
                .simultaneousGesture(LongPressGesture(minimumDuration: 1).onEnded { _ in alSalir() })
                .accessibilityAction(named: "Salir del modo kiosco", alSalir)
            Text(p.ui.lugar).font(.callout).foregroundStyle(Color.acTexto3).multilineTextAlignment(.center)
            TimelineView(.periodic(from: .now, by: 1)) { _ in
                let hora = p.vm.hora()
                Text(hora).font(.system(size: tamanoHora, weight: .semibold)).monospacedDigit().foregroundStyle(Color.acTexto)
                    .accessibilityLabel("Hora \(hora.prefix(5))")
            }
        }
        .frame(maxWidth: .infinity)
    }
}

private struct QrKiosco: View {
    let ui: KioscoUi
    let tamano: CGFloat

    var body: some View {
        if let qr = ui.qr {
            VStack(spacing: Espacio.m) {
                CodigoQR(valor: qr)
                    .frame(width: tamano, height: tamano)
                    .padding(Espacio.l)
                    .background(Color.acBlanco, in: RoundedRectangle(cornerRadius: Radio.grande))
                Text("Desde tu celular: abre AvantCode Control › Hoy › Marcar con QR del kiosco y apunta a este código. Cambia cada 30 segundos.")
                    .font(.footnote).foregroundStyle(Color.acTexto3).multilineTextAlignment(.center)
                    .frame(maxWidth: 320)
            }
        }
    }
}

private struct Marcar: View {
    @ObservedObject var p: Pantalla<KioscoViewModel, KioscoUi>

    var body: some View {
        let ui = p.ui
        VStack(alignment: .leading, spacing: Espacio.l) {
            switch ui.paso {
            case .elegir:
                Text("Hola, \(ui.persona ?? "").").font(.largeTitle.weight(.semibold)).foregroundStyle(Color.acTexto)
                    .accessibilityAddTraits(.isHeader)
                if ui.siguientes.isEmpty {
                    Text("Tu jornada de hoy ya terminó. Si marcaste tu salida por error, pide una corrección desde tu celular.")
                }
                ForEach(ui.siguientes, id: \.self) { t in
                    let principal = t == .entrada || t == .salida
                    Button { p.vm.marcar(tipo: t) } label: {
                        Group { if ui.ocupado { ProgressView() } else { Text(t.accion).font(.title3.weight(.semibold)) } }
                            .frame(maxWidth: .infinity, minHeight: 64)
                    }
                    .foregroundStyle(principal ? Color.acBlanco : Color.acTexto)
                    .background(principal ? Color.acNegro : Color.acTexto.opacity(Opacidad.botonTenue), in: Capsule())
                    .disabled(ui.ocupado)
                }
                BotonTexto(texto: "No soy yo", alPulsar: p.vm.reiniciar)
            case .listo:
                if let m = ui.mensaje { AvisoTono(t: m) }
                Button { p.vm.reiniciar() } label: { Text("Listo").frame(maxWidth: .infinity, minHeight: 56) }
                    .foregroundStyle(Color.acTexto)
                    .background(Color.acTexto.opacity(Opacidad.botonTenue), in: Capsule())
            default:
                VStack(alignment: .leading, spacing: 4) {
                    Text(ui.etiqueta).font(.subheadline.weight(.medium)).foregroundStyle(Color.acTexto3)
                    Text(ui.pantalla.isEmpty ? " " : ui.pantalla)
                        .font(.system(size: 30, weight: .semibold)).kerning(6).monospacedDigit()
                        .padding(.horizontal, Espacio.l)
                        .frame(maxWidth: .infinity, minHeight: 64, alignment: .leading)
                        .background(Color.acTexto.opacity(Opacidad.superficieTenue), in: RoundedRectangle(cornerRadius: Radio.medio))
                        .accessibilityLabel(ui.paso == .pin ? "\(ui.etiqueta): \(ui.pin.count) dígitos" : "\(ui.etiqueta): \(ui.numero.isEmpty ? "vacío" : ui.numero)")
                }
                if let m = ui.mensaje { AvisoTono(t: m) }
                Teclado(alDigito: { p.vm.digito(d: $0) }, alBorrar: p.vm.borrar)
                if ui.paso == .numero {
                    BotonPrincipal(texto: "Continuar", habilitado: !ui.numero.isEmpty, alPulsar: p.vm.continuar)
                } else {
                    HStack(spacing: Espacio.s) {
                        Button { p.vm.reiniciar() } label: { Text("Volver").frame(maxWidth: .infinity, minHeight: 52) }
                            .foregroundStyle(Color.acTexto)
                            .overlay(Capsule().stroke(Color.acBorde))
                        BotonPrincipal(texto: "Entrar", habilitado: ui.puedeEntrar, cargando: ui.ocupado, alPulsar: p.vm.entrar)
                    }
                }
                Text("Tu PIN lo creas en la app › Perfil › PIN del kiosco, o en control.avantcode.mx › Mi cuenta.")
                    .font(.footnote).foregroundStyle(Color.acTexto3).multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
            }
        }
    }
}

private struct Teclado: View {
    let alDigito: (UInt16) -> Void
    let alBorrar: () -> Void
    private let filas = [["1", "2", "3"], ["4", "5", "6"], ["7", "8", "9"], ["", "0", "⌫"]]

    var body: some View {
        VStack(spacing: Espacio.s) {
            ForEach(filas, id: \.self) { fila in
                HStack(spacing: Espacio.s) {
                    ForEach(fila, id: \.self) { t in
                        if t.isEmpty {
                            Color.clear.frame(maxWidth: .infinity, minHeight: 60)
                        } else {
                            Button {
                                if t == "⌫" { alBorrar() } else { alDigito(t.utf16.first!) }
                            } label: {
                                Group {
                                    if t == "⌫" { Image(systemName: "delete.left") } else { Text(t) }
                                }
                                .font(.title.weight(.semibold))
                                .frame(maxWidth: .infinity, minHeight: 60)
                            }
                            .foregroundStyle(Color.acTexto)
                            .background(Color.acTexto.opacity(Opacidad.botonTenue), in: RoundedRectangle(cornerRadius: Radio.medio))
                            .accessibilityLabel(t == "⌫" ? "Borrar" : t)
                        }
                    }
                }
            }
        }
    }
}

/// QR con CoreImage (corrección media, como la web). Negro sobre blanco para que lo lea cualquier cámara.
private struct CodigoQR: View {
    let valor: String

    var body: some View {
        if let imagen = Self.imagen(valor) {
            Image(uiImage: imagen).interpolation(.none).resizable().scaledToFit()
                .accessibilityLabel("Código QR temporal para marcar desde el celular")
        }
    }

    private static func imagen(_ valor: String) -> UIImage? {
        let filtro = CIFilter.qrCodeGenerator()
        filtro.message = Data(valor.utf8)
        filtro.correctionLevel = "M"
        guard let salida = filtro.outputImage,
              let cg = CIContext().createCGImage(salida, from: salida.extent) else { return nil }
        return UIImage(cgImage: cg)
    }
}

/// La versión instalada es menor que la mínima de `/app-config`: solo queda actualizar.
struct ActualizarView: View {
    let mensaje: String
    var body: some View {
        // La liga a la App Store se agrega cuando exista la ficha (P4).
        PantallaFormulario(titulo: "Actualiza la app") {
            Text(mensaje).foregroundStyle(Color.acTexto)
            Text("Búscala en la App Store como «AvantCode Control».").font(.footnote).foregroundStyle(Color.acTexto3)
        }
    }
}
