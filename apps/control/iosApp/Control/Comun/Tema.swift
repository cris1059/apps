import SwiftUI
import ControlKit

/// Colores de `core:designsystem` (ColoresAC) para SwiftUI.
extension Color {
    init(argb: Int64) {
        let v = UInt32(truncatingIfNeeded: argb)
        self.init(
            .sRGB,
            red: Double((v >> 16) & 0xFF) / 255,
            green: Double((v >> 8) & 0xFF) / 255,
            blue: Double(v & 0xFF) / 255,
            opacity: Double((v >> 24) & 0xFF) / 255
        )
    }

    static let acLima = Color(argb: ColoresAC.shared.lima)
    static let acNegro = Color(argb: ColoresAC.shared.negro)
    static let acNegro2 = Color(argb: ColoresAC.shared.negro2)
    static let acMarco = Color(argb: ColoresAC.shared.marco)
    static let acFondo = Color(argb: ColoresAC.shared.gris100)
    static let acBlanco = Color(argb: ColoresAC.shared.blanco)
    static let acTarjeta = Color(argb: ColoresAC.shared.blanco)
    static let acTexto = Color(argb: ColoresAC.shared.texto)
    static let acTexto3 = Color(argb: ColoresAC.shared.texto3)
    static let acBorde = Color(argb: ColoresAC.shared.gris300)
    static let acExito = Color(argb: ColoresAC.shared.exito)
    static let acError = Color(argb: ColoresAC.shared.error)
    static let acAviso = Color(argb: ColoresAC.shared.aviso)
    static let acExitoFondo = Color(argb: ColoresAC.shared.exitoFondo)
    static let acErrorFondo = Color(argb: ColoresAC.shared.errorFondo)
    static let acAvisoFondo = Color(argb: ColoresAC.shared.avisoFondo)
}

/// Opacidades de `OpacidadesAC`.
enum Opacidad {
    static let superficieTenue = Double(OpacidadesAC.shared.superficieTenue)
    static let botonTenue = Double(OpacidadesAC.shared.botonTenue)
    static let deshabilitado = Double(OpacidadesAC.shared.deshabilitado)
    static let textoTenueOscuro = Double(OpacidadesAC.shared.textoTenueOscuro)
    static let vidrioOscuro = Double(OpacidadesAC.shared.vidrioOscuro)
}

enum Espacio {
    static let xs = CGFloat(EspaciadoAC.shared.xs)
    static let s = CGFloat(EspaciadoAC.shared.s)
    static let m = CGFloat(EspaciadoAC.shared.m)
    static let l = CGFloat(EspaciadoAC.shared.l)
    static let xl = CGFloat(EspaciadoAC.shared.xl)
}

enum Radio {
    static let chico = CGFloat(RadiosAC.shared.chico)
    static let medio = CGFloat(RadiosAC.shared.medio)
    static let grande = CGFloat(RadiosAC.shared.grande)
    static let extra = CGFloat(RadiosAC.shared.extra)
}

/// Alturas de `AlturasAC`.
enum Altura {
    static let boton = CGFloat(AlturasAC.shared.boton)
    static let botonGrande = CGFloat(AlturasAC.shared.botonGrande)
    static let tactil = CGFloat(AlturasAC.shared.tactilIos)
}

/// Tipografía de la marca: Inter (texto) e Inter Tight (títulos), registradas con `UIAppFonts`.
/// Escalan con Dynamic Type porque se declaran `relativeTo` el estilo.
enum FuenteAC {
    /// Tamaño base (pt) de cada estilo de texto en iOS.
    static func tamanoBase(_ estilo: Font.TextStyle) -> CGFloat {
        switch estilo {
        case .largeTitle: 34
        case .title: 28
        case .title2: 22
        case .title3: 20
        case .headline, .body: 17
        case .callout: 16
        case .subheadline: 15
        case .footnote: 13
        case .caption: 12
        case .caption2: 11
        @unknown default: 17
        }
    }

    static func esTitulo(_ estilo: Font.TextStyle) -> Bool {
        switch estilo {
        case .largeTitle, .title, .title2, .title3: true
        default: false
        }
    }

    /// Nombre PostScript según la familia y el peso.
    static func nombre(titulo: Bool, _ peso: Font.Weight) -> String {
        let nivel: Int
        if peso == .ultraLight || peso == .thin || peso == .light { nivel = 0 }
        else if peso == .regular { nivel = 1 }
        else if peso == .medium { nivel = 2 }
        else if peso == .semibold { nivel = 3 }
        else { nivel = 4 }
        if titulo {
            return ["InterTight-Light", "InterTight-Medium", "InterTight-Medium", "InterTight-SemiBold", "InterTight-Bold"][nivel]
        }
        return ["Inter-Regular", "Inter-Regular", "Inter-Medium", "Inter-SemiBold", "Inter-Bold"][nivel]
    }
}

extension Font {
    /// Fuente de la app para un estilo de texto: `.font(.ac(.headline, .semibold))`.
    static func ac(_ estilo: Font.TextStyle, _ peso: Font.Weight = .regular) -> Font {
        .custom(FuenteAC.nombre(titulo: FuenteAC.esTitulo(estilo), peso), size: FuenteAC.tamanoBase(estilo), relativeTo: estilo)
    }

    /// Para tamaños propios (relojes, marca): `tamano` ya viene escalado con `@ScaledMetric`.
    static func ac(tamano: CGFloat, _ peso: Font.Weight = .regular, titulo: Bool = false) -> Font {
        .custom(FuenteAC.nombre(titulo: titulo, peso), fixedSize: tamano)
    }
}

/// Fuentes de las barras del sistema (títulos grandes y pestañas). Se llama una vez al iniciar la app.
@MainActor
enum AparienciaBarras {
    static func configurar() {
        func escalada(_ nombre: String, _ tamano: CGFloat, _ estilo: UIFont.TextStyle) -> UIFont {
            let base = UIFont(name: nombre, size: tamano) ?? .systemFont(ofSize: tamano)
            return UIFontMetrics(forTextStyle: estilo).scaledFont(for: base)
        }
        let barra = UINavigationBarAppearance()
        barra.configureWithDefaultBackground()
        barra.largeTitleTextAttributes = [.font: escalada("InterTight-Bold", 34, .largeTitle)]
        barra.titleTextAttributes = [.font: escalada("Inter-SemiBold", 17, .headline)]
        UINavigationBar.appearance().standardAppearance = barra
        UINavigationBar.appearance().scrollEdgeAppearance = {
            let a = UINavigationBarAppearance()
            a.configureWithTransparentBackground()
            a.largeTitleTextAttributes = barra.largeTitleTextAttributes
            a.titleTextAttributes = barra.titleTextAttributes
            return a
        }()
        let pestana = escalada("Inter-Medium", 10, .caption2)
        UITabBarItem.appearance().setTitleTextAttributes([.font: pestana], for: .normal)
        UITabBarItem.appearance().setTitleTextAttributes([.font: pestana], for: .selected)
        // El teclado siempre claro, aunque una pantalla pida el esquema oscuro (inicio de sesión).
        UITextField.appearance().keyboardAppearance = .light
    }
}
