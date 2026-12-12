package mx.avantcode.control.android.jornada

import android.text.format.DateFormat
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay
import mx.avantcode.control.android.R
import mx.avantcode.control.android.comun.BotonReintentar
import mx.avantcode.control.android.comun.BotonTexto
import mx.avantcode.control.android.comun.Titulo
import mx.avantcode.control.android.inicio.Dato
import mx.avantcode.control.android.inicio.Tarjeta
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.descripcionMarcaje
import mx.avantcode.control.jornada.formatoHora
import mx.avantcode.control.jornada.HOY_BOTON_ABRIR_AJUSTES
import mx.avantcode.control.jornada.HOY_BOTON_ACEPTO_AVISO
import mx.avantcode.control.jornada.HOY_BOTON_AVISO_PRIVACIDAD
import mx.avantcode.control.jornada.HOY_BOTON_CANCELAR_QR
import mx.avantcode.control.jornada.HOY_BOTON_MARCAR_CON_QR
import mx.avantcode.control.jornada.HOY_CARGANDO
import mx.avantcode.control.jornada.HOY_ETIQUETA_LUGAR
import mx.avantcode.control.jornada.HOY_ETIQUETA_TIEMPO_TRABAJADO
import mx.avantcode.control.jornada.HOY_ETIQUETA_TURNO
import mx.avantcode.control.jornada.HOY_MARCANDO_CON_QR
import mx.avantcode.control.jornada.HOY_NOTA_REGISTROS
import mx.avantcode.control.jornada.HOY_SIN_REGISTROS
import mx.avantcode.control.jornada.HOY_TITULO_REGISTROS
import mx.avantcode.control.jornada.TEXTO_AVISO_UBICACION
import mx.avantcode.control.jornada.TITULO_AVISO_UBICACION
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.TipoMarcaje
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.URL_AVISO_PRIVACIDAD
import mx.avantcode.control.jornada.fechaLarga
import mx.avantcode.control.jornada.lugarDe
import mx.avantcode.control.jornada.notaJornadaTerminada
import mx.avantcode.control.jornada.saludoHoy
import mx.avantcode.control.jornada.reloj
import mx.avantcode.control.jornada.textoEstadoMarcaje
import mx.avantcode.control.jornada.tonoMarcaje
import mx.avantcode.control.jornada.textoLugar
import mx.avantcode.control.jornada.textoTurno
import androidx.compose.material3.TextButton
import mx.avantcode.control.jornada.BOTON_CORREGIR_RECHAZADO
import mx.avantcode.control.jornada.RECHAZADO_NO_CUENTA
import mx.avantcode.control.jornada.TITULO_RECHAZADOS
import mx.avantcode.control.jornada.esCorregible
import mx.avantcode.control.jornada.etiquetaCorregirRechazado
import mx.avantcode.control.jornada.textoMotivoRechazo
import mx.avantcode.control.jornada.tituloRechazado
import mx.avantcode.control.ui.HoyViewModel
import mx.avantcode.core.designsystem.AlturasAC
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC

/** Pestaña Hoy (SP-03): reloj del servidor, estado del día y marcaje con GPS o con el QR del kiosco. */
@Composable
fun HoyContenido(nombre: String, vm: HoyViewModel, alCorregirRechazado: (Marcaje) -> Unit = {}) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val enlace by vm.enlacePendiente.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val vibrar = LocalHapticFeedback.current
    val permiso = rememberPermisoUbicacion(alNegar = vm::permisoUbicacionNegado)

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
    // Sin aceptar antes el aviso de ubicación no se usa: el enlace espera a que lo acepte.
    val avisoAceptado = ui.datos?.aceptoUbicacion == true
    LaunchedEffect(enlace, avisoAceptado) {
        if (enlace != null && avisoAceptado) permiso.conUbicacion(vm::usarEnlace)
    }
    LaunchedEffect(ui.aviso) {
        when (ui.aviso?.tono) {
            Tono.OK -> vibrar.performHapticFeedback(HapticFeedbackType.Confirm)
            Tono.ERROR -> vibrar.performHapticFeedback(HapticFeedbackType.Reject)
            else -> Unit
        }
    }

    val ahoraFormato = DateFormat.is24HourFormat(contexto)
    Titulo(saludoHoy(nombre))

    val d = ui.datos
    if (d == null) {
        val error = ui.errorCarga
        if (error != null) {
            Aviso(TextoConTono(error, Tono.ERROR))
            BotonReintentar(vm::reintentar)
        } else {
            // Un solo elemento que TalkBack anuncia: indicador y texto juntos.
            Row(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(EspaciadoAC.m.dp))
                Text(HOY_CARGANDO, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    Text(fechaLarga(d.fecha).replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.onSurfaceVariant)

    ui.errorRecarga?.let { Aviso(TextoConTono(it, Tono.ERROR)) }

    if (!d.registraJornada) {
        Aviso(TextoConTono(ui.textoSinJornada, Tono.INFO))
        return
    }

    // Reloj y estado
    Tarjeta {
        Column(Modifier.fillMaxWidth().padding(vertical = EspaciadoAC.m.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                formatoHora(ui.horaServidor(ahora), ahoraFormato),
                fontWeight = FontWeight.Bold,
                // Números de ancho fijo: el reloj no «baila» cada segundo.
                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
            )
            ui.estado(ahora, ahoraFormato)?.let { Spacer(Modifier.height(EspaciadoAC.s.dp)); Etiqueta(it) }
            if (ui.qr != null) {
                Spacer(Modifier.height(EspaciadoAC.s.dp))
                Etiqueta(TextoConTono(HOY_MARCANDO_CON_QR, Tono.INFO))
                BotonTexto(HOY_BOTON_CANCELAR_QR, vm::cancelarQR)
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
                BotonTexto(HOY_BOTON_AVISO_PRIVACIDAD) { uri.openUri(URL_AVISO_PRIVACIDAD) }
                Boton(HOY_BOTON_ACEPTO_AVISO, principal = true, cargando = ui.aceptandoAviso, habilitado = true, alPulsar = vm::aceptarAvisoUbicacion)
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
                    texto = HOY_BOTON_MARCAR_CON_QR,
                    principal = ui.botones.isEmpty(),
                    cargando = false,
                    habilitado = ui.marcando == null,
                    icono = { Icon(painterResource(R.drawable.ic_qr), null) },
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
                Nota(notaJornadaTerminada(it.entrada, it.salida, DateFormat.is24HourFormat(LocalContext.current)))
            }
        }
    }

    ui.aviso?.let { aviso ->
        Aviso(aviso)
        if (ui.permisoNegado) {
            BotonTexto(HOY_BOTON_ABRIR_AJUSTES) {
                contexto.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", contexto.packageName, null)))
            }
        }
    }

    // Datos del día
    Tarjeta {
        Dato(HOY_ETIQUETA_LUGAR, textoLugar(d))
        HorizontalDivider()
        Dato(HOY_ETIQUETA_TURNO, textoTurno(d, DateFormat.is24HourFormat(LocalContext.current)))
        HorizontalDivider()
        Dato(HOY_ETIQUETA_TIEMPO_TRABAJADO, reloj(ui.segundosTrabajados(ahora)))
    }

    Text(HOY_TITULO_REGISTROS, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
    // Lo más reciente arriba, como la web.
    val registros = ui.registrosRecientesPrimero
    if (registros.isEmpty()) {
        Text(HOY_SIN_REGISTROS, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        Tarjeta {
            registros.forEachIndexed { i, m ->
                if (i > 0) HorizontalDivider()
                Registro(m)
            }
        }
    }
    // Rechazados por quien administra (C8): no cuentan en la jornada; se puede pedir una corrección.
    val rechazados = ui.rechazadosDeHoy
    if (rechazados.isNotEmpty()) ListaRechazados(rechazados, alCorregir = alCorregirRechazado)
    // Marcajes hechos sin red que esperan en el teléfono (se envían solos al volver la señal).
    ui.notaPendientes?.let { nota ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
            Icon(Icons.Filled.Info, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(nota, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Text(
        HOY_NOTA_REGISTROS,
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
    // Alto mínimo (no fijo): con letra grande el botón crece. Mientras marca, TalkBack anuncia el paso en curso.
    val mod = Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp)
        .then(if (cargando) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier)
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

/**
 * Un marcaje: hora, tipo, lugar y estado. [accion] agrega un botón al final (p. ej. «Corregir»).
 * TalkBack lee la fila de una vez; el botón de [accion] queda aparte.
 * La hora sigue el formato del sistema (12 o 24 h) y su ancho crece con la letra grande.
 */
@Composable
internal fun Registro(m: Marcaje, accion: (@Composable () -> Unit)? = null) {
    val hora = formatoHora(m.horaLocal, DateFormat.is24HourFormat(LocalContext.current))
    Row(
        Modifier.fillMaxWidth().padding(vertical = EspaciadoAC.s.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
    ) {
        Row(
            Modifier.weight(1f).clearAndSetSemantics { contentDescription = descripcionMarcaje(m, hora) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
        ) {
            Text(hora, fontWeight = FontWeight.SemiBold, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"), modifier = Modifier.widthIn(min = 64.dp))
            // El estado va debajo: con la hora en 12 h («2:32 p. m.») y el lápiz, a la derecha no cabe.
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
                Text(m.tipo.texto)
                val lugar = lugarDe(m)
                if (lugar.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocationOn, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(lugar, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Etiqueta(TextoConTono(textoEstadoMarcaje(m.estado), tonoMarcaje(m.estado)))
            }
        }
        accion?.invoke()
    }
}

/**
 * Lista de marcajes rechazados (C8): etiqueta «Rechazado», motivo si lo hay y «Pedir corrección».
 * La usan Hoy y Registros; [alCorregir] abre la hoja de corrección de Registros con ese marcaje.
 */
@Composable
internal fun ListaRechazados(rechazados: List<Marcaje>, alCorregir: (Marcaje) -> Unit) {
    val de24 = DateFormat.is24HourFormat(LocalContext.current)
    val ahora = System.currentTimeMillis()
    Text(TITULO_RECHAZADOS, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
    Tarjeta {
        rechazados.forEachIndexed { i, m ->
            if (i > 0) HorizontalDivider()
            Column(Modifier.padding(vertical = EspaciadoAC.s.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
                Text(tituloRechazado(m, de24), fontWeight = FontWeight.Medium)
                Etiqueta(TextoConTono(textoEstadoMarcaje(m.estado), tonoMarcaje(m.estado)))
                textoMotivoRechazo(m)?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Text(RECHAZADO_NO_CUENTA, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                // Más de 31 días: el servidor ya no acepta la corrección, así que no se ofrece.
                if (esCorregible(m, ahora)) {
                    TextButton(
                        onClick = { alCorregir(m) },
                        modifier = Modifier.heightIn(min = AlturasAC.tactilAndroid.dp).semantics { contentDescription = etiquetaCorregirRechazado(m, de24) },
                    ) { Text(BOTON_CORREGIR_RECHAZADO, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}
