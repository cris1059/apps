package mx.avantcode.control.android.inicio

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import mx.avantcode.control.android.comun.BotonAC
import mx.avantcode.control.android.comun.BotonPrincipal
import mx.avantcode.control.android.comun.BotonTexto
import mx.avantcode.control.android.comun.Campo
import mx.avantcode.control.android.comun.MensajeError
import mx.avantcode.control.android.comun.VarianteBoton
import mx.avantcode.control.android.kiosco.CodigoQR
import mx.avantcode.control.android.tema.colorAC
import mx.avantcode.control.sesion.BOTON_ACTIVAR
import mx.avantcode.control.sesion.BOTON_AHORA_NO
import mx.avantcode.control.sesion.BOTON_CANCELAR
import mx.avantcode.control.sesion.BOTON_CERRAR
import mx.avantcode.control.sesion.BOTON_COMPARTIR_CODIGOS
import mx.avantcode.control.sesion.BOTON_COPIAR_CLAVE
import mx.avantcode.control.sesion.BOTON_COPIAR_CODIGOS
import mx.avantcode.control.sesion.BOTON_DESACTIVAR
import mx.avantcode.control.BOTON_REINTENTAR
import mx.avantcode.control.sesion.BOTON_YA_LOS_GUARDE
import mx.avantcode.control.sesion.DOS_PASOS_CLAVE
import mx.avantcode.control.sesion.DOS_PASOS_ETIQUETA_QR
import mx.avantcode.control.sesion.DOS_PASOS_PASO_1
import mx.avantcode.control.sesion.DOS_PASOS_PASO_2
import mx.avantcode.control.sesion.DOS_PASOS_PASO_3
import mx.avantcode.control.sesion.ETIQUETA_CODIGO_6
import mx.avantcode.control.sesion.ETIQUETA_CONTRASENA
import mx.avantcode.control.sesion.TEXTO_ACTIVAR_DOS_PASOS
import mx.avantcode.control.sesion.TEXTO_CODIGOS_RESPALDO
import mx.avantcode.control.sesion.TEXTO_COPIADO
import mx.avantcode.control.sesion.TEXTO_DESACTIVAR_DOS_PASOS
import mx.avantcode.control.sesion.TEXTO_DESACTIVAR_DOS_PASOS_SIN_CONTRASENA
import mx.avantcode.control.sesion.TITULO_ACTIVAR_DOS_PASOS
import mx.avantcode.control.sesion.TITULO_DESACTIVAR_DOS_PASOS
import mx.avantcode.control.sesion.TITULO_DOS_PASOS_ACTIVADA
import mx.avantcode.control.sesion.textoCodigosRespaldo
import mx.avantcode.control.ui.CuentaDosPasosViewModel
import mx.avantcode.control.ui.PasoDosPasos
import mx.avantcode.core.designsystem.ColoresAC
import mx.avantcode.core.designsystem.EspaciadoAC
import mx.avantcode.core.designsystem.OpacidadesAC
import mx.avantcode.core.designsystem.RadiosAC

