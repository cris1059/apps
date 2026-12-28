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
    static let acTexto2 = Color(argb: ColoresAC.shared.texto2)
    static let acGris150 = Color(argb: ColoresAC.shared.gris150)

    /// Lima al 20 % para lo no leído (A1).
    static let acLimaNoLeido = Color(argb: ColoresAC.shared.lima).opacity(Opacidad.limaNoLeido)
    static let acLimaPresionado = Color(argb: ColoresAC.shared.lima).opacity(Opacidad.limaPresionado)
    /// Texto sobre fondo oscuro (A1): blanco al .62 y al .36.
    static let acTextoOscuroSecundario = Color(argb: ColoresAC.shared.blanco).opacity(Opacidad.textoOscuroSecundario)
    static let acTextoOscuroTerciario = Color(argb: ColoresAC.shared.blanco).opacity(Opacidad.textoOscuroTerciario)
}

/// Relojes con personalidad (SP-06B, D10), de `RelojAC`: colores, opacidades y medidas.
enum ColoresReloj {
    static let caratulaArriba = Color(argb: RelojAC.shared.caratulaArriba)
    static let caratulaAbajo = Color(argb: RelojAC.shared.caratulaAbajo)
    static let flipArriba = Color(argb: RelojAC.shared.flipArriba)
    static let flipAbajo = Color(argb: RelojAC.shared.flipAbajo)
    static let flipDigito = Color(argb: RelojAC.shared.flipDigito)
    static let papel = Color(argb: RelojAC.shared.papel)
    static let segmentoApagado = Double(RelojAC.shared.opacidadSegmentoApagado)
    static let trazoCaratula = Double(RelojAC.shared.opacidadTrazoCaratula)
    static let reflejo = Double(RelojAC.shared.opacidadReflejo)
    static let sufijoCaratula = Double(RelojAC.shared.opacidadSufijoCaratula)
    static let puntoApagado = Double(RelojAC.shared.opacidadPuntoApagado)
    static let bordePapel = Double(RelojAC.shared.opacidadBordePapel)
    static let regla = Double(RelojAC.shared.opacidadRegla)
    static let contornoSeparador = Double(RelojAC.shared.opacidadContornoSeparador)
    static let separadorApagado = Double(RelojAC.shared.opacidadSeparadorApagado)
}

/// Mapa de «Mi ubicación» y del detalle de un marcaje (SP-06B, C1 y C3), de `MapaAC`.
enum ColoresMapa {
    static let geocerca = Color(argb: MapaAC.shared.geocerca)
    static let precision = Color(argb: MapaAC.shared.precision)
    static let puntoYo = Color(argb: MapaAC.shared.puntoYo)
    static let puntoValidado = Color(argb: MapaAC.shared.puntoValidado)
    static let puntoFuera = Color(argb: MapaAC.shared.puntoFuera)
    static let puntoNeutro = Color(argb: MapaAC.shared.puntoNeutro)
    static let bordePunto = Color(argb: MapaAC.shared.bordePunto)
    static let trazo = Double(MapaAC.shared.opacidadTrazo)
    static let relleno = Double(MapaAC.shared.opacidadRelleno)
}

enum MedidasMapa {
    static let trazo = CGFloat(MapaAC.shared.trazo)
    static let radioPunto = CGFloat(MapaAC.shared.radioPunto)
    static let bordePunto = CGFloat(MapaAC.shared.anchoBordePunto)
    static let altoHoy = CGFloat(MapaAC.shared.altoHoy)
    static let altoDetalle = CGFloat(MapaAC.shared.altoDetalle)
    static let margenEncuadre = Double(MapaAC.shared.margenEncuadre)
    static let radioMinimoEncuadre = Double(MapaAC.shared.radioMinimoEncuadre)
}

enum MedidasReloj {
    static let altoCaratula = CGFloat(RelojAC.shared.altoCaratula)
    static let radioCaratula = CGFloat(RelojAC.shared.radioCaratula)
    static let altoDigito = CGFloat(RelojAC.shared.altoDigito)
    static let inclinacion = Double(RelojAC.shared.inclinacion)
    static let contornoSeparador = CGFloat(RelojAC.shared.contornoSeparador)
    static let haloPunto = CGFloat(RelojAC.shared.haloPunto)
    static let flipAncho = CGFloat(RelojAC.shared.flipAncho)
    static let flipAlto = CGFloat(RelojAC.shared.flipAlto)
    static let radioFlip = CGFloat(RelojAC.shared.radioFlip)
    static let flipCaida = Double(RelojAC.shared.flipCaida) / 1000
}

