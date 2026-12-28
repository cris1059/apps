package mx.avantcode.control.android.jornada

import mx.avantcode.control.sesion.muestraBannerUbicacion
import mx.avantcode.control.sesion.BOTON_ABRIR_AJUSTES_PERMISO
import mx.avantcode.control.sesion.BANNER_UBICACION_TEXTO
import mx.avantcode.control.sesion.BANNER_UBICACION_TITULO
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
import mx.avantcode.control.android.comun.EsqueletoLista
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay
import mx.avantcode.control.android.actividades.TarjetaActividades
import mx.avantcode.control.android.R
import mx.avantcode.control.android.comun.BotonAC
import mx.avantcode.control.android.comun.BotonReintentar
import mx.avantcode.control.android.comun.Cifra
import mx.avantcode.control.android.comun.ConDestello
import mx.avantcode.control.android.comun.VarianteBoton
import mx.avantcode.control.android.comun.Vacio
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.unit.em
import mx.avantcode.control.android.comun.BotonTexto
import mx.avantcode.control.android.comun.Titulo
import mx.avantcode.control.android.inicio.Dato
import mx.avantcode.control.android.inicio.Tarjeta
import mx.avantcode.control.jornada.Marcaje
import mx.avantcode.control.jornada.descripcionMarcaje
import mx.avantcode.control.jornada.formatoHora
import mx.avantcode.control.jornada.HOY_BOTON_ABRIR_AJUSTES
import mx.avantcode.control.jornada.HOY_BOTON_ACEPTO_AVISO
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
import mx.avantcode.control.ROTULO_AVISO_PRIVACIDAD
import mx.avantcode.control.URL_AVISO_PRIVACIDAD
import mx.avantcode.control.jornada.fechaLarga
import mx.avantcode.control.jornada.detalleMarcaje
import mx.avantcode.control.jornada.cifraTurno
import mx.avantcode.control.jornada.lineaEmpresaFecha
import mx.avantcode.control.android.comun.bordeTarjeta
import mx.avantcode.control.android.comun.sombraTarjeta
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import mx.avantcode.control.jornada.notaJornadaTerminada
import mx.avantcode.control.jornada.saludoHoy
import mx.avantcode.control.jornada.reloj
import mx.avantcode.control.jornada.textoEstadoMarcaje
import mx.avantcode.control.jornada.etiquetaEstadoMarcaje
import mx.avantcode.control.jornada.tonoMarcaje
import mx.avantcode.control.jornada.textoLugar
import mx.avantcode.control.jornada.DETALLE_VER
import mx.avantcode.control.jornada.EstadoMiUbicacion
import mx.avantcode.control.jornada.UBICACION_BOTON_CANCELAR
import mx.avantcode.control.jornada.UBICACION_BOTON_MARCAR_FUERA
import mx.avantcode.control.jornada.UBICACION_BUSCANDO
import mx.avantcode.control.jornada.UBICACION_PRIVACIDAD
import mx.avantcode.control.jornada.UBICACION_SIN_PERMISO_MAPA
import mx.avantcode.control.android.comun.filaPresionable
import mx.avantcode.core.designsystem.MapaAC
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.onClick
import mx.avantcode.control.jornada.textoTurno
import mx.avantcode.control.jornada.BOTON_CORREGIR_RECHAZADO
import mx.avantcode.control.jornada.RECHAZADO_NO_CUENTA
import mx.avantcode.control.jornada.TITULO_RECHAZADOS
import mx.avantcode.control.jornada.esCorregible
import mx.avantcode.control.jornada.etiquetaCorregirRechazado
import mx.avantcode.control.jornada.textoMotivoRechazo
import mx.avantcode.control.jornada.tituloRechazado
import mx.avantcode.control.ui.ActividadesViewModel
import mx.avantcode.control.ui.HoyViewModel
import mx.avantcode.core.designsystem.AlturasAC
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC

