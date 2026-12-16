import SwiftUI
import ControlKit

/// Brillo que recorre un esqueleto de carga (E3): una franja clara en diagonal, una pasada cada `Movimiento.brilloEsqueleto`.
/// Con «reducir movimiento» el bloque queda fijo, sin brillo.
private struct BrilloEsqueleto: ViewModifier {
    @Environment(\.accessibilityReduceMotion) private var reducirMovimiento
    @State private var inicio = Date()

    func body(content: Content) -> some View {
        if reducirMovimiento {
            content
        } else {
            content.overlay {
                TimelineView(.animation) { ctx in
                    let t = ctx.date.timeIntervalSince(inicio).truncatingRemainder(dividingBy: Movimiento.brilloEsqueleto)
                    let avance = CGFloat(t / Movimiento.brilloEsqueleto)
                    GeometryReader { g in
                        let ancho = max(g.size.width, 1)
                        LinearGradient(colors: [.clear, Color.acBlanco.opacity(Opacidad.brilloEsqueleto), .clear],
                                       startPoint: .leading, endPoint: .trailing)
                            .frame(width: ancho)
                            .offset(x: -ancho + avance * 3 * ancho)
                    }
                }
                .allowsHitTesting(false)
            }
            .clipped()
        }
    }
}

/// Bloque gris de un esqueleto.
struct BloqueEsqueleto: View {
    var forma: AnyShape = AnyShape(RoundedRectangle(cornerRadius: 6, style: .continuous))
    var body: some View {
        forma.fill(Color.acTexto.opacity(Opacidad.esqueleto))
            .modifier(BrilloEsqueleto())
            .clipShape(forma)
    }
}

/// Una fila fantasma: círculo y dos líneas de texto.
private struct FilaEsqueleto: View {
    var body: some View {
        HStack(spacing: Espacio.m) {
            BloqueEsqueleto(forma: AnyShape(Circle())).frame(width: 36, height: 36)
            VStack(alignment: .leading, spacing: Espacio.xs) {
                BloqueEsqueleto().frame(height: 14).padding(.trailing, Espacio.xxl * 3)
                BloqueEsqueleto().frame(height: 12)
            }
        }
        .padding(.vertical, Espacio.m)
    }
}

/// Lista de carga (E3): `filas` filas fantasma en una tarjeta. `descripcion` es lo que anuncia VoiceOver
/// (el texto de «cargando» de cada pantalla); los bloques en sí no se leen.
struct EsqueletoLista: View {
    let descripcion: String
    var filas = 3
    var body: some View {
        Tarjeta {
            ForEach(0..<filas, id: \.self) { i in
                if i > 0 { Divider() }
                FilaEsqueleto()
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(descripcion)
        .onAppear { UIAccessibility.post(notification: .announcement, argument: descripcion) }
    }
}
