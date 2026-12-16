package mx.avantcode.control.android.jornada

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import mx.avantcode.control.android.comun.movimientoReducido
import mx.avantcode.control.android.tema.CurvaAC
import mx.avantcode.control.android.tema.FamiliaInterTight
import mx.avantcode.control.android.tema.colorAC
import mx.avantcode.control.jornada.MATRIZ_COLUMNAS
import mx.avantcode.control.jornada.MATRIZ_FILAS
import mx.avantcode.control.jornada.PartesHora
import mx.avantcode.control.jornada.RELOJ_TINTA_LEYENDA
import mx.avantcode.control.jornada.SEGMENTOS
import mx.avantcode.control.jornada.puntoEncendido
import mx.avantcode.control.jornada.segmentoEncendido
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RelojAC
import kotlin.math.min
import kotlin.math.tan

/*
  Relojes con personalidad (SP-06B, D10): Carátula gris, Matriz lima, Flip y Tinta. Se dibujan con Canvas / Path
  (sin fuentes nuevas); los mapas de los dígitos vienen de `shared` (Reloj.kt) para que iOS dibuje lo mismo.
  Los dígitos solo se redibujan cuando cambia el minuto: el parpadeo de los dos puntos va en su propia capa y cambia
  una vez por segundo (segundo par encendido, impar tenue). Con «reducir movimiento», sin parpadeo ni caída del flip.
*/

/** Escala del reloj con la letra del sistema, con el mismo tope que los demás estilos. */
@Composable
private fun escalaReloj(): Float = min(LocalDensity.current.fontScale, RelojAC.tamanoMaximo.toFloat() / RelojAC.tamano)

/** Opacidad de los dos puntos: un cambio por segundo; fijos con «reducir movimiento». */
@Composable
private fun alfaSeparador(partes: PartesHora): Float {
    if (movimientoReducido()) return 1f
    val s = partes.segundos.toIntOrNull() ?: 0
    return if (s % 2 == 0) 1f else RelojAC.opacidadSeparadorApagado
}

private val lima @Composable get() = colorAC(ColoresAC.lima)
private val blanco @Composable get() = colorAC(ColoresAC.blanco)

// ── 7 segmentos ─────────────────────────────────────────────────────────────────────────────────────────────────
// Caja de 60×100 por dígito (igual que la vista previa): cuatro dígitos en x = 4, 68, 160, 224 sobre un ancho de 290.
private const val ANCHO_7 = 290f
private const val ALTO_7 = 100f
private val X_7 = floatArrayOf(4f, 68f, 160f, 224f)
private val FORMAS_7: Map<Char, List<Offset>> = mapOf(
    'a' to listOf(Offset(10f, 4f), Offset(50f, 4f), Offset(44f, 12f), Offset(16f, 12f)),
    'b' to listOf(Offset(52f, 6f), Offset(52f, 47f), Offset(46f, 43f), Offset(46f, 14f)),
    'c' to listOf(Offset(52f, 53f), Offset(52f, 94f), Offset(46f, 86f), Offset(46f, 57f)),
    'd' to listOf(Offset(10f, 96f), Offset(50f, 96f), Offset(44f, 88f), Offset(16f, 88f)),
    'e' to listOf(Offset(8f, 53f), Offset(14f, 57f), Offset(14f, 86f), Offset(8f, 94f)),
    'f' to listOf(Offset(8f, 6f), Offset(14f, 14f), Offset(14f, 43f), Offset(8f, 47f)),
    'g' to listOf(Offset(10f, 50f), Offset(16f, 46f), Offset(44f, 46f), Offset(50f, 50f), Offset(44f, 54f), Offset(16f, 54f)),
)
private val INCLINACION = tan(Math.toRadians(RelojAC.inclinacion.toDouble())).toFloat()

/** Un segmento como Path, inclinado hacia la derecha (la parte de arriba se corre). */
private fun segmento(forma: List<Offset>, x0: Float): Path = Path().apply {
    forma.forEachIndexed { i, p ->
        val x = x0 + p.x + (ALTO_7 / 2 - p.y) * INCLINACION
        if (i == 0) moveTo(x, p.y) else lineTo(x, p.y)
    }
    close()
}

private fun DrawScope.dibujarSieteSegmentos(digitos: String, encendido: Color, apagado: Color) {
    val k = min(size.width / ANCHO_7, size.height / ALTO_7)
    translate((size.width - ANCHO_7 * k) / 2, (size.height - ALTO_7 * k) / 2) {
        scale(k, k, pivot = Offset.Zero) {
            digitos.take(4).forEachIndexed { i, c ->
                SEGMENTOS.forEach { s -> drawPath(segmento(FORMAS_7.getValue(s), X_7[i]), if (segmentoEncendido(c, s)) encendido else apagado) }
            }
        }
    }
}

