package mx.avantcode.control.android.registros

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.drop
import mx.avantcode.control.android.comun.BotonReintentar
import mx.avantcode.control.android.comun.Titulo
import mx.avantcode.control.android.inicio.Tarjeta
import mx.avantcode.control.android.jornada.Aviso
import mx.avantcode.control.android.jornada.Etiqueta
import mx.avantcode.control.android.jornada.Registro
import mx.avantcode.control.jornada.BOTON_PEDIR_CORRECCION
import mx.avantcode.control.jornada.CARGANDO_REGISTROS
import mx.avantcode.control.jornada.CORRECCION_ACEPTAR
import mx.avantcode.control.jornada.CORRECCION_CANCELAR
import mx.avantcode.control.jornada.CORRECCION_ELEGIR_HORA
import mx.avantcode.control.jornada.CORRECCION_ENVIANDO
import mx.avantcode.control.jornada.CORRECCION_ENVIAR
import mx.avantcode.control.jornada.CORRECCION_EXPLICACION
import mx.avantcode.control.jornada.CORRECCION_FECHA
import mx.avantcode.control.jornada.CORRECCION_HORA
import mx.avantcode.control.jornada.CORRECCION_MOTIVO
import mx.avantcode.control.jornada.CORRECCION_MOTIVO_EJEMPLO
import mx.avantcode.control.jornada.CORRECCION_REGISTRO
import mx.avantcode.control.jornada.Correccion
import mx.avantcode.control.jornada.JornadaDia
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.MIS_CORRECCIONES
import mx.avantcode.control.jornada.PERIODO_ANTERIOR
import mx.avantcode.control.jornada.PERIODO_SIGUIENTE
import mx.avantcode.control.jornada.SIN_REGISTROS
import mx.avantcode.control.jornada.TITULO_REGISTROS
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.esCorregible
import mx.avantcode.control.android.jornada.ListaRechazados
import mx.avantcode.control.jornada.etiquetaCorregir
import mx.avantcode.control.jornada.etiquetasJornada
import mx.avantcode.control.jornada.fechaCorta
import mx.avantcode.control.jornada.formatoHora
import mx.avantcode.control.jornada.textoJornada
import mx.avantcode.control.jornada.textoRespuesta
import mx.avantcode.control.jornada.tituloCorreccion
import mx.avantcode.control.ui.FormCorreccion
import mx.avantcode.control.ui.RegistrosViewModel
import mx.avantcode.core.designsystem.AlturasAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC
import java.time.LocalDate

/**
 * Pestaña Registros (SP-04): jornadas por periodos de 14 días, correcciones y «Pedir una corrección».
 * Jalar para recargar lo pone `InicioPantalla`, que es quien tiene el scroll de la pestaña.
 */
@Composable
fun RegistrosContenido(vm: RegistrosViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        vm.cargar()
        onPauseOrDispose { }
    }
    // La confirmación de la última corrección no sigue a la vista al volver a la pestaña.
    DisposableEffect(Unit) { onDispose { vm.descartarAviso() } }

    Cuerpo(ui, vm)
    ui.formulario?.let { HojaCorreccion(it, vm) }
}

