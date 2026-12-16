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
    const val textoOscuroSecundario = 0.62f // sobre `blanco`: texto secundario sobre fondo oscuro
    const val textoOscuroTerciario = 0.36f  // sobre `blanco`: texto terciario sobre fondo oscuro
    const val limaNoLeido = 0.20f     // sobre `lima`: fondo de lo no leído (avisos)
    const val limaPresionado = 0.45f  // sobre `lima`: pastilla de un enlace y fondo de una fila mientras se presionan (D9)
    const val esqueleto = 0.07f       // sobre `texto`: bloque gris de un esqueleto de carga (E3)
    const val brilloEsqueleto = 0.55f // sobre `blanco`: franja de brillo que recorre el esqueleto (E3)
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
    const val campo = 14          // campos de texto (A1)
    const val hoja = 28           // hojas inferiores (A1)
}

/**
 * Insignias de la web (A1): fondo y texto de cada tono. Distintas de `exito`/`aviso`/`error` de [ColoresAC],
 * que son los de los mensajes. La neutra es negro al [OpacidadesInsigniaAC.neutraFondo] con `texto2`.
 * `info` (violeta) lo aprobó el usuario el 2026-12-15 (D3).
 */
object InsigniasAC {
    const val exitoFondo: Long = 0xFFE4F4EF
    const val exitoTexto: Long = 0xFF0B655D
    const val avisoFondo: Long = 0xFFFFF1D2
    const val avisoTexto: Long = 0xFF8A5A00
    const val errorFondo: Long = 0xFFFDE8E7
    const val errorTexto: Long = 0xFFB3261E
    const val infoFondo: Long = 0xFFEFEAFE
    const val infoTexto: Long = 0xFF5B32D6
    const val neutraTexto: Long = 0xFF464646
    const val tamanoPunto = 6          // diámetro del punto, en dp / pt
    const val opacidadPunto = 0.85f    // el punto lleva el color del texto
    const val relleno = 10             // relleno horizontal (el vertical es 4)
    const val tamanoTexto = 12         // sp / pt
}

object OpacidadesInsigniaAC {
    const val neutraFondo = 0.06f      // sobre `negro`
}

/**
 * Tarjeta de la web (A1): borde fino y sombra suave, aproximando
 * `0 1px 2px rgba(20,20,20,.04), 0 16px 40px -16px rgba(20,20,20,.16)`.
 * Ni Compose ni SwiftUI tienen «spread» negativo, así que la sombra larga se acerca con menos desenfoque y opacidad.
 */
object SombrasAC {
    const val color: Long = 0xFF141414
    const val bordeOpacidad = 0.045f
    const val cortaY = 1
    const val cortaDesenfoque = 2
    const val cortaOpacidad = 0.04f
    const val largaY = 10
    const val largaDesenfoque = 24
    const val largaOpacidad = 0.08f
    /** Altura de la sombra en Android (dp), que dibuja la suya a partir de la elevación. */
    const val elevacionAndroid = 6
}

/**
 * Movimiento de la web (A1): `--ac-ease` = `cubic-bezier(.22,.61,.36,1)`, duraciones y escala al presionar.
 * Duraciones en milisegundos.
 */
object MovimientoAC {
    const val curvaX1 = 0.22f
    const val curvaY1 = 0.61f
    const val curvaX2 = 0.36f
    const val curvaY2 = 1f
    const val rapida = 120
    const val normal = 200
    const val hoja = 350
    const val entrada = 300
    const val escalaPresionado = 0.97f
    /** Desplazamiento de la entrada de una pantalla, en dp / pt. */
    const val desplazamientoEntrada = 10
    // Destello al marcar (A3)
    const val duracionCheck = 420
    const val duracionDestello = 560
    const val chispas = 10
    const val permanenciaCheck = 900
    /** Una pasada del brillo de los esqueletos de carga (E3); sin brillo con «reducir movimiento». */
    const val brilloEsqueleto = 1200
}

