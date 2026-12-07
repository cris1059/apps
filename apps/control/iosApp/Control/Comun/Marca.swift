import SwiftUI
import ControlKit

/// Marca de AvantCode (como `Layout/Marca.jsx` de la web): círculo + «ΛVΛNT» (peso 600) + producto (peso 300),
/// en Inter Tight con espaciado de 0.08 em. `claro` es para fondos oscuros.
struct Marca: View {
    var claro = false
    @ScaledMetric(relativeTo: .headline) private var tamanoLogo: CGFloat = 30
    @ScaledMetric(relativeTo: .headline) private var tamanoLetra: CGFloat = 17

    var body: some View {
        let espaciado = CGFloat(MarcaAC.shared.espaciadoEm) * tamanoLetra
        HStack(spacing: Espacio.s) {
            Image("LogoAvantCode")
                .resizable()
                .scaledToFit()
                .padding(claro ? 2 : 0)
                .background(Circle().fill(claro ? Color.acBlanco : Color.clear))
                .frame(width: tamanoLogo, height: tamanoLogo)
                .clipShape(Circle())
            HStack(spacing: 0) {
                Text(MarcaAC.shared.prefijo)
                    .font(.ac(tamano: tamanoLetra, .semibold, titulo: true))
                    .tracking(espaciado)
                Text(TextosSesionKt.MARCA_PRODUCTO)
                    .font(.ac(tamano: tamanoLetra, .light, titulo: true))
                    .tracking(espaciado)
            }
            .foregroundStyle(claro ? Color.acBlanco : Color.acTexto)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(TextosSesionKt.MARCA_CONTROL)
        .accessibilityAddTraits(.isImage)
    }
}
