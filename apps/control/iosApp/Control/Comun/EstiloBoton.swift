import SwiftUI
import ControlKit

/// Aspecto de un botón de la app: principal (negro), secundario (con borde), tenue (teclas del kiosco) o ícono
/// (sin fondo; círculo lima al presionar, D9).
enum VarianteBoton { case principal, secundario, tenue, icono }

/// Estilo de botón de la app (A2). Mientras se presiona, el fondo pasa a lima y el texto a negro, con escala 0.97 y
/// resorte; al soltar regresa en ~200 ms. El fondo va DENTRO del estilo (fuera del `Button` no responde al toque).
/// Deshabilitado: `Opacidad.deshabilitado`, salvo con `atenuar: false` (botón que está cargando).
/// La etiqueta del botón debe traer su alto mínimo (`Altura.boton` o más, 44 pt como mínimo).
struct EstiloBotonAC: ButtonStyle {
    var variante: VarianteBoton = .principal
    var radio: CGFloat = Radio.pastilla
    var atenuar = true

    func makeBody(configuration: Configuration) -> some View {
        CuerpoBotonAC(configuracion: configuration, variante: variante, radio: radio, atenuar: atenuar)
    }
}

private struct CuerpoBotonAC: View {
    let configuracion: ButtonStyleConfiguration
    let variante: VarianteBoton
    let radio: CGFloat
    let atenuar: Bool
    @Environment(\.isEnabled) private var habilitado
    @Environment(\.accessibilityReduceMotion) private var reducirMovimiento

    var body: some View {
        let presionado = configuracion.isPressed && habilitado
        let forma = RoundedRectangle(cornerRadius: radio, style: .continuous)
        configuracion.label
            .foregroundStyle(texto(presionado))
            .background(fondo(presionado), in: forma)
            .overlay(forma.stroke(variante == .secundario ? (presionado ? Color.acLima : Color.acBorde) : Color.clear))
            .contentShape(forma)
            .opacity(habilitado || !atenuar ? 1 : Opacidad.deshabilitado)
            // Color: rápido al presionar, ~200 ms al soltar (esta animación va dentro de la del resorte).
            .animation(Movimiento.curva(presionado ? Movimiento.rapida : Movimiento.normal), value: presionado)
            .scaleEffect(presionado && !reducirMovimiento ? Movimiento.escalaPresionado : 1)
            .animation(.spring(response: 0.3, dampingFraction: 0.6), value: presionado)
    }

    private func fondo(_ presionado: Bool) -> Color {
        if presionado { return .acLima }
        switch variante {
        case .principal: return .acNegro
        case .secundario: return .clear
        case .tenue: return Color.acTexto.opacity(Opacidad.botonTenue)
        case .icono: return .clear
        }
    }

    private func texto(_ presionado: Bool) -> Color {
        if presionado { return .acNegro }
        return variante == .principal ? .acBlanco : .acTexto
    }
}

/// Enlace de texto (D9): al presionar, una pastilla lima suave detrás del texto, sin cambiar su tamaño ni su escala.
/// La etiqueta trae su alto mínimo (44 pt).
struct EstiloEnlaceAC: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        CuerpoEnlaceAC(configuracion: configuration)
    }
}

private struct CuerpoEnlaceAC: View {
    let configuracion: ButtonStyleConfiguration
    @Environment(\.isEnabled) private var habilitado

    var body: some View {
        let presionado = configuracion.isPressed && habilitado
        configuracion.label
            .padding(.horizontal, Espacio.m)
            .background(presionado ? Color.acLimaPresionado : Color.clear, in: Capsule())
            .foregroundStyle(presionado ? Color.acNegro : Color.acTexto)
            .contentShape(Capsule())
            .opacity(habilitado ? 1 : Opacidad.deshabilitado)
            .animation(Movimiento.curva(presionado ? Movimiento.rapida : Movimiento.normal), value: presionado)
    }
}

/// Fila de lista que se toca (D9): fondo lima muy suave mientras se presiona, sin escala, como el resaltado de
/// las listas nativas. Reemplaza a `.plain`, que no daba ninguna respuesta al toque.
struct EstiloFilaAC: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .background(configuration.isPressed ? Color.acLimaPresionado : Color.clear)
            .animation(Movimiento.curva(configuration.isPressed ? Movimiento.rapida : Movimiento.normal), value: configuration.isPressed)
    }
}
