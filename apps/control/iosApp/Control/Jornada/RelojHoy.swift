import SwiftUI
import ControlKit

/// Reloj de Hoy con lo que la persona eligió en Perfil (D8): observa `HoyViewModel.reloj` y dibuja `RelojHoy`.
/// Va aparte porque la pantalla crea su `Pantalla` en línea y no puede observar un segundo flujo desde ahí.
struct RelojHoyAjustado: View {
    let horaServidor: String
    let de24: Bool
    let progreso: ProgresoJornada?
    @StateObject private var reloj: Observado<PreferenciaReloj>

    init(vm: HoyViewModel, horaServidor: String, de24: Bool, progreso: ProgresoJornada?) {
        self.horaServidor = horaServidor
        self.de24 = de24
        self.progreso = progreso
        _reloj = StateObject(wrappedValue: Observado(vm.reloj))
    }

    var body: some View {
        RelojHoy(horaServidor: horaServidor, de24: de24, estilo: reloj.valor.estilo, progreso: reloj.valor.barra ? progreso : nil)
    }
}

/// Reloj de la tarjeta principal de Hoy (SP-06B, D8): la hora del servidor «HH:mm:ss» en el formato del sistema,
/// con el estilo elegido y, si hay `progreso`, la barra de jornada debajo.
/// VoiceOver lee una sola etiqueta («Hora: 9:41 a. m.»), sin anunciar cada minuto.
struct RelojHoy: View {
    let horaServidor: String
    let de24: Bool
    let estilo: EstiloReloj
    let progreso: ProgresoJornada?

    var body: some View {
        VStack(spacing: Espacio.m) {
            if let partes = RelojKt.partesHora(hhmmss: horaServidor, de24: de24) {
                Group {
                    switch estilo {
                    case .caratula: RelojCaratula(partes: partes)
                    case .matriz: RelojMatriz(partes: partes)
                    case .flip: RelojFlip(partes: partes)
                    case .tinta: RelojTinta(partes: partes)
                    case .anillo: RelojAnillo(partes: partes)
                    case .rodillo: RelojRodillo(partes: partes)
                    default: RelojContraste(partes: partes)
                    }
                }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(partes.accesible)
            } else {
                // Aún sin hora del servidor: se reserva el alto para que la tarjeta no salte.
                Color.clear.frame(height: CGFloat(RelojAC.shared.tamano))
            }
            if let progreso { BarraJornada(p: progreso) }
        }
    }
}

/// Medidas del reloj: crecen con Dynamic Type con tope (`RelojAC.tamanoMaximo`).
private struct TamanoReloj {
    static func tope(_ v: CGFloat) -> CGFloat { min(v, CGFloat(RelojAC.shared.tamanoMaximo)) }
}

private struct SufijoHora: View {
    let partes: PartesHora
    var body: some View {
        if let s = partes.sufijo {
            Text(s).font(.ac(.subheadline, .medium)).foregroundStyle(Color.acTexto3)
        }
    }
}

/// «Contraste»: horas en negrita, minutos ligeros y los dos puntos tenues.
private struct RelojContraste: View {
    let partes: PartesHora
    @ScaledMetric(relativeTo: .largeTitle) private var tamanoBase: CGFloat = CGFloat(RelojAC.shared.tamano)

    var body: some View {
        let t = TamanoReloj.tope(tamanoBase)
        HStack(alignment: .firstTextBaseline, spacing: 0) {
            Text(partes.horas).font(.ac(tamano: t, .bold, titulo: true).monospacedDigit())
            Text(":").font(.ac(tamano: t, .light, titulo: true))
                .foregroundStyle(Color.acLima.opacity(Double(RelojAC.shared.opacidadSeparador)))
            Text(partes.minutos).font(.ac(tamano: t, .light, titulo: true).monospacedDigit())
            if partes.sufijo != nil { SufijoHora(partes: partes).padding(.leading, Espacio.xs) }
        }
        .tracking(-t * 0.04)
        .foregroundStyle(Color.acTexto)
        .lineLimit(1)
        .minimumScaleFactor(0.5)
    }
}

