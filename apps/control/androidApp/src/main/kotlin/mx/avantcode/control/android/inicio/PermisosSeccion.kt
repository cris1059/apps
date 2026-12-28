package mx.avantcode.control.android.inicio

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import mx.avantcode.control.android.comun.BotonAC
import mx.avantcode.control.android.comun.VarianteBoton
import mx.avantcode.control.android.jornada.estadoUbicacion
import mx.avantcode.control.sesion.AYUDA_PERMISOS_SOLO_UBICACION
import mx.avantcode.control.sesion.BOTON_ABRIR_AJUSTES_PERMISO
import mx.avantcode.control.sesion.PERMISO_UBICACION
import mx.avantcode.control.sesion.ayudaPermisoUbicacion
import mx.avantcode.control.sesion.pideAjustes
import mx.avantcode.control.sesion.textoPermiso
import mx.avantcode.core.designsystem.EspaciadoAC

/**
 * Perfil › Permisos (C7): estado de la ubicación con «Abrir ajustes» si hace falta. Se vuelve a leer al regresar
 * a la app (p. ej. de Ajustes). La cámara no aparece en Android: el lector de QR de Google Play Services usa su propia
 * cámara y la app no pide ese permiso.
 */
@Composable
internal fun PermisosContenido() {
    val contexto = LocalContext.current
    var ubicacion by remember { mutableStateOf(estadoUbicacion(contexto)) }
    LifecycleResumeEffect(Unit) {
        ubicacion = estadoUbicacion(contexto)
        onPauseOrDispose { }
    }
    Column(Modifier.padding(vertical = EspaciadoAC.s.dp), verticalArrangement = Arrangement.spacedBy(EspaciadoAC.s.dp)) {
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
            Text(PERMISO_UBICACION, Modifier.weight(1f))
            Text(textoPermiso(ubicacion), fontWeight = FontWeight.SemiBold)
        }
        ayudaPermisoUbicacion(ubicacion)?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (pideAjustes(ubicacion)) {
            BotonAC(
                {
                    contexto.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", contexto.packageName, null)))
                },
                Modifier.fillMaxWidth(),
                variante = VarianteBoton.Secundario,
            ) { Text(BOTON_ABRIR_AJUSTES_PERMISO) }
        }
        Text(AYUDA_PERMISOS_SOLO_UBICACION, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
