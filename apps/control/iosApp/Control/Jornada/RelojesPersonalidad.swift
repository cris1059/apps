import SwiftUI
import ControlKit

/*
  Relojes con personalidad (SP-06B, D10): Carátula gris, Matriz lima, Flip y Tinta. Se dibujan con Canvas / Path
  (sin fuentes nuevas); los mapas de los dígitos vienen de `shared` (Reloj.kt) para que Android dibuje lo mismo.
  Los dígitos solo cambian con el minuto: el parpadeo de los dos puntos va en su propio Canvas y cambia una vez por
  segundo (segundo par encendido, impar tenue). Con «reducir movimiento», sin parpadeo ni caída del flip.
*/

/// Escala del reloj con Dynamic Type, con el mismo tope que los demás estilos.
private struct EscalaReloj: DynamicProperty {
    @ScaledMetric(relativeTo: .largeTitle) private var base: CGFloat = 1
    var valor: CGFloat { min(base, CGFloat(RelojAC.shared.tamanoMaximo) / CGFloat(RelojAC.shared.tamano)) }
}

/// Opacidad de los dos puntos: un cambio por segundo; fijos con «reducir movimiento».
private func alfaSeparador(_ partes: PartesHora, reducir: Bool) -> Double {
    if reducir { return 1 }
    return (Int(partes.segundos) ?? 0) % 2 == 0 ? 1 : ColoresReloj.separadorApagado
}

/// Kotlin `Char` llega a Swift como `unichar`.
private func caracter(_ c: Character) -> unichar { c.utf16.first ?? 32 }

// MARK: 7 segmentos

/// Caja de 60×100 por dígito (igual que la vista previa): cuatro dígitos en x = 4, 68, 160, 224 sobre un ancho de 290.
private enum Siete {
    static let ancho: CGFloat = 290
    static let alto: CGFloat = 100
    static let x: [CGFloat] = [4, 68, 160, 224]
    static let formas: [Character: [CGPoint]] = [
        "a": [CGPoint(x: 10, y: 4), CGPoint(x: 50, y: 4), CGPoint(x: 44, y: 12), CGPoint(x: 16, y: 12)],
        "b": [CGPoint(x: 52, y: 6), CGPoint(x: 52, y: 47), CGPoint(x: 46, y: 43), CGPoint(x: 46, y: 14)],
        "c": [CGPoint(x: 52, y: 53), CGPoint(x: 52, y: 94), CGPoint(x: 46, y: 86), CGPoint(x: 46, y: 57)],
        "d": [CGPoint(x: 10, y: 96), CGPoint(x: 50, y: 96), CGPoint(x: 44, y: 88), CGPoint(x: 16, y: 88)],
        "e": [CGPoint(x: 8, y: 53), CGPoint(x: 14, y: 57), CGPoint(x: 14, y: 86), CGPoint(x: 8, y: 94)],
        "f": [CGPoint(x: 8, y: 6), CGPoint(x: 14, y: 14), CGPoint(x: 14, y: 43), CGPoint(x: 8, y: 47)],
        "g": [CGPoint(x: 10, y: 50), CGPoint(x: 16, y: 46), CGPoint(x: 44, y: 46), CGPoint(x: 50, y: 50), CGPoint(x: 44, y: 54), CGPoint(x: 16, y: 54)],
    ]
    static let inclinacion = CGFloat(tan(MedidasReloj.inclinacion * .pi / 180))

    /// Factor y desplazamiento para centrar la caja de 290×100 en `tamano`.
    static func ajuste(_ tamano: CGSize) -> (k: CGFloat, dx: CGFloat, dy: CGFloat) {
        let k = min(tamano.width / ancho, tamano.height / alto)
        return (k, (tamano.width - ancho * k) / 2, (tamano.height - alto * k) / 2)
    }

    static func segmento(_ forma: [CGPoint], x0: CGFloat, k: CGFloat, dx: CGFloat, dy: CGFloat) -> Path {
        var p = Path()
        for (i, punto) in forma.enumerated() {
            let x = (x0 + punto.x + (alto / 2 - punto.y) * inclinacion) * k + dx
            let y = punto.y * k + dy
            if i == 0 { p.move(to: CGPoint(x: x, y: y)) } else { p.addLine(to: CGPoint(x: x, y: y)) }
        }
        p.closeSubpath()
        return p
    }
}

/// Carátula oscura con degradado, sombra interior, reflejo diagonal y trazo interior (Carátula gris y Matriz lima).
private struct CaratulaOscura<Contenido: View>: View {
    let arriba: Color
    let abajo: Color
    @ViewBuilder let contenido: () -> Contenido
    private let escala = EscalaReloj()