/// Fondo y texto de una insignia (A1), de `InsigniasAC`.
struct ColoresInsignia {
    let fondo: Color
    let texto: Color

    static let exito = ColoresInsignia(fondo: Color(argb: InsigniasAC.shared.exitoFondo), texto: Color(argb: InsigniasAC.shared.exitoTexto))
    static let aviso = ColoresInsignia(fondo: Color(argb: InsigniasAC.shared.avisoFondo), texto: Color(argb: InsigniasAC.shared.avisoTexto))
    static let error = ColoresInsignia(fondo: Color(argb: InsigniasAC.shared.errorFondo), texto: Color(argb: InsigniasAC.shared.errorTexto))
    static let info = ColoresInsignia(fondo: Color(argb: InsigniasAC.shared.infoFondo), texto: Color(argb: InsigniasAC.shared.infoTexto))
    static let neutra = ColoresInsignia(
        fondo: Color(argb: ColoresAC.shared.negro).opacity(Double(OpacidadesInsigniaAC.shared.neutraFondo)),
        texto: Color(argb: InsigniasAC.shared.neutraTexto)
    )
}

/// Medidas de la insignia (A4).
enum MedidasInsignia {
    static let punto = CGFloat(InsigniasAC.shared.tamanoPunto)
    static let opacidadPunto = Double(InsigniasAC.shared.opacidadPunto)
    static let relleno = CGFloat(InsigniasAC.shared.relleno)
    static let texto = CGFloat(InsigniasAC.shared.tamanoTexto)
}

/// Movimiento de la web (A1): curva `--ac-ease`, duraciones y escala al presionar.
enum Movimiento {
    static let rapida = Double(MovimientoAC.shared.rapida) / 1000
    static let normal = Double(MovimientoAC.shared.normal) / 1000
    static let hoja = Double(MovimientoAC.shared.hoja) / 1000
    static let entrada = Double(MovimientoAC.shared.entrada) / 1000
    static let escalaPresionado = CGFloat(MovimientoAC.shared.escalaPresionado)
    static let desplazamientoEntrada = CGFloat(MovimientoAC.shared.desplazamientoEntrada)
    static let duracionCheck = Double(MovimientoAC.shared.duracionCheck) / 1000
    static let duracionDestello = Double(MovimientoAC.shared.duracionDestello) / 1000
    static let permanenciaCheck = Double(MovimientoAC.shared.permanenciaCheck) / 1000
    static let brilloEsqueleto = Double(MovimientoAC.shared.brilloEsqueleto) / 1000
    static let chispas = Int(MovimientoAC.shared.chispas)

    /// `cubic-bezier(.22,.61,.36,1)` con la duración dada.
    static func curva(_ duracion: Double) -> Animation {
        .timingCurve(Double(MovimientoAC.shared.curvaX1), Double(MovimientoAC.shared.curvaY1),
                     Double(MovimientoAC.shared.curvaX2), Double(MovimientoAC.shared.curvaY2), duration: duracion)
    }
}

/// Opacidades de `OpacidadesAC`.
enum Opacidad {
    static let superficieTenue = Double(OpacidadesAC.shared.superficieTenue)
    static let botonTenue = Double(OpacidadesAC.shared.botonTenue)
    static let deshabilitado = Double(OpacidadesAC.shared.deshabilitado)
    static let textoTenueOscuro = Double(OpacidadesAC.shared.textoTenueOscuro)
    static let vidrioOscuro = Double(OpacidadesAC.shared.vidrioOscuro)
    static let textoOscuroSecundario = Double(OpacidadesAC.shared.textoOscuroSecundario)
    static let textoOscuroTerciario = Double(OpacidadesAC.shared.textoOscuroTerciario)
    static let limaNoLeido = Double(OpacidadesAC.shared.limaNoLeido)
    static let limaPresionado = Double(OpacidadesAC.shared.limaPresionado)
    static let esqueleto = Double(OpacidadesAC.shared.esqueleto)
    static let brilloEsqueleto = Double(OpacidadesAC.shared.brilloEsqueleto)
}

enum Espacio {
    static let xs = CGFloat(EspaciadoAC.shared.xs)
    static let s = CGFloat(EspaciadoAC.shared.s)
    static let m = CGFloat(EspaciadoAC.shared.m)
    static let l = CGFloat(EspaciadoAC.shared.l)
    static let xl = CGFloat(EspaciadoAC.shared.xl)
    static let xxl = CGFloat(EspaciadoAC.shared.xxl)
}

