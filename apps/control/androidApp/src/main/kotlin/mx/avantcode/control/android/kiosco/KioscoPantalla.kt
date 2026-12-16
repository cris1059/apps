package mx.avantcode.control.android.kiosco

import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import mx.avantcode.control.android.comun.BotonAC
import mx.avantcode.control.android.comun.BotonPrincipal
import mx.avantcode.control.android.comun.ConDestello
import mx.avantcode.control.android.comun.VarianteBoton
import mx.avantcode.control.android.comun.bordeTarjeta
import mx.avantcode.control.android.comun.sombraTarjeta
import androidx.compose.material3.LocalContentColor
import mx.avantcode.control.android.comun.BotonTexto
import mx.avantcode.control.android.comun.Campo
import mx.avantcode.control.android.comun.PantallaFormulario
import mx.avantcode.control.android.jornada.Aviso
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.kiosco.KIOSCO_AYUDA_PIN
import mx.avantcode.control.kiosco.KIOSCO_BOTON_ACTIVAR
import mx.avantcode.control.kiosco.KIOSCO_BOTON_BORRAR
import mx.avantcode.control.kiosco.KIOSCO_BOTON_CONTINUAR
import mx.avantcode.control.kiosco.KIOSCO_BOTON_LISTO
import mx.avantcode.control.kiosco.KIOSCO_BOTON_NO_SOY_YO
import mx.avantcode.control.kiosco.KIOSCO_BOTON_VOLVER
import mx.avantcode.control.kiosco.KIOSCO_BOTON_VOLVER_SESION
import mx.avantcode.control.kiosco.KIOSCO_CANCELAR
import mx.avantcode.control.kiosco.KIOSCO_ETIQUETA_CODIGO
import mx.avantcode.control.kiosco.KIOSCO_JORNADA_TERMINADA
import mx.avantcode.control.kiosco.KIOSCO_NOTA_ACTIVAR
import mx.avantcode.control.kiosco.KIOSCO_QR_AYUDA
import mx.avantcode.control.kiosco.KIOSCO_QR_DESCRIPCION
import mx.avantcode.control.kiosco.KIOSCO_QR_SIN_CONEXION
import mx.avantcode.control.kiosco.KIOSCO_SALIR_ACCION
import mx.avantcode.control.kiosco.KIOSCO_SALIR_MENSAJE
import mx.avantcode.control.kiosco.KIOSCO_SALIR_TITULO
import mx.avantcode.control.kiosco.KIOSCO_SUBTITULO_ACTIVAR
import mx.avantcode.control.kiosco.KIOSCO_TITULO_ACTIVAR
import mx.avantcode.control.kiosco.ModoKiosco
import mx.avantcode.control.kiosco.kioscoHoraDescripcion
import mx.avantcode.control.jornada.formatoHora
import mx.avantcode.control.kiosco.kioscoNumeroDescripcion
import mx.avantcode.control.kiosco.kioscoPinDescripcion
import mx.avantcode.control.kiosco.kioscoSaludo
import mx.avantcode.control.sesion.BOTON_ENTRAR
import mx.avantcode.control.sesion.MARCA_CONTROL
import mx.avantcode.control.ui.KioscoUi
import mx.avantcode.control.ui.KioscoViewModel
import mx.avantcode.control.ui.PasoKiosco
import mx.avantcode.core.designsystem.AlturasAC
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.OpacidadesAC
import mx.avantcode.core.designsystem.RadiosAC

/** Modo kiosco: la activación (con código) o la pantalla de la sucursal. Igual que `control.avantcode.mx/kiosco`. */
@Composable
fun KioscoPantalla(vm: KioscoViewModel, modo: ModoKiosco.Estado) {
    when (modo) {
        ModoKiosco.Estado.ACTIVO -> KioscoActivo(vm)
        else -> Activar(vm)
    }
}