    var body: some View {
        let forma = RoundedRectangle(cornerRadius: MedidasReloj.radioCaratula, style: .continuous)
        ZStack {
            forma.fill(LinearGradient(colors: [arriba, abajo], startPoint: .top, endPoint: .bottom))
            forma.fill(LinearGradient(stops: [.init(color: .clear, location: 0.7), .init(color: .black.opacity(0.3), location: 1)], startPoint: .top, endPoint: .bottom))
            forma.fill(LinearGradient(stops: [.init(color: .white.opacity(ColoresReloj.reflejo), location: 0), .init(color: .clear, location: 0.4)], startPoint: .topLeading, endPoint: .bottomTrailing))
            forma.strokeBorder(Color.white.opacity(ColoresReloj.trazoCaratula), lineWidth: 1)
            contenido()
        }
        .frame(maxWidth: .infinity)
        .frame(height: MedidasReloj.altoCaratula * escala.valor)
    }
}

/// Dos Canvas encimados del mismo tamaño: los dígitos (solo cambian con el minuto) y los dos puntos (cada segundo).
private struct DigitosConSeparador: View {
    let proporcion: CGFloat
    let digitos: String
    let alfa: Double
    let capaDigitos: (inout GraphicsContext, CGSize, String) -> Void
    let capaSeparador: (inout GraphicsContext, CGSize, Double) -> Void
    private let escala = EscalaReloj()

    var body: some View {
        let alto = MedidasReloj.altoDigito * escala.valor
        ZStack {
            Canvas { ctx, tamano in capaDigitos(&ctx, tamano, digitos) }
            Canvas { ctx, tamano in capaSeparador(&ctx, tamano, alfa) }
        }
        .frame(maxWidth: alto * proporcion, maxHeight: alto)
        .aspectRatio(proporcion, contentMode: .fit)
    }
}

/// «Carátula gris»: 7 segmentos blancos con los apagados visibles y los dos puntos lima que parpadean.
struct RelojCaratula: View {
    let partes: PartesHora
    @Environment(\.accessibilityReduceMotion) private var reducir

    var body: some View {
        CaratulaOscura(arriba: ColoresReloj.caratulaArriba, abajo: ColoresReloj.caratulaAbajo) {
            HStack(alignment: .bottom, spacing: Espacio.xs) {
                DigitosConSeparador(
                    proporcion: Siete.ancho / Siete.alto,
                    digitos: partes.digitos,
                    alfa: alfaSeparador(partes, reducir: reducir),
                    capaDigitos: { ctx, tamano, digitos in
                        let a = Siete.ajuste(tamano)
                        let segmentos = Array(RelojKt.SEGMENTOS)
                        for (i, c) in digitos.prefix(4).enumerated() {
                            for s in segmentos {
                                let encendido = RelojKt.segmentoEncendido(c: caracter(c), segmento: caracter(s))
                                let path = Siete.segmento(Siete.formas[s] ?? [], x0: Siete.x[i], k: a.k, dx: a.dx, dy: a.dy)
                                ctx.fill(path, with: .color(.white.opacity(encendido ? 1 : ColoresReloj.segmentoApagado)))
                            }
                        }
                    },
                    capaSeparador: { ctx, tamano, alfa in
                        let a = Siete.ajuste(tamano)
                        for (x, y) in [(CGFloat(145), CGFloat(34)), (141, 68)] {
                            let r = 5 * a.k
                            let c = CGPoint(x: x * a.k + a.dx, y: y * a.k + a.dy)
                            ctx.fill(Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)), with: .color(Color.acLima.opacity(alfa)))
                        }
                    }
                )
                if let s = partes.sufijo {
                    Text(s).font(.ac(tamano: 13, .medium, titulo: true))
                        .foregroundStyle(Color.white.opacity(ColoresReloj.sufijoCaratula))
                        .padding(.bottom, Espacio.xs)
                }
            }
            .padding(.horizontal, Espacio.m)
        }
    }
}

// MARK: Matriz de puntos

/// Puntos cada 11 unidades, radio 4.2; dígitos en x = 2, 62, 146, 206 sobre 264×84; dos puntos en x = 131.
private enum Matriz {
    static let ancho: CGFloat = 264
    static let alto: CGFloat = 84
    static let x: [CGFloat] = [2, 62, 146, 206]
    static let paso: CGFloat = 11
    static let radio: CGFloat = 4.2

    static func ajuste(_ tamano: CGSize) -> (k: CGFloat, dx: CGFloat, dy: CGFloat) {
        let k = min(tamano.width / ancho, tamano.height / alto)
        return (k, (tamano.width - ancho * k) / 2, (tamano.height - alto * k) / 2)
    }

