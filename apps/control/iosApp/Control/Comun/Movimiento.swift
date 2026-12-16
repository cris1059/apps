import SwiftUI

/// Entrada de una pantalla de pestaña (A5): fundido y 10 pt de desplazamiento en 300 ms con la curva de la marca,
/// solo la primera vez que aparece. Con «reducir movimiento» aparece sin animar.
private struct EntradaPantalla: ViewModifier {
    @State private var visible = false
    @State private var yaEntro = false
    @Environment(\.accessibilityReduceMotion) private var reducirMovimiento

    func body(content: Content) -> some View {
        content
            .opacity(visible ? 1 : 0)
            .offset(y: visible ? 0 : Movimiento.desplazamientoEntrada)
            .onAppear {
                guard !yaEntro else { return }
                yaEntro = true
                if reducirMovimiento { visible = true } else { withAnimation(Movimiento.curva(Movimiento.entrada)) { visible = true } }
            }
    }
}

extension View {
    /// Fundido y desplazamiento de entrada, solo la primera vez (A5).
    func entradaPantalla() -> some View { modifier(EntradaPantalla()) }
}

/// Distribución que envuelve a la siguiente línea cuando no caben (etiquetas de jornada, A6). Funciona en iOS 16+.
struct Envuelto: Layout {
    var espacio: CGFloat = Espacio.xs

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        distribuir(ancho: proposal.width ?? .infinity, subviews: subviews).tamano
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let d = distribuir(ancho: bounds.width, subviews: subviews)
        for (i, p) in d.posiciones.enumerated() {
            subviews[i].place(at: CGPoint(x: bounds.minX + p.x, y: bounds.minY + p.y), proposal: .unspecified)
        }
    }

    private func distribuir(ancho: CGFloat, subviews: Subviews) -> (tamano: CGSize, posiciones: [CGPoint]) {
        var x: CGFloat = 0, y: CGFloat = 0, altoLinea: CGFloat = 0, maxX: CGFloat = 0
        var posiciones: [CGPoint] = []
        for s in subviews {
            let t = s.sizeThatFits(.unspecified)
            if x > 0, x + t.width > ancho { x = 0; y += altoLinea + espacio; altoLinea = 0 }
            posiciones.append(CGPoint(x: x, y: y))
            x += t.width + espacio
            altoLinea = max(altoLinea, t.height)
            maxX = max(maxX, x - espacio)
        }
        return (CGSize(width: maxX, height: y + altoLinea), posiciones)
    }
}
