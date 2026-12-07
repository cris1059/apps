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

    // Estados de las apps (la web tiene otros en control.css; cuál manda está en P11 de ESTADO.md)
    const val exito: Long = 0xFF1F9D55
    const val error: Long = 0xFFD93025
    const val aviso: Long = 0xFFE8A317
    // Texto sobre el fondo tenue de cada estado (contraste AA)
    const val exitoTexto: Long = 0xFF14663A
    const val avisoTexto: Long = 0xFF6B4A00
    const val errorTexto: Long = 0xFF9C1C13
}

/** Opacidades (0–1) que se aplican sobre un color de `ColoresAC`. */
object OpacidadesAC {
    const val fondoExito = 0.12f     // sobre `exito`
    const val fondoAviso = 0.18f     // sobre `aviso`
    const val fondoError = 0.10f     // sobre `error`
    const val superficieTenue = 0.05f // sobre `texto`: campo o tarjeta tenue (kiosco)
    const val botonTenue = 0.06f      // sobre `texto`: botón secundario tenue (kiosco)
    const val deshabilitado = 0.4f    // control deshabilitado (botón principal, marcar)
    const val textoTenueOscuro = 0.45f // sobre `blanco`: segunda parte de la frase del panel oscuro (web `text-white/45`)
    const val vidrioOscuro = 0.10f    // sobre `blanco`: píldora de vidrio en el panel oscuro (web `bg-white/5`–`/10`)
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