@Composable
private fun Activar(vm: KioscoViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    BackHandler(onBack = vm::cancelarActivacion)
    PantallaFormulario(titulo = KIOSCO_TITULO_ACTIVAR, subtitulo = KIOSCO_SUBTITULO_ACTIVAR) {
        ui.mensaje?.let { Aviso(it) }
        Campo(ui.codigo, vm::cambiarCodigo, KIOSCO_ETIQUETA_CODIGO, teclado = KeyboardType.Ascii, accion = ImeAction.Go, alAccion = vm::activar, autocompletar = false)
        BotonPrincipal(KIOSCO_BOTON_ACTIVAR, vm::activar, habilitado = ui.puedeActivar, cargando = ui.activando)
        BotonTexto(KIOSCO_BOTON_VOLVER_SESION, vm::cancelarActivacion)
        Text(KIOSCO_NOTA_ACTIVAR, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Corre [accion] solo mientras la pantalla está visible (STARTED): en segundo plano el ciclo se detiene y al volver arranca de nuevo. */
@Composable
private fun MientrasVisible(accion: suspend CoroutineScope.() -> Unit) {
    val ciclo = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(ciclo) { ciclo.repeatOnLifecycle(Lifecycle.State.STARTED, accion) }
}

/** `true` si TalkBack (o cualquier lector con exploración táctil) está activo. */
@Composable
private fun lectorDePantallaActivo(): Boolean {
    val contexto = LocalContext.current
    val manejador = remember(contexto) { contexto.getSystemService(AccessibilityManager::class.java) }
    var activo by remember { mutableStateOf(manejador?.isTouchExplorationEnabled == true) }
    DisposableEffect(manejador) {
        val oyente = AccessibilityManager.TouchExplorationStateChangeListener { activo = it }
        manejador?.addTouchExplorationStateChangeListener(oyente)
        onDispose { manejador?.removeTouchExplorationStateChangeListener(oyente) }
    }
    return activo
}

@Composable
private fun KioscoActivo(vm: KioscoViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var confirmarSalida by remember { mutableStateOf(false) }

    // La pantalla no se apaga mientras sea kiosco.
    val vista = LocalView.current
    DisposableEffect(vista) {
        vista.keepScreenOn = true
        onDispose { vista.keepScreenOn = false }
    }
    // Con lector de pantalla se necesita más tiempo: la inactividad se duplica.
    val lector = lectorDePantallaActivo()
    LaunchedEffect(lector) { vm.lectorDePantalla(lector) }
    // QR nuevo cada 25 s (cambia cada 30), solo con la pantalla visible. El reloj vive aparte (RelojDigital).
    MientrasVisible {
        while (true) {
            vm.cargarEstado()
            delay(25_000)
        }
    }
    // Atrás no saca del kiosco: solo regresa un paso.
    BackHandler { vm.reiniciar() }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.safeDrawingPadding().padding(EspaciadoAC.l.dp)) {
            val altoDisponible = maxHeight
            if (maxWidth > 720.dp) {
                // Horizontal o tableta: dos columnas. Con letra grande o poca altura el contenido se desplaza en vez de cortarse.
                Row(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = altoDisponible),
                    horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Tarjeta(Modifier.weight(1.1f)) {
                        Encabezado(ui, vm, MaterialTheme.typography.displayLarge, alSalir = { confirmarSalida = true })
                        QrKiosco(ui, tamano = 260)
                    }
                    Tarjeta(Modifier.weight(1f)) { Marcar(ui, vm) }
                }
            } else {
                // Teléfono o tableta vertical: el teclado primero (a la vista sin desplazar) y el QR al final.
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
                    Encabezado(ui, vm, MaterialTheme.typography.displayMedium, alSalir = { confirmarSalida = true })
                    Tarjeta(Modifier.fillMaxWidth()) { Marcar(ui, vm) }
                    Tarjeta(Modifier.fillMaxWidth()) { QrKiosco(ui, tamano = 220) }
                }
            }
        }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text(KIOSCO_SALIR_TITULO) },
            text = { Text(KIOSCO_SALIR_MENSAJE) },
            // D9: lima al presionar (decidido por el usuario el 2026-12-16).
            confirmButton = { BotonAC({ confirmarSalida = false; vm.salirDelModo() }, variante = VarianteBoton.Texto) { Text(KIOSCO_SALIR_ACCION) } },
            dismissButton = { BotonAC({ confirmarSalida = false }, variante = VarianteBoton.Texto) { Text(KIOSCO_CANCELAR) } },
        )
    }
}

