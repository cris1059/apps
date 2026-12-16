package mx.avantcode.control.android.jornada

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import mx.avantcode.control.jornada.CirculoMapa
import mx.avantcode.core.designsystem.MapaAC
import mx.avantcode.core.designsystem.RadiosAC
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import java.io.File
import kotlin.math.cos

/*
  Mapa de «Mi ubicación» (C1) y del detalle de un marcaje (C3) con osmdroid (decisión D1).
  Es fijo: no se arrastra ni hace zoom, así el scroll de la pestaña o de la hoja no se pelea con él.
  Para moverse está «Abrir en Mapas». Colores y medidas de `MapaAC` (tokens).
*/

/** Un punto del mapa con su color (mi ubicación o el estado del marcaje). */
internal data class PuntoMapa(val latitud: Double, val longitud: Double, val color: Long)

/** Color del punto de un marcaje según su estado, como `Mapa.jsx` de la web. */
internal fun colorPuntoMarcaje(estado: String): Long = when (estado) {
    "validado" -> MapaAC.puntoValidado
    "fuera_de_zona" -> MapaAC.puntoFuera
    else -> MapaAC.puntoNeutro
}

private var osmdroidListo = false

/** osmdroid pide un agente propio (política de uso de los mosaicos de OpenStreetMap) y su caché en la app. */
private fun configurarOsmdroid(contexto: Context) {
    if (osmdroidListo) return
    Configuration.getInstance().apply {
        userAgentValue = contexto.packageName
        val base = File(contexto.cacheDir, "osmdroid")
        osmdroidBasePath = base
        osmdroidTileCache = File(base, "mosaicos")
    }
    osmdroidListo = true
}

/** MapView que no toma los toques: los deja pasar al scroll de Compose. */
private class MapaFijo(contexto: Context) : MapView(contexto) {
    override fun dispatchTouchEvent(event: MotionEvent?): Boolean = false
}

/**
 * El mapa con [circulos] (geocerca y precisión) y [punto]. [etiqueta] es lo que lee TalkBack: la distancia y si
 * está dentro de la zona. Encuadra todo con aire alrededor.
 */
@Composable
internal fun MapaUbicacion(
    punto: PuntoMapa?,
    circulos: List<CirculoMapa>,
    etiqueta: String,
    altoDp: Int,
    modifier: Modifier = Modifier,
) {
    val contexto = LocalContext.current
    val densidad = LocalDensity.current.density
    val mapa = remember {
        configurarOsmdroid(contexto)
        MapaFijo(contexto).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(false)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            isClickable = false
            isFocusable = false
            importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            minZoomLevel = 3.0
            maxZoomLevel = 19.0
        }
    }
    val ciclo = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(ciclo) {
        val observador = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> mapa.onResume()
                Lifecycle.Event.ON_PAUSE -> mapa.onPause()
                else -> Unit
            }
        }
        ciclo.addObserver(observador)
        if (ciclo.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapa.onResume()
        onDispose {
            ciclo.removeObserver(observador)
            mapa.onDetach()
        }
    }
    // Un solo elemento para TalkBack con la etiqueta (la vista del mapa queda oculta al lector).
    Box(
        modifier
            .fillMaxWidth()
            .height(altoDp.dp)
            .clip(RoundedCornerShape(RadiosAC.medio.dp))
            .clearAndSetSemantics { contentDescription = etiqueta },
    ) {
        AndroidView(
            factory = { mapa },
            modifier = Modifier.fillMaxSize(),
            update = { m -> dibujar(m, punto, circulos, densidad) },
        )
    }
}

/** Dibuja solo si cambió algo: Hoy se recompone cada segundo por el reloj. */
private fun dibujar(m: MapView, punto: PuntoMapa?, circulos: List<CirculoMapa>, densidad: Float) {
    val firma = punto to circulos
    if (m.tag == firma) return
    m.tag = firma
    m.overlays.clear()
    val trazo = MapaAC.trazo * densidad
    circulos.forEach { c ->
        val base = Color(if (c.esGeocerca) MapaAC.geocerca else MapaAC.precision)
        m.overlays += Polygon(m).apply {
            points = Polygon.pointsAsCircle(GeoPoint(c.latitud, c.longitud), c.radio)
            fillPaint.color = base.copy(alpha = MapaAC.opacidadRelleno).toArgb()
            outlinePaint.color = base.copy(alpha = MapaAC.opacidadTrazo).toArgb()
            outlinePaint.strokeWidth = trazo
        }
    }
    punto?.let { p ->
        val tamano = (2 * (MapaAC.radioPunto + MapaAC.anchoBordePunto) * densidad).toInt()
        m.overlays += Marker(m).apply {
            position = GeoPoint(p.latitud, p.longitud)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color(p.color).toArgb())
                setStroke((MapaAC.anchoBordePunto * densidad).toInt(), Color(MapaAC.bordePunto).toArgb())
                setSize(tamano, tamano)
            }
            infoWindow = null
            setOnMarkerClickListener { _, _ -> true }
        }
    }
    // Atribución obligatoria de OpenStreetMap.
    m.overlays += CopyrightOverlay(m.context)
    val caja = encuadre(punto, circulos) ?: return
    if (m.width > 0 && m.height > 0) {
        m.zoomToBoundingBox(caja, false)
    } else {
        m.addOnFirstLayoutListener { _, _, _, _, _ -> m.zoomToBoundingBox(caja, false) }
    }
}

/** Caja que contiene los círculos y el punto, con [MapaAC.margenEncuadre] de aire. */
private fun encuadre(punto: PuntoMapa?, circulos: List<CirculoMapa>): BoundingBox? {
    val zonas = circulos.map { Triple(it.latitud, it.longitud, it.radio) } +
        listOfNotNull(punto?.let { Triple(it.latitud, it.longitud, MapaAC.radioMinimoEncuadre.toDouble()) })
    if (zonas.isEmpty()) return null
    var norte = -90.0
    var sur = 90.0
    var este = -180.0
    var oeste = 180.0
    zonas.forEach { (lat, lng, radio) ->
        val r = radio * MapaAC.margenEncuadre
        val dLat = r / METROS_POR_GRADO
        val dLng = r / (METROS_POR_GRADO * cos(Math.toRadians(lat)).coerceAtLeast(0.01))
        norte = maxOf(norte, lat + dLat)
        sur = minOf(sur, lat - dLat)
        este = maxOf(este, lng + dLng)
        oeste = minOf(oeste, lng - dLng)
    }
    return BoundingBox(norte, este, sur, oeste)
}

private const val METROS_POR_GRADO = 111_195.0
