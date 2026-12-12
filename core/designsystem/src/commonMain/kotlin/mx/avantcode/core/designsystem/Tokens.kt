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

    // Estados: los de la web (`control.css`, decisión P11). Texto sobre su fondo claro, contraste AA (≥ 5,5:1).
    // Cada texto también sirve de color sólido (indicadores, borde de campo con error) y se lee sobre blanco (≥ 6,5:1).
    const val exito: Long = 0xFF0B655D       // `.ctl-ok`
    const val exitoFondo: Long = 0xFFE6F5F2
    const val error: Long = 0xFFB42318       // `.ctl-aviso`
    const val errorFondo: Long = 0xFFFDECEA
    const val aviso: Long = 0xFF8A5A00       // `.ctl-aviso--suave`
    const val avisoFondo: Long = 0xFFFFF6E0
}

/** Opacidades (0–1) que se aplican sobre un color de `ColoresAC`. */
object OpacidadesAC {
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

/**
 * Radios de esquina en dp / pt: la escala de la web (`--ac-radio-sm` 12, `--ac-radio` 20, `--ac-radio-lg` 24, `--ac-radio-xl` 32).
 * Campos, avisos y teclas: `chico`. Tarjetas y panel: `grande` (como `.card`). Botones y etiquetas: `pastilla`.
 */
object RadiosAC {
    const val chico = 12
    const val medio = 20
    const val grande = 24
    const val extra = 32
    const val pastilla = 999
}

/** Alturas mínimas en dp / pt. */
object AlturasAC {
    const val boton = 52          // botón estándar (principal y secundario)
    const val botonGrande = 64    // kiosco: teclado numérico y acciones a distancia
    const val tactilIos = 44      // mínimo táctil en iOS (filas, íconos)
    const val tactilAndroid = 48  // mínimo táctil en Android (filas, íconos)
}

/** Familia tipográfica de la web: Inter Tight (títulos) / Inter (texto); en apps se usa la del sistema hasta empaquetarla. */
object TipografiaAC {
    const val familiaTitulos = "Inter Tight"
    const val familiaTexto = "Inter"
}