    /// Punto encendido con halo barato: un círculo grande y tenue detrás, sin desenfoque.
    static func punto(_ ctx: inout GraphicsContext, _ centro: CGPoint, radio r: CGFloat, color: Color, halo: CGFloat?) {
        if let halo {
            let rh = r + halo
            ctx.fill(Path(ellipseIn: CGRect(x: centro.x - rh, y: centro.y - rh, width: rh * 2, height: rh * 2)), with: .color(color.opacity(0.22)))
        }
        ctx.fill(Path(ellipseIn: CGRect(x: centro.x - r, y: centro.y - r, width: r * 2, height: r * 2)), with: .color(color))
    }
}

/// «Matriz lima»: puntos 5×7 lima con halo y los apagados al 8 %.
struct RelojMatriz: View {
    let partes: PartesHora
    @Environment(\.accessibilityReduceMotion) private var reducir

    var body: some View {
        CaratulaOscura(arriba: .acNegro, abajo: .acNegro) {
            DigitosConSeparador(
                proporcion: Matriz.ancho / Matriz.alto,
                digitos: partes.digitos,
                alfa: alfaSeparador(partes, reducir: reducir),
                capaDigitos: { ctx, tamano, digitos in
                    let a = Matriz.ajuste(tamano)
                    let filas = Int(RelojKt.MATRIZ_FILAS)
                    let columnas = Int(RelojKt.MATRIZ_COLUMNAS)
                    for (i, c) in digitos.prefix(4).enumerated() {
                        for fila in 0..<filas {
                            for col in 0..<columnas {
                                let centro = CGPoint(
                                    x: (Matriz.x[i] + CGFloat(col) * Matriz.paso + 5) * a.k + a.dx,
                                    y: (CGFloat(fila) * Matriz.paso + 6) * a.k + a.dy
                                )
                                let encendido = RelojKt.puntoEncendido(c: caracter(c), fila: Int32(fila), columna: Int32(col))
                                Matriz.punto(
                                    &ctx, centro, radio: Matriz.radio * a.k,
                                    color: encendido ? .acLima : Color.acLima.opacity(ColoresReloj.puntoApagado),
                                    halo: encendido ? MedidasReloj.haloPunto / 2 : nil
                                )
                            }
                        }
                    }
                },
                capaSeparador: { ctx, tamano, alfa in
                    let a = Matriz.ajuste(tamano)
                    for y in [CGFloat(28), 56] {
                        Matriz.punto(&ctx, CGPoint(x: 131 * a.k + a.dx, y: y * a.k + a.dy), radio: Matriz.radio * a.k,
                                     color: Color.acLima.opacity(alfa), halo: MedidasReloj.haloPunto / 2)
                    }
                }
            )
            .padding(.horizontal, Espacio.m)
        }
    }
}

// MARK: Flip

/// «Flip»: tarjetas negras con bisagra; al cambiar el minuto, la mitad de arriba del dígito anterior cae.
struct RelojFlip: View {
    let partes: PartesHora
    private let escala = EscalaReloj()

    var body: some View {
        let ancho = MedidasReloj.flipAncho * escala.valor
        let alto = MedidasReloj.flipAlto * escala.valor
        let d = Array(partes.digitos)
        HStack(spacing: Espacio.s * escala.valor) {
            // Con 12 h y una hora de una cifra no hay tarjeta vacía: se omite.
            if d[0] != " " { TarjetaFlip(c: d[0], ancho: ancho, alto: alto) }
            TarjetaFlip(c: d[1], ancho: ancho, alto: alto)
            Text(":").font(.ac(tamano: alto * 0.55, .bold, titulo: true)).foregroundStyle(Color.acLima)
            TarjetaFlip(c: d[2], ancho: ancho, alto: alto)
            TarjetaFlip(c: d[3], ancho: ancho, alto: alto)
            if let s = partes.sufijo {
                Text(s).font(.ac(tamano: 13, .semibold, titulo: true)).foregroundStyle(Color.acTexto3)
            }
        }
        .frame(height: MedidasReloj.altoCaratula * escala.valor)
        .lineLimit(1)
        .minimumScaleFactor(0.5)
    }
}

private struct TarjetaFlip: View {
    let c: Character
    let ancho: CGFloat
    let alto: CGFloat
    @State private var cayendo: Character?
    @State private var giro: Double = 0
    @Environment(\.accessibilityReduceMotion) private var reducir

