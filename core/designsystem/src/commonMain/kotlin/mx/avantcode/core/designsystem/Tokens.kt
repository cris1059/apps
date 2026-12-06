package mx.avantcode.core.designsystem

/**
 * Tokens de diseño de AvantCode, tomados de las variables `--ac-*` de las webs (iguales en Control y Academy).
 * Solo valores: cada plataforma arma sus componentes nativos (Material 3 / SwiftUI).
 * Colores en ARGB (`0xAARRGGBB`).
 */
object ColoresAC {
    const val lima: Long = 0xFFD4FF3F        // acento de marca
    const val negro: Long = 0xFF161616
    const val negro2: Long = 0xFF222222
    const val marco: Long = 0xFF0E0E0E
    const val blanco: Long = 0xFFFFFFFF
    const val texto: Long = 0xFF141414
    const val texto2: Long = 0xFF464646
    const val texto3: Long = 0xFF6B6B6B
    const val gris50: Long = 0xFFF7F7F7
    const val gris100: Long = 0xFFF3F3F3
    const val gris150: Long = 0xFFECECEC
    const val gris200: Long = 0xFFE3E3E3
    const val gris300: Long = 0xFFD2D2D2

    // Estados (no existen en la web; se definen aquí para las apps)
    const val exito: Long = 0xFF1F9D55
    const val error: Long = 0xFFD93025
    const val aviso: Long = 0xFFE8A317
}

/** Espaciado en dp / pt (escala de 4). */
object EspaciadoAC {
    const val xs = 4
    const val s = 8
    const val m = 12
    const val l = 16
    const val xl = 24
    const val xxl = 32
}

/** Radios de esquina en dp / pt. */
object RadiosAC {
    const val chico = 8
    const val medio = 12
    const val grande = 20
    const val pastilla = 999
}

/** Familia tipográfica de la web: Inter Tight (títulos) / Inter (texto); en apps se usa la del sistema hasta empaquetarla. */
object TipografiaAC {
    const val familiaTitulos = "Inter Tight"
    const val familiaTexto = "Inter"
}
