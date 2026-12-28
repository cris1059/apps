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
            titulo: TextosKioscoKt.KIOSCO_TITULO_ACTIVAR,
            subtitulo: TextosKioscoKt.KIOSCO_SUBTITULO_ACTIVAR
        ) {
            if let m = ui.mensaje { AvisoTono(t: m) }
            Campo(etiqueta: TextosKioscoKt.KIOSCO_ETIQUETA_CODIGO, valor: ui.codigo, alCambiar: p.vm.cambiarCodigo(v:),
                  teclado: .asciiCapable, alEnviar: p.vm.activar)
            BotonPrincipal(texto: TextosKioscoKt.KIOSCO_BOTON_ACTIVAR, habilitado: ui.puedeActivar, cargando: ui.activando, alPulsar: p.vm.activar)
            BotonTexto(texto: TextosKioscoKt.KIOSCO_BOTON_VOLVER_SESION, alPulsar: p.vm.cancelarActivacion)
            Text(TextosKioscoKt.KIOSCO_NOTA_ACTIVAR)
                .font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
        }
    }
}

private struct KioscoActivo: View {
    @ObservedObject var p: Pantalla<KioscoViewModel, KioscoUi>
    @Environment(\.horizontalSizeClass) private var clase
    @Environment(\.scenePhase) private var fase
    @State private var confirmarSalida = false

