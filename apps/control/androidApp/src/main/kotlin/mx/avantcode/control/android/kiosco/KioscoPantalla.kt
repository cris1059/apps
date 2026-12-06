package mx.avantcode.control.android.kiosco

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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.delay
import mx.avantcode.control.android.comun.BotonPrincipal
import mx.avantcode.control.android.comun.BotonTexto
import mx.avantcode.control.android.comun.Campo
import mx.avantcode.control.android.comun.PantallaFormulario
import mx.avantcode.control.android.jornada.Aviso
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.kiosco.ModoKiosco
import mx.avantcode.control.ui.KioscoUi
import mx.avantcode.control.ui.KioscoViewModel
import mx.avantcode.control.ui.PasoKiosco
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
    PantallaFormulario(
        titulo = "Activar este kiosco",
        subtitulo = "Escribe el código que te dio quien administra AvantCode Control en «Kioscos y dispositivos». Vale 24 horas y una sola vez.",
    ) {
        ui.mensaje?.let { Aviso(it) }
        Campo(ui.codigo, vm::cambiarCodigo, "Código de activación", teclado = KeyboardType.Ascii, accion = ImeAction.Go, alAccion = vm::activar, autocompletar = false)
        BotonPrincipal("Activar", vm::activar, habilitado = ui.puedeActivar, cargando = ui.activando)
        BotonTexto("Volver a iniciar sesión", vm::cancelarActivacion)
        Text(
            "En modo kiosco este equipo queda en la sucursal: cada persona marca con su número de empleado y su PIN, o escanea el QR con su celular.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun KioscoActivo(vm: KioscoViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var hora by remember { mutableStateOf(vm.hora()) }
    var confirmarSalida by remember { mutableStateOf(false) }

    // La pantalla no se apaga mientras sea kiosco.
    val vista = LocalView.current
    DisposableEffect(vista) {
        vista.keepScreenOn = true
        onDispose { vista.keepScreenOn = false }
    }
    // QR nuevo cada 25 s (cambia cada 30) y reloj cada segundo.
    LaunchedEffect(Unit) {
        while (true) {
            vm.cargarEstado()
            delay(25_000)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            hora = vm.hora()
            delay(1_000)
        }
    }
    // Atrás no saca del kiosco: solo regresa un paso.
    BackHandler { vm.reiniciar() }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.safeDrawingPadding().padding(EspaciadoAC.l.dp)) {
            val ancho = maxWidth > 720.dp
            if (ancho) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp)) {
                    Tarjeta(Modifier.weight(1.1f)) { Reloj(ui, hora, alSalir = { confirmarSalida = true }) }
                    Tarjeta(Modifier.weight(1f)) { Marcar(ui, vm) }
                }
            } else {
                // Teléfono o tableta vertical: el teclado primero (a la vista sin desplazar) y el QR al final.
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
                    Encabezado(ui, hora, alSalir = { confirmarSalida = true }, tamanoHora = 44)
                    Tarjeta(Modifier.fillMaxWidth()) { Marcar(ui, vm) }
                    Tarjeta(Modifier.fillMaxWidth()) { QrKiosco(ui, tamano = 220) }
                }
            }
        }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("¿Sacar este equipo del modo kiosco?") },
            text = { Text("Se borra la llave de este kiosco. Para volver a usarlo como kiosco vas a necesitar un código nuevo de «Kioscos y dispositivos».") },
            confirmButton = { TextButton(onClick = { confirmarSalida = false; vm.salirDelModo() }) { Text("Salir del modo kiosco") } },
            dismissButton = { TextButton(onClick = { confirmarSalida = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Tarjeta(modifier: Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(RadiosAC.grande.dp), modifier = modifier) {
        Column(
            Modifier.padding(EspaciadoAC.xl.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp, Alignment.CenterVertically),
            content = contenido,
        )
    }
}

@Composable
private fun ColumnScope.Reloj(ui: KioscoUi, hora: String, alSalir: () -> Unit) {
    Encabezado(ui, hora, alSalir, tamanoHora = 64)
    QrKiosco(ui, tamano = 260)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Encabezado(ui: KioscoUi, hora: String, alSalir: () -> Unit, tamanoHora: Int) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
        // Mantener presionada la marca saca del modo kiosco (con confirmación): no está a la vista del personal.
        Text(
            "AvantCode Control",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clip(RoundedCornerShape(RadiosAC.pastilla.dp))
                .combinedClickable(onClick = {}, onLongClick = alSalir, onLongClickLabel = "Salir del modo kiosco")
                .padding(horizontal = EspaciadoAC.m.dp, vertical = EspaciadoAC.xs.dp),
        )
        Text(ui.lugar, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Text(hora, fontSize = tamanoHora.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { contentDescription = "Hora ${hora.take(5)}" })
    }
}

@Composable
private fun QrKiosco(ui: KioscoUi, tamano: Int) {
    val qr = ui.qr ?: return
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
        Box(Modifier.clip(RoundedCornerShape(RadiosAC.grande.dp)).background(Color(ColoresAC.blanco)).padding(EspaciadoAC.l.dp)) {
            CodigoQR(qr, Modifier.size(tamano.dp))
        }
        Text(
            "Desde tu celular: abre AvantCode Control › Hoy › Marcar con QR del kiosco y apunta a este código. Cambia cada 30 segundos.",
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
            Text("Hola, ${ui.persona.orEmpty()}.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
            if (ui.siguientes.isEmpty()) {
                Text("Tu jornada de hoy ya terminó. Si marcaste tu salida por error, pide una corrección desde tu celular.", style = MaterialTheme.typography.bodyLarge)
            }
            ui.siguientes.forEach { t ->
                val principal = t == TipoMarcaje.ENTRADA || t == TipoMarcaje.SALIDA
                val mod = Modifier.fillMaxWidth().height(64.dp)
                val texto: @Composable () -> Unit = {
                    if (ui.ocupado) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text(t.accion, fontSize = 18.sp)
                }
                if (principal) Button(onClick = { vm.marcar(t) }, enabled = !ui.ocupado, modifier = mod) { texto() }
                else OutlinedButton(onClick = { vm.marcar(t) }, enabled = !ui.ocupado, modifier = mod) { texto() }
            }
            BotonTexto("No soy yo", vm::reiniciar)
        }
        PasoKiosco.LISTO -> {
            Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) { ui.mensaje?.let { Aviso(it) } }
            OutlinedButton(onClick = vm::reiniciar, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Listo") }
        }
        PasoKiosco.NUMERO, PasoKiosco.PIN -> {
            Column(verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
                Text(ui.etiqueta, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(RadiosAC.medio.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = OpacidadesAC.superficieTenue))
                        .padding(horizontal = EspaciadoAC.l.dp)
                        .semantics {
                            contentDescription = if (ui.paso == PasoKiosco.PIN) "${ui.etiqueta}: ${ui.pin.length} dígitos" else "${ui.etiqueta}: ${ui.numero.ifEmpty { "vacío" }}"
                        },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(ui.pantalla, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 6.sp)
                }
            }
            ui.mensaje?.let { Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) { Aviso(it) } }
            Teclado(alDigito = vm::digito, alBorrar = vm::borrar)
            if (ui.paso == PasoKiosco.NUMERO) {
                Button(onClick = vm::continuar, enabled = ui.numero.isNotEmpty(), modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Continuar", fontSize = 18.sp) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
                    OutlinedButton(onClick = vm::reiniciar, modifier = Modifier.weight(1f).height(56.dp)) { Text("Volver") }
                    Button(onClick = vm::entrar, enabled = ui.puedeEntrar, modifier = Modifier.weight(1f).height(56.dp)) {
                        if (ui.ocupado) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Entrar", fontSize = 18.sp)
                    }
                }
            }
            Text(
                "Tu PIN lo creas en la app › Perfil › PIN del kiosco, o en control.avantcode.mx › Mi cuenta.",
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
                    val mod = Modifier.weight(1f).height(60.dp)
                    when (t) {
                        "" -> Spacer(mod)
                        "⌫" -> Button(
                            onClick = alBorrar,
                            modifier = mod,
                            shape = RoundedCornerShape(RadiosAC.medio.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = OpacidadesAC.botonTenue), contentColor = MaterialTheme.colorScheme.onSurface),
                        ) { Icon(Icons.Outlined.Clear, contentDescription = "Borrar") }
                        else -> Button(
                            onClick = { alDigito(t[0]) },
                            modifier = mod,
                            shape = RoundedCornerShape(RadiosAC.medio.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = OpacidadesAC.botonTenue), contentColor = MaterialTheme.colorScheme.onSurface),
                        ) { Text(t, fontSize = 24.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
}

/** QR dibujado con ZXing (corrección media, como la web). Negro sobre blanco para que lo lea cualquier cámara. */
@Composable
private fun CodigoQR(valor: String, modifier: Modifier) {
    val matriz = remember(valor) {
        QRCodeWriter().encode(valor, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 0))
    }
    Canvas(modifier.aspectRatio(1f).semantics { contentDescription = "Código QR temporal para marcar desde el celular" }) {
        val celda = size.width / matriz.width
        for (y in 0 until matriz.height) for (x in 0 until matriz.width) {
            // Negro puro a propósito: el lector de QR necesita el máximo contraste con el fondo blanco.
            if (matriz[x, y]) drawRect(Color.Black, Offset(x * celda, y * celda), Size(celda + 0.5f, celda + 0.5f))
        }
    }
}