private fun DrawScope.dibujarDosPuntos7(color: Color) {
    val k = min(size.width / ANCHO_7, size.height / ALTO_7)
    translate((size.width - ANCHO_7 * k) / 2, (size.height - ALTO_7 * k) / 2) {
        drawCircle(color, 5f * k, Offset(145f * k, 34f * k))
        drawCircle(color, 5f * k, Offset(141f * k, 68f * k))
    }
}

/** Carátula oscura con degradado, trazo interior, sombra interior y reflejo diagonal (Carátula gris). */
@Composable
private fun CaratulaOscura(fondo: Brush, contenido: @Composable BoxScope.() -> Unit) {
    val escala = escalaReloj()
    val forma = RoundedCornerShape(RelojAC.radioCaratula.dp)
    Box(
        Modifier.fillMaxWidth().height((RelojAC.altoCaratula * escala).dp).clip(forma).background(fondo)
            .border(1.dp, blanco.copy(alpha = RelojAC.opacidadTrazoCaratula), forma),
        contentAlignment = Alignment.Center,
    ) {
        // Sombra interior abajo y reflejo diagonal arriba: decorativos.
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.7f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.30f))))
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(0f to blanco.copy(alpha = RelojAC.opacidadReflejo), 0.4f to Color.Transparent, start = Offset.Zero, end = Offset.Infinite),
            ),
        )
        contenido()
    }
}

/** «Carátula gris»: 7 segmentos blancos con los apagados visibles y los dos puntos lima que parpadean. */
@Composable
fun RelojCaratula(partes: PartesHora) {
    val escala = escalaReloj()
    val fondo = Brush.verticalGradient(listOf(colorAC(RelojAC.caratulaArriba), colorAC(RelojAC.caratulaAbajo)))
    val digito = blanco
    val apagado = blanco.copy(alpha = RelojAC.opacidadSegmentoApagado)
    val separador = lima
    CaratulaOscura(fondo) {
        Row(verticalAlignment = Alignment.Bottom) {
            DigitosConSeparador(
                alto = (RelojAC.altoDigito * escala).dp,
                proporcion = ANCHO_7 / ALTO_7,
                capaDigitos = { dibujarSieteSegmentos(partes.digitos, digito, apagado) },
                capaSeparador = { alfa -> dibujarDosPuntos7(separador.copy(alpha = alfa)) },
                partes = partes,
            )
            partes.sufijo?.let {
                Text(
                    it,
                    style = TextStyle(fontFamily = FamiliaInterTight, fontWeight = FontWeight.W500, fontSize = 13.sp),
                    color = blanco.copy(alpha = RelojAC.opacidadSufijoCaratula),
                    modifier = Modifier.padding(start = EspaciadoAC.xs.dp, bottom = EspaciadoAC.xs.dp),
                )
            }
        }
    }
}

/**
 * Dos lienzos encimados del mismo tamaño: los dígitos (solo cambian con el minuto) y los dos puntos (cambian cada
 * segundo). Así el parpadeo no vuelve a dibujar los dígitos.
 */
@Composable
private fun DigitosConSeparador(
    alto: Dp,
    proporcion: Float,
    capaDigitos: DrawScope.() -> Unit,
    capaSeparador: DrawScope.(Float) -> Unit,
    partes: PartesHora,
) {
    val alfa = alfaSeparador(partes)
    val lienzo = Modifier.height(alto).aspectRatio(proporcion, matchHeightConstraintsFirst = true)
    Box {
        Canvas(lienzo, onDraw = capaDigitos)
        Canvas(lienzo) { capaSeparador(alfa) }
    }
}

// ── Matriz de puntos ────────────────────────────────────────────────────────────────────────────────────────────
// Puntos cada 11 unidades, radio 4.2; dígitos en x = 2, 62, 146, 206 sobre 264×84; dos puntos en x = 131.
private const val ANCHO_M = 264f
private const val ALTO_M = 84f
private val X_M = floatArrayOf(2f, 62f, 146f, 206f)
private const val PASO_M = 11f
private const val RADIO_M = 4.2f

private fun DrawScope.escalaMatriz(bloque: DrawScope.(Float) -> Unit) {
    val k = min(size.width / ANCHO_M, size.height / ALTO_M)
    translate((size.width - ANCHO_M * k) / 2, (size.height - ALTO_M * k) / 2) { bloque(k) }
}