    var body: some View {
        Group {
            if clase == .regular {
                HStack(spacing: Espacio.l) {
                    TarjetaKiosco { Encabezado(p: p, grande: true, alSalir: { confirmarSalida = true }); QrKiosco(ui: p.ui, tamano: 260) }
                    TarjetaKiosco { Marcar(p: p) }
                }
                .padding(Espacio.l)
            } else {
                // Teléfono: el teclado primero (a la vista sin desplazar) y el QR al final.
                ScrollView {
                    VStack(spacing: Espacio.m) {
                        Encabezado(p: p, grande: false, alSalir: { confirmarSalida = true })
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
        // QR nuevo cada 25 s (cambia cada 30), solo con la app activa: al cambiar `fase` la tarea se cancela y se vuelve a lanzar.
        .task(id: fase) {
            guard fase == .active else { return }
            while !Task.isCancelled {
                p.vm.cargarEstado()
                try? await Task.sleep(for: .seconds(25))
            }
        }
        // Con VoiceOver se necesita más tiempo: la inactividad se duplica.
        .onAppear { p.vm.lectorDePantalla(activo: UIAccessibility.isVoiceOverRunning) }
        .onReceive(NotificationCenter.default.publisher(for: UIAccessibility.voiceOverStatusDidChangeNotification)) { _ in
            p.vm.lectorDePantalla(activo: UIAccessibility.isVoiceOverRunning)
        }
        .sensoryFeedback(trigger: p.ui.mensaje?.texto) { _, _ -> SensoryFeedback? in
            switch p.ui.mensaje?.tono {
            case .ok: .success
            case .error: .error
            default: nil
            }
        }
        .alert(TextosKioscoKt.KIOSCO_SALIR_TITULO, isPresented: $confirmarSalida) {
            Button(TextosKioscoKt.KIOSCO_SALIR_ACCION, role: .destructive) { p.vm.salirDelModo() }
            Button(TextosKioscoKt.KIOSCO_CANCELAR, role: .cancel) {}
        } message: {
            Text(TextosKioscoKt.KIOSCO_SALIR_MENSAJE)
        }
    }
}

private struct TarjetaKiosco<Contenido: View>: View {
    @ViewBuilder let contenido: () -> Contenido
    var body: some View {
        VStack(spacing: Espacio.l) { contenido() }
            .padding(Espacio.xl)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .tarjetaAC()
    }
}

private struct Encabezado: View {
    @ObservedObject var p: Pantalla<KioscoViewModel, KioscoUi>
    let grande: Bool
    let alSalir: () -> Void
    /// Crece con el tamaño de letra del sistema.
    @ScaledMetric(relativeTo: .largeTitle) private var tamanoBase: CGFloat = 44

    var body: some View {
        let tamanoHora = grande ? tamanoBase * 1.6 : tamanoBase
        VStack(spacing: 4) {
            // Mantener presionada la marca saca del modo kiosco (con confirmación): no está a la vista del personal.
            Text(TextosSesionKt.MARCA_CONTROL).font(.ac(.subheadline, .medium)).foregroundStyle(Color.acTexto3)
                .padding(.horizontal, Espacio.m)
                .frame(minHeight: Altura.tactil)
                .contentShape(Capsule())
                // Simultáneo: dentro del ScrollView un `onLongPressGesture` normal no llega a dispararse.
                .simultaneousGesture(LongPressGesture(minimumDuration: 1).onEnded { _ in alSalir() })
                .accessibilityHint(TextosKioscoKt.KIOSCO_SALIR_PISTA)
                .accessibilityAction(named: TextosKioscoKt.KIOSCO_SALIR_ACCION, alSalir)
            Text(p.ui.lugar).font(.acEtiqueta()).foregroundStyle(Color.acTexto3).multilineTextAlignment(.center)
            TimelineView(.periodic(from: .now, by: 1)) { _ in
                let hora = p.vm.hora()
                Text(TextosJornadaKt.formatoHora(hhmm: hora, de24: usa24Horas)).font(.ac(tamano: tamanoHora, .semibold, titulo: true)).monospacedDigit().foregroundStyle(Color.acTexto)
                    .lineLimit(1).minimumScaleFactor(0.5)
                    .accessibilityLabel(TextosKioscoKt.kioscoHoraDescripcion(hora: hora, de24: usa24Horas))
            }
        }
        .frame(maxWidth: .infinity)
    }
}

private struct QrKiosco: View {
    let ui: KioscoUi
    let tamano: CGFloat

    var body: some View {
        if ui.qr == nil, ui.qrCaducado {
            // El QR venció sin poder renovarse: se oculta (uno vencido no marca) y se avisa.
            AvisoTono(t: TextoConTono(texto: TextosKioscoKt.KIOSCO_QR_SIN_CONEXION, tono: .aviso))
        } else if let qr = ui.qr {
            VStack(spacing: Espacio.m) {
                CodigoQR(valor: qr)
                    .frame(width: tamano, height: tamano)
                    .padding(Espacio.l)
                    .background(Color.acBlanco, in: RoundedRectangle(cornerRadius: Radio.grande))
                Text(TextosKioscoKt.KIOSCO_QR_AYUDA)
                    .font(.ac(.footnote)).foregroundStyle(Color.acTexto3).multilineTextAlignment(.center)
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
                Text(TextosKioscoKt.kioscoSaludo(persona: ui.persona)).font(.ac(.largeTitle, .semibold)).foregroundStyle(Color.acTexto)
                    .accessibilityAddTraits(.isHeader)
                if ui.siguientes.isEmpty {
                    Text(TextosKioscoKt.KIOSCO_JORNADA_TERMINADA)
                }
                ForEach(ui.siguientes, id: \.self) { t in
                    let principal = t == .entrada || t == .salida
                    Button { p.vm.marcar(tipo: t) } label: {
                        Group { if ui.ocupado { ProgressView() } else { Text(t.accion).font(.ac(.title3, .semibold)) } }
                            .frame(maxWidth: .infinity, minHeight: Altura.botonGrande)
                    }
                    .buttonStyle(EstiloBotonAC(variante: principal ? .principal : .tenue, atenuar: !ui.ocupado))
                    .disabled(ui.ocupado)
                }
                BotonTexto(texto: TextosKioscoKt.KIOSCO_BOTON_NO_SOY_YO, alPulsar: p.vm.reiniciar)
            case .listo:
                // Destello (A3) al terminar un marcaje confirmado: solo con éxito, no con un error ni con uno anterior.
                ConDestello(disparos: ui.mensaje?.tono == .ok ? Int(ui.marcajesConfirmados) : 0, reproducirAlEntrar: true) {
                    VStack(alignment: .leading, spacing: Espacio.l) {
                        if let m = ui.mensaje { AvisoTono(t: m) }
                        Button { p.vm.reiniciar() } label: { Text(TextosKioscoKt.KIOSCO_BOTON_LISTO).frame(maxWidth: .infinity, minHeight: Altura.boton) }
                            .buttonStyle(EstiloBotonAC(variante: .tenue))
                    }
                }
            default:
                VStack(alignment: .leading, spacing: 4) {
                    Text(ui.etiqueta).font(.acEtiqueta(.medium)).foregroundStyle(Color.acTexto3)
                    Text(ui.pantalla.isEmpty ? " " : ui.pantalla)
                        .font(.ac(.title, .semibold)).kerning(6).monospacedDigit()
                        // Un número largo se reduce o pasa a otra línea; no se corta.
                        .lineLimit(2).minimumScaleFactor(0.5)
                        .padding(.horizontal, Espacio.l).padding(.vertical, Espacio.s)
                        .frame(maxWidth: .infinity, minHeight: Altura.botonGrande, alignment: .leading)
                        .background(Color.acTexto.opacity(Opacidad.superficieTenue), in: RoundedRectangle(cornerRadius: Radio.chico))
                        // Se lee entero («PIN, 3 de 4 dígitos»), no punto por punto.
                        .accessibilityElement(children: .ignore)
                        .accessibilityLabel(ui.paso == .pin
                            ? TextosKioscoKt.kioscoPinDescripcion(digitos: Int32(ui.pin.count))
                            : TextosKioscoKt.kioscoNumeroDescripcion(numero: ui.numero))
                }
                if let m = ui.mensaje { AvisoTono(t: m) }
                Teclado(alDigito: { p.vm.digito(d: $0) }, alBorrar: p.vm.borrar)
                if ui.paso == .numero {
                    BotonPrincipal(texto: TextosKioscoKt.KIOSCO_BOTON_CONTINUAR, habilitado: !ui.numero.isEmpty, alPulsar: p.vm.continuar)
                } else {
                    HStack(spacing: Espacio.s) {
                        Button { p.vm.reiniciar() } label: { Text(TextosKioscoKt.KIOSCO_BOTON_VOLVER).frame(maxWidth: .infinity, minHeight: Altura.boton) }
                            .buttonStyle(EstiloBotonAC(variante: .secundario))
                        BotonPrincipal(texto: TextosSesionKt.BOTON_ENTRAR, habilitado: ui.puedeEntrar, cargando: ui.ocupado, alPulsar: p.vm.entrar)
                    }
                }
                Text(TextosKioscoKt.KIOSCO_AYUDA_PIN)
                    .font(.ac(.footnote)).foregroundStyle(Color.acTexto3).multilineTextAlignment(.center)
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
                            Color.clear.frame(maxWidth: .infinity, minHeight: Altura.botonGrande)
                        } else {
                            Button {
                                if t == "⌫" { alBorrar() } else { alDigito(t.utf16.first!) }
                            } label: {
                                Group {
                                    if t == "⌫" { Image(systemName: "delete.left") } else { Text(t) }
                                }
                                .font(.ac(.title, .semibold))
                                .frame(maxWidth: .infinity, minHeight: Altura.botonGrande)
                            }
                            .buttonStyle(EstiloBotonAC(variante: .tenue, radio: Radio.chico))
                            .accessibilityLabel(t == "⌫" ? TextosKioscoKt.KIOSCO_BOTON_BORRAR : t)
                        }
                    }
                }
            }
        }
    }
}

/// QR con CoreImage (corrección media, como la web). Negro sobre blanco para que lo lea cualquier cámara.
/// También lo usa Perfil para la app autenticadora (dos pasos), con su propia `descripcion`.
struct CodigoQR: View {
    let valor: String
    var descripcion: String = TextosKioscoKt.KIOSCO_QR_DESCRIPCION

    var body: some View {
        if let imagen = Self.imagen(valor) {
            Image(uiImage: imagen).interpolation(.none).resizable().scaledToFit()
                .accessibilityLabel(descripcion)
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
        PantallaFormulario(titulo: TextosKioscoKt.ACTUALIZAR_TITULO) {
            Text(mensaje).foregroundStyle(Color.acTexto)
            Text(TextosKioscoKt.ACTUALIZAR_BUSCAR_APP_STORE).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
        }
    }
}
