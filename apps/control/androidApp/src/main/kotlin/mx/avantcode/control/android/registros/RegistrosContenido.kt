package mx.avantcode.control.android.registros

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.control.android.inicio.Tarjeta
import mx.avantcode.control.android.inicio.Titulo
import mx.avantcode.control.android.jornada.Aviso
import mx.avantcode.control.android.jornada.Etiqueta
import mx.avantcode.control.android.jornada.Registro
import mx.avantcode.control.jornada.Correccion
import mx.avantcode.control.jornada.JornadaDia
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.etiquetasJornada
import mx.avantcode.control.jornada.fechaCorta
import mx.avantcode.control.jornada.textoJornada
import mx.avantcode.control.ui.FormCorreccion
import mx.avantcode.control.ui.RegistrosViewModel
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC
import java.time.LocalDate

/** Pestaña Registros (SP-04): jornadas por periodos de 14 días, correcciones y «Pedir una corrección». */
@Composable
fun RegistrosContenido(vm: RegistrosViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        vm.cargar()
        onPauseOrDispose { }
    }
    // La confirmación de la última corrección no sigue a la vista al volver a la pestaña.
    DisposableEffect(Unit) { onDispose { vm.descartarAviso() } }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Titulo("Mis registros")
    }
    Button(onClick = { vm.abrirCorreccion() }, shape = RoundedCornerShape(RadiosAC.pastilla.dp), modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Edit, null, Modifier.size(18.dp))
        Spacer(Modifier.size(EspaciadoAC.s.dp))
        Text("Pedir una corrección", fontWeight = FontWeight.SemiBold)
    }
    ui.aviso?.let { Aviso(it) }

    // Periodo
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = vm::anterior) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Periodo anterior") }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(ui.rango, fontWeight = FontWeight.SemiBold)
            ui.resumenPeriodo?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        IconButton(onClick = vm::siguiente, enabled = !ui.enHoy) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Periodo siguiente") }
    }

    if (ui.correcciones.isNotEmpty()) {
        Text("Mis correcciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
        Tarjeta {
            ui.correcciones.take(8).forEachIndexed { i, c ->
                if (i > 0) HorizontalDivider()
                FilaCorreccion(c)
            }
        }
    }

    val datos = ui.datos
    when {
        datos == null && ui.errorCarga != null -> {
            Aviso(TextoConTono(ui.errorCarga!!, Tono.ERROR))
            OutlinedButton(onClick = vm::reintentar, modifier = Modifier.fillMaxWidth()) { Text("Reintentar") }
        }
        datos == null -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            Text("Cargando…", modifier = Modifier.padding(start = EspaciadoAC.m.dp))
        }
        datos.jornadas.isEmpty() -> Tarjeta {
            Text("Sin registros en estas fechas", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = EspaciadoAC.m.dp))
        }
        else -> datos.jornadas.forEach { j -> TarjetaJornada(j, alCorregir = vm::abrirCorreccion) }
    }

    ui.formulario?.let { HojaCorreccion(it, vm) }
}

