import SwiftUI
import ControlKit

/// Contenedor de los formularios de sesión (igual que `PantallaFormulario` de Android).
/// Con `panel` arriba va el bloque oscuro de la marca (inicio de sesión) y el formulario monta sobre él.
struct PantallaFormulario<Contenido: View>: View {
    let titulo: String
    var subtitulo: String? = nil
    var panel = false
    @ViewBuilder let contenido: () -> Contenido

    var body: some View {
        ScrollView {
            if panel {
                VStack(spacing: 0) {
                    PanelMarca()
                    formulario
                        .background(
                            UnevenRoundedRectangle(topLeadingRadius: Radio.grande, topTrailingRadius: Radio.grande)
                                .fill(Color.acFondo)
                                .ignoresSafeArea(edges: .bottom)
                        )
                        // Monta un poco sobre el panel.
                        .padding(.top, -Radio.grande)
                }
            } else {
                formulario
            }
        }
        .scrollDismissesKeyboard(.interactively)
        .background {
            // Con panel, la franja de la barra de estado toma el tono de arriba del panel y el rebote de abajo el
            // fondo del formulario.
            if panel {
                VStack(spacing: 0) { Color.acNegro2; Color.acFondo }.ignoresSafeArea()
            } else {
                Color.acFondo.ignoresSafeArea()
            }
        }
        // Sobre el panel oscuro la hora y la batería van en claro. Los colores de la pantalla son tokens fijos y el
        // teclado se fija en claro (`AparienciaBarras`), así que el formulario no cambia.
        .preferredColorScheme(panel ? .dark : .light)
    }

    private var formulario: some View {
        VStack(alignment: .leading, spacing: Espacio.l) {
            if !panel { Marca() }
            Text(titulo).font(.ac(.largeTitle, .bold)).foregroundStyle(Color.acTexto).accessibilityAddTraits(.isHeader)
            if let subtitulo { Text(subtitulo).foregroundStyle(Color.acTexto3) }
            contenido()
        }
        .frame(maxWidth: 440, alignment: .leading)
        .padding(.horizontal, Espacio.xl)
        .padding(.top, Espacio.xl)
        .padding(.bottom, Espacio.xl)
        .frame(maxWidth: .infinity)
    }
}

/// Bloque oscuro del inicio de sesión (como `AccesoLayout.jsx`): marca clara, píldora y la frase grande.
/// El fondo llega hasta arriba de la pantalla; el contenido respeta la isla.
private struct PanelMarca: View {
    @ScaledMetric(relativeTo: .largeTitle) private var tamanoFrase: CGFloat = 36

    var body: some View {
        VStack(alignment: .leading, spacing: Espacio.l) {
            Marca(claro: true)
            HStack(spacing: Espacio.s) {
                Circle().fill(Color.acLima).frame(width: 8, height: 8)
                Text(TextosSesionKt.PANEL_ETIQUETA).font(.ac(.caption, .medium)).foregroundStyle(Color.acBlanco)
            }
            .padding(.horizontal, Espacio.m)
            .padding(.vertical, Espacio.xs + 2)
            .background(Capsule().fill(Color.acBlanco.opacity(Opacidad.vidrioOscuro)))
            .overlay(Capsule().stroke(Color.acBlanco.opacity(Opacidad.botonTenue)))
            .accessibilityElement(children: .combine)
            VStack(alignment: .leading, spacing: 0) {
                Text(TextosSesionKt.PANEL_FRASE).foregroundStyle(Color.acBlanco)
                Text(TextosSesionKt.PANEL_FRASE_TENUE).foregroundStyle(Color.acBlanco.opacity(Opacidad.textoTenueOscuro))
            }
            .font(.ac(tamano: tamanoFrase, .semibold, titulo: true))
            .tracking(-tamanoFrase * 0.03)
            // Una sola lectura: con `.combine` el lector decía «Tu jornada,, en orden.».
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("\(TextosSesionKt.PANEL_FRASE) \(TextosSesionKt.PANEL_FRASE_TENUE)")
        }
        .frame(maxWidth: 440, alignment: .leading)
        .padding(.horizontal, Espacio.xl)
        .padding(.top, Espacio.l)
        .padding(.bottom, Espacio.xl + Radio.grande)
        .frame(maxWidth: .infinity)
        .background(
            LinearGradient(colors: [Color.acNegro2, Color.acMarco], startPoint: .top, endPoint: .bottom)
                .ignoresSafeArea(edges: .top)
        )
    }
}

