package mx.avantcode.control.android.registros

import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Share
import android.content.Intent
import mx.avantcode.control.jornada.COMPARTIR_PERIODO
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.saveable.rememberSaveable
import mx.avantcode.control.jornada.RANGO_ABRIR
import mx.avantcode.control.jornada.RANGO_APLICAR
import mx.avantcode.control.jornada.RANGO_AYUDA
import mx.avantcode.control.jornada.RANGO_CANCELAR
import mx.avantcode.control.jornada.RANGO_VOLVER
import mx.avantcode.control.jornada.TITULO_ELEGIR_RANGO
import mx.avantcode.control.android.comun.filaPresionable
import mx.avantcode.control.android.comun.Enlace
import mx.avantcode.control.android.comun.BotonIconoAC
import androidx.compose.material3.LocalContentColor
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
import mx.avantcode.control.android.comun.EsqueletoLista
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerColors
import androidx.compose.material3.TimePickerDefaults
import mx.avantcode.control.android.tema.colorAC
import mx.avantcode.core.designsystem.ColoresAC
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
import mx.avantcode.control.android.comun.BotonAC
import mx.avantcode.control.android.comun.Cifra
import mx.avantcode.control.android.comun.VarianteBoton
import mx.avantcode.control.android.comun.Vacio
import mx.avantcode.control.jornada.CIFRA_HORAS_TRABAJADAS
import mx.avantcode.control.jornada.CIFRA_JORNADAS
import mx.avantcode.control.android.jornada.Aviso
import mx.avantcode.control.android.jornada.Etiqueta
import mx.avantcode.control.android.jornada.Registro
import mx.avantcode.control.android.jornada.HojaDetalleMarcaje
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
import mx.avantcode.control.jornada.agruparPorSemana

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

    // Detalle de un marcaje con su mapa (C3).
    var detalle by remember { mutableStateOf<Marcaje?>(null) }
    // Rango libre de fechas (C8).
    var eligiendoRango by rememberSaveable { mutableStateOf(false) }
    Cuerpo(ui, vm, alVerDetalle = { detalle = it }, alElegirRango = { vm.descartarErrorRango(); eligiendoRango = true })
    ui.formulario?.let { HojaCorreccion(it, vm) }
    if (eligiendoRango) HojaRango(ui, vm, alCerrar = { vm.descartarErrorRango(); eligiendoRango = false })
    detalle?.let { HojaDetalleMarcaje(it, lugar = null, alCerrar = { detalle = null }) }
}