/**
 * Verificación en dos pasos desde Perfil (C2): [activar] muestra el QR de la app autenticadora, pide el código y
 * enseña los códigos de respaldo una sola vez; si no, pide contraseña y código para desactivarla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DosPasosHoja(vm: CuentaDosPasosViewModel, activar: Boolean, alCerrar: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { if (activar) vm.empezarActivar() else vm.empezarDesactivar() }
    LaunchedEffect(ui.paso) { if (ui.paso == PasoDosPasos.LISTO) alCerrar() }
    val cerrar = {
        vm.terminar()
        alCerrar()
    }
    val portapapeles = LocalClipboard.current
    val alcance = rememberCoroutineScope()
    val contexto = LocalContext.current
    var copiado by remember { mutableStateOf(false) }
    val copiar = { texto: String ->
        alcance.launch { portapapeles.setClipEntry(ClipEntry(ClipData.newPlainText(TITULO_ACTIVAR_DOS_PASOS, texto))) }
        copiado = true
    }

    @Suppress("DEPRECATION")
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        // Con los códigos a la vista no se cierra tocando afuera: hay que confirmar «Ya los guardé».
        onDismissRequest = { if (ui.paso != PasoDosPasos.RESPALDO) cerrar() },
        sheetState = hoja,
        shape = RoundedCornerShape(topStart = RadiosAC.hoja.dp, topEnd = RadiosAC.hoja.dp),
    ) {
        Column(
            Modifier
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = EspaciadoAC.xl.dp)
                .padding(bottom = EspaciadoAC.xl.dp),
            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp),
        ) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(EspaciadoAC.l.dp),
            ) {
                when (ui.paso) {
                    PasoDosPasos.CARGANDO, PasoDosPasos.LISTO -> {
                        Titulo(TITULO_ACTIVAR_DOS_PASOS)
                        Box(Modifier.fillMaxWidth().padding(vertical = EspaciadoAC.xl.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    }
                    PasoDosPasos.ERROR -> {
                        Titulo(TITULO_ACTIVAR_DOS_PASOS)
                        MensajeError(ui.error)
                    }
                    PasoDosPasos.ESCANEAR -> {
                        Titulo(TITULO_ACTIVAR_DOS_PASOS)
                        Nota(TEXTO_ACTIVAR_DOS_PASOS)
                        Column(verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp)) {
                            Text(DOS_PASOS_PASO_1); Text(DOS_PASOS_PASO_2); Text(DOS_PASOS_PASO_3)
                        }
                        // QR negro sobre blanco con margen: lo lee la cámara de la app autenticadora.
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .background(colorAC(ColoresAC.blanco), RoundedCornerShape(RadiosAC.medio.dp))
                                .padding(EspaciadoAC.l.dp),
                            contentAlignment = Alignment.Center,
                        ) { CodigoQR(ui.enlace, Modifier.width(200.dp), descripcion = DOS_PASOS_ETIQUETA_QR) }
                        Nota(DOS_PASOS_CLAVE)
                        SelectionContainer {
                            Text(ui.secreto, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyLarge)
                        }
                        BotonAC({ copiar(ui.secreto) }, variante = VarianteBoton.Secundario) { Text(BOTON_COPIAR_CLAVE) }
                        Campo(
                            ui.codigo, vm::cambiarCodigo, ETIQUETA_CODIGO_6,
                            teclado = KeyboardType.Number, accion = ImeAction.Done, alAccion = vm::confirmar,
                            autocompletar = false,
                        )
                    }
                    PasoDosPasos.RESPALDO -> {
                        Titulo(TITULO_DOS_PASOS_ACTIVADA)
                        Nota(TEXTO_CODIGOS_RESPALDO)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .background(colorAC(ColoresAC.texto).copy(alpha = OpacidadesAC.superficieTenue), RoundedCornerShape(RadiosAC.medio.dp))
                                .padding(EspaciadoAC.l.dp)
                                .semantics(mergeDescendants = true) { contentDescription = ui.codigos.joinToString(", ") },
                            verticalArrangement = Arrangement.spacedBy(EspaciadoAC.xs.dp),
                        ) {
                            ui.codigos.forEach { Text(it, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyLarge) }
                        }
                        BotonAC({ copiar(textoCodigosRespaldo(ui.codigos)) }, Modifier.fillMaxWidth(), variante = VarianteBoton.Secundario) { Text(BOTON_COPIAR_CODIGOS) }
                        BotonAC(
                            {
                                val enviar = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, textoCodigosRespaldo(ui.codigos))
                                contexto.startActivity(Intent.createChooser(enviar, BOTON_COMPARTIR_CODIGOS))
                            },
                            Modifier.fillMaxWidth(),
                            variante = VarianteBoton.Secundario,
                        ) { Text(BOTON_COMPARTIR_CODIGOS) }
                        if (copiado) Nota(TEXTO_COPIADO)
                    }
                    PasoDosPasos.DESACTIVAR -> {
                        Titulo(TITULO_DESACTIVAR_DOS_PASOS)
                        Nota(if (ui.pideContrasena) TEXTO_DESACTIVAR_DOS_PASOS else TEXTO_DESACTIVAR_DOS_PASOS_SIN_CONTRASENA)
                        if (ui.pideContrasena) Campo(ui.contrasena, vm::cambiarContrasena, ETIQUETA_CONTRASENA, secreto = true)
                        Campo(
                            ui.codigo, vm::cambiarCodigo, ETIQUETA_CODIGO_6,
                            teclado = KeyboardType.Number, accion = ImeAction.Done, alAccion = vm::desactivar, autocompletar = false,
                        )
                    }
                }
            }
            when (ui.paso) {
                PasoDosPasos.ESCANEAR -> {
                    MensajeError(ui.error)
                    BotonPrincipal(BOTON_ACTIVAR, vm::confirmar, habilitado = ui.puedeConfirmar, cargando = ui.enviando)
                    BotonTexto(BOTON_AHORA_NO, cerrar)
                }
                PasoDosPasos.RESPALDO -> BotonPrincipal(BOTON_YA_LOS_GUARDE, cerrar)
                PasoDosPasos.DESACTIVAR -> {
                    MensajeError(ui.error)
                    BotonPrincipal(BOTON_DESACTIVAR, vm::desactivar, habilitado = ui.puedeDesactivar, cargando = ui.enviando)
                    BotonTexto(BOTON_CANCELAR, cerrar)
                }
                PasoDosPasos.ERROR -> {
                    BotonPrincipal(BOTON_REINTENTAR, vm::empezarActivar)
                    BotonTexto(BOTON_CERRAR, cerrar)
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun Titulo(texto: String) =
    Text(texto, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })

@Composable
private fun Nota(texto: String) =
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