/** Pestaña Hoy (SP-03): reloj del servidor, estado del día y marcaje con GPS o con el QR del kiosco. */
@Composable
fun HoyContenido(
    nombre: String,
    vm: HoyViewModel,
    empresa: String? = null,
    actividades: ActividadesViewModel? = null,
    alCorregirRechazado: (Marcaje) -> Unit = {},
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val enlace by vm.enlacePendiente.collectAsStateWithLifecycle()
    val reloj by vm.reloj.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val vibrar = LocalHapticFeedback.current
    val permiso = rememberPermisoUbicacion(alNegar = vm::permisoUbicacionNegado)
    var detalle by remember { mutableStateOf<Marcaje?>(null) }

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
    // «Mi ubicación» (C1): se lee solo con Hoy a la vista (el ViewModel espera el aviso aceptado y el permiso;
    // el permiso no se pide al abrir, se pide al marcar). Al volver del diálogo de permiso se reanuda sola.
    var conPermiso by remember { mutableStateOf(tieneUbicacion(contexto)) }
    // Con la clave en [vm]: si la pestaña recibe otro ViewModel (p. ej. al iniciar sesión), sigue con el nuevo.
    // E6: estado del permiso (negado → banner fijo arriba); se relee al volver de Ajustes o del diálogo.
    var estadoPermiso by remember { mutableStateOf(estadoUbicacion(contexto)) }
    LifecycleResumeEffect(vm) {
        conPermiso = tieneUbicacion(contexto)
        estadoPermiso = estadoUbicacion(contexto)
        vm.seguirUbicacion()
        onPauseOrDispose { vm.dejarDeSeguirUbicacion() }
    }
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
            // E3: esqueleto con brillo; TalkBack anuncia solo el texto de carga.
            EsqueletoLista(HOY_CARGANDO, filas = 3)
        }
        return
    }

    // Encabezado de dos tonos (B1): empresa y fecha en gris bajo el saludo.
    Text(lineaEmpresaFecha(empresa, d.fecha), color = MaterialTheme.colorScheme.onSurfaceVariant)

    // E6: sin permiso de ubicación no se puede marcar; el banner queda fijo arriba hasta que se resuelva.
    val conBanner = d.registraJornada && muestraBannerUbicacion(estadoPermiso)
    if (conBanner) BannerUbicacion { abrirAjustes(contexto) }

    ui.errorRecarga?.let { Aviso(TextoConTono(it, Tono.ERROR)) }

    if (!d.registraJornada) {
        Aviso(TextoConTono(ui.textoSinJornada, Tono.INFO))
        return
    }

    // Tarjeta principal (B1): reloj, estado de la jornada y la siguiente acción (o el aviso de ubicación, una vez).
    Tarjeta {
        Column(
            Modifier.fillMaxWidth().padding(vertical = EspaciadoAC.m.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                RelojHoy(
                    horaServidor = ui.horaServidor(ahora),
                    de24 = ahoraFormato,
                    estilo = reloj.estilo,
                    progreso = if (reloj.barra) ui.progreso(ahora) else null,
                )
                ui.estado(ahora, ahoraFormato)?.let { Spacer(Modifier.height(EspaciadoAC.s.dp)); Etiqueta(it) }
                if (ui.qr != null) {
                    Spacer(Modifier.height(EspaciadoAC.s.dp))
                    Etiqueta(TextoConTono(HOY_MARCANDO_CON_QR, Tono.INFO))
                    BotonTexto(HOY_BOTON_CANCELAR_QR, vm::cancelarQR)
                }
            }
            if (!d.aceptoUbicacion) {
                Column(verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
                    Text(TITULO_AVISO_UBICACION, fontWeight = FontWeight.SemiBold)
                    Text(TEXTO_AVISO_UBICACION, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val uri = LocalUriHandler.current
                    BotonTexto(ROTULO_AVISO_PRIVACIDAD) { uri.openUri(URL_AVISO_PRIVACIDAD) }
                    Boton(HOY_BOTON_ACEPTO_AVISO, principal = true, cargando = ui.aceptandoAviso, habilitado = true, alPulsar = vm::aceptarAvisoUbicacion)
                }
            } else {
                // El destello (A3) sale del centro de los botones cuando el servidor confirma un marcaje.
                ConDestello(ui.marcajesConfirmados, Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp)) {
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
                            Nota(notaJornadaTerminada(it.entrada, it.salida, ahoraFormato))
                        }
                    }
                }
            }
        }
    }

    ui.aviso?.let { aviso ->
        Aviso(aviso)
        // Con el banner (E6) a la vista, «Abrir ajustes» ya está arriba.
        if (ui.permisoNegado && !conBanner) {
            BotonTexto(HOY_BOTON_ABRIR_AJUSTES) { abrirAjustes(contexto) }
        }
    }

    // Tu lugar (B1) con «Mi ubicación» (C1): mapa, precisión y si ya está dentro de su zona.
    TarjetaLugar(textoLugar(d), ui.ubicacion, conPermiso && d.aceptoUbicacion)

    // Antes de marcar fuera de zona se pregunta (C1).
    ui.confirmarFuera?.let { a ->
        AlertDialog(
            onDismissRequest = vm::cancelarMarcarFuera,
            title = { Text(a.titulo) },
            text = { Text(a.texto) },
            // D9: lima al presionar (decidido por el usuario el 2026-12-16).
            confirmButton = { BotonAC(vm::confirmarMarcarFuera, variante = VarianteBoton.Texto) { Text(UBICACION_BOTON_MARCAR_FUERA) } },
            dismissButton = { BotonAC(vm::cancelarMarcarFuera, variante = VarianteBoton.Texto) { Text(UBICACION_BOTON_CANCELAR) } },
        )
    }
    detalle?.let { m -> HojaDetalleMarcaje(m, d.lugar, alCerrar = { detalle = null }) }

    // Cifras del día (B1): tiempo trabajado y turno, lado a lado.
    val turno = cifraTurno(d, ahoraFormato)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
        TarjetaCifra(Modifier.weight(1f)) { Cifra(HOY_ETIQUETA_TIEMPO_TRABAJADO, reloj(ui.segundosTrabajados(ahora))) }
        TarjetaCifra(Modifier.weight(1f)) { Cifra(HOY_ETIQUETA_TURNO, turno.valor, detalle = turno.detalle) }
    }

    // Mis actividades (C5, D4): solo si tiene.
    actividades?.let { TarjetaActividades(it) }

    Text(HOY_TITULO_REGISTROS, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
    // Lo más reciente arriba, como la web.
    val registros = ui.registrosRecientesPrimero
    if (registros.isEmpty()) {
        Tarjeta { Vacio(HOY_SIN_REGISTROS) }
    } else {
        // Línea de tiempo del día (B1).
        Tarjeta { LineaTiempo(registros, alTocar = { detalle = it }) }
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

/**
 * Tarjeta «Lugar» con «Mi ubicación» (C1): dónde le toca marcar, la insignia de precisión, el mapa con mi punto,
 * la geocerca y la precisión, y si ya está dentro. Sin permiso se ve solo la geocerca, con la nota de que se
 * pedirá al marcar.
 */
@Composable
private fun TarjetaLugar(lugar: String, u: EstadoMiUbicacion?, leyendo: Boolean) = Tarjeta {
    Column(Modifier.padding(vertical = EspaciadoAC.xs.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
            Box(Modifier.weight(1f)) { Dato(HOY_ETIQUETA_LUGAR, lugar) }
            u?.insignia?.let { Etiqueta(it) }
        }
        if (u != null && u.hayMapa) {
            val l = u.lectura
            MapaUbicacion(
                punto = l?.let { PuntoMapa(it.latitud, it.longitud, MapaAC.puntoYo) },
                circulos = u.circulos,
                etiqueta = u.etiquetaMapa,
                altoDp = MapaAC.altoHoy,
            )
        }
        when {
            u == null -> Unit
            !leyendo -> Nota(UBICACION_SIN_PERMISO_MAPA)
            u.lectura == null -> Nota(UBICACION_BUSCANDO)
        }
        u?.aviso?.let { a ->
            val color = colores(a.tono).second
            Row(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp),
            ) {
                Icon(
                    if (a.tono == Tono.AVISO) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                    null,
                    Modifier.size(18.dp).padding(top = 2.dp),
                    tint = if (a.tono == Tono.NEUTRO) MaterialTheme.colorScheme.onSurfaceVariant else color,
                )
                Text(a.texto, style = MaterialTheme.typography.bodyMedium, color = if (a.tono == Tono.NEUTRO) MaterialTheme.colorScheme.onSurfaceVariant else color)
            }
        }
        u?.notaPrecision?.let { Aviso(TextoConTono(it, Tono.AVISO)) }
        if (leyendo) Text(UBICACION_PRIVACIDAD, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun abrirAjustes(contexto: android.content.Context) =
    contexto.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", contexto.packageName, null)))

/** Banner fijo de Hoy cuando la ubicación se negó (E6): explica el bloqueo y lleva a Ajustes. */
@Composable
private fun BannerUbicacion(alAbrirAjustes: () -> Unit) {
    val (fondo, texto) = colores(Tono.AVISO)
    Surface(
        shape = RoundedCornerShape(RadiosAC.grande.dp),
        color = fondo,
        contentColor = texto,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(
            Modifier.padding(horizontal = EspaciadoAC.l.dp, vertical = EspaciadoAC.m.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp),
        ) {
            Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.LocationOn, null, Modifier.padding(end = EspaciadoAC.s.dp).size(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
                    Text(BANNER_UBICACION_TITULO, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                    Text(BANNER_UBICACION_TEXTO, style = MaterialTheme.typography.bodyMedium)
                }
            }
            BotonAC(alAbrirAjustes, Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp), variante = VarianteBoton.Secundario) {
                Text(BOTON_ABRIR_AJUSTES_PERMISO, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Tarjeta de una cifra: misma forma que [Tarjeta], con alto parejo en una fila. */
@Composable
private fun TarjetaCifra(modifier: Modifier, contenido: @Composable () -> Unit) = Surface(
    shape = RoundedCornerShape(RadiosAC.grande.dp),
    color = MaterialTheme.colorScheme.surface,
    border = bordeTarjeta(),
    modifier = modifier.fillMaxHeight().sombraTarjeta(),
) {
    Column(Modifier.padding(horizontal = EspaciadoAC.l.dp, vertical = EspaciadoAC.m.dp)) { contenido() }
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
    // Alto mínimo (no fijo): con letra grande el botón crece. Mientras marca, TalkBack anuncia el paso en curso.
    val mod = Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp)
        .then(if (cargando) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier)
    // Mientras marca, el botón queda sin atender toques pero sin perder su texto de progreso (ni atenuarse).
    BotonAC(
        alPulsar, mod,
        variante = if (principal) VarianteBoton.Principal else VarianteBoton.Secundario,
        habilitado = habilitado, cargando = cargando,
    ) {
        if (cargando) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = LocalContentColor.current)
            Spacer(Modifier.width(EspaciadoAC.s.dp))
        } else if (icono != null) {
            icono()
            Spacer(Modifier.width(EspaciadoAC.s.dp))
        }
        Text(texto, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Un marcaje: hora, tipo, lugar y estado. [accion] agrega un botón al final (p. ej. «Corregir»).
 * TalkBack lee la fila de una vez; el botón de [accion] queda aparte.
 * La hora sigue el formato del sistema (12 o 24 h) y su ancho crece con la letra grande. La nota va a todo el ancho (E11).
 */
@Composable
internal fun Registro(m: Marcaje, alTocar: (() -> Unit)? = null, accion: (@Composable () -> Unit)? = null) {
    val de24 = DateFormat.is24HourFormat(LocalContext.current)
    val hora = formatoHora(m.horaLocal, de24)
    Row(
        Modifier.fillMaxWidth().padding(vertical = EspaciadoAC.s.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
    ) {
        // E11: hora y tipo arriba; la nota (lugar, validación, sin conexión) y el estado debajo, a todo el ancho de
        // la fila y no en una columna angosta junto a la hora.
        Column(
            Modifier.weight(1f)
                .then(if (alTocar != null) Modifier.filaPresionable(alTocar) else Modifier)
                .clearAndSetSemantics {
                    contentDescription = descripcionMarcaje(m, hora, de24)
                    if (alTocar != null) onClick(DETALLE_VER) { alTocar(); true }
                },
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp)) {
                Text(hora, fontWeight = FontWeight.SemiBold, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"), modifier = Modifier.widthIn(min = 64.dp))
                Text(m.tipo.texto)
            }
            val lugar = detalleMarcaje(m, de24)
            if (lugar.isNotEmpty()) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.LocationOn, null, Modifier.padding(top = 2.dp, end = EspaciadoAC.xs.dp).size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(lugar, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            etiquetaEstadoMarcaje(m)?.let { Etiqueta(it) }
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
                    BotonAC(
                        alPulsar = { alCorregir(m) },
                        // E10: a todo el ancho, como las demás acciones de la app.
                        modifier = Modifier
                            .padding(top = EspaciadoAC.xs.dp)
                            .fillMaxWidth()
                            .heightIn(min = AlturasAC.boton.dp)
                            .semantics { contentDescription = etiquetaCorregirRechazado(m, de24) },
                        variante = VarianteBoton.Secundario,
                    ) { Text(BOTON_CORREGIR_RECHAZADO, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}