@Composable
private fun Cuerpo(ui: mx.avantcode.control.ui.RegistrosUi, vm: RegistrosViewModel, alVerDetalle: (Marcaje) -> Unit, alElegirRango: () -> Unit) {
    val de24 = DateFormat.is24HourFormat(LocalContext.current)
    Titulo(TITULO_REGISTROS)
    BotonAC(
        { vm.abrirCorreccion() },
        Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp),
    ) {
        Icon(Icons.Filled.Edit, null, Modifier.size(18.dp))
        Spacer(Modifier.size(EspaciadoAC.s.dp))
        Text(BOTON_PEDIR_CORRECCION, fontWeight = FontWeight.SemiBold)
    }
    ui.aviso?.let { Aviso(it) }

    // Periodo
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        BotonIconoAC(vm::anterior) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, PERIODO_ANTERIOR) }
        // Tocar el periodo abre el selector de fechas (C8).
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = AlturasAC.tactilAndroid.dp)
                .filaPresionable(alElegirRango)
                .semantics(mergeDescendants = true) { contentDescription = "${ui.rango}. $RANGO_ABRIR" },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.DateRange, null, Modifier.size(18.dp))
            Spacer(Modifier.size(EspaciadoAC.s.dp))
            Text(ui.rango, fontWeight = FontWeight.SemiBold)
        }
        BotonIconoAC(vm::siguiente, habilitado = !ui.enHoy) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, PERIODO_SIGUIENTE) }
    }

    if (ui.rangoLibre) Enlace(RANGO_VOLVER, vm::volverAlPeriodo, Modifier.fillMaxWidth())

    // Resumen del periodo en cifras (A4).
    val jornadas = ui.cifraJornadas
    val horas = ui.cifraHoras
    if (jornadas != null && horas != null) {
        Tarjeta {
            Row(Modifier.fillMaxWidth().padding(vertical = EspaciadoAC.s.dp), horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.xl.dp)) {
                Cifra(CIFRA_JORNADAS, jornadas, Modifier.weight(1f))
                Cifra(CIFRA_HORAS_TRABAJADAS, horas, Modifier.weight(1f))
            }
        }
    }

    // Compartir el periodo como texto con la hoja del sistema (C9, D5).
    ui.textoParaCompartir(de24)?.let { texto ->
        val contexto = LocalContext.current
        BotonAC(
            {
                val envio = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto)
                contexto.startActivity(Intent.createChooser(envio, COMPARTIR_PERIODO))
            },
            Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp),
            variante = VarianteBoton.Secundario,
        ) {
            Icon(Icons.Filled.Share, null, Modifier.size(18.dp))
            Spacer(Modifier.size(EspaciadoAC.s.dp))
            Text(COMPARTIR_PERIODO, fontWeight = FontWeight.SemiBold)
        }
    }

    val datos = ui.datos
    // La recarga falló con datos en pantalla: el error va encima de ellos.
    if (datos != null) ui.errorRecarga?.let { Aviso(TextoConTono(it, Tono.ERROR)) }

    when {
        datos == null && ui.errorCarga != null -> {
            Aviso(TextoConTono(ui.errorCarga!!, Tono.ERROR))
            BotonReintentar(vm::reintentar)
        }
        datos == null -> EsqueletoLista(CARGANDO_REGISTROS, filas = 4)
        datos.jornadas.isEmpty() -> Tarjeta { Vacio(SIN_REGISTROS) }
        // Jornadas agrupadas por semana (B2), de la más reciente a la más antigua.
        else -> agruparPorSemana(datos.jornadas).forEach { semana ->
            if (semana.titulo.isNotEmpty()) {
                Text(
                    semana.titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = EspaciadoAC.s.dp).semantics { heading() },
                )
            }
            semana.jornadas.forEach { j -> TarjetaJornada(j, de24, alCorregir = vm::abrirCorreccion, alVerDetalle = alVerDetalle) }
        }
    }
    // Rechazados por quien administra (C8): fuera de las jornadas, con su motivo y la acción de corregir.
    if (datos != null && datos.rechazados.isNotEmpty()) ListaRechazados(datos.rechazados, alCorregir = vm::abrirCorreccion)

    // Solicitudes de corrección con su estado, al final (B2).
    if (ui.correcciones.isNotEmpty()) {
        Text(MIS_CORRECCIONES, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
        Tarjeta {
            ui.correcciones.take(8).forEachIndexed { i, c ->
                if (i > 0) HorizontalDivider()
                FilaCorreccion(c, de24)
            }
        }
    }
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
private fun TarjetaJornada(j: JornadaDia, de24: Boolean, alCorregir: (Marcaje) -> Unit, alVerDetalle: (Marcaje) -> Unit) = Tarjeta {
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
        Registro(m, alTocar = { alVerDetalle(m) }) {
            // Más de 31 días: el servidor ya no acepta la corrección, así que no se ofrece.
            if (esCorregible(m, ahora)) {
                BotonIconoAC({ alCorregir(m) }) {
                    Icon(Icons.Outlined.Edit, etiquetaCorregir(m, de24), tint = LocalContentColor.current.copy(alpha = 0.7f))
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
    ModalBottomSheet(onDismissRequest = { if (!enviando) vm.cerrarCorreccion() }, sheetState = hoja, shape = RoundedCornerShape(topStart = RadiosAC.hoja.dp, topEnd = RadiosAC.hoja.dp)) {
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
                BotonAC(
                    { eligeFecha = true },
                    Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp),
                    variante = VarianteBoton.Secundario,
                    habilitado = !f.enviando,
                    forma = RoundedCornerShape(RadiosAC.campo.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(CORRECCION_FECHA, style = MaterialTheme.typography.labelSmall, color = LocalContentColor.current.copy(alpha = 0.7f))
                        Text(fechaCorta(f.fecha).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                BotonAC(
                    { eligeHora = true },
                    Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp),
                    variante = VarianteBoton.Secundario,
                    habilitado = !f.enviando,
                    forma = RoundedCornerShape(RadiosAC.campo.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(CORRECCION_HORA, style = MaterialTheme.typography.labelSmall, color = LocalContentColor.current.copy(alpha = 0.7f))
                        Text(
                            if (f.hora.isEmpty()) CORRECCION_ELEGIR_HORA else formatoHora(f.hora, de24),
                            style = MaterialTheme.typography.bodyLarge,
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
                BotonAC(vm::cerrarCorreccion, Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp), variante = VarianteBoton.Secundario, habilitado = !f.enviando) { Text(CORRECCION_CANCELAR) }
                BotonAC(
                    vm::enviarCorreccion,
                    habilitado = !f.enviando,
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

/** Hoja con el selector de rango de Material 3 (C8): hasta 62 días, sin fechas futuras. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaRango(ui: mx.avantcode.control.ui.RegistrosUi, vm: RegistrosViewModel, alCerrar: () -> Unit) {
    val min = aMs(vm.fechaMinimaRango)
    val max = aMs(vm.fechaMaximaRango)
    val estado = rememberDateRangePickerState(
        initialSelectedStartDateMillis = aMs(ui.desde),
        initialSelectedEndDateMillis = aMs(ui.hasta),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis in min..max
            override fun isSelectableYear(year: Int) = year in LocalDate.parse(vm.fechaMinimaRango).year..LocalDate.parse(vm.fechaMaximaRango).year
        },
    )
    @Suppress("DEPRECATION")
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = alCerrar, sheetState = hoja, shape = RoundedCornerShape(topStart = RadiosAC.hoja.dp, topEnd = RadiosAC.hoja.dp)) {
        Column(Modifier.fillMaxHeight(0.9f).navigationBarsPadding()) {
            DateRangePicker(
                estado,
                modifier = Modifier.weight(1f),
                title = { Text(TITULO_ELEGIR_RANGO, Modifier.padding(start = EspaciadoAC.xl.dp, top = EspaciadoAC.s.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                headline = {
                    Text(
                        RANGO_AYUDA,
                        Modifier.padding(start = EspaciadoAC.xl.dp, bottom = EspaciadoAC.s.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                showModeToggle = false,
            )
            // Botones fijos abajo, con el error junto a ellos.
            Column(Modifier.padding(horizontal = EspaciadoAC.xl.dp, vertical = EspaciadoAC.m.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
                ui.errorRango?.let { Aviso(TextoConTono(it, Tono.ERROR)) }
                Row(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
                    BotonAC(alCerrar, Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp), variante = VarianteBoton.Secundario) { Text(RANGO_CANCELAR) }
                    BotonAC(
                        {
                            val a = estado.selectedStartDateMillis
                            val b = estado.selectedEndDateMillis ?: a
                            if (vm.elegirRango(a?.let(::deMs).orEmpty(), b?.let(::deMs).orEmpty())) alCerrar()
                        },
                        Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp),
                        habilitado = estado.selectedStartDateMillis != null,
                    ) { Text(RANGO_APLICAR) }
                }
            }
        }
    }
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
        confirmButton = { BotonAC({ estado.selectedDateMillis?.let { alElegir(deMs(it)) } ?: alCerrar() }, variante = VarianteBoton.Texto) { Text(CORRECCION_ACEPTAR) } },
        dismissButton = { BotonAC(alCerrar, variante = VarianteBoton.Texto) { Text(CORRECCION_CANCELAR) } },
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
        // Colores de la marca en vez del lila de Material: lo elegido en lima con texto negro y el resto en gris (2026-12-16).
        text = { TimePicker(estado, colors = coloresReloj()) },
        confirmButton = {
            BotonAC({ alElegir("%02d:%02d".format(estado.hour, estado.minute)) }, variante = VarianteBoton.Texto) { Text(CORRECCION_ACEPTAR) }
        },
        dismissButton = { BotonAC(alCerrar, variante = VarianteBoton.Texto) { Text(CORRECCION_CANCELAR) } },
    )
}

/** Colores del selector de hora con los tokens de la marca: lima de fondo (nunca de texto) y gris claro sin elegir. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun coloresReloj(): TimePickerColors {
    val lima = colorAC(ColoresAC.lima)
    val negro = colorAC(ColoresAC.negro)
    val gris = colorAC(ColoresAC.gris150)
    val texto = colorAC(ColoresAC.texto)
    return TimePickerDefaults.colors(
        clockDialColor = gris,
        selectorColor = negro,
        clockDialSelectedContentColor = colorAC(ColoresAC.blanco),
        clockDialContentColor = texto,
        periodSelectorBorderColor = colorAC(ColoresAC.gris300),
        periodSelectorSelectedContainerColor = lima,
        periodSelectorSelectedContentColor = negro,
        periodSelectorContainerColor = androidx.compose.ui.graphics.Color.Transparent,
        periodSelectorContentColor = texto,
        timeSelectorSelectedContainerColor = lima,
        timeSelectorSelectedContentColor = negro,
        timeSelectorContainerColor = gris,
        timeSelectorContentColor = texto,
    )
}
