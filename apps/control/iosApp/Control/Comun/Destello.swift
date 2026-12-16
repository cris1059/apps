import SwiftUI
import ControlKit

/// Destello al marcar (A3): un check animado (~420 ms) sobre un círculo lima y unas chispas lima que salen del
/// centro del contenido (< 600 ms). No intercepta toques ni se repite: se anima solo cuando `disparos` sube
/// (con `reproducirAlEntrar`, también si ya viene mayor que 0 al aparecer, como el paso «Listo» del kiosco).
/// Con «reducir movimiento» solo se muestra el check fijo. La háptica de éxito ya la da cada pantalla.
/// Es decorativo: el resultado lo anuncia `AvisoTono`.
struct ConDestello<Contenido: View>: View {
    let disparos: Int
    var reproducirAlEntrar = false
    @ViewBuilder let contenido: () -> Contenido

    @Environment(\.accessibilityReduceMotion) private var reducirMovimiento
    @State private var visto: Int?
    @State private var trazo: CGFloat = 0
    @State private var chispas: CGFloat = 0
    @State private var opacidad: Double = 0
    @State private var retirar: Task<Void, Never>?

    var body: some View {
        contenido()
            .overlay { destello.allowsHitTesting(false).accessibilityHidden(true) }
            .onAppear {
                if visto == nil { visto = reproducirAlEntrar ? 0 : disparos }
                revisar()
            }
            .onChange(of: disparos) { _, _ in revisar() }
    }

    private var destello: some View {
        ZStack {
            if !reducirMovimiento {
                ForEach(0..<Movimiento.chispas, id: \.self) { i in
                    Capsule()
                        .fill(Color.acLima)
                        .frame(width: 4, height: 12 * (1 - chispas * 0.6))
                        .offset(y: -(34 + 34 * chispas))
                        .rotationEffect(.degrees(360 * Double(i) / Double(Movimiento.chispas) + 15))
                        .opacity((1 - Double(chispas)) * opacidad)
                }
            }
            Circle().fill(Color.acLima)
                .frame(width: 52, height: 52)
                .scaleEffect(reducirMovimiento ? 1 : 0.6 + 0.4 * min(1, trazo * 3))
            TrazoCheck().trim(from: 0, to: trazo)
                .stroke(Color.acNegro, style: StrokeStyle(lineWidth: 4, lineCap: .round, lineJoin: .round))
                .frame(width: 18, height: 14)
        }
        .opacity(opacidad)
    }

    private func revisar() {
        let anterior = visto ?? disparos
        if disparos < anterior { visto = disparos; return }
        guard disparos > anterior else { return }
        visto = disparos
        reproducir()
    }

    private func reproducir() {
        retirar?.cancel()
        trazo = 0
        chispas = 0
        opacidad = 1
        if reducirMovimiento {
            trazo = 1
        } else {
            withAnimation(Movimiento.curva(Movimiento.duracionCheck)) { trazo = 1 }
            withAnimation(Movimiento.curva(Movimiento.duracionDestello)) { chispas = 1 }
        }
        retirar = Task {
            try? await Task.sleep(for: .seconds(Movimiento.permanenciaCheck))
            guard !Task.isCancelled else { return }
            withAnimation(reducirMovimiento ? nil : Movimiento.curva(Movimiento.normal)) { opacidad = 0 }
        }
    }
}

private struct TrazoCheck: Shape {
    func path(in r: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: r.minX, y: r.midY))
        p.addLine(to: CGPoint(x: r.width * 0.35, y: r.maxY))
        p.addLine(to: CGPoint(x: r.maxX, y: r.minY))
        return p
    }
}
