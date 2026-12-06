import SwiftUI
import ControlKit

// Etiquetas y mensajes con tono (éxito, aviso, error, información): Hoy, Registros y Avisos.

func colores(_ tono: Tono) -> (fondo: Color, texto: Color) {
    switch tono {
    case .ok: (Color.acExito.opacity(0.12), Color(red: 0.08, green: 0.40, blue: 0.23))
    case .aviso: (Color.acAviso.opacity(0.18), Color(red: 0.42, green: 0.29, blue: 0.0))
    case .error: (Color.acError.opacity(0.10), Color(red: 0.61, green: 0.11, blue: 0.07))
    default: (Color(argb: ColoresAC.shared.gris150), Color(argb: ColoresAC.shared.texto2))
    }
}

struct Etiqueta: View {
    let t: TextoConTono
    var body: some View {
        let c = colores(t.tono)
        Text(t.texto).font(.callout).multilineTextAlignment(.center).foregroundStyle(c.texto)
            .padding(.horizontal, Espacio.m).padding(.vertical, 4)
            .background(c.fondo, in: Capsule())
    }
}

/// Resultado de marcar o error; VoiceOver lo anuncia.
struct AvisoTono: View {
    let t: TextoConTono
    var body: some View {
        let c = colores(t.tono)
        Text(t.texto).font(.callout).foregroundStyle(c.texto)
            .padding(Espacio.m).frame(maxWidth: .infinity, alignment: .leading)
            .background(c.fondo, in: RoundedRectangle(cornerRadius: Radio.medio))
            .onAppear { UIAccessibility.post(notification: .announcement, argument: t.texto) }
    }
}

struct Nota: View {
    let texto: String
    var body: some View { Text(texto).font(.callout).foregroundStyle(Color.acTexto3) }
}

/// Un marcaje: hora, tipo, lugar y estado. `accion` agrega un botón al final (p. ej. «Corregir»).
struct Registro<Accion: View>: View {
    let m: Marcaje
    @ViewBuilder var accion: () -> Accion
    var body: some View {
        HStack(spacing: Espacio.m) {
            Text(m.horaLocal).fontWeight(.semibold).monospacedDigit().frame(width: 56, alignment: .leading)
            VStack(alignment: .leading, spacing: 2) {
                Text(m.tipo.texto)
                let lugar = TextosJornadaKt.lugarDe(m: m)
                if !lugar.isEmpty {
                    Label(lugar, systemImage: "mappin").font(.footnote).foregroundStyle(Color.acTexto3)
                }
            }
            Spacer()
            Etiqueta(t: TextoConTono(texto: TextosJornadaKt.textoEstadoMarcaje(estado: m.estado), tono: TextosRegistrosKt.tonoMarcaje(estado: m.estado)))
                .accessibilityElement(children: .combine)
            accion()
        }
        .padding(.vertical, Espacio.s)
    }
}

extension Registro where Accion == EmptyView {
    init(m: Marcaje) { self.init(m: m) { EmptyView() } }
}