    var body: some View {
        ZStack(alignment: .top) {
            MitadFlip(c: c, ancho: ancho, alto: alto, arriba: true)
            MitadFlip(c: c, ancho: ancho, alto: alto, arriba: false).offset(y: alto / 2)
            if let viejo = cayendo {
                MitadFlip(c: viejo, ancho: ancho, alto: alto, arriba: true)
                    .rotation3DEffect(.degrees(giro), axis: (x: 1, y: 0, z: 0), anchor: .bottom, perspective: 0.5)
            }
            Rectangle().fill(Color.black).frame(height: 2).offset(y: alto / 2 - 1)
        }
        .frame(width: ancho, height: alto)
        .onChange(of: c) { anterior, _ in
            guard !reducir else { return }
            cayendo = anterior
            giro = 0
            withAnimation(Movimiento.curva(MedidasReloj.flipCaida)) { giro = -90 } completion: { cayendo = nil }
        }
    }
}

/// Media tarjeta con su mitad del dígito: el texto mide la tarjeta entera y se recorta a la mitad.
private struct MitadFlip: View {
    let c: Character
    let ancho: CGFloat
    let alto: CGFloat
    let arriba: Bool

    var body: some View {
        let r = MedidasReloj.radioFlip
        let forma = UnevenRoundedRectangle(
            topLeadingRadius: arriba ? r : 0, bottomLeadingRadius: arriba ? 0 : r,
            bottomTrailingRadius: arriba ? 0 : r, topTrailingRadius: arriba ? r : 0, style: .continuous
        )
        Text(String(c))
            .font(.ac(tamano: alto * 0.8, .bold, titulo: true).monospacedDigit())
            .tracking(-alto * 0.8 * 0.04)
            .foregroundStyle(ColoresReloj.flipDigito)
            .frame(width: ancho, height: alto)
            .frame(width: ancho, height: alto / 2, alignment: arriba ? .top : .bottom)
            .clipped()
            .background(arriba ? ColoresReloj.flipArriba : ColoresReloj.flipAbajo, in: forma)
            .clipShape(forma)
    }
}

// MARK: Tinta

/// Dos puntos de Tinta (E8): lima con un contorno oscuro fino, porque el lima solo casi no se ve sobre el papel.
/// Se dibujan a la medida del «:» ligero de Inter Tight; el borde de abajo queda en la línea base del texto.
private struct DosPuntosTinta: View {
    let tamano: CGFloat

    var body: some View {
        let d = tamano * 0.1
        let alto = tamano * 0.56
        Canvas { ctx, size in
            let x = size.width / 2
            for y in [d / 2, size.height - d / 2] {
                let circulo = Path(ellipseIn: CGRect(x: x - d / 2, y: y - d / 2, width: d, height: d))
                ctx.fill(circulo, with: .color(.acLima))
                ctx.stroke(circulo, with: .color(Color.acNegro.opacity(ColoresReloj.contornoSeparador)), lineWidth: MedidasReloj.contornoSeparador)
            }
        }
        .frame(width: tamano * 0.26, height: alto)
        .accessibilityHidden(true)
    }
}

/// «Tinta»: papel gris claro, horas en negrita, «:minutos» ligeros (los dos puntos en lima), regla y leyenda.
struct RelojTinta: View {
    let partes: PartesHora
    private let escala = EscalaReloj()

    var body: some View {
        let t = CGFloat(RelojAC.shared.tamano) * 1.2 * escala.valor
        let forma = RoundedRectangle(cornerRadius: MedidasReloj.radioCaratula, style: .continuous)
        VStack(spacing: Espacio.xs) {
            HStack(alignment: .firstTextBaseline, spacing: 0) {
                Text(partes.horas).font(.ac(tamano: t, .bold, titulo: true).monospacedDigit())
                DosPuntosTinta(tamano: t)
                Text(partes.minutos).font(.ac(tamano: t, .light, titulo: true).monospacedDigit())
                if let s = partes.sufijo {
                    Text(s).font(.ac(tamano: 13, .medium, titulo: true)).foregroundStyle(Color.acNegro.opacity(0.6))
                        .padding(.leading, Espacio.xs)
                }
            }
            .tracking(-t * 0.04)
            .foregroundStyle(Color.acNegro)
            .lineLimit(1)
            .minimumScaleFactor(0.5)
            Rectangle().fill(Color.acNegro.opacity(ColoresReloj.regla)).frame(height: 1)
                .containerRelativeFrame(.horizontal) { w, _ in w * 0.6 }
                .padding(.top, Espacio.xs)
            Text(RelojKt.RELOJ_TINTA_LEYENDA)
                .font(.ac(tamano: 11, .medium, titulo: true))
                .tracking(11 * 0.08)
                .foregroundStyle(Color.acNegro.opacity(0.6))
        }
        .frame(maxWidth: .infinity)
        .frame(height: MedidasReloj.altoCaratula * escala.valor)
        .background(ColoresReloj.papel, in: forma)
        .overlay(forma.strokeBorder(Color.acNegro.opacity(ColoresReloj.bordePapel), lineWidth: 1))
    }
}