/// «Anillo de segundos»: la hora dentro de un anillo lima que avanza a saltos de un segundo (decorativo).
private struct RelojAnillo: View {
    let partes: PartesHora
    @ScaledMetric(relativeTo: .largeTitle) private var diametroBase: CGFloat = CGFloat(RelojAC.shared.diametroAnillo)
    @ScaledMetric(relativeTo: .largeTitle) private var tamanoBase: CGFloat = CGFloat(RelojAC.shared.tamanoEnAnillo)

    var body: some View {
        let escalaMax = CGFloat(RelojAC.shared.tamanoMaximo) / CGFloat(RelojAC.shared.tamano)
        let diametro = min(diametroBase, CGFloat(RelojAC.shared.diametroAnillo) * escalaMax)
        let t = min(tamanoBase, CGFloat(RelojAC.shared.tamanoEnAnillo) * escalaMax)
        let grosor = CGFloat(RelojAC.shared.grosorAnillo)
        let punta = CGFloat(RelojAC.shared.puntaAnillo)
        let avance = CGFloat(Int(partes.segundos) ?? 0) / 60
        let radio = (diametro - punta) / 2
        let angulo = Angle.degrees(Double(avance) * 360 - 90)
        ZStack {
            Circle().stroke(Color.acNegro.opacity(Double(RelojAC.shared.opacidadPista)), lineWidth: grosor)
                .frame(width: radio * 2, height: radio * 2)
            Circle().trim(from: 0, to: avance)
                .stroke(Color.acLima, style: StrokeStyle(lineWidth: grosor, lineCap: .round))
                .rotationEffect(.degrees(-90))
                .frame(width: radio * 2, height: radio * 2)
            // Punta: punto negro con centro lima para que se vea sobre la tarjeta clara.
            ZStack {
                Circle().fill(Color.acNegro).frame(width: punta, height: punta)
                Circle().fill(Color.acLima).frame(width: punta / 2, height: punta / 2)
            }
            .offset(x: radio * CGFloat(cos(angulo.radians)), y: radio * CGFloat(sin(angulo.radians)))
            VStack(spacing: 0) {
                Text("\(partes.horas):\(partes.minutos)")
                    .font(.ac(tamano: t, .semibold, titulo: true).monospacedDigit())
                    .tracking(-t * 0.04)
                    .foregroundStyle(Color.acTexto)
                SufijoHora(partes: partes)
            }
        }
        .frame(width: diametro, height: diametro)
    }
}

/// «Rodillo»: el dígito que cambia sube con fundido. Solo cambia con el minuto (no hay segundos a la vista).
private struct RelojRodillo: View {
    let partes: PartesHora
    @ScaledMetric(relativeTo: .largeTitle) private var tamanoBase: CGFloat = CGFloat(RelojAC.shared.tamano)
    @Environment(\.accessibilityReduceMotion) private var reducirMovimiento

    var body: some View {
        let t = TamanoReloj.tope(tamanoBase)
        let texto = "\(partes.horas):\(partes.minutos)"
        HStack(alignment: .firstTextBaseline, spacing: 0) {
            Text(texto)
                .font(.ac(tamano: t, .medium, titulo: true).monospacedDigit())
                .tracking(-t * 0.04)
                .foregroundStyle(Color.acTexto)
                .contentTransition(reducirMovimiento ? .identity : .numericText())
                .animation(reducirMovimiento ? nil : Movimiento.curva(Double(RelojAC.shared.rodillo) / 1000), value: texto)
            if partes.sufijo != nil { SufijoHora(partes: partes).padding(.leading, Espacio.xs) }
        }
        .lineLimit(1)
        .minimumScaleFactor(0.5)
    }
}

/// Barra de jornada: avance lima frente al turno, con «3 h 20 min de 9 h» y valor para VoiceOver.
private struct BarraJornada: View {
    let p: ProgresoJornada

    var body: some View {
        let grosor = CGFloat(RelojAC.shared.grosorBarra)
        VStack(spacing: Espacio.xs) {
            GeometryReader { g in
                ZStack(alignment: .leading) {
                    Capsule().fill(Color.acNegro.opacity(Double(RelojAC.shared.opacidadPista)))
                    if p.fraccion > 0 {
                        Capsule().fill(Color.acLima).frame(width: g.size.width * CGFloat(p.fraccion))
                    }
                }
            }
            .frame(height: grosor)
            Text(p.texto).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(p.accesible)
    }
}
