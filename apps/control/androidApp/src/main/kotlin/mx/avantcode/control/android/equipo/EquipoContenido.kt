package mx.avantcode.control.android.equipo

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import mx.avantcode.control.android.comun.EsqueletoLista
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay
import mx.avantcode.control.android.comun.BotonAC
import mx.avantcode.control.android.comun.BotonReintentar
import mx.avantcode.control.android.comun.Campo
import mx.avantcode.control.android.comun.Cifra
import mx.avantcode.control.android.comun.Enlace
import mx.avantcode.control.android.comun.Titulo
import mx.avantcode.control.android.comun.Vacio
import mx.avantcode.control.android.comun.VarianteBoton
import mx.avantcode.control.android.comun.bordeTarjeta
import mx.avantcode.control.android.comun.filaPresionable
import mx.avantcode.control.android.comun.sombraTarjeta
import mx.avantcode.control.android.inicio.Tarjeta
import mx.avantcode.control.android.jornada.Aviso
import mx.avantcode.control.android.jornada.Etiqueta
import mx.avantcode.control.android.jornada.HojaDetalleMarcaje
import mx.avantcode.control.android.jornada.Nota
import mx.avantcode.control.android.tema.colorAC
import mx.avantcode.control.equipo.BOTON_APROBAR
import mx.avantcode.control.equipo.BOTON_CANCELAR_DECISION
import mx.avantcode.control.equipo.BOTON_RECHAZAR
import mx.avantcode.control.equipo.BOTON_VALIDAR
import mx.avantcode.control.equipo.CIFRA_DESCANSO
import mx.avantcode.control.equipo.CIFRA_FUERA_DE_ZONA
import mx.avantcode.control.equipo.CIFRA_SIN_ENTRADA
import mx.avantcode.control.equipo.CIFRA_TRABAJANDO
import mx.avantcode.control.equipo.Decision
import mx.avantcode.control.equipo.EQUIPO_CARGANDO
import mx.avantcode.control.equipo.EQUIPO_FILTRO_VACIO
import mx.avantcode.control.equipo.EQUIPO_NOTA
import mx.avantcode.control.equipo.EQUIPO_TITULO
import mx.avantcode.control.equipo.EQUIPO_VACIO_TEXTO
import mx.avantcode.control.equipo.EQUIPO_VACIO_TITULO
import mx.avantcode.control.equipo.ETIQUETA_FILTROS
import mx.avantcode.control.equipo.FUERA_DE_ZONA_DETALLE
import mx.avantcode.control.equipo.FiltroEquipo
import mx.avantcode.control.equipo.MAS_EN_LA_WEB
import mx.avantcode.control.equipo.MAS_WEB_ABRIR
import mx.avantcode.control.equipo.MAS_WEB_CERRAR
import mx.avantcode.control.equipo.MAS_WEB_FUNCIONES
import mx.avantcode.control.equipo.MAS_WEB_TEXTO
import mx.avantcode.control.equipo.MAS_WEB_TITULO
import mx.avantcode.control.equipo.POR_RESOLVER_CORRECCIONES
import mx.avantcode.control.equipo.POR_RESOLVER_CORRECCIONES_AYUDA
import mx.avantcode.control.equipo.POR_RESOLVER_REVISIONES
import mx.avantcode.control.equipo.POR_RESOLVER_REVISIONES_AYUDA
import mx.avantcode.control.equipo.POR_RESOLVER_VACIO_TEXTO
import mx.avantcode.control.equipo.POR_RESOLVER_VACIO_TITULO
import mx.avantcode.control.equipo.PROPIA_CORRECCION
import mx.avantcode.control.equipo.PROPIO_REVISION
import mx.avantcode.control.equipo.PersonaEquipo
import mx.avantcode.control.equipo.SECCION_EQUIPO_HOY
import mx.avantcode.control.equipo.SECCION_POR_RESOLVER
import mx.avantcode.control.equipo.VER_UBICACION
import mx.avantcode.control.equipo.descripcionPersona
import mx.avantcode.control.equipo.detallePersonas
import mx.avantcode.control.equipo.detalleRetardos
import mx.avantcode.control.equipo.etiquetaDecisionCorreccion
import mx.avantcode.control.equipo.etiquetaDecisionRevision
import mx.avantcode.control.equipo.etiquetaPorResolver
import mx.avantcode.control.equipo.insigniasPersona
import mx.avantcode.control.equipo.insigniasRevision
import mx.avantcode.control.equipo.lineaPersona
import mx.avantcode.control.equipo.lugarRevision
import mx.avantcode.control.equipo.subtituloPersona
import mx.avantcode.control.equipo.textoMotivoCorreccion
import mx.avantcode.control.equipo.textoPideCorreccion
import mx.avantcode.control.equipo.textoReemplaza
import mx.avantcode.control.equipo.tituloRevision
import mx.avantcode.control.jornada.Correccion
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.ui.ConfirmacionDecision
import mx.avantcode.control.ui.EquipoHoyViewModel
import mx.avantcode.control.ui.PorResolverViewModel
import mx.avantcode.core.designsystem.AlturasAC
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC

