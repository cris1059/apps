import SwiftUI

/// Contenedor de los formularios de sesión (igual que `PantallaFormulario` de Android).
struct PantallaFormulario<Contenido: View>: View {
    let titulo: String
    var subtitulo: String? = nil
    @ViewBuilder let contenido: () -> Contenido

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.l) {
                Text("AvantCode Control").font(.subheadline.weight(.medium)).foregroundStyle(Color.acTexto3)
                Text(titulo).font(.largeTitle.bold()).foregroundStyle(Color.acTexto)
                if let subtitulo { Text(subtitulo).foregroundStyle(Color.acTexto3) }
                contenido()
            }
            .frame(maxWidth: 440, alignment: .leading)
            .padding(.horizontal, Espacio.xl)
            .padding(.vertical, Espacio.xl)
            .frame(maxWidth: .infinity)
        }
        .scrollDismissesKeyboard(.interactively)
        .background(Color.acFondo.ignoresSafeArea())
    }
}

/// Campo de una línea. El ViewModel es la fuente de verdad, pero el campo guarda su propio texto:
/// así no se pierden letras al escribir rápido, y si el ViewModel lo cambia (lo limpia tras un error,
/// le quita lo que no son números…) se actualiza.
/// El ViewModel responde un poco después de cada letra: sus ecos («a», «ad»…) llegan cuando ya se escribió
/// más. Por eso se recuerdan los textos enviados y un eco de cualquiera de ellos se ignora.
struct Campo: View {
    let etiqueta: String
    let valor: String
    let alCambiar: (String) -> Void
    var secreto = false
    var teclado: UIKeyboardType = .default
    var contenido: UITextContentType? = nil
    var ayuda: String? = nil
    var esError = false
    var alEnviar: () -> Void = {}

    @State private var texto = ""
    /// Textos enviados al ViewModel cuyo eco aún no llega.
    @State private var pendientes: [String] = []

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Group {
                if secreto {
                    SecureField(etiqueta, text: $texto)
                } else {
                    TextField(etiqueta, text: $texto)
                        .keyboardType(teclado)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                }
            }
            .textContentType(contenido)
            .submitLabel(.next)
            .onSubmit(alEnviar)
            .padding(.horizontal, Espacio.l)
            .frame(height: 52)
            .background(Color.acTarjeta, in: RoundedRectangle(cornerRadius: Radio.medio))
            .overlay(RoundedRectangle(cornerRadius: Radio.medio).stroke(esError ? Color.acError : Color.acBorde))
            if let ayuda {
                Text(ayuda).font(.footnote).foregroundStyle(esError ? Color.acError : Color.acTexto3)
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

struct BotonPrincipal: View {
    let texto: String
    var habilitado = true
    var cargando = false
    let alPulsar: () -> Void

    var body: some View {
        Button(action: alPulsar) {
            HStack {
                if cargando { ProgressView().tint(Color.acBlanco) } else { Text(texto).fontWeight(.semibold) }
            }
            .frame(maxWidth: .infinity, minHeight: 52)
        }
        .foregroundStyle(Color.acBlanco)
        .background(Color.acNegro.opacity(habilitado && !cargando ? 1 : 0.4), in: Capsule())
        .disabled(!habilitado || cargando)
    }
}

struct BotonTexto: View {
    let texto: String
    let alPulsar: () -> Void
    var body: some View {
        Button(texto, action: alPulsar).frame(maxWidth: .infinity).foregroundStyle(Color.acTexto)
    }
}

/// Mensaje de error; VoiceOver lo anuncia al aparecer.
struct MensajeError: View {
    let texto: String?
    var body: some View {
        if let texto {
            Text(texto)
                .font(.callout)
                .foregroundStyle(Color.acErrorTexto)
                .padding(Espacio.m)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Color.acError.opacity(Opacidad.fondoError), in: RoundedRectangle(cornerRadius: Radio.medio))
                .onAppear { UIAccessibility.post(notification: .announcement, argument: texto) }
        }
    }
}

struct Cargando: View {
    var body: some View {
        VStack(spacing: Espacio.l) {
            Text("AvantCode Control").font(.title2.bold())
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
            .background(Color.acTarjeta, in: RoundedRectangle(cornerRadius: Radio.grande))
    }
}

struct Dato: View {
    let etiqueta: String
    let valor: String
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(etiqueta).font(.footnote.weight(.medium)).foregroundStyle(Color.acTexto3)
            Text(valor).foregroundStyle(Color.acTexto)
        }
        .padding(.vertical, Espacio.s)
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
    }
}
