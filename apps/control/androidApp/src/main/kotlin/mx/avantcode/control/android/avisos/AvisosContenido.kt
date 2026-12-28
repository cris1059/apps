package mx.avantcode.control.android.avisos

import mx.avantcode.control.android.comun.BotonAC
import mx.avantcode.control.android.comun.VarianteBoton
import mx.avantcode.control.android.comun.filaPresionable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.control.android.comun.BotonReintentar
import mx.avantcode.control.android.comun.Vacio
import mx.avantcode.control.android.comun.EsqueletoLista
import mx.avantcode.control.avisos.AVISO_MARCAR_LEIDO
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import android.text.format.DateFormat
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import mx.avantcode.control.android.tema.LimaNoLeido
import androidx.compose.ui.graphics.Color
import mx.avantcode.control.android.inicio.Tarjeta
import mx.avantcode.control.android.comun.Titulo
import mx.avantcode.control.android.jornada.Aviso
import mx.avantcode.control.avisos.Aviso as AvisoModelo
import mx.avantcode.control.avisos.AVISOS_AUTOMATICOS_TITULO
import mx.avantcode.control.avisos.AVISOS_CANALES_CON_CORREO
import mx.avantcode.control.avisos.AVISOS_CANALES_SIN_CORREO
import mx.avantcode.control.avisos.AVISOS_CARGANDO
import mx.avantcode.control.avisos.AVISOS_MARCAR_TODOS
import mx.avantcode.control.avisos.AVISOS_TITULO
import mx.avantcode.control.avisos.AVISOS_VACIO_TEXTO
import mx.avantcode.control.avisos.AVISOS_VACIO_TITULO
import mx.avantcode.control.avisos.AVISO_LEIDO
import mx.avantcode.control.avisos.AVISO_NO_LEIDO
import mx.avantcode.control.avisos.AVISO_POR_CORREO
import mx.avantcode.control.avisos.DestinoAviso
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.ui.AvisosViewModel
import mx.avantcode.core.designsystem.AlturasAC
import mx.avantcode.control.avisos.accionAviso
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import mx.avantcode.core.designsystem.EspaciadoAC

