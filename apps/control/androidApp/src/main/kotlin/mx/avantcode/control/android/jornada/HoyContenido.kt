package mx.avantcode.control.android.jornada

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay
import mx.avantcode.control.android.inicio.Dato
import mx.avantcode.control.android.inicio.Tarjeta
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.TEXTO_AVISO_UBICACION
import mx.avantcode.control.jornada.TITULO_AVISO_UBICACION
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.URL_AVISO_PRIVACIDAD
import mx.avantcode.control.jornada.fechaLarga
import mx.avantcode.control.jornada.lugarDe
import mx.avantcode.control.jornada.reloj
import mx.avantcode.control.jornada.textoEstadoMarcaje
import mx.avantcode.control.jornada.tonoMarcaje
import mx.avantcode.control.jornada.textoLugar
import mx.avantcode.control.jornada.textoTurno
import mx.avantcode.control.ui.HoyViewModel
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC

private const val SIN_PERMISO =
    "Para marcar, AvantCode Control necesita tu ubicación. Actívala en Ajustes › Apps › AvantCode Control › Permisos › Ubicación."

/** Pestaña Hoy (SP-03): reloj del servidor, estado del día y marcaje con GPS o con el QR del kiosco. */
@Composable
fun HoyContenido(nombre: String, vm: HoyViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val enlace by vm.enlacePendiente.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val vibrar = LocalHapticFeedback.current
    val permiso = rememberPermisoUbicacion(alNegar = { vm.mostrarError(SIN_PERMISO) })

    // Recarga al volver a la app y cada minuto mientras está a la vista.
    LifecycleResumeEffect(Unit) {
        vm.cargar()
        onPauseOrDispose { }
    }
    // El resultado del último marcaje no sigue a la vista horas después (el diálogo de permiso no detiene la app).
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.descartarAviso() }
    val ciclo by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val visible = ciclo.isAtLeast(Lifecycle.State.RESUMED)
    LaunchedEffect(visible) {
        while (visible) {
            delay(60_000)
            vm.cargar()
        }
    }
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(visible) {
        while (visible) {
            ahora = System.currentTimeMillis()
            delay(1_000 - ahora % 1_000)
        }
    }
    // El QR del kiosco escaneado con la cámara normal abrió la app.
    LaunchedEffect(enlace, ui.datos != null) {
        if (enlace != null && ui.datos != null) permiso.conUbicacion(vm::usarEnlace)
    }
    LaunchedEffect(ui.aviso) {
        when (ui.aviso?.tono) {
            Tono.OK -> vibrar.performHapticFeedback(HapticFeedbackType.Confirm)
            Tono.ERROR -> vibrar.performHapticFeedback(HapticFeedbackType.Reject)
            else -> Unit
        }
    }

    Text("Hola, $nombre", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })

    val d = ui.datos
    if (d == null) {
        val error = ui.errorCarga
        if (error != null) {
            Aviso(TextoConTono(error, Tono.ERROR))
            OutlinedButton(onClick = vm::reintentar, modifier = Modifier.fillMaxWidth()) { Text("Reintentar") }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(EspaciadoAC.m.dp))
                Text("Cargando tu jornada…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    Text(fechaLarga(d.fecha).replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.onSurfaceVariant)

    if (!d.registraJornada) {
        Aviso(TextoConTono("Tu empresa no te pidió registrar jornada. Si crees que es un error, avísale a quien administra.", Tono.INFO))
        return
    }

    // Reloj y estado
    Tarjeta {
        Column(Modifier.fillMaxWidth().padding(vertical = EspaciadoAC.m.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                ui.horaServidor(ahora),
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                // Números de ancho fijo: el reloj no «baila» cada segundo.
                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
            )
            ui.estado(ahora)?.let { Spacer(Modifier.height(EspaciadoAC.s.dp)); Etiqueta(it) }
            if (ui.qr != null) {
                Spacer(Modifier.height(EspaciadoAC.s.dp))
                Etiqueta(TextoConTono("Marcando con el código QR del kiosco", Tono.INFO))
                TextButton(onClick = vm::cancelarQR) { Text("Cancelar QR") }
            }
        }
    }

    // Aviso de ubicación (una vez) o botones
    if (!d.aceptoUbicacion) {
        Tarjeta {
            Column(Modifier.padding(vertical = EspaciadoAC.s.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
                Text(TITULO_AVISO_UBICACION, fontWeight = FontWeight.SemiBold)
                Text(TEXTO_AVISO_UBICACION, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val uri = LocalUriHandler.current
                TextButton(onClick = { uri.openUri(URL_AVISO_PRIVACIDAD) }) { Text("Aviso de privacidad") }
                Boton("Entendido, acepto", principal = true, cargando = ui.aceptandoAviso, habilitado = true, alPulsar = vm::aceptarAvisoUbicacion)
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
            ui.botones.forEach { tipo ->
                val esteMarca = ui.marcando == tipo
                Boton(
                    texto = if (esteMarca) ui.paso?.texto ?: tipo.accion else tipo.accion,
                    principal = ui.esPrincipal(tipo),
                    cargando = esteMarca,
                    habilitado = ui.marcando == null,
                    icono = tipo.icono(),
                    alPulsar = { permiso.conUbicacion { vm.marcar(tipo) } },
                )
            }
            if (ui.puedeEscanearQR) {
                Boton(
                    texto = "Marcar con QR del kiosco",
                    principal = ui.botones.isEmpty(),
                    cargando = false,
                    habilitado = ui.marcando == null,
                    icono = { Icon(Icons.Filled.Search, null) },
                    alPulsar = {
                        // Primero el permiso: tras leer el QR se marca de inmediato.
                        permiso.conUbicacion {
                            LectorQR.leer(contexto, alLeer = vm::alLeerQR, alFallar = vm::mostrarError)
                        }
                    },
                )
            }
            ui.notaKiosco?.let { Nota(it) }
            d.terminada?.let {
                Nota("Tu jornada de hoy quedó registrada (de ${it.entrada} a ${it.salida}). Mañana podrás registrar tu entrada. Si marcaste tu salida por error, pide una corrección en Registros.")
            }
        }
    }

    ui.aviso?.let { aviso ->
        Aviso(aviso)
        if (aviso.texto == SIN_PERMISO) {
            TextButton(onClick = {
                contexto.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", contexto.packageName, null)))
            }) { Text("Abrir ajustes") }
        }
    }

    // Datos del día
    Tarjeta {
        Dato("Lugar", textoLugar(d))
        HorizontalDivider()
        Dato("Mi turno", textoTurno(d))
        HorizontalDivider()
        Dato("Tiempo trabajado hoy", reloj(ui.segundosTrabajados(ahora)))
    }

    Text("Tus registros de hoy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
    val registros = d.marcajes.ifEmpty { d.hoy }
    if (registros.isEmpty()) {
        Text("Todavía no hay registros.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        Tarjeta {
            registros.forEachIndexed { i, m ->
                if (i > 0) HorizontalDivider()
                Registro(m)
            }
        }
    }
    Text(
        "Cada registro guarda la hora y tu ubicación del momento.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun TipoMarcaje.icono(): (@Composable () -> Unit)? = when (this) {
    TipoMarcaje.ENTRADA -> { { Icon(Icons.Filled.PlayArrow, null) } }
    TipoMarcaje.SALIDA -> { { Icon(Icons.AutoMirrored.Filled.ExitToApp, null) } }
    else -> null
}

@Composable
private fun Boton(
    texto: String,
    principal: Boolean,
    cargando: Boolean,
    habilitado: Boolean,
    icono: (@Composable () -> Unit)? = null,
    alPulsar: () -> Unit,
) {
    val forma = RoundedCornerShape(RadiosAC.pastilla.dp)
    val mod = Modifier.fillMaxWidth().height(56.dp)
    val contenido: @Composable () -> Unit = {
        if (cargando) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(EspaciadoAC.s.dp))
        } else if (icono != null) {
            icono()
            Spacer(Modifier.width(EspaciadoAC.s.dp))
        }
        Text(texto, fontWeight = FontWeight.SemiBold)
    }
    // Mientras marca, el botón queda deshabilitado pero sin perder su texto de progreso.
    if (principal) {
        Button(onClick = alPulsar, enabled = habilitado, shape = forma, modifier = mod) { contenido() }
    } else {
        OutlinedButton(onClick = alPulsar, enabled = habilitado, shape = forma, modifier = mod) { contenido() }
    }
}

/** Un marcaje: hora, tipo, lugar y estado. [accion] agrega un botón al final (p. ej. «Corregir»). */
@Composable
internal fun Registro(m: Marcaje, accion: (@Composable () -> Unit)? = null) = Row(Modifier.fillMaxWidth().padding(vertical = EspaciadoAC.s.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(m.horaLocal, fontWeight = FontWeight.SemiBold, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"), modifier = Modifier.width(64.dp))
    Column(Modifier.weight(1f)) {
        Text(m.tipo.texto)
        val lugar = lugarDe(m)
        if (lugar.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(lugar, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    Etiqueta(TextoConTono(textoEstadoMarcaje(m.estado), tonoMarcaje(m.estado)))
    accion?.invoke()
}