enum Radio {
    static let chico = CGFloat(RadiosAC.shared.chico)
    static let medio = CGFloat(RadiosAC.shared.medio)
    static let grande = CGFloat(RadiosAC.shared.grande)
    static let extra = CGFloat(RadiosAC.shared.extra)
    static let pastilla = CGFloat(RadiosAC.shared.pastilla)
    static let campo = CGFloat(RadiosAC.shared.campo)
    static let hoja = CGFloat(RadiosAC.shared.hoja)
}

/// Tarjeta de la web (A1): fondo blanco, borde fino y sombra suave (dos capas).
struct EstiloTarjeta: ViewModifier {
    var radio: CGFloat = Radio.grande
    func body(content: Content) -> some View {
        let base = Color(argb: SombrasAC.shared.color)
        content
            .background(Color.acTarjeta, in: RoundedRectangle(cornerRadius: radio, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: radio, style: .continuous).stroke(base.opacity(Double(SombrasAC.shared.bordeOpacidad)), lineWidth: 1))
            .shadow(color: base.opacity(Double(SombrasAC.shared.cortaOpacidad)), radius: CGFloat(SombrasAC.shared.cortaDesenfoque) / 2, y: CGFloat(SombrasAC.shared.cortaY))
            .shadow(color: base.opacity(Double(SombrasAC.shared.largaOpacidad)), radius: CGFloat(SombrasAC.shared.largaDesenfoque) / 2, y: CGFloat(SombrasAC.shared.largaY))
    }
}

extension View {
    /// Fondo de tarjeta con borde fino y sombra suave.
    func tarjetaAC(radio: CGFloat = Radio.grande) -> some View { modifier(EstiloTarjeta(radio: radio)) }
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

    /// Etiqueta de 14 pt (A6), igual que Android; escala con Dynamic Type relativo a `.callout`.
    static func acEtiqueta(_ peso: Font.Weight = .regular) -> Font {
        .custom(FuenteAC.nombre(titulo: false, peso), size: 14, relativeTo: .callout)
    }

    /// Tamaño fijo en puntos que escala con Dynamic Type relativo a `estilo` (cifras, insignias).
    static func ac(_ tamano: CGFloat, relativeTo estilo: Font.TextStyle, _ peso: Font.Weight = .regular) -> Font {
        .custom(FuenteAC.nombre(titulo: FuenteAC.esTitulo(estilo), peso), size: tamano, relativeTo: estilo)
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
        // Pestaña activa (A4): el lima no se lee como texto sobre la barra clara, así que el ícono y el título activos
        // van en negro y el lima va de fondo (indicador de selección), como en Android.
        let negro = UIColor(Color.acNegro)
        let gris = UIColor(Color.acTexto3)
        let lima = UIColor(Color.acLima)
        let indicador = UIGraphicsImageRenderer(size: CGSize(width: 64, height: 32)).image { _ in
            lima.setFill()
            UIBezierPath(roundedRect: CGRect(x: 0, y: 0, width: 64, height: 32), cornerRadius: 16).fill()
        }.resizableImage(withCapInsets: UIEdgeInsets(top: 16, left: 24, bottom: 16, right: 24), resizingMode: .stretch)
        let barraPestanas = UITabBarAppearance()
        barraPestanas.configureWithDefaultBackground()
        for capa in [barraPestanas.stackedLayoutAppearance, barraPestanas.inlineLayoutAppearance, barraPestanas.compactInlineLayoutAppearance] {
            capa.normal.titleTextAttributes = [.font: pestana, .foregroundColor: gris]
            capa.normal.iconColor = gris
            capa.selected.titleTextAttributes = [.font: pestana, .foregroundColor: negro]
            capa.selected.iconColor = negro
            // Insignia de la pestaña Avisos: negra con texto blanco, no roja (A4).
            for estado in [capa.normal, capa.selected] {
                estado.badgeBackgroundColor = negro
                estado.badgeTextAttributes = [.foregroundColor: UIColor.white]
            }
        }
        barraPestanas.selectionIndicatorImage = indicador
        UITabBar.appearance().standardAppearance = barraPestanas
        UITabBar.appearance().scrollEdgeAppearance = barraPestanas
        // El teclado siempre claro, aunque una pantalla pida el esquema oscuro (inicio de sesión).
        UITextField.appearance().keyboardAppearance = .light
    }
}