/** Reloj de Hoy (SP-06B, D8). Medidas en dp / pt; tiempos en ms. */
object RelojAC {
    /** Tamaño base de la hora; crece con Dynamic Type / escala de fuente hasta [tamanoMaximo]. */
    const val tamano = 56
    const val tamanoMaximo = 84
    /** Tamaño de la hora dentro del anillo y diámetro del anillo. */
    const val tamanoEnAnillo = 40
    const val diametroAnillo = 176
    const val grosorAnillo = 3
    const val puntaAnillo = 9
    const val grosorBarra = 4
    /** Deslizamiento del dígito que cambia (estilo Rodillo). */
    const val rodillo = 180
    /** Opacidad de los dos puntos del reloj, en lima (lo pidió el usuario el 2026-12-15, aunque en la tarjeta clara contraste menos). */
    const val opacidadSeparador = 1f
    /** Opacidad de la pista de la barra y del anillo. */
    const val opacidadPista = 0.08f

    // Relojes con personalidad (SP-06B, D10): se dibujan con Canvas / Path, sin fuentes nuevas.
    /** Carátula (Carátula gris, Matriz lima, Tinta): alto base y radio. */
    const val altoCaratula = 132
    const val radioCaratula = 20
    /** Alto de un dígito de 7 segmentos o de matriz dentro de la carátula (crece con la escala, con tope). */
    const val altoDigito = 78
    /** Inclinación de los dígitos de 7 segmentos, en grados (hacia la derecha). */
    const val inclinacion = 6
    const val caratulaArriba: Long = 0xFF2E2E2E
    const val caratulaAbajo: Long = 0xFF1F1F1F
    /** Sobre blanco: segmentos apagados, trazo interior y reflejo de la Carátula gris; a. m./p. m. sobre la carátula. */
    const val opacidadSegmentoApagado = 0.07f
    const val opacidadTrazoCaratula = 0.08f
    const val opacidadReflejo = 0.05f
    const val opacidadSufijoCaratula = 0.60f
    /** Matriz lima: puntos apagados (sobre lima) y halo de los encendidos (radio del desenfoque en dp / pt). */
    const val opacidadPuntoApagado = 0.08f
    const val haloPunto = 3
    /** Flip: tarjetas, bisagra y dígitos; caída de la mitad de arriba al cambiar el minuto. */
    const val flipArriba: Long = 0xFF1E1E1E
    const val flipAbajo: Long = 0xFF232323
    const val flipDigito: Long = 0xFFF7F7F7
    const val flipAncho = 62
    const val flipAlto = 96
    const val radioFlip = 10
    const val flipCaida = 450
    /** Tinta: papel, borde fino y regla de abajo (negro con opacidad). */
    const val papel: Long = 0xFFE9E8E2
    const val opacidadBordePapel = 0.08f
    const val opacidadRegla = 0.15f
    /** Contorno de los dos puntos lima sobre el papel (E8): sin él el lima casi no se ve (1,1:1); con él, ≥ 3:1. */
    const val contornoSeparador = 1.5f
    const val opacidadContornoSeparador = 0.85f
    /** Parpadeo de los dos puntos: un cambio por segundo, apagados a esta opacidad. */
    const val opacidadSeparadorApagado = 0.15f
}

/**
 * Mapa de «Mi ubicación» y del detalle de un marcaje (SP-06B, C1 y C3), con los colores de `Mapa.jsx` de la web:
 * la geocerca de la sucursal en tinta, la precisión y mi punto en azul, el punto de un marcaje según su estado.
 */
object MapaAC {
    const val geocerca: Long = 0xFF141414
    const val precision: Long = 0xFF2563EB
    const val puntoYo: Long = 0xFF2563EB
    const val puntoValidado: Long = 0xFF141414
    const val puntoFuera: Long = 0xFFE5484D
    const val puntoNeutro: Long = 0xFF8E8E93
    const val bordePunto: Long = 0xFFFFFFFF
    const val trazo = 2               // grosor del borde de un círculo, en dp / pt
    const val opacidadTrazo = 0.9f
    const val opacidadRelleno = 0.1f
    const val radioPunto = 7          // dp / pt
    const val anchoBordePunto = 2
    const val altoHoy = 180           // mapa de la tarjeta «Lugar» en Hoy
    const val altoDetalle = 240       // mapa de la hoja de detalle
    const val margenEncuadre = 1.4f   // el encuadre deja este factor de aire alrededor de los círculos
    const val radioMinimoEncuadre = 120 // metros: sin círculos, encuadra al menos esta distancia alrededor del punto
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