/** Pestaña Avisos (SP-04). [alIr] cambia de pestaña cuando el aviso lleva a Hoy o a Registros. */
@Composable
fun AvisosContenido(vm: AvisosViewModel, alIr: (DestinoAviso) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val navegador = LocalUriHandler.current
    val de24 = DateFormat.is24HourFormat(LocalContext.current)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { Titulo(AVISOS_TITULO) }
        if (ui.noLeidos > 0) BotonAC(vm::marcarTodos, variante = VarianteBoton.Secundario) { Text(AVISOS_MARCAR_TODOS) }
    }
    ui.aviso?.let { Aviso(it) }
    ui.errorRecarga?.let { Aviso(TextoConTono(it, Tono.ERROR)) }

    val avisos = ui.avisos
    when {
        avisos == null && ui.errorCarga != null -> {
            Aviso(TextoConTono(ui.errorCarga!!, Tono.ERROR))
            BotonReintentar(vm::reintentar)
        }
        // E3: filas fantasma con brillo mientras carga.
        avisos == null -> EsqueletoLista(AVISOS_CARGANDO, filas = 4)
        avisos.isEmpty() -> Tarjeta { Vacio(AVISOS_VACIO_TITULO, AVISOS_VACIO_TEXTO) }
        // E5: «Hoy» y «Anteriores», cada grupo en su tarjeta.
        else -> vm.grupos(avisos).forEach { g ->
            Text(
                g.titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = EspaciadoAC.s.dp).semantics { heading() },
            )
            Tarjeta {
                g.avisos.forEachIndexed { i, a ->
                    if (i > 0) HorizontalDivider()
                    key(a.id) {
                        FilaDeslizable(a, alMarcarLeido = { vm.marcarLeido(a) }) {
                            FilaAviso(a, vm.hace(a), vm.texto(a, de24), accionAviso(vm.destino(a)), alMarcarLeido = { vm.marcarLeido(a) }) {
                                vm.abrir(a)
                                when (val d = vm.destino(a)) {
                                    is DestinoAviso.Web -> navegador.openUri(d.url)
                                    null -> Unit
                                    else -> alIr(d)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val p = ui.preferencias
    if (ui.esAdministrador && p != null) {
        Text(AVISOS_AUTOMATICOS_TITULO, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
        Text(
            if (p.canales.correo) AVISOS_CANALES_CON_CORREO else AVISOS_CANALES_SIN_CORREO,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Tarjeta {
            p.tipos.forEachIndexed { i, t ->
                if (i > 0) HorizontalDivider()
                // La fila entera es el interruptor: TalkBack lee título, cuándo y estado, y tocar el texto lo cambia.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = AlturasAC.tactilAndroid.dp)
                        .toggleable(
                            value = t.activo,
                            enabled = ui.guardando == null,
                            role = Role.Switch,
                            onValueChange = { vm.cambiarPreferencia(t.id, it) },
                        )
                        .padding(vertical = EspaciadoAC.s.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(end = EspaciadoAC.m.dp)) {
                        Text(t.titulo)
                        Text(t.cuando, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = t.activo, enabled = ui.guardando == null, onCheckedChange = null)
                }
            }
        }
    }
}

/**
 * Deslizar un aviso no leído hacia la izquierda lo marca como leído (E4): se revela la acción con su ícono y la fila
 * vuelve a su lugar (no se quita de la lista). Los leídos no se deslizan.
 */
@Composable
private fun FilaDeslizable(a: AvisoModelo, alMarcarLeido: () -> Unit, contenido: @Composable () -> Unit) {
    if (a.leido) return contenido()
    val estado = rememberSwipeToDismissBoxState()
    val alcance = rememberCoroutineScope()
    SwipeToDismissBox(
        state = estado,
        enableDismissFromStartToEnd = false,
        onDismiss = {
            alMarcarLeido()
            alcance.launch { estado.reset() }
        },
        backgroundContent = {
            Row(
                Modifier.fillMaxSize().background(LimaNoLeido).padding(horizontal = EspaciadoAC.l.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(AVISO_MARCAR_LEIDO, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Icon(Icons.Filled.Done, null, Modifier.padding(start = EspaciadoAC.s.dp).size(20.dp))
            }
        },
    ) { Box(Modifier.background(MaterialTheme.colorScheme.surface)) { contenido() } }
}

@Composable
private fun FilaAviso(a: AvisoModelo, cuando: String, texto: String, accion: String?, alMarcarLeido: () -> Unit, alPulsar: () -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        // Lo no leído lleva lima al 20 % además del punto (A4).
        .background(if (a.leido) Color.Transparent else LimaNoLeido)
        .filaPresionable(alPulsar)
        .padding(vertical = EspaciadoAC.m.dp)
        .semantics(mergeDescendants = true) {
            stateDescription = if (a.leido) AVISO_LEIDO else AVISO_NO_LEIDO
            // E4: la alternativa accesible al deslizar.
            if (!a.leido) customActions = listOf(CustomAccessibilityAction(AVISO_MARCAR_LEIDO) { alMarcarLeido(); true })
        },
    verticalAlignment = Alignment.Top,
) {
    Box(Modifier.padding(top = 6.dp, end = EspaciadoAC.m.dp).size(8.dp).background(if (a.leido) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary, CircleShape))
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row {
            Text(a.titulo, fontWeight = if (a.leido) FontWeight.Normal else FontWeight.Bold, modifier = Modifier.weight(1f))
            if (a.porCorreo) {
                Icon(
                    Icons.Filled.Email,
                    contentDescription = AVISO_POR_CORREO,
                    modifier = Modifier.padding(end = EspaciadoAC.xs.dp).size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(cuando, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // Acción visible (B3): adónde lleva tocar el aviso.
        if (accion != null) {
            Row(Modifier.padding(top = EspaciadoAC.xs.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(accion, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp))
            }
        }
    }
}