/** Las dos vistas de la pestaña Equipo (D7). */
enum class SeccionEquipo(val titulo: String) { POR_RESOLVER(SECCION_POR_RESOLVER), EQUIPO_HOY(SECCION_EQUIPO_HOY) }

/**
 * Pestaña Equipo de quien gestiona la jornada (D7): «Por resolver» (F1 + F2), «Equipo hoy» (F4) y «Más en la web» (F6).
 * Va dentro de la columna con scroll de `InicioPantalla`, como las demás pestañas.
 */
@Composable
fun EquipoContenido(
    porResolver: PorResolverViewModel,
    equipoHoy: EquipoHoyViewModel,
    seccion: SeccionEquipo,
    alCambiarSeccion: (SeccionEquipo) -> Unit,
) {
    val pendientes by porResolver.ui.collectAsStateWithLifecycle()
    var masWeb by rememberSaveable { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { Titulo(EQUIPO_TITULO) }
        Enlace(MAS_EN_LA_WEB, { masWeb = true })
    }
    Segmentos(seccion, pendientes.total, alCambiarSeccion)

    when (seccion) {
        SeccionEquipo.POR_RESOLVER -> PorResolver(porResolver)
        SeccionEquipo.EQUIPO_HOY -> EquipoHoy(equipoHoy)
    }

    if (masWeb) HojaMasEnLaWeb(equipoHoy.enlacePanel) { masWeb = false }
}

/** Control segmentado: la opción elegida con fondo lima (como el indicador de la barra de pestañas). */
@Composable
private fun Segmentos(actual: SeccionEquipo, pendientes: Int, alElegir: (SeccionEquipo) -> Unit) {
    val forma = RoundedCornerShape(RadiosAC.pastilla.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(colorAC(ColoresAC.gris150), forma)
            .padding(EspaciadoAC.xs.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp),
    ) {
        SeccionEquipo.entries.forEach { s ->
            val elegido = s == actual
            val texto = if (s == SeccionEquipo.POR_RESOLVER && pendientes > 0) "${s.titulo} · $pendientes" else s.titulo
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = AlturasAC.tactilAndroid.dp)
                    .background(if (elegido) colorAC(ColoresAC.lima) else androidx.compose.ui.graphics.Color.Transparent, forma)
                    .selectable(selected = elegido, role = Role.Tab, onClick = { alElegir(s) })
                    .semantics { contentDescription = if (s == SeccionEquipo.POR_RESOLVER) etiquetaPorResolver(pendientes) else s.titulo },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    texto,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (elegido) FontWeight.SemiBold else FontWeight.Normal,
                    color = colorAC(ColoresAC.negro),
                    modifier = Modifier.padding(horizontal = EspaciadoAC.s.dp),
                )
            }
        }
    }
}

// ---------- Por resolver (F1 + F2) ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PorResolver(vm: PorResolverViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val de24 = DateFormat.is24HourFormat(LocalContext.current)
    var detalle by remember { mutableStateOf<Marcaje?>(null) }

    ui.aviso?.let { Aviso(it) }
    ui.errorRecarga?.let { Aviso(TextoConTono(it, Tono.ERROR)) }
    val revisiones = ui.revisiones
    val correcciones = ui.correcciones
    when {
        ui.errorCarga != null && (revisiones == null || correcciones == null) -> {
            Aviso(TextoConTono(ui.errorCarga!!, Tono.ERROR))
            BotonReintentar(vm::reintentar)
        }
        revisiones == null || correcciones == null -> CargandoFila()
        ui.vacio -> Tarjeta { Vacio(POR_RESOLVER_VACIO_TITULO, POR_RESOLVER_VACIO_TEXTO) }
        else -> {
            if (revisiones.isNotEmpty()) {
                Encabezado(POR_RESOLVER_REVISIONES, POR_RESOLVER_REVISIONES_AYUDA)
                revisiones.forEach { m ->
                    TarjetaRevision(m, vm.puedeResolver(m), de24, alVer = { detalle = m }) { vm.pedirRevision(m, it, de24) }
                }
            }
            if (correcciones.isNotEmpty()) {
                Encabezado(POR_RESOLVER_CORRECCIONES, POR_RESOLVER_CORRECCIONES_AYUDA)
                correcciones.forEach { c ->
                    TarjetaCorreccion(c, vm.puedeResolverCorreccion(c), de24) { vm.pedirCorreccion(c, it, de24) }
                }
            }
        }
    }

    ui.confirmacion?.let { c ->
        if (c.pideTexto) HojaRechazo(c, vm) else DialogoConfirmar(c, vm)
    }
    detalle?.let { HojaDetalleMarcaje(it, lugar = null, alCerrar = { detalle = null }, deOtraPersona = true) }
}