@Composable
private fun Cuerpo(ui: mx.avantcode.control.ui.RegistrosUi, vm: RegistrosViewModel) {
    val de24 = DateFormat.is24HourFormat(LocalContext.current)
    Titulo(TITULO_REGISTROS)
    Button(
        onClick = { vm.abrirCorreccion() },
        shape = RoundedCornerShape(RadiosAC.pastilla.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp),
    ) {
        Icon(Icons.Filled.Edit, null, Modifier.size(18.dp))
        Spacer(Modifier.size(EspaciadoAC.s.dp))
        Text(BOTON_PEDIR_CORRECCION, fontWeight = FontWeight.SemiBold)
    }
    ui.aviso?.let { Aviso(it) }

    // Periodo
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = vm::anterior) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, PERIODO_ANTERIOR) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(ui.rango, fontWeight = FontWeight.SemiBold)
            ui.resumenPeriodo?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        IconButton(onClick = vm::siguiente, enabled = !ui.enHoy) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, PERIODO_SIGUIENTE) }
    }

    val datos = ui.datos
    // La recarga falló con datos en pantalla: el error va encima de ellos.
    if (datos != null) ui.errorRecarga?.let { Aviso(TextoConTono(it, Tono.ERROR)) }

    if (ui.correcciones.isNotEmpty()) {
        Text(MIS_CORRECCIONES, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
        Tarjeta {
            ui.correcciones.take(8).forEachIndexed { i, c ->
                if (i > 0) HorizontalDivider()
                FilaCorreccion(c, de24)
            }
        }
    }

    when {
        datos == null && ui.errorCarga != null -> {
            Aviso(TextoConTono(ui.errorCarga!!, Tono.ERROR))
            BotonReintentar(vm::reintentar)
        }
        datos == null -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            Text(CARGANDO_REGISTROS, modifier = Modifier.padding(start = EspaciadoAC.m.dp))
        }
        datos.jornadas.isEmpty() -> Tarjeta {
            Text(SIN_REGISTROS, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = EspaciadoAC.m.dp))
        }
        else -> datos.jornadas.forEach { j -> TarjetaJornada(j, de24, alCorregir = vm::abrirCorreccion) }
    }
    // Rechazados por quien administra (C8): fuera de las jornadas, con su motivo y la acción de corregir.
    if (datos != null && datos.rechazados.isNotEmpty()) ListaRechazados(datos.rechazados, alCorregir = vm::abrirCorreccion)
}

@Composable
private fun FilaCorreccion(c: Correccion, de24: Boolean) =
    Column(Modifier.padding(vertical = EspaciadoAC.s.dp).semantics(mergeDescendants = true) {}) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
            Text(tituloCorreccion(c, de24), fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Etiqueta(TextoConTono(c.estado.texto, c.estado.tono))
        }
        Text(c.motivo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        c.comentario?.let { Text(textoRespuesta(it), style = MaterialTheme.typography.bodySmall) }
    }

