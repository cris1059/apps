package mx.avantcode.control.android.avisos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import mx.avantcode.core.designsystem.EspaciadoAC

/** Pestaña Avisos (SP-04). [alIr] cambia de pestaña cuando el aviso lleva a Hoy o a Registros. */
@Composable
fun AvisosContenido(vm: AvisosViewModel, alIr: (DestinoAviso) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val navegador = LocalUriHandler.current

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { Titulo(AVISOS_TITULO) }
        if (ui.noLeidos > 0) TextButton(onClick = vm::marcarTodos) { Text(AVISOS_MARCAR_TODOS) }
    }
    ui.aviso?.let { Aviso(it) }
    ui.errorRecarga?.let { Aviso(TextoConTono(it, Tono.ERROR)) }

    val avisos = ui.avisos
    when {
        avisos == null && ui.errorCarga != null -> {
            Aviso(TextoConTono(ui.errorCarga!!, Tono.ERROR))
            BotonReintentar(vm::reintentar)
        }
        avisos == null -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            Text(AVISOS_CARGANDO, modifier = Modifier.padding(start = EspaciadoAC.m.dp))
        }
        avisos.isEmpty() -> Tarjeta {
            Column(Modifier.padding(vertical = EspaciadoAC.m.dp)) {
                Text(AVISOS_VACIO_TITULO, fontWeight = FontWeight.SemiBold)
                Text(
                    AVISOS_VACIO_TEXTO,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        else -> Tarjeta {
            avisos.forEachIndexed { i, a ->
                if (i > 0) HorizontalDivider()
                FilaAviso(a, vm.hace(a)) {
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

@Composable
private fun FilaAviso(a: AvisoModelo, cuando: String, alPulsar: () -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .clickable(role = Role.Button, onClick = alPulsar)
        .padding(vertical = EspaciadoAC.m.dp)
        .semantics(mergeDescendants = true) { stateDescription = if (a.leido) AVISO_LEIDO else AVISO_NO_LEIDO },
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
        Text(a.texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