/// Campo de una línea con su etiqueta visible arriba (como Android). El ViewModel es la fuente de verdad, pero el
/// campo guarda su propio texto: así no se pierden letras al escribir rápido, y si el ViewModel lo cambia (lo limpia
/// tras un error, le quita lo que no son números…) se actualiza.
/// El ViewModel responde un poco después de cada letra: sus ecos («a», «ad»…) llegan cuando ya se escribió
/// más. Por eso se recuerdan los textos enviados y un eco de cualquiera de ellos se ignora.
/// Para encadenar campos, la pantalla pasa su `@FocusState` en `foco` con un `id` por campo: la tecla
/// «Siguiente» (`tecla`) llama a `alEnviar`, que mueve el foco o envía el formulario.
struct Campo: View {
    let etiqueta: String
    let valor: String
    let alCambiar: (String) -> Void
    var secreto = false
    var teclado: UIKeyboardType = .default
    var contenido: UITextContentType? = nil
    var mayusculas = false
    var ayuda: String? = nil
    var esError = false
    var foco: FocusState<Int?>.Binding? = nil
    var id = 0
    var tecla: SubmitLabel = .next
    var alEnviar: () -> Void = {}

    @State private var texto = ""
    /// Textos enviados al ViewModel cuyo eco aún no llega.
    @State private var pendientes: [String] = []
    /// Secreto a la vista (botón del ojo).
    @State private var visible = false
    /// Foco propio, para cuando la pantalla no pasa el suyo.
    @FocusState private var enfocado: Bool

    private var estaEnfocado: Bool { foco.map { $0.wrappedValue == id } ?? enfocado }

    var body: some View {
        VStack(alignment: .leading, spacing: Espacio.xs) {
            // El lector de pantalla ya lee la etiqueta en el campo: aquí se oculta para no repetirla.
            Text(etiqueta).font(.acEtiqueta(.medium)).foregroundStyle(Color.acTexto).accessibilityHidden(true)
            HStack(spacing: Espacio.xs) {
                Group {
                    if secreto && !visible {
                        SecureField(etiqueta, text: $texto, prompt: Text(""))
                    } else {
                        TextField(etiqueta, text: $texto, prompt: Text(""))
                            .autocorrectionDisabled()
                    }
                }
                .foregroundStyle(Color.acTexto)
                .keyboardType(teclado)
                .textInputAutocapitalization(mayusculas ? .characters : .never)
                .textContentType(contenido)
                .submitLabel(tecla)
                .onSubmit(alEnviar)
                .accessibilityLabel(etiqueta)
                .modifier(Enfoque(foco: foco, id: id, enfocado: $enfocado))
                .frame(maxWidth: .infinity, minHeight: Altura.boton)
                // Todo el recuadro enfoca el campo, no solo la línea del texto.
                .contentShape(Rectangle())
                .onTapGesture { if let foco { foco.wrappedValue = id } else { enfocado = true } }
                if secreto {
                    Button { visible.toggle() } label: {
                        Image(systemName: visible ? "eye.slash" : "eye")
                            .frame(width: Altura.tactil, height: Altura.tactil)
                            .contentShape(Rectangle())
                    }
                    .foregroundStyle(Color.acTexto3)
                    .accessibilityLabel(visible ? TextosSesionKt.OCULTAR_CONTRASENA : TextosSesionKt.MOSTRAR_CONTRASENA)
                }
            }
            .padding(.leading, Espacio.l)
            .padding(.trailing, secreto ? Espacio.xs : Espacio.l)
            .background(Color.acTarjeta, in: RoundedRectangle(cornerRadius: Radio.campo))
            // Borde negro al enfocar, como Android (A6).
            .overlay(
                RoundedRectangle(cornerRadius: Radio.campo)
                    .stroke(esError ? Color.acError : (estaEnfocado ? Color.acNegro : Color.acBorde), lineWidth: estaEnfocado || esError ? 2 : 1)
            )
            if let ayuda {
                Text(ayuda).font(.ac(.footnote)).foregroundStyle(esError ? Color.acError : Color.acTexto3)
            }
        }
        .onAppear { texto = valor; pendientes = [] }
        .onChange(of: texto) { _, nuevo in
            if nuevo == valor && pendientes.isEmpty { return }
            pendientes.append(nuevo)
            alCambiar(nuevo)
        }
        .onChange(of: valor) { _, v in
            if let i = pendientes.firstIndex(of: v) {
                pendientes.removeFirst(i + 1) // eco de lo escrito
            } else if v != texto {
                pendientes = []
                texto = v // cambio del ViewModel
            }
        }
    }
}

/// Liga el campo al `@FocusState` de la pantalla, si lo pasó; si no, al foco propio del campo.
private struct Enfoque: ViewModifier {
    let foco: FocusState<Int?>.Binding?
    let id: Int
    let enfocado: FocusState<Bool>.Binding
    func body(content: Content) -> some View {
        if let foco { content.focused(foco, equals: id) } else { content.focused(enfocado) }
    }
}

struct BotonPrincipal: View {
    let texto: String
    var habilitado = true
    var cargando = false
    let alPulsar: () -> Void

    var body: some View {
        Button(action: alPulsar) {
            HStack {
                if cargando { ProgressView() } else { Text(texto).font(.ac(.body, .semibold)) }
            }
            .frame(maxWidth: .infinity, minHeight: Altura.boton)
        }
        // El fondo y el estado presionado (lima) van dentro del estilo; `atenuar` apagado mientras carga.
        .buttonStyle(EstiloBotonAC(atenuar: !cargando))
        .disabled(!habilitado || cargando)
    }
}