@Composable
private fun TarjetaJornada(j: JornadaDia, de24: Boolean, alCorregir: (Marcaje) -> Unit) = Tarjeta {
    Column(Modifier.padding(vertical = EspaciadoAC.s.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
        Text(fechaCorta(j.fecha).replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
        Text(textoJornada(j, de24), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val etiquetas = etiquetasJornada(j)
        if (etiquetas.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) { etiquetas.forEach { Etiqueta(it) } }
        }
    }
    HorizontalDivider()
    val ahora = System.currentTimeMillis()
    j.marcajes.forEach { m ->
        Registro(m) {
            // Más de 31 días: el servidor ya no acepta la corrección, así que no se ofrece.
            if (esCorregible(m, ahora)) {
                IconButton(onClick = { alCorregir(m) }) {
                    Icon(Icons.Outlined.Edit, etiquetaCorregir(m, de24), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaCorreccion(f: FormCorreccion, vm: RegistrosViewModel) {
    val de24 = DateFormat.is24HourFormat(LocalContext.current)
    // A medio envío la hoja no se cierra (gesto, toque fuera ni «atrás»): la respuesta debe llegar al formulario.
    val enviando by rememberUpdatedState(f.enviando)
    // TODO(material3): pasar a rememberBottomSheetState cuando se estabilice; hoy solo marca deprecación.
    @Suppress("DEPRECATION")
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !enviando })
    var eligeFecha by remember { mutableStateOf(false) }
    var eligeHora by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = { if (!enviando) vm.cerrarCorreccion() }, sheetState = hoja) {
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
            Text(f.titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
            Text(
                CORRECCION_EXPLICACION,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(CORRECCION_REGISTRO, style = MaterialTheme.typography.labelLarge, modifier = Modifier.semantics { heading() })
            // Lista de opciones en vertical: con letra grande los textos no se cortan, como sí pasaba con segmentos.
            Column(Modifier.selectableGroup()) {
                TipoMarcaje.entries.forEach { t ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = AlturasAC.tactilAndroid.dp)
                            .selectable(selected = f.tipo == t, enabled = !f.enviando, role = Role.RadioButton, onClick = { vm.cambiarTipo(t) }),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp),
                    ) {
                        RadioButton(selected = f.tipo == t, onClick = null)
                        Text(t.texto)
                    }
                }
            }
            // Cada botón lleva su etiqueta dentro: TalkBack lee «Fecha, sáb 5 dic, botón».
            Row(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
                OutlinedButton(onClick = { eligeFecha = true }, enabled = !f.enviando, modifier = Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(CORRECCION_FECHA, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(fechaCorta(f.fecha).replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                OutlinedButton(onClick = { eligeHora = true }, enabled = !f.enviando, modifier = Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(CORRECCION_HORA, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (f.hora.isEmpty()) CORRECCION_ELEGIR_HORA else formatoHora(f.hora, de24),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            CampoMotivo(valor = f.motivo, alCambiar = vm::cambiarMotivo, habilitado = !f.enviando)
        }
        HorizontalDivider()
        Column(
            Modifier.padding(horizontal = EspaciadoAC.xl.dp, vertical = EspaciadoAC.m.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
        ) {
            // El error va junto a los botones para que se vea aunque el formulario esté desplazado.
            f.error?.let { Aviso(TextoConTono(it, Tono.ERROR)) }
            Row(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
                OutlinedButton(onClick = vm::cerrarCorreccion, enabled = !f.enviando, modifier = Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp)) { Text(CORRECCION_CANCELAR) }
                Button(
                    onClick = vm::enviarCorreccion,
                    enabled = !f.enviando,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = AlturasAC.boton.dp)
                        .semantics { if (f.enviando) contentDescription = CORRECCION_ENVIANDO },
                ) {
                    if (f.enviando) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.size(EspaciadoAC.s.dp))
                        Text(CORRECCION_ENVIANDO)
                    } else {
                        Text(CORRECCION_ENVIAR)
                    }
                }
            }
        }
        }
    }
    if (eligeFecha) ElegirFecha(f, alElegir = { vm.cambiarFecha(it); eligeFecha = false }, alCerrar = { eligeFecha = false })
    if (eligeHora) ElegirHora(f.hora, de24, alElegir = { vm.cambiarHora(it); eligeHora = false }, alCerrar = { eligeHora = false })
}

/**
 * Motivo (multilínea) con `TextFieldState`. El ViewModel es la fuente de verdad: lo escrito se le envía y su eco
 * no se devuelve al campo (mismo patrón que `Campo`; este es multilínea, que `Campo` no soporta).
 */
@Composable
private fun CampoMotivo(valor: String, alCambiar: (String) -> Unit, habilitado: Boolean) {
    val estado = rememberTextFieldState(valor)
    val alCambiarActual by rememberUpdatedState(alCambiar)
    // Textos enviados al ViewModel cuyo eco aún no llega: el eco tardío de «a» no debe borrar «ad».
    val pendientes = remember { ArrayDeque<String>() }
    LaunchedEffect(estado) {
        snapshotFlow { estado.text.toString() }.drop(1).collect {
            pendientes.addLast(it)
            alCambiarActual(it)
        }
    }
    LaunchedEffect(valor) {
        val i = pendientes.indexOf(valor)
        if (i >= 0) {
            repeat(i + 1) { pendientes.removeFirst() }
        } else if (valor != estado.text.toString()) {
            pendientes.clear()
            estado.setTextAndPlaceCursorAtEnd(valor)
        }
    }
    OutlinedTextField(
        state = estado,
        enabled = habilitado,
        inputTransformation = InputTransformation.maxLength(500),
        label = { Text(CORRECCION_MOTIVO) },
        placeholder = { Text(CORRECCION_MOTIVO_EJEMPLO) },
        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3),
        shape = RoundedCornerShape(RadiosAC.chico.dp),
        modifier = Modifier.fillMaxWidth(),
    )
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
        confirmButton = { TextButton(onClick = { estado.selectedDateMillis?.let { alElegir(deMs(it)) } ?: alCerrar() }) { Text(CORRECCION_ACEPTAR) } },
        dismissButton = { TextButton(onClick = alCerrar) { Text(CORRECCION_CANCELAR) } },
    ) { DatePicker(estado, showModeToggle = false) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ElegirHora(hora: String, de24: Boolean, alElegir: (String) -> Unit, alCerrar: () -> Unit) {
    val partes = hora.split(":").mapNotNull { it.toIntOrNull() }
    val estado = rememberTimePickerState(initialHour = partes.getOrElse(0) { 9 }, initialMinute = partes.getOrElse(1) { 0 }, is24Hour = de24)
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(CORRECCION_HORA) },
        text = { TimePicker(estado) },
        confirmButton = {
            TextButton(onClick = { alElegir("%02d:%02d".format(estado.hour, estado.minute)) }) { Text(CORRECCION_ACEPTAR) }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text(CORRECCION_CANCELAR) } },
    )
}
