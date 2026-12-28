package mx.avantcode.control.android.actividades

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.control.actividades.ACTIVIDAD_EN_REVISION
import mx.avantcode.control.actividades.Actividad
import mx.avantcode.control.actividades.CERRAR_ACTIVIDADES
import mx.avantcode.control.actividades.SIN_ACTIVIDADES_AYUDA
import mx.avantcode.control.actividades.SIN_ACTIVIDADES_PENDIENTES
import mx.avantcode.control.actividades.TITULO_ACTIVIDADES
import mx.avantcode.control.actividades.VER_TODAS_ACTIVIDADES
import mx.avantcode.control.actividades.etiquetaActividad
import mx.avantcode.control.actividades.insigniaEstado
import mx.avantcode.control.actividades.insigniaPrioridad
import mx.avantcode.control.actividades.resumenActividades
import mx.avantcode.control.actividades.textoAsignada
import mx.avantcode.control.actividades.textoAvanzar
import mx.avantcode.control.actividades.textoFechaLimite
import mx.avantcode.control.actividades.textoSinAccion
import mx.avantcode.control.android.comun.BotonAC
import mx.avantcode.control.android.comun.Enlace
import mx.avantcode.control.android.comun.VarianteBoton
import mx.avantcode.control.android.comun.filaPresionable
import mx.avantcode.control.android.inicio.Tarjeta
import mx.avantcode.control.android.jornada.Aviso
import mx.avantcode.control.android.jornada.Etiqueta
import mx.avantcode.control.android.jornada.colores
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.ui.ActividadesUi
import mx.avantcode.control.ui.ActividadesViewModel
import mx.avantcode.core.designsystem.AlturasAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC

/**
 * «Mis actividades» en Hoy (C5, D4): las abiertas (hasta 3) con «Empezar» o «Enviar a revisión»,
 * y «Ver todas» en una hoja por estado. Sin actividades no ocupa espacio.
 */
@Composable
fun TarjetaActividades(vm: ActividadesViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    if (!ui.mostrarEnHoy) return
    var todas by rememberSaveable { mutableStateOf(false) }
    var detalle by rememberSaveable { mutableStateOf<Int?>(null) }

    Tarjeta {
        Column(Modifier.padding(vertical = EspaciadoAC.xs.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(TITULO_ACTIVIDADES, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                    resumenActividades(ui.actividades.orEmpty())?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Enlace(VER_TODAS_ACTIVIDADES, { todas = true })
            }
            ui.error?.let { Aviso(TextoConTono(it, Tono.ERROR)) }
            if (ui.enHoy.isEmpty()) {
                Text(SIN_ACTIVIDADES_PENDIENTES, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(SIN_ACTIVIDADES_AYUDA, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ui.enHoy.forEachIndexed { i, a ->
                if (i > 0) HorizontalDivider()
                FilaActividad(a, ui, alAvanzar = vm::avanzar, alAbrir = { detalle = a.id })
            }
        }
    }

    if (todas) HojaTodas(ui, alAvanzar = vm::avanzar, alAbrir = { todas = false; detalle = it }, alCerrar = { todas = false })
    detalle?.let { id ->
        ui.actividades?.firstOrNull { it.id == id }?.let { a ->
            HojaDetalle(a, ui, alAvanzar = vm::avanzar, alCerrar = { detalle = null })
        } ?: run { detalle = null }
    }
}

/** Una actividad: título, prioridad, estado, fecha y su acción. Tocarla abre el detalle. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilaActividad(a: Actividad, ui: ActividadesUi, alAvanzar: (Int) -> Unit, alAbrir: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .filaPresionable(alAbrir)
                .semantics(mergeDescendants = true) { contentDescription = etiquetaActividad(a) }
                .padding(vertical = EspaciadoAC.xs.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp),
        ) {
            Text(a.titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
                Etiqueta(insigniaEstado(a.estadoActividad))
                Etiqueta(insigniaPrioridad(a.prioridad))
            }
            textoFechaLimite(a)?.let { FechaLimite(it) }
        }
        Accion(a, ui, alAvanzar)
    }
}

@Composable
private fun FechaLimite(t: TextoConTono) = Text(
    t.texto,
    style = MaterialTheme.typography.bodySmall,
    fontWeight = if (t.tono == Tono.AVISO) FontWeight.SemiBold else FontWeight.Normal,
    color = if (t.tono == Tono.AVISO) colores(Tono.AVISO).second else MaterialTheme.colorScheme.onSurfaceVariant,
)

/** «Empezar» / «Enviar a revisión» a todo el ancho, o por qué ya no se puede avanzar. */
@Composable
private fun Accion(a: Actividad, ui: ActividadesUi, alAvanzar: (Int) -> Unit) {
    val siguiente = a.siguiente
    if (siguiente != null) {
        BotonAC(
            { alAvanzar(a.id) },
            Modifier.fillMaxWidth().heightIn(min = AlturasAC.tactilAndroid.dp),
            variante = VarianteBoton.Secundario,
            cargando = ui.cambiando == a.id,
            habilitado = ui.cambiando == null,
        ) { Text(textoAvanzar(siguiente)) }
    } else {
        textoSinAccion(a)?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = if (it == ACTIVIDAD_EN_REVISION) MaterialTheme.colorScheme.onSurfaceVariant else colores(Tono.OK).second,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaTodas(ui: ActividadesUi, alAvanzar: (Int) -> Unit, alAbrir: (Int) -> Unit, alCerrar: () -> Unit) {
    @Suppress("DEPRECATION")
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = alCerrar, sheetState = hoja, shape = RoundedCornerShape(topStart = RadiosAC.hoja.dp, topEnd = RadiosAC.hoja.dp)) {
        Column(
            Modifier
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = EspaciadoAC.xl.dp)
                .padding(bottom = EspaciadoAC.l.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
        ) {
            Text(TITULO_ACTIVIDADES, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
            ui.error?.let { Aviso(TextoConTono(it, Tono.ERROR)) }
            ui.grupos.forEach { g ->
                Text(
                    "${g.estado.texto} · ${g.actividades.size}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = EspaciadoAC.s.dp).semantics { heading() },
                )
                Tarjeta {
                    Column(Modifier.padding(vertical = EspaciadoAC.xs.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
                        g.actividades.forEachIndexed { i, a ->
                            if (i > 0) HorizontalDivider()
                            FilaActividad(a, ui, alAvanzar, alAbrir = { alAbrir(a.id) })
                        }
                    }
                }
            }
            Enlace(CERRAR_ACTIVIDADES, alCerrar, Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HojaDetalle(a: Actividad, ui: ActividadesUi, alAvanzar: (Int) -> Unit, alCerrar: () -> Unit) {
    @Suppress("DEPRECATION")
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = alCerrar, sheetState = hoja, shape = RoundedCornerShape(topStart = RadiosAC.hoja.dp, topEnd = RadiosAC.hoja.dp)) {
        Column(
            Modifier
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = EspaciadoAC.xl.dp)
                .padding(bottom = EspaciadoAC.l.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
        ) {
            Text(a.titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
                Etiqueta(insigniaEstado(a.estadoActividad))
                Etiqueta(insigniaPrioridad(a.prioridad))
            }
            a.descripcion?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            Text(textoAsignada(a), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            textoFechaLimite(a)?.let { FechaLimite(it) }
            ui.error?.let { Aviso(TextoConTono(it, Tono.ERROR)) }
            Box(Modifier.padding(top = EspaciadoAC.s.dp)) { Accion(a, ui, alAvanzar) }
            Enlace(CERRAR_ACTIVIDADES, alCerrar, Modifier.fillMaxWidth())
        }
    }
}
