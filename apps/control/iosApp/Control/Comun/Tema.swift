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
    static let acFondo = Color(argb: ColoresAC.shared.gris100)
    static let acBlanco = Color(argb: ColoresAC.shared.blanco)
    static let acTarjeta = Color(argb: ColoresAC.shared.blanco)
    static let acTexto = Color(argb: ColoresAC.shared.texto)
    static let acTexto3 = Color(argb: ColoresAC.shared.texto3)
    static let acBorde = Color(argb: ColoresAC.shared.gris300)
    static let acExito = Color(argb: ColoresAC.shared.exito)
    static let acError = Color(argb: ColoresAC.shared.error)
    static let acAviso = Color(argb: ColoresAC.shared.aviso)
    static let acExitoTexto = Color(argb: ColoresAC.shared.exitoTexto)
    static let acErrorTexto = Color(argb: ColoresAC.shared.errorTexto)
    static let acAvisoTexto = Color(argb: ColoresAC.shared.avisoTexto)
}

/// Opacidades de `OpacidadesAC`.
enum Opacidad {
    static let fondoExito = Double(OpacidadesAC.shared.fondoExito)
    static let fondoAviso = Double(OpacidadesAC.shared.fondoAviso)
    static let fondoError = Double(OpacidadesAC.shared.fondoError)
    static let superficieTenue = Double(OpacidadesAC.shared.superficieTenue)
    static let botonTenue = Double(OpacidadesAC.shared.botonTenue)
    static let deshabilitado = Double(OpacidadesAC.shared.deshabilitado)
}

enum Espacio {
    static let xs = CGFloat(EspaciadoAC.shared.xs)
    static let s = CGFloat(EspaciadoAC.shared.s)
    static let m = CGFloat(EspaciadoAC.shared.m)
    static let l = CGFloat(EspaciadoAC.shared.l)
    static let xl = CGFloat(EspaciadoAC.shared.xl)
}

enum Radio {
    static let medio = CGFloat(RadiosAC.shared.medio)
    static let grande = CGFloat(RadiosAC.shared.grande)
}