@Composable
private fun Tarjeta(modifier: Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(RadiosAC.grande.dp), border = bordeTarjeta(), modifier = modifier.sombraTarjeta()) {
        Column(
            Modifier.padding(EspaciadoAC.xl.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp, Alignment.CenterVertically),
            content = contenido,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Encabezado(ui: KioscoUi, vm: KioscoViewModel, estiloHora: TextStyle, alSalir: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
        // Mantener presionada la marca saca del modo kiosco (con confirmación): no está a la vista del personal.
        // La misma acción queda en el menú de acciones de TalkBack (`onLongClickLabel`).
        Box(
            Modifier
                .clip(RoundedCornerShape(RadiosAC.pastilla.dp))
                .combinedClickable(role = Role.Button, onClick = {}, onLongClick = alSalir, onLongClickLabel = KIOSCO_SALIR_ACCION)
                .heightIn(min = AlturasAC.tactilAndroid.dp)
                .padding(horizontal = EspaciadoAC.m.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(MARCA_CONTROL, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(ui.lugar, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        RelojDigital(vm, estiloHora)
    }
}

/** El reloj lee el tiempo aquí, no en la pantalla: cada segundo solo se recompone este texto. Se detiene en segundo plano. */
@Composable
private fun RelojDigital(vm: KioscoViewModel, estilo: TextStyle) {
    var hora by remember { mutableStateOf(vm.hora()) }
    MientrasVisible {
        while (true) {
            hora = vm.hora()
            delay(1_000)
        }
    }
    val de24 = android.text.format.DateFormat.is24HourFormat(androidx.compose.ui.platform.LocalContext.current)
    Text(
        formatoHora(hora, de24),
        style = estilo,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { contentDescription = kioscoHoraDescripcion(hora, de24) },
    )
}

@Composable
private fun QrKiosco(ui: KioscoUi, tamano: Int) {
    val qr = ui.qr
    if (qr == null) {
        // El QR venció sin poder renovarse: se oculta (uno vencido no marca) y se avisa.
        if (ui.qrCaducado) Aviso(TextoConTono(KIOSCO_QR_SIN_CONEXION, Tono.AVISO))
        return
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
        Box(Modifier.clip(RoundedCornerShape(RadiosAC.grande.dp)).background(Color(ColoresAC.blanco)).padding(EspaciadoAC.l.dp)) {
            CodigoQR(qr, Modifier.size(tamano.dp))
        }
        Text(
            KIOSCO_QR_AYUDA,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )
    }
}

@Composable
private fun ColumnScope.Marcar(ui: KioscoUi, vm: KioscoViewModel) {
    when (ui.paso) {
        PasoKiosco.ELEGIR -> {
            Text(kioscoSaludo(ui.persona), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
            if (ui.siguientes.isEmpty()) {
                Text(KIOSCO_JORNADA_TERMINADA, style = MaterialTheme.typography.bodyLarge)
            }
            ui.siguientes.forEach { t ->
                val principal = t == TipoMarcaje.ENTRADA || t == TipoMarcaje.SALIDA
                val mod = Modifier.fillMaxWidth().heightIn(min = AlturasAC.botonGrande.dp)
                val texto: @Composable () -> Unit = {
                    if (ui.ocupado) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text(t.accion, style = MaterialTheme.typography.titleMedium)
                }
                BotonAC({ vm.marcar(t) }, mod, variante = if (principal) VarianteBoton.Principal else VarianteBoton.Secundario, habilitado = !ui.ocupado) { texto() }
            }
            BotonTexto(KIOSCO_BOTON_NO_SOY_YO, vm::reiniciar)
        }
        PasoKiosco.LISTO -> {
            // Destello (A3) al terminar un marcaje confirmado: solo con éxito, no con un error ni con un marcaje anterior.
            ConDestello(if (ui.mensaje?.tono == Tono.OK) ui.marcajesConfirmados else 0, Modifier.fillMaxWidth(), reproducirAlEntrar = true) {
                Column(verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp)) {
                    Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) { ui.mensaje?.let { Aviso(it) } }
                    BotonAC(vm::reiniciar, Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp), variante = VarianteBoton.Secundario) { Text(KIOSCO_BOTON_LISTO) }
                }
            }
        }
        PasoKiosco.NUMERO, PasoKiosco.PIN -> {
            Column(verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
                Text(ui.etiqueta, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                // El recuadro se lee entero («PIN, 3 de 4 dígitos»), no punto por punto. Un número largo se envuelve, no se corta.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = AlturasAC.botonGrande.dp)
                        .clip(RoundedCornerShape(RadiosAC.chico.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = OpacidadesAC.superficieTenue))
                        .padding(horizontal = EspaciadoAC.l.dp, vertical = EspaciadoAC.s.dp)
                        .clearAndSetSemantics {
                            contentDescription = if (ui.paso == PasoKiosco.PIN) kioscoPinDescripcion(ui.pin.length) else kioscoNumeroDescripcion(ui.numero)
                        },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(ui.pantalla, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, letterSpacing = 6.sp)
                }
            }
            ui.mensaje?.let { Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) { Aviso(it) } }
            Teclado(alDigito = vm::digito, alBorrar = vm::borrar)
            if (ui.paso == PasoKiosco.NUMERO) {
                BotonAC(vm::continuar, Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp), habilitado = ui.numero.isNotEmpty()) {
                    Text(KIOSCO_BOTON_CONTINUAR, style = MaterialTheme.typography.titleMedium)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
                    BotonAC(vm::reiniciar, Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp), variante = VarianteBoton.Secundario) { Text(KIOSCO_BOTON_VOLVER) }
                    BotonAC(vm::entrar, Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp), habilitado = ui.puedeEntrar, cargando = ui.ocupado) {
                        if (ui.ocupado) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = LocalContentColor.current) else Text(BOTON_ENTRAR, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            Text(
                KIOSCO_AYUDA_PIN,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Teclado(alDigito: (Char) -> Unit, alBorrar: () -> Unit) {
    val teclas = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "⌫")
    Column(verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
        teclas.chunked(3).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
                fila.forEach { t ->
                    val mod = Modifier.weight(1f).heightIn(min = AlturasAC.botonGrande.dp)
                    when (t) {
                        "" -> Spacer(mod)
                        "⌫" -> BotonAC(alBorrar, mod, variante = VarianteBoton.Tenue, forma = RoundedCornerShape(RadiosAC.chico.dp)) {
                            Icon(Icons.Outlined.Clear, contentDescription = KIOSCO_BOTON_BORRAR)
                        }
                        else -> BotonAC(
                            { alDigito(t[0]) }, mod, variante = VarianteBoton.Tenue, forma = RoundedCornerShape(RadiosAC.chico.dp),
                        ) { Text(t, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
}

/**
 * QR dibujado con ZXing (corrección media, como la web). Negro sobre blanco para que lo lea cualquier cámara.
 * También lo usa Perfil para la app autenticadora (dos pasos), con su propia [descripcion].
 */
@Composable
internal fun CodigoQR(valor: String, modifier: Modifier, descripcion: String = KIOSCO_QR_DESCRIPCION) {
    val matriz = remember(valor) {
        QRCodeWriter().encode(valor, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 0))
    }
    Canvas(modifier.aspectRatio(1f).semantics { contentDescription = descripcion }) {
        val celda = size.width / matriz.width
        for (y in 0 until matriz.height) for (x in 0 until matriz.width) {
            // Negro puro a propósito: el lector de QR necesita el máximo contraste con el fondo blanco.
            if (matriz[x, y]) drawRect(Color.Black, Offset(x * celda, y * celda), Size(celda + 0.5f, celda + 0.5f))
        }
    }
}