/** Punto encendido con halo barato (un círculo grande y tenue detrás, sin desenfoque). */
private fun DrawScope.puntoConHalo(color: Color, centro: Offset, radio: Float, halo: Float) {
    drawCircle(color.copy(alpha = color.alpha * 0.22f), radio + halo, centro)
    drawCircle(color, radio, centro)
}

/** «Matriz lima»: puntos 5×7 lima con halo y los apagados al 8 %. */
@Composable
fun RelojMatriz(partes: PartesHora) {
    val escala = escalaReloj()
    val densidad = LocalDensity.current.density
    val encendido = lima
    val apagado = lima.copy(alpha = RelojAC.opacidadPuntoApagado)
    CaratulaOscura(Brush.verticalGradient(listOf(colorAC(ColoresAC.negro), colorAC(ColoresAC.negro)))) {
        DigitosConSeparador(
            alto = (RelojAC.altoDigito * escala).dp,
            proporcion = ANCHO_M / ALTO_M,
            capaDigitos = {
                escalaMatriz { k ->
                    val halo = RelojAC.haloPunto * densidad / 2
                    partes.digitos.take(4).forEachIndexed { i, c ->
                        for (fila in 0 until MATRIZ_FILAS) for (col in 0 until MATRIZ_COLUMNAS) {
                            val centro = Offset((X_M[i] + col * PASO_M + 5f) * k, (fila * PASO_M + 6f) * k)
                            if (puntoEncendido(c, fila, col)) puntoConHalo(encendido, centro, RADIO_M * k, halo)
                            else drawCircle(apagado, RADIO_M * k, centro)
                        }
                    }
                }
            },
            capaSeparador = { alfa ->
                escalaMatriz { k ->
                    val color = encendido.copy(alpha = alfa)
                    val halo = RelojAC.haloPunto * densidad / 2
                    puntoConHalo(color, Offset(131f * k, 28f * k), RADIO_M * k, halo)
                    puntoConHalo(color, Offset(131f * k, 56f * k), RADIO_M * k, halo)
                }
            },
            partes = partes,
        )
    }
}

// ── Flip ────────────────────────────────────────────────────────────────────────────────────────────────────────

/** «Flip»: tarjetas negras con bisagra; al cambiar el minuto, la mitad de arriba del dígito anterior cae. */
@Composable
fun RelojFlip(partes: PartesHora) {
    val escala = escalaReloj()
    val ancho = (RelojAC.flipAncho * escala).dp
    val alto = (RelojAC.flipAlto * escala).dp
    val d = partes.digitos
    Row(
        Modifier.height((RelojAC.altoCaratula * escala).dp),
        horizontalArrangement = Arrangement.spacedBy((EspaciadoAC.s * escala).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Con 12 h y una hora de una cifra no hay tarjeta vacía: se omite.
        if (d[0] != ' ') TarjetaFlip(d[0], ancho, alto, "h0")
        TarjetaFlip(d[1], ancho, alto, "h1")
        Text(
            ":",
            style = TextStyle(fontFamily = FamiliaInterTight, fontWeight = FontWeight.W700, fontSize = with(LocalDensity.current) { (alto * 0.55f).toSp() }),
            color = lima,
        )
        TarjetaFlip(d[2], ancho, alto, "m0")
        TarjetaFlip(d[3], ancho, alto, "m1")
        partes.sufijo?.let {
            Text(it, style = TextStyle(fontFamily = FamiliaInterTight, fontWeight = FontWeight.W600, fontSize = 13.sp), color = colorAC(ColoresAC.texto3))
        }
    }
}

@Composable
private fun TarjetaFlip(c: Char, ancho: Dp, alto: Dp, clave: String) {
    val reducido = movimientoReducido()
    var anterior by remember(clave) { mutableStateOf(c) }
    var cayendo by remember(clave) { mutableStateOf<Char?>(null) }
    val giro = remember(clave) { Animatable(0f) }
    LaunchedEffect(c) {
        if (c != anterior && !reducido) {
            cayendo = anterior
            giro.snapTo(0f)
            giro.animateTo(-90f, tween(RelojAC.flipCaida, easing = CurvaAC))
        }
        anterior = c
        cayendo = null
    }
    val densidad = LocalDensity.current.density
    Box(Modifier.size(ancho, alto)) {
        MitadFlip(c, ancho, alto, arriba = true)
        MitadFlip(c, ancho, alto, arriba = false, modifier = Modifier.align(Alignment.BottomStart))
        cayendo?.let { viejo ->
            MitadFlip(
                viejo, ancho, alto, arriba = true,
                modifier = Modifier.graphicsLayer {
                    rotationX = giro.value
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    cameraDistance = 12f * densidad
                },
            )
        }
        // Bisagra.
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(2.dp).background(Color.Black))
    }
}

