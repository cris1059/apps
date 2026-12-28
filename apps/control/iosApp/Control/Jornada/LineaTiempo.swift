import SwiftUI
import ControlKit

/// Línea de tiempo del día (B1), como `.jr-linea` de la web: hora a la izquierda, un punto con conector,
/// tipo y detalle (lugar y notas) en dos líneas, e insignia a la derecha. Lo más reciente va arriba.
/// Cada fila es un solo elemento para VoiceOver.
struct LineaTiempo: View {
    let marcajes: [Marcaje]
    /// Tocar una fila abre su detalle (C3).
    var alTocar: ((Marcaje) -> Void)? = nil
    @ScaledMetric(relativeTo: .body) private var anchoHora: CGFloat = 56

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            ForEach(Array(marcajes.enumerated()), id: \.offset) { i, m in
                if let alTocar {
                    Button { alTocar(m) } label: { fila(m, primero: i == 0, ultimo: i == marcajes.count - 1) }
                        .buttonStyle(EstiloFilaAC())
                        .accessibilityHint(TextosUbicacionKt.DETALLE_VER)
                } else {
                    fila(m, primero: i == 0, ultimo: i == marcajes.count - 1)
                }
            }
        }
    }

    private func fila(_ m: Marcaje, primero: Bool, ultimo: Bool) -> some View {
        let hora = TextosJornadaKt.formatoHora(hhmm: m.horaLocal, de24: usa24Horas)
        let detalle = TextosJornadaKt.detalleMarcaje(m: m, de24: usa24Horas, zona: TextosRegistrosKt.ZONA_EMPRESA)
        return HStack(alignment: .top, spacing: Espacio.m) {
            Text(hora).font(.ac(.body, .semibold)).monospacedDigit()
                .frame(minWidth: anchoHora, alignment: .leading)
                .padding(.vertical, Espacio.s)
            // Punto y conector: la línea une cada registro con el siguiente (no pasa del último).
            VStack(spacing: 0) {
                Rectangle().fill(primero ? Color.clear : Color.acBorde).frame(width: 1, height: Espacio.s + 6)
                Circle().fill(Color.acTexto).frame(width: 8, height: 8)
                Rectangle().fill(ultimo ? Color.clear : Color.acBorde).frame(width: 1).frame(maxHeight: .infinity)
            }
            VStack(alignment: .leading, spacing: Espacio.xs) {
                Text(m.tipo.texto).font(.ac(.body, .medium)).foregroundStyle(Color.acTexto)
                if !detalle.isEmpty { Text(detalle).font(.ac(.footnote)).foregroundStyle(Color.acTexto3) }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.vertical, Espacio.s)
            if let estado = TextosJornadaKt.etiquetaEstadoMarcaje(m: m) {
                Etiqueta(t: estado).padding(.vertical, Espacio.s)
            }
        }
        .fixedSize(horizontal: false, vertical: true)
        .contentShape(Rectangle())
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(TextosJornadaKt.descripcionMarcaje(m: m, hora: hora, de24: usa24Horas))
    }
}