@Composable
private fun Encabezado(titulo: String, ayuda: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
        Text(ayuda, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaRevision(m: Marcaje, puede: Boolean, de24: Boolean, alVer: () -> Unit, alDecidir: (Decision) -> Unit) = Tarjeta {
    Column(Modifier.padding(vertical = EspaciadoAC.s.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
        Text(m.persona ?: "", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(tituloRevision(m, de24), style = MaterialTheme.typography.bodyLarge)
        lugarRevision(m)?.let { Nota(it) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
            insigniasRevision(m).forEach { Etiqueta(it) }
        }
        if (m.latitud != null && m.longitud != null) Enlace(VER_UBICACION, alVer, Modifier.fillMaxWidth())
        if (puede) {
            BotonesDecision(
                rechazar = etiquetaDecisionRevision(Decision.RECHAZAR, m, de24) to { alDecidir(Decision.RECHAZAR) },
                aceptar = Triple(BOTON_VALIDAR, etiquetaDecisionRevision(Decision.VALIDAR, m, de24)) { alDecidir(Decision.VALIDAR) },
            )
        } else {
            Nota(PROPIO_REVISION)
        }
    }
}

@Composable
private fun TarjetaCorreccion(c: Correccion, puede: Boolean, de24: Boolean, alDecidir: (Decision) -> Unit) = Tarjeta {
    Column(Modifier.padding(vertical = EspaciadoAC.s.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
        Text(c.persona?.nombre ?: "", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(textoPideCorreccion(c, de24), style = MaterialTheme.typography.bodyLarge)
        textoReemplaza(c, de24)?.let { Nota(it) }
        Surface(color = colorAC(ColoresAC.gris150), shape = RoundedCornerShape(RadiosAC.chico.dp), modifier = Modifier.fillMaxWidth()) {
            Text(textoMotivoCorreccion(c), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(EspaciadoAC.m.dp))
        }
        if (puede) {
            BotonesDecision(
                rechazar = etiquetaDecisionCorreccion(Decision.RECHAZAR, c) to { alDecidir(Decision.RECHAZAR) },
                aceptar = Triple(BOTON_APROBAR, etiquetaDecisionCorreccion(Decision.APROBAR, c)) { alDecidir(Decision.APROBAR) },
            )
        } else {
            Nota(PROPIA_CORRECCION)
        }
    }
}

/** «Rechazar» (secundario) y la acción principal, 50/50 (dos palabras cortas). Cada botón dice a quién afecta para TalkBack. */
@Composable
private fun BotonesDecision(rechazar: Pair<String, () -> Unit>, aceptar: Triple<String, String, () -> Unit>) {
    Row(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
        BotonAC(
            rechazar.second,
            Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp).semantics { contentDescription = rechazar.first },
            variante = VarianteBoton.Secundario,
        ) { Text(BOTON_RECHAZAR) }
        BotonAC(
            aceptar.third,
            Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp).semantics { contentDescription = aceptar.second },
        ) { Text(aceptar.first) }
    }
}

/** Validar o aprobar: diálogo nativo con lo que pasará y el registro del que se trata. */
@Composable
private fun DialogoConfirmar(c: ConfirmacionDecision, vm: PorResolverViewModel) {
    AlertDialog(
        onDismissRequest = vm::cancelar,
        title = { Text(c.titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
                Text(c.texto)
                Text(c.registro, fontWeight = FontWeight.SemiBold)
                c.error?.let { Aviso(TextoConTono(it, Tono.ERROR)) }
            }
        },
        // D9: lima al presionar, como el resto de la app (decidido por el usuario el 2026-12-16).
        confirmButton = {
            BotonAC(vm::confirmar, variante = VarianteBoton.Texto, cargando = c.enviando) {
                if (c.enviando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text(c.boton)
            }
        },
        dismissButton = {
            BotonAC(vm::cancelar, variante = VarianteBoton.Texto, habilitado = !c.enviando) { Text(BOTON_CANCELAR_DECISION) }
        },
    )
}

/** Rechazar: hoja con el motivo o comentario opcional; botones fijos abajo, el error junto a ellos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaRechazo(c: ConfirmacionDecision, vm: PorResolverViewModel) {
    val enviando by rememberUpdatedState(c.enviando)
    // TODO(material3): pasar a rememberBottomSheetState cuando se estabilice; hoy solo marca deprecación.
    @Suppress("DEPRECATION")
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !enviando })
    ModalBottomSheet(
        onDismissRequest = { if (!enviando) vm.cancelar() },
        sheetState = hoja,
        shape = RoundedCornerShape(topStart = RadiosAC.hoja.dp, topEnd = RadiosAC.hoja.dp),
    ) {
        Column(Modifier.imePadding().navigationBarsPadding()) {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = EspaciadoAC.xl.dp)
                    .padding(bottom = EspaciadoAC.l.dp),
                verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp),
            ) {
                Text(c.titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                Text(c.texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(color = colorAC(ColoresAC.gris150), shape = RoundedCornerShape(RadiosAC.chico.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(c.registro, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(EspaciadoAC.m.dp))
                }
                Campo(
                    valor = c.textoLibre,
                    alCambiar = vm::cambiarTexto,
                    etiqueta = c.etiquetaTexto.orEmpty(),
                    ayuda = c.ejemploTexto,
                    autocompletar = true,
                    accion = androidx.compose.ui.text.input.ImeAction.Done,
                )
            }
            HorizontalDivider()
            Column(
                Modifier.padding(horizontal = EspaciadoAC.xl.dp, vertical = EspaciadoAC.m.dp),
                verticalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
            ) {
                c.error?.let { Aviso(TextoConTono(it, Tono.ERROR)) }
                Row(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
                    BotonAC(vm::cancelar, Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp), variante = VarianteBoton.Secundario, habilitado = !c.enviando) {
                        Text(BOTON_CANCELAR_DECISION)
                    }
                    BotonAC(vm::confirmar, Modifier.weight(1f).heightIn(min = AlturasAC.boton.dp), cargando = c.enviando) {
                        if (c.enviando) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colorAC(ColoresAC.blanco))
                            Spacer(Modifier.size(EspaciadoAC.s.dp))
                        }
                        Text(c.boton)
                    }
                }
            }
        }
    }
}

// ---------- Equipo hoy (F4) ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EquipoHoy(vm: EquipoHoyViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val de24 = DateFormat.is24HourFormat(LocalContext.current)
    var detalle by remember { mutableStateOf<Marcaje?>(null) }

    // Como la web: se actualiza cada minuto mientras está a la vista.
    val ciclo by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    LaunchedEffect(ciclo.isAtLeast(Lifecycle.State.RESUMED)) {
        while (ciclo.isAtLeast(Lifecycle.State.RESUMED)) {
            delay(60_000)
            vm.cargar()
        }
    }

    ui.errorRecarga?.let { Aviso(TextoConTono(it, Tono.ERROR)) }
    val d = ui.datos
    when {
        d == null && ui.errorCarga != null -> {
            Aviso(TextoConTono(ui.errorCarga!!, Tono.ERROR))
            BotonReintentar(vm::reintentar)
        }
        d == null -> CargandoFila()
        ui.sinPersonas -> Tarjeta { Vacio(EQUIPO_VACIO_TITULO, EQUIPO_VACIO_TEXTO) }
        else -> {
            val r = d.resumen
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
                TarjetaCifra(Modifier.weight(1f)) { Cifra(CIFRA_TRABAJANDO, r.trabajando.toString(), detalle = detallePersonas(r.personas)) }
                TarjetaCifra(Modifier.weight(1f)) { Cifra(CIFRA_DESCANSO, r.descanso.toString()) }
            }
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
                TarjetaCifra(Modifier.weight(1f)) { Cifra(CIFRA_SIN_ENTRADA, r.sinEntrada.toString(), detalle = detalleRetardos(r.retardos)) }
                TarjetaCifra(Modifier.weight(1f)) { Cifra(CIFRA_FUERA_DE_ZONA, r.fueraDeZona.toString(), detalle = FUERA_DE_ZONA_DETALLE) }
            }
            Filtros(ui.filtro, vm::elegirFiltro)
            val personas = ui.personas
            if (personas.isEmpty()) {
                Nota(EQUIPO_FILTRO_VACIO)
            } else {
                Tarjeta {
                    personas.forEachIndexed { i, p ->
                        if (i > 0) HorizontalDivider()
                        FilaPersona(p, de24) { p.ultima?.takeIf { it.latitud != null && it.longitud != null }?.let { detalle = it } }
                    }
                }
            }
            Nota(EQUIPO_NOTA)
        }
    }
    detalle?.let { HojaDetalleMarcaje(it, lugar = null, alCerrar = { detalle = null }, deOtraPersona = true) }
}

/** Filtros en una fila con scroll horizontal: el elegido en negro, los demás con borde. */
@Composable
private fun Filtros(actual: FiltroEquipo, alElegir: (FiltroEquipo) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .semantics { contentDescription = ETIQUETA_FILTROS },
        horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp),
    ) {
        FiltroEquipo.entries.forEach { f ->
            val elegido = f == actual
            val forma = RoundedCornerShape(RadiosAC.pastilla.dp)
            Box(
                Modifier
                    .heightIn(min = AlturasAC.tactilAndroid.dp)
                    .background(if (elegido) colorAC(ColoresAC.negro) else androidx.compose.ui.graphics.Color.Transparent, forma)
                    .border(1.dp, if (elegido) colorAC(ColoresAC.negro) else colorAC(ColoresAC.gris300), forma)
                    .selectable(selected = elegido, role = Role.RadioButton, onClick = { alElegir(f) })
                    .padding(horizontal = EspaciadoAC.l.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    f.texto,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (elegido) colorAC(ColoresAC.blanco) else colorAC(ColoresAC.texto),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilaPersona(p: PersonaEquipo, de24: Boolean, alPulsar: () -> Unit) {
    val conUbicacion = p.ultima?.latitud != null && p.ultima?.longitud != null
    Column(
        Modifier
            .fillMaxWidth()
            .let { if (conUbicacion) it.filaPresionable(alPulsar) else it }
            .padding(vertical = EspaciadoAC.m.dp)
            .semantics(mergeDescendants = true) { contentDescription = descripcionPersona(p, de24) },
        verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp),
    ) {
        Text(p.nombre, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        Text(subtituloPersona(p, de24), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
            insigniasPersona(p).forEach { Etiqueta(it) }
        }
        lineaPersona(p, de24)?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (conUbicacion) Text(VER_UBICACION, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

/** Tarjeta de una cifra con alto parejo en su fila. */
@Composable
private fun TarjetaCifra(modifier: Modifier, contenido: @Composable () -> Unit) = Surface(
    shape = RoundedCornerShape(RadiosAC.grande.dp),
    color = MaterialTheme.colorScheme.surface,
    border = bordeTarjeta(),
    modifier = modifier.fillMaxHeight().sombraTarjeta(),
) {
    Column(Modifier.padding(horizontal = EspaciadoAC.l.dp, vertical = EspaciadoAC.m.dp)) { contenido() }
}

@Composable
private fun CargandoFila() = EsqueletoLista(EQUIPO_CARGANDO, filas = 3)

// ---------- Más en la web (F6) ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaMasEnLaWeb(enlace: String, alCerrar: () -> Unit) {
    val navegador = LocalUriHandler.current
    @Suppress("DEPRECATION")
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = alCerrar, sheetState = hoja, shape = RoundedCornerShape(topStart = RadiosAC.hoja.dp, topEnd = RadiosAC.hoja.dp)) {
        Column(
            Modifier
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = EspaciadoAC.xl.dp)
                .padding(bottom = EspaciadoAC.l.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp),
        ) {
            Text(MAS_WEB_TITULO, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
            Text(MAS_WEB_TEXTO, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
                MAS_WEB_FUNCIONES.forEach { f ->
                    // Una sola lectura por renglón: TalkBack no dice la viñeta.
                    Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.Top) {
                        Text("•", modifier = Modifier.padding(end = EspaciadoAC.s.dp).clearAndSetSemantics { })
                        Text(f, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            BotonAC({ navegador.openUri(enlace); alCerrar() }, Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp)) { Text(MAS_WEB_ABRIR) }
            Enlace(MAS_WEB_CERRAR, alCerrar, Modifier.fillMaxWidth())
        }
    }
}
