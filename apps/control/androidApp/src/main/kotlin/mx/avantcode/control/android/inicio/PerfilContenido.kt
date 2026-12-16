package mx.avantcode.control.android.inicio

import mx.avantcode.control.sesion.PERFIL_SECCION_PERMISOS
import mx.avantcode.control.sesion.estadoDosPasos
import mx.avantcode.control.sesion.FILA_DOS_PASOS
import mx.avantcode.control.android.comun.filaPresionable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Surface
import mx.avantcode.control.android.comun.BotonAC
import mx.avantcode.control.android.comun.VarianteBoton
import mx.avantcode.control.android.comun.bordeTarjeta
import mx.avantcode.control.android.comun.sombraTarjeta
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.avantcode.control.android.comun.EnlacesLegales
import mx.avantcode.control.android.comun.MensajeError
import mx.avantcode.control.android.comun.Titulo
import mx.avantcode.control.android.BuildConfig
import mx.avantcode.control.android.jornada.Aviso
import mx.avantcode.control.android.seguridad.Biometria
import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.sesion.AYUDA_BIOMETRIA
import mx.avantcode.control.sesion.BOTON_CERRAR_SESION
import mx.avantcode.control.sesion.ETIQUETA_BIOMETRIA
import mx.avantcode.control.sesion.ETIQUETA_CORREO
import mx.avantcode.control.sesion.ETIQUETA_EMPRESA
import mx.avantcode.control.sesion.ETIQUETA_NOMBRE
import mx.avantcode.control.sesion.ETIQUETA_NUMERO_EMPLEADO
import mx.avantcode.control.sesion.ETIQUETA_PUESTO
import mx.avantcode.control.sesion.ETIQUETA_ROL
import mx.avantcode.control.sesion.FILA_CAMBIAR_CONTRASENA
import mx.avantcode.control.sesion.FILA_PIN_KIOSCO
import mx.avantcode.control.sesion.Perfil
import mx.avantcode.control.sesion.TEXTO_SIN_BIOMETRIA
import mx.avantcode.control.sesion.TITULO_ACTIVAR_BIOMETRIA
import mx.avantcode.control.sesion.TITULO_PERFIL
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.heading
import mx.avantcode.control.sesion.PERFIL_SECCION_CUENTA
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import mx.avantcode.control.jornada.AYUDA_BARRA_JORNADA
import mx.avantcode.control.jornada.AYUDA_ESTILO_RELOJ
import mx.avantcode.control.jornada.ETIQUETA_BARRA_JORNADA
import mx.avantcode.control.jornada.ETIQUETA_ESTILO_RELOJ
import mx.avantcode.control.jornada.EstiloReloj
import mx.avantcode.control.jornada.PERFIL_SECCION_APARIENCIA
import mx.avantcode.control.sesion.PERFIL_SECCION_LEGAL
import mx.avantcode.control.sesion.PERFIL_SECCION_SEGURIDAD
import mx.avantcode.control.sesion.nombreRol
import mx.avantcode.control.ui.PerfilViewModel
import mx.avantcode.core.designsystem.AlturasAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.RadiosAC
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun PerfilContenido(perfil: Perfil, alCambiarContrasena: () -> Unit, vm: PerfilViewModel = koinViewModel()) {
    val biometria by vm.biometriaActiva.collectAsStateWithLifecycle()
    val reloj by vm.reloj.collectAsStateWithLifecycle()
    val aviso by vm.aviso.collectAsStateWithLifecycle()
    val confirmacion by vm.confirmacionSalida.collectAsStateWithLifecycle()
    val comprobando by vm.comprobandoSalida.collectAsStateWithLifecycle()
    // Al salir de Perfil (otra pestaña o al abrir el formulario) el aviso ya se vio.
    DisposableEffect(Unit) { onDispose { vm.descartarAviso() } }
    val actividad = LocalContext.current as FragmentActivity
    val u = perfil.usuario
    var pin by rememberSaveable { mutableStateOf(false) }
    // Hoja de dos pasos: null = cerrada; true = activar; false = desactivar.
    var dosPasos by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Titulo(TITULO_PERFIL)
    aviso?.let { Aviso(TextoConTono(it, Tono.OK)) }
    Seccion(PERFIL_SECCION_CUENTA)
    Tarjeta {
        Dato(ETIQUETA_NOMBRE, u.nombre)
        u.correo?.let { Dato(ETIQUETA_CORREO, it) }
        Dato(ETIQUETA_ROL, nombreRol(u.rol))
        u.puesto?.let { Dato(ETIQUETA_PUESTO, it) }
        u.numeroEmpleado?.let { Dato(ETIQUETA_NUMERO_EMPLEADO, it) }
        Dato(ETIQUETA_EMPRESA, perfil.empresa.nombre)
    }
    // Seguridad: contraseña, verificación en dos pasos (C2), PIN del kiosco y biometría.
    Seccion(PERFIL_SECCION_SEGURIDAD)
    Tarjeta {
        Fila(FILA_CAMBIAR_CONTRASENA, alPulsar = alCambiarContrasena)
        HorizontalDivider()
        Fila(FILA_DOS_PASOS, valor = estadoDosPasos(u.dosPasosActivo), alPulsar = { dosPasos = !u.dosPasosActivo })
        HorizontalDivider()
        if (u.registraJornada) {
            Fila(FILA_PIN_KIOSCO, alPulsar = { pin = true })
            HorizontalDivider()
        }
        if (Biometria.disponible(actividad)) {
            // Toda la fila enciende o apaga (TalkBack dice qué enciende); el Switch solo muestra el estado.
            val cambiar = { activar: Boolean ->
                error = null
                // Para activarla se confirma primero que funciona en este equipo.
                if (activar) Biometria.pedir(actividad, TITULO_ACTIVAR_BIOMETRIA, alExito = { vm.cambiarBiometria(true) }, alFallo = { error = it })
                else vm.cambiarBiometria(false)
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = AlturasAC.tactilAndroid.dp)
                    .toggleable(value = biometria, role = Role.Switch, onValueChange = cambiar)
                    .padding(vertical = EspaciadoAC.s.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(ETIQUETA_BIOMETRIA)
                    Text(AYUDA_BIOMETRIA, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = biometria, onCheckedChange = null)
            }
        } else {
            Text(
                TEXTO_SIN_BIOMETRIA,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = EspaciadoAC.s.dp),
            )
        }
    }
    MensajeError(error)
    // Apariencia (D8): estilo del reloj de Hoy y barra de jornada. Solo si registra jornada (si no, Hoy no tiene reloj).
    if (u.registraJornada) {
        Seccion(PERFIL_SECCION_APARIENCIA)
        Tarjeta {
            Text(ETIQUETA_ESTILO_RELOJ, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = EspaciadoAC.s.dp))
            Text(AYUDA_ESTILO_RELOJ, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(Modifier.selectableGroup()) {
                EstiloReloj.entries.forEach { e ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = AlturasAC.tactilAndroid.dp)
                            .selectable(selected = reloj.estilo == e, role = Role.RadioButton, onClick = { vm.cambiarEstiloReloj(e) })
                            .padding(vertical = EspaciadoAC.s.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
                    ) {
                        RadioButton(selected = reloj.estilo == e, onClick = null)
                        Column(Modifier.weight(1f)) {
                            Text(e.nombre)
                            Text(e.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            HorizontalDivider()
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = AlturasAC.tactilAndroid.dp)
                    .toggleable(value = reloj.barra, role = Role.Switch, onValueChange = vm::cambiarBarraJornada)
                    .padding(vertical = EspaciadoAC.s.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EspaciadoAC.m.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(ETIQUETA_BARRA_JORNADA)
                    Text(AYUDA_BARRA_JORNADA, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = reloj.barra, onCheckedChange = null)
            }
        }
    }
    // Permisos del equipo (C7): ubicación para marcar. Solo si registra jornada.
    if (u.registraJornada) {
        Seccion(PERFIL_SECCION_PERMISOS)
        Tarjeta { PermisosContenido() }
    }
    dosPasos?.let { activar ->
        DosPasosHoja(koinViewModel(key = "dos-pasos-${u.id}"), activar = activar, alCerrar = { dosPasos = null })
    }
    if (pin) {
        PinHoja(
            koinViewModel(key = "pin-${u.id}"),
            sinContrasena = u.conContrasena == false,
            alCrearContrasena = { pin = false; alCambiarContrasena() },
            alCerrar = { pin = false },
        )
    }
    confirmacion?.let { c ->
        // Marcajes sin enviar: salir ahora podría perderlos, así que se pregunta antes (acción destructiva).
        AlertDialog(
            onDismissRequest = vm::cancelarSalida,
            title = { Text(c.titulo) },
            text = { Text(c.texto) },
            // D9: los botones del diálogo se ponen en lima al presionar, como el resto de la app.
            confirmButton = {
                BotonAC(vm::confirmarSalida, variante = VarianteBoton.Texto, colorTextoReposo = MaterialTheme.colorScheme.error) {
                    Text(c.confirmar)
                }
            },
            dismissButton = {
                BotonAC(vm::cancelarSalida, variante = VarianteBoton.Texto) { Text(c.cancelar) }
            },
        )
    }
    Seccion(PERFIL_SECCION_LEGAL)
    EnlacesLegales()
    Text(
        "Versión ${BuildConfig.VERSION_NAME} · ${BuildConfig.AMBIENTE}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    // Cerrar sesión al final (B4).
    BotonAC(vm::pedirCerrarSesion, Modifier.fillMaxWidth().heightIn(min = AlturasAC.boton.dp), variante = VarianteBoton.Secundario, habilitado = !comprobando) { Text(BOTON_CERRAR_SESION) }
}

/** Encabezado de una sección de Perfil (B4). */
@Composable
private fun Seccion(texto: String) = Text(
    texto,
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.SemiBold,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(top = EspaciadoAC.s.dp).semantics { heading() },
)

@Composable
internal fun Tarjeta(contenido: @Composable () -> Unit) = Surface(
    shape = RoundedCornerShape(RadiosAC.grande.dp),
    color = MaterialTheme.colorScheme.surface,
    border = bordeTarjeta(),
    modifier = Modifier.fillMaxWidth().sombraTarjeta(),
) {
    Column(Modifier.padding(horizontal = EspaciadoAC.l.dp, vertical = EspaciadoAC.s.dp)) { contenido() }
}

@Composable
internal fun Dato(etiqueta: String, valor: String) = Column(
    Modifier.padding(vertical = EspaciadoAC.s.dp).semantics(mergeDescendants = true) {},
) {
    Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(valor, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun Fila(texto: String, valor: String? = null, alPulsar: () -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .heightIn(min = AlturasAC.tactilAndroid.dp)
        .filaPresionable(alPulsar)
        .padding(vertical = EspaciadoAC.m.dp)
        .semantics(mergeDescendants = true) {},
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(texto, Modifier.weight(1f))
    valor?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = EspaciadoAC.m.dp)) }
    // E9: la flecha dice que la fila abre algo (decorativa: el lector ya anuncia la fila como botón).
    Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = EspaciadoAC.xs.dp).size(20.dp),
    )
}
