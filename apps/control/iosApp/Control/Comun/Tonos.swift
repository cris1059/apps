import SwiftUI
import ControlKit

// Etiquetas y mensajes con tono (éxito, aviso, error, información): Hoy, Registros y Avisos.

func colores(_ tono: Tono) -> (fondo: Color, texto: Color) {
    switch tono {
    case .ok: (Color.acExitoFondo, Color.acExito)
    case .aviso: (Color.acAvisoFondo, Color.acAviso)
    case .error: (Color.acErrorFondo, Color.acError)
    default: (Color(argb: ColoresAC.shared.gris150), Color(argb: ColoresAC.shared.texto2))
    }
}

struct Etiqueta: View {
    let t: TextoConTono
    var body: some View {
        let c = colores(t.tono)
        Text(t.texto).font(.ac(.callout)).multilineTextAlignment(.center).foregroundStyle(c.texto)
            .padding(.horizontal, Espacio.m).padding(.vertical, Espacio.xs)
            .background(c.fondo, in: Capsule())
    }
}

/// Resultado de marcar o error; VoiceOver lo anuncia.
struct AvisoTono: View {
    let t: TextoConTono
    var body: some View {
        let c = colores(t.tono)
        Text(t.texto).font(.ac(.callout)).foregroundStyle(c.texto)
            .padding(Espacio.m).frame(maxWidth: .infinity, alignment: .leading)
            .background(c.fondo, in: RoundedRectangle(cornerRadius: Radio.chico))
            .onAppear { UIAccessibility.post(notification: .announcement, argument: t.texto) }
            // Si cambia sin desaparecer (otro error, otro resultado), se vuelve a anunciar.
            .onChange(of: t.texto) { _, nuevo in UIAccessibility.post(notification: .announcement, argument: nuevo) }
    }
}

struct Nota: View {
    let texto: String
    var body: some View { Text(texto).font(.ac(.callout)).foregroundStyle(Color.acTexto3) }
}

/// Un marcaje: hora, tipo, lugar y estado. `accion` agrega un botón al final (p. ej. «Corregir»).
/// VoiceOver lee la fila de una vez; el botón de `accion` queda aparte.
/// La hora sigue el formato del sistema (12 o 24 h) y su ancho crece con la letra grande.
struct Registro<Accion: View>: View {
    let m: Marcaje
    @ViewBuilder var accion: () -> Accion
    @ScaledMetric(relativeTo: .body) private var anchoHora: CGFloat = 56
    var body: some View {
        let hora = TextosJornadaKt.formatoHora(hhmm: m.horaLocal, de24: usa24Horas)
        HStack(spacing: Espacio.m) {
            HStack(spacing: Espacio.m) {
                Text(hora).font(.ac(.body, .semibold)).monospacedDigit().frame(minWidth: anchoHora, alignment: .leading)
                // El estado va debajo: con la hora en 12 h («2:32 p. m.») y el lápiz, a la derecha no cabe.
                VStack(alignment: .leading, spacing: Espacio.xs) {
                    Text(m.tipo.texto)
                    let lugar = TextosJornadaKt.lugarDe(m: m)
                    if !lugar.isEmpty {
                        Label(lugar, systemImage: "mappin").font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                    }
                    Etiqueta(t: TextoConTono(texto: TextosJornadaKt.textoEstadoMarcaje(estado: m.estado), tono: TextosRegistrosKt.tonoMarcaje(estado: m.estado)))
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .accessibilityElement(children: .combine)
            .accessibilityLabel(TextosJornadaKt.descripcionMarcaje(m: m, hora: hora))
            accion()
        }
        .padding(.vertical, Espacio.s)
    }
}

extension Registro where Accion == EmptyView {
    init(m: Marcaje) { self.init(m: m) { EmptyView() } }
}

/// Marcajes rechazados por quien administra (C8): etiqueta «Rechazado», motivo si lo hay y «Pedir corrección».
/// La usan Hoy y Registros; `alCorregir` abre la hoja de corrección de Registros con ese marcaje.
struct ListaRechazados: View {
    let rechazados: [Marcaje]
    let alCorregir: (Marcaje) -> Void

    var body: some View {
        Text(TextosRegistrosKt.TITULO_RECHAZADOS).font(.ac(.headline, .semibold)).accessibilityAddTraits(.isHeader)
        Tarjeta {
            ForEach(Array(rechazados.enumerated()), id: \.offset) { i, m in
                if i > 0 { Divider() }
                VStack(alignment: .leading, spacing: Espacio.xs) {
                    Text(TextosRegistrosKt.tituloRechazado(m: m, de24: usa24Horas)).font(.ac(.body, .medium))
                    Etiqueta(t: TextoConTono(texto: TextosJornadaKt.textoEstadoMarcaje(estado: m.estado), tono: TextosRegistrosKt.tonoMarcaje(estado: m.estado)))
                    if let motivo = TextosRegistrosKt.textoMotivoRechazo(m: m) { Text(motivo).font(.ac(.callout)) }
                    Text(TextosRegistrosKt.RECHAZADO_NO_CUENTA).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                    // Más de 31 días: el servidor ya no acepta la corrección, así que no se ofrece.
                    if TextosRegistrosKt.esCorregible(m: m, ahoraMs: Int64(Date().timeIntervalSince1970 * 1000)) {
                        Button { alCorregir(m) } label: {
                            Text(TextosRegistrosKt.BOTON_CORREGIR_RECHAZADO).font(.ac(.body, .semibold)).frame(minHeight: Altura.tactil, alignment: .leading).contentShape(Rectangle())
                        }
                        .foregroundStyle(Color.acTexto)
                        .accessibilityLabel(TextosRegistrosKt.etiquetaCorregirRechazado(m: m, de24: usa24Horas))
                    }
                }
                .padding(.vertical, Espacio.s)
            }
        }
    }
}