@Composable
private fun FilaCorreccion(c: Correccion) = Column(Modifier.padding(vertical = EspaciadoAC.s.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("${c.tipo.texto} · ${fechaCorta(c.fechaLocal)} ${c.horaLocal}", fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Etiqueta(TextoConTono(c.estado.texto, c.estado.tono))
    }
    Text(c.motivo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
    c.comentario?.let { Text("Respuesta: $it", style = MaterialTheme.typography.bodySmall) }
}

@Composable
private fun TarjetaJornada(j: JornadaDia, alCorregir: (mx.avantcode.control.jornada.Marcaje) -> Unit) = Tarjeta {
    Column(Modifier.padding(vertical = EspaciadoAC.s.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
        Text(fechaCorta(j.fecha).replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
        Text(textoJornada(j), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val etiquetas = etiquetasJornada(j)
        if (etiquetas.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) { etiquetas.forEach { Etiqueta(it) } }
        }
    }
    HorizontalDivider()
    j.marcajes.forEach { m ->
        Registro(m) {
            if (m.metodo != "correccion") {
                IconButton(onClick = { alCorregir(m) }) {
                    Icon(Icons.Outlined.Edit, "Corregir ${m.tipo.texto.lowercase()} de las ${m.horaLocal}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaCorreccion(f: FormCorreccion, vm: RegistrosViewModel) {
    // TODO(material3): pasar a rememberBottomSheetState cuando se estabilice; hoy solo marca deprecación.
    @Suppress("DEPRECATION")
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var eligeFecha by remember { mutableStateOf(false) }
    var eligeHora by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = vm::cerrarCorreccion, sheetState = hoja) {
        // Contenido con scroll arriba y botones fijos abajo: con el teclado abierto,
        // imePadding sube la barra de botones en lugar de dejarla debajo del teclado.
        Column(Modifier.imePadding().navigationBarsPadding()) {
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = EspaciadoAC.xl.dp)
                .padding(bottom = EspaciadoAC.l.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp),
        ) {
            Text(f.titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Tu administrador la revisa. Si la aprueba, el registro queda con la hora correcta y el original se conserva.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Registro", style = MaterialTheme.typography.labelLarge)
            // Cuatro opciones en dos filas: en una sola no caben los textos en un teléfono.
            TipoMarcaje.entries.chunked(2).forEach { fila ->
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    fila.forEachIndexed { i, t ->
                        SegmentedButton(
                            selected = f.tipo == t,
                            onClick = { vm.cambiarTipo(t) },
                            shape = SegmentedButtonDefaults.itemShape(i, fila.size),
                        ) { Text(t.texto, maxLines = 1) }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
                    Text("Fecha", style = MaterialTheme.typography.labelLarge)
                    OutlinedButton(onClick = { eligeFecha = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(fechaCorta(f.fecha).replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
                    Text("Hora correcta", style = MaterialTheme.typography.labelLarge)
                    OutlinedButton(onClick = { eligeHora = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(f.hora.ifEmpty { "Elegir" }, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            OutlinedTextField(
                value = f.motivo,
                onValueChange = vm::cambiarMotivo,
                label = { Text("¿Qué pasó?") },
                placeholder = { Text("Ej. Llegué a las 8:58 pero no tenía señal para marcar.") },
                minLines = 3,
                shape = RoundedCornerShape(RadiosAC.medio.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        HorizontalDivider()
        Column(
            Modifier.padding(horizontal = EspaciadoAC.xl.dp, vertical = EspaciadoAC.m.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
        ) {
            // El error va junto a los botones para que se vea aunque el formulario esté desplazado.
            f.error?.let { Aviso(TextoConTono(it, Tono.ERROR)) }
            Row(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
                OutlinedButton(onClick = vm::cerrarCorreccion, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancelar") }
                Button(onClick = vm::enviarCorreccion, enabled = !f.enviando, modifier = Modifier.weight(1f).height(48.dp)) {
                    if (f.enviando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Enviar")
                }
            }
        }
        }
    }
    if (eligeFecha) ElegirFecha(f, alElegir = { vm.cambiarFecha(it); eligeFecha = false }, alCerrar = { eligeFecha = false })
    if (eligeHora) ElegirHora(f.hora, alElegir = { vm.cambiarHora(it); eligeHora = false }, alCerrar = { eligeHora = false })
}

private const val DIA_MS = 86_400_000L
private fun aMs(fecha: String) = LocalDate.parse(fecha).toEpochDay() * DIA_MS
private fun deMs(ms: Long) = LocalDate.ofEpochDay(ms / DIA_MS).toString()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ElegirFecha(f: FormCorreccion, alElegir: (String) -> Unit, alCerrar: () -> Unit) {
    val min = aMs(f.fechaMinima)
    val max = aMs(f.fechaMaxima)
    val estado = rememberDatePickerState(
        initialSelectedDateMillis = aMs(f.fecha),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis in min..max
            override fun isSelectableYear(year: Int) = year in LocalDate.parse(f.fechaMinima).year..LocalDate.parse(f.fechaMaxima).year
        },
    )
    DatePickerDialog(
        onDismissRequest = alCerrar,
        confirmButton = { TextButton(onClick = { estado.selectedDateMillis?.let { alElegir(deMs(it)) } ?: alCerrar() }) { Text("Aceptar") } },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    ) { DatePicker(estado, showModeToggle = false) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ElegirHora(hora: String, alElegir: (String) -> Unit, alCerrar: () -> Unit) {
    val partes = hora.split(":").mapNotNull { it.toIntOrNull() }
    val estado = rememberTimePickerState(initialHour = partes.getOrElse(0) { 9 }, initialMinute = partes.getOrElse(1) { 0 }, is24Hour = true)
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Hora correcta") },
        text = { TimePicker(estado) },
        confirmButton = {
            TextButton(onClick = { alElegir("%02d:%02d".format(estado.hour, estado.minute)) }) { Text("Aceptar") }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    )
}
