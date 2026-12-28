import SwiftUI
import ControlKit

// Etiquetas y mensajes con tono (éxito, aviso, error, información): Hoy, Registros y Avisos.

/// Colores de un mensaje con tono (avisos).
func colores(_ tono: Tono) -> (fondo: Color, texto: Color) {
    switch tono {
    case .ok: (Color.acExitoFondo, Color.acExito)
    case .aviso: (Color.acAvisoFondo, Color.acAviso)
    case .error: (Color.acErrorFondo, Color.acError)
    case .info: (ColoresInsignia.info.fondo, ColoresInsignia.info.texto)
    default: (Color.acGris150, Color.acTexto2)
    }
}

func coloresInsignia(_ tono: Tono) -> ColoresInsignia {
    switch tono {
    case .ok: .exito
    case .aviso: .aviso
    case .error: .error
    case .info: .info
    default: .neutra
    }
}

/// Insignia de la web (A4): píldora con un punto de 6 del color del texto, relleno 4×10 y texto de 12 SemiBold.
struct Etiqueta: View {
    let t: TextoConTono
    var body: some View {
        let c = coloresInsignia(t.tono)
        HStack(spacing: 6) {
            Circle().fill(c.texto.opacity(MedidasInsignia.opacidadPunto)).frame(width: MedidasInsignia.punto, height: MedidasInsignia.punto)
            Text(t.texto).font(.ac(MedidasInsignia.texto, relativeTo: .caption, .semibold)).multilineTextAlignment(.leading)
        }
        .foregroundStyle(c.texto)
        .padding(.horizontal, MedidasInsignia.relleno).padding(.vertical, Espacio.xs)
        .background(c.fondo, in: Capsule())
    }
}

/// Resultado de marcar o error; VoiceOver lo anuncia.
struct AvisoTono: View {
    let t: TextoConTono
    var body: some View {
        let c = colores(t.tono)
        Text(t.texto).font(.acEtiqueta()).foregroundStyle(c.texto)
            .padding(Espacio.m).frame(maxWidth: .infinity, alignment: .leading)
            .background(c.fondo, in: RoundedRectangle(cornerRadius: Radio.chico))
            .onAppear { UIAccessibility.post(notification: .announcement, argument: t.texto) }
            // Si cambia sin desaparecer (otro error, otro resultado), se vuelve a anunciar.
            .onChange(of: t.texto) { _, nuevo in UIAccessibility.post(notification: .announcement, argument: nuevo) }
    }
}

struct Nota: View {
    let texto: String
    var body: some View { Text(texto).font(.acEtiqueta()).foregroundStyle(Color.acTexto3) }
}

/// Un marcaje: hora, tipo, lugar y estado. `accion` agrega un botón al final (p. ej. «Corregir»).
/// VoiceOver lee la fila de una vez; el botón de `accion` queda aparte.
/// La hora sigue el formato del sistema (12 o 24 h) y su ancho crece con la letra grande.
struct Registro<Accion: View>: View {
    let m: Marcaje
    /// Tocar la fila abre el detalle del marcaje (C3); el botón de `accion` queda aparte.
    var alTocar: (() -> Void)?
    @ViewBuilder var accion: () -> Accion
    @ScaledMetric(relativeTo: .body) private var anchoHora: CGFloat = 56

    init(m: Marcaje, alTocar: (() -> Void)? = nil, @ViewBuilder accion: @escaping () -> Accion) {
        self.m = m
        self.alTocar = alTocar
        self.accion = accion
    }

    /// Con botón de acción (lápiz) la primera línea deja su lugar a la derecha.
    private var conAccion: Bool { Accion.self != EmptyView.self }

    var body: some View {
        let hora = TextosJornadaKt.formatoHora(hhmm: m.horaLocal, de24: usa24Horas)
        Group {
            if let alTocar {
                Button(action: alTocar) { contenido(hora) }
                    .buttonStyle(EstiloFilaAC())
                    .accessibilityHint(TextosUbicacionKt.DETALLE_VER)
            } else {
                contenido(hora)
            }
        }
        .overlay(alignment: .topTrailing) { accion() }
        .padding(.vertical, Espacio.s)
    }

    /// E11: hora y tipo arriba; el lugar y el estado debajo, a todo el ancho de la fila.
    private func contenido(_ hora: String) -> some View {
        VStack(alignment: .leading, spacing: Espacio.xs) {
            HStack(spacing: Espacio.m) {
                Text(hora).font(.ac(.body, .semibold)).monospacedDigit().frame(minWidth: anchoHora, alignment: .leading)
                Text(m.tipo.texto)
                Spacer(minLength: 0)
            }
            .padding(.trailing, conAccion ? Altura.tactil : 0)
            .frame(minHeight: conAccion ? Altura.tactil : 0)
            let lugar = TextosJornadaKt.detalleMarcaje(m: m, de24: usa24Horas, zona: TextosRegistrosKt.ZONA_EMPRESA)
            if !lugar.isEmpty {
                Label(lugar, systemImage: "mappin").font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            if let estado = TextosJornadaKt.etiquetaEstadoMarcaje(m: m) { Etiqueta(t: estado) }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .contentShape(Rectangle())
        .accessibilityElement(children: .combine)
        .accessibilityLabel(TextosJornadaKt.descripcionMarcaje(m: m, hora: hora, de24: usa24Horas))
    }
}

extension Registro where Accion == EmptyView {
    init(m: Marcaje, alTocar: (() -> Void)? = nil) { self.init(m: m, alTocar: alTocar) { EmptyView() } }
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
                    if let motivo = TextosRegistrosKt.textoMotivoRechazo(m: m) { Text(motivo).font(.acEtiqueta()) }
                    Text(TextosRegistrosKt.RECHAZADO_NO_CUENTA).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                    // Más de 31 días: el servidor ya no acepta la corrección, así que no se ofrece.
                    if TextosRegistrosKt.esCorregible(m: m, ahoraMs: Int64(Date().timeIntervalSince1970 * 1000)) {
                        Button { alCorregir(m) } label: {
                            Text(TextosRegistrosKt.BOTON_CORREGIR_RECHAZADO).font(.ac(.body, .semibold)).frame(maxWidth: .infinity, minHeight: Altura.boton)
                        }
                        .buttonStyle(EstiloBotonAC(variante: .secundario))
                        .accessibilityLabel(TextosRegistrosKt.etiquetaCorregirRechazado(m: m, de24: usa24Horas))
                    }
                }
                .padding(.vertical, Espacio.s)
            }
        }
    }
}