/** Media tarjeta con su mitad del dígito: el texto mide la tarjeta entera y se recorta a la mitad. */
@Composable
private fun MitadFlip(c: Char, ancho: Dp, alto: Dp, arriba: Boolean, modifier: Modifier = Modifier) {
    val radio = RelojAC.radioFlip.dp
    val forma = if (arriba) RoundedCornerShape(topStart = radio, topEnd = radio) else RoundedCornerShape(bottomStart = radio, bottomEnd = radio)
    val tamano = with(LocalDensity.current) { (alto * 0.8f).toSp() }
    Box(
        modifier.size(ancho, alto / 2).clip(forma).background(colorAC(if (arriba) RelojAC.flipArriba else RelojAC.flipAbajo)).clipToBounds(),
    ) {
        Box(
            Modifier.wrapContentHeight(if (arriba) Alignment.Top else Alignment.Bottom, unbounded = true).height(alto).width(ancho),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                c.toString(),
                style = TextStyle(
                    fontFamily = FamiliaInterTight, fontWeight = FontWeight.W700, fontSize = tamano, lineHeight = tamano,
                    letterSpacing = (-0.04).em, fontFeatureSettings = "tnum",
                ),
                color = colorAC(RelojAC.flipDigito),
            )
        }
    }
}

// ── Tinta ───────────────────────────────────────────────────────────────────────────────────────────────────────

/** «Tinta»: papel gris claro, horas en negrita, «:minutos» ligeros (los dos puntos en lima), regla y leyenda. */
@Composable
fun RelojTinta(partes: PartesHora) {
    val escala = escalaReloj()
    val negro = colorAC(ColoresAC.negro)
    val forma = RoundedCornerShape(RelojAC.radioCaratula.dp)
    val tamano = with(LocalDensity.current) { (RelojAC.tamano * 1.2f * escala).dp.toSp() }
    fun estilo(peso: FontWeight) = TextStyle(
        fontFamily = FamiliaInterTight, fontWeight = peso, fontSize = tamano, lineHeight = tamano,
        letterSpacing = (-0.04).em, fontFeatureSettings = "tnum", color = negro,
    )
    Column(
        Modifier.fillMaxWidth().height((RelojAC.altoCaratula * escala).dp).clip(forma).background(colorAC(RelojAC.papel))
            .border(1.dp, negro.copy(alpha = RelojAC.opacidadBordePapel), forma),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(partes.horas, style = estilo(FontWeight.W700), modifier = Modifier.alignByBaseline())
            // E8: el lima solo casi no se ve sobre el papel; un contorno oscuro fino lo hace legible (≥ 3:1).
            val contorno = with(LocalDensity.current) { RelojAC.contornoSeparador.dp.toPx() }
            Box(Modifier.alignByBaseline()) {
                Text(":", style = estilo(FontWeight.W300).copy(color = lima))
                Text(
                    ":",
                    style = estilo(FontWeight.W300).copy(
                        color = negro.copy(alpha = RelojAC.opacidadContornoSeparador),
                        drawStyle = Stroke(width = contorno),
                    ),
                )
            }
            Text(partes.minutos, style = estilo(FontWeight.W300), modifier = Modifier.alignByBaseline())
            partes.sufijo?.let {
                Text(
                    it,
                    style = TextStyle(fontFamily = FamiliaInterTight, fontWeight = FontWeight.W500, fontSize = 13.sp, color = negro.copy(alpha = 0.6f)),
                    modifier = Modifier.alignByBaseline().padding(start = EspaciadoAC.xs.dp),
                )
            }
        }
        Spacer(Modifier.height(EspaciadoAC.s.dp))
        Box(Modifier.fillMaxWidth(0.7f).height(1.dp).background(negro.copy(alpha = RelojAC.opacidadRegla)))
        Spacer(Modifier.height(EspaciadoAC.xs.dp))
        Text(
            RELOJ_TINTA_LEYENDA,
            style = TextStyle(fontFamily = FamiliaInterTight, fontWeight = FontWeight.W500, fontSize = 11.sp, letterSpacing = 0.08.em),
            color = negro.copy(alpha = 0.6f),
        )
    }
}