struct BotonTexto: View {
    let texto: String
    let alPulsar: () -> Void
    var body: some View {
        // Toda la franja es tocable y mide al menos 44 pt.
        Button(action: alPulsar) {
            Text(texto).frame(minHeight: Altura.tactil)
        }
        .buttonStyle(EstiloEnlaceAC())
        .frame(maxWidth: .infinity)
    }
}

/// Pie discreto con el aviso de privacidad y los términos (Entrar y Perfil). Cada enlace mide al menos 44 pt.
struct EnlacesLegales: View {
    var body: some View {
        HStack(spacing: Espacio.s) {
            enlace(TextosComunesKt.ROTULO_AVISO_PRIVACIDAD, TextosComunesKt.URL_AVISO_PRIVACIDAD)
            enlace(TextosComunesKt.ROTULO_TERMINOS, TextosComunesKt.URL_TERMINOS)
        }
    }

    @ViewBuilder
    private func enlace(_ rotulo: String, _ url: String) -> some View {
        if let destino = URL(string: url) {
            Link(destination: destino) {
                Text(rotulo).font(.ac(.footnote)).multilineTextAlignment(.center)
                    .frame(minHeight: Altura.tactil)
            }
            .buttonStyle(EstiloEnlaceAC())
            .frame(maxWidth: .infinity)
            .accessibilityLabel(rotulo)
            .accessibilityAddTraits(.isLink)
        }
    }
}

/// «Reintentar» tras un error de carga: ancho completo y al menos 44 pt de alto.
struct BotonReintentar: View {
    let alPulsar: () -> Void
    var body: some View {
        Button(action: alPulsar) {
            Text(TextosComunesKt.BOTON_REINTENTAR).frame(maxWidth: .infinity, minHeight: Altura.boton)
        }
        .buttonStyle(EstiloBotonAC(variante: .secundario))
    }
}

/// `true` si el equipo muestra la hora en 24 h (Ajustes › General › Fecha y hora).
var usa24Horas: Bool {
    !(DateFormatter.dateFormat(fromTemplate: "j", options: 0, locale: .current) ?? "").contains("a")
}

/// Mensaje de error; VoiceOver lo anuncia al aparecer.
struct MensajeError: View {
    let texto: String?
    var body: some View {
        if let texto {
            Text(texto)
                .font(.acEtiqueta())
                .foregroundStyle(Color.acError)
                .padding(Espacio.m)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Color.acErrorFondo, in: RoundedRectangle(cornerRadius: Radio.chico))
                .onAppear { UIAccessibility.post(notification: .announcement, argument: texto) }
                .onChange(of: texto) { _, nuevo in UIAccessibility.post(notification: .announcement, argument: nuevo) }
        }
    }
}

struct Cargando: View {
    var body: some View {
        VStack(spacing: Espacio.l) {
            Marca()
            ProgressView()
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color.acFondo.ignoresSafeArea())
    }
}

struct Tarjeta<Contenido: View>: View {
    @ViewBuilder let contenido: () -> Contenido
    var body: some View {
        VStack(alignment: .leading, spacing: 0) { contenido() }
            .padding(.horizontal, Espacio.l)
            .padding(.vertical, Espacio.s)
            .frame(maxWidth: .infinity, alignment: .leading)
            .tarjetaAC()
    }
}

/// Cifra de la web (`Cifra.jsx`, A4): etiqueta de 13 en gris, valor de 28 SemiBold con números tabulares y detalle de 12.5.
struct Cifra: View {
    let etiqueta: String
    let valor: String
    var detalle: String? = nil
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(etiqueta).font(.ac(13, relativeTo: .footnote, .medium)).foregroundStyle(Color.acTexto3)
            Text(valor).font(.ac(28, relativeTo: .title, .semibold)).monospacedDigit().foregroundStyle(Color.acTexto)
            if let detalle { Text(detalle).font(.ac(12.5, relativeTo: .caption)).foregroundStyle(Color.acTexto3) }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
    }
}

/// Estado vacío centrado con aire vertical (A4).
struct Vacio: View {
    let titulo: String
    var texto: String? = nil
    var body: some View {
        VStack(spacing: Espacio.xs) {
            Text(titulo).font(.ac(.body, .semibold)).foregroundStyle(Color.acTexto)
            if let texto { Text(texto).font(.ac(.footnote)).foregroundStyle(Color.acTexto3) }
        }
        .multilineTextAlignment(.center)
        .frame(maxWidth: .infinity)
        .padding(.vertical, Espacio.xxl)
        .accessibilityElement(children: .combine)
    }
}

struct Dato: View {
    let etiqueta: String
    let valor: String
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(etiqueta).font(.ac(.footnote, .medium)).foregroundStyle(Color.acTexto3)
            Text(valor).foregroundStyle(Color.acTexto)
        }
        .padding(.vertical, Espacio.s)
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
    }
}
