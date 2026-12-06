import SwiftUI
import AcademyKit

/// Colores, espacios y radios de `core:designsystem` para SwiftUI (igual que el `Tema.swift` de Control).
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

    static let acNegro = Color(argb: ColoresAC.shared.negro)
    static let acFondo = Color(argb: ColoresAC.shared.gris100)
    static let acTarjeta = Color(argb: ColoresAC.shared.blanco)
    static let acExito = Color(argb: ColoresAC.shared.exito)
    static let acError = Color(argb: ColoresAC.shared.error)
}

enum Espacio {
    static let s = CGFloat(EspaciadoAC.shared.s)
    static let m = CGFloat(EspaciadoAC.shared.m)
    static let l = CGFloat(EspaciadoAC.shared.l)
    static let xl = CGFloat(EspaciadoAC.shared.xl)
}

enum Radio {
    static let grande = CGFloat(RadiosAC.shared.grande)
}
