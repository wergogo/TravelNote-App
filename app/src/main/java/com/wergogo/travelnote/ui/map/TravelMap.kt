package com.wergogo.travelnote.ui.map

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/** A pin on a [TravelMap]: its position and the short label drawn on it ("1", "2" …). */
data class MapPin(val lat: Double, val lng: Double, val label: String)

// OpenFreeMap's "Liberty" style: free, no key, no sign-up, commercial use allowed.
private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private const val PIN_SOURCE = "travelnote-pins"
private const val PIN_COLOR = "#0F6E6E"
private const val PICKED_PIN_COLOR = "#E76F51"        // coral: the place tapped in the list
private const val PICKED_LABEL_COLOR = "#3B0A00"      // dark on coral, like the theme's

/**
 * A MapLibre map with OpenFreeMap tiles. It shows [pins] and frames them whenever they change,
 * opens at [start] when there are none, centres on [focus] and draws its pin larger and in coral
 * when that changes, and reports where
 * the map's centre settles after a move ([onCenterChange], for dropping a pin). MapLibre's
 * attribution button credits OpenStreetMap and OpenFreeMap, as their terms ask. Previews and
 * screenshot tests can't run MapLibre's native code, so they draw a placeholder.
 */
@Composable
fun TravelMap(
    pins: List<MapPin>,
    modifier: Modifier = Modifier,
    start: Pair<Double, Double>? = null,
    focus: MapPin? = null,
    onCenterChange: ((lat: Double, lng: Double) -> Unit)? = null
) {
    if (LocalInspectionMode.current) {
        Box(modifier.background(MaterialTheme.colorScheme.tertiaryContainer), contentAlignment = Alignment.Center) {
            Text("Map", color = MaterialTheme.colorScheme.onTertiaryContainer)
        }
        return
    }
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context, MapLibreMapOptions.createFromAttributes(context).textureMode(true)).apply { onCreate(null) }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    val centerCallback by rememberUpdatedState(onCenterChange)

    // Drive the map view's lifecycle from the screen's, and tear it down when it leaves the screen.
    DisposableEffect(lifecycle, mapView) {
        var started = false
        var resumed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> { mapView.onStart(); started = true }
                Lifecycle.Event.ON_RESUME -> { mapView.onResume(); resumed = true }
                Lifecycle.Event.ON_PAUSE -> { mapView.onPause(); resumed = false }
                Lifecycle.Event.ON_STOP -> { mapView.onStop(); started = false }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (resumed) mapView.onPause()
            if (started) mapView.onStop()
            mapView.onDestroy()
        }
    }
    LaunchedEffect(mapView) {
        mapView.getMapAsync { loaded ->
            loaded.addOnCameraIdleListener {
                loaded.cameraPosition.target?.let { centerCallback?.invoke(it.latitude, it.longitude) }
            }
            loaded.setStyle(Style.Builder().fromUri(STYLE_URL)) { map = loaded }
        }
    }
    LaunchedEffect(map, pins) {
        val loaded = map ?: return@LaunchedEffect
        loaded.style?.let { showPins(it, pins, focus) }
        frame(loaded, pins, start)
    }
    LaunchedEffect(map, focus) {
        val loaded = map ?: return@LaunchedEffect
        // Redraw to highlight the focused pin, without framing all the pins again.
        loaded.style?.let { showPins(it, pins, focus) }
        focus?.let { loaded.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.lat, it.lng), 15.0)) }
    }
    AndroidView(factory = { mapView }, modifier = modifier)
}

/**
 * Draws the pins as teal dots with their labels, and [picked] larger, in coral and on top. It
 * reuses the source once it exists.
 */
private fun showPins(style: Style, pins: List<MapPin>, picked: MapPin?) {
    val features = FeatureCollection.fromFeatures(
        pins.map { pin ->
            Feature.fromGeometry(Point.fromLngLat(pin.lng, pin.lat)).also {
                it.addStringProperty("label", pin.label)
                it.addBooleanProperty("picked", pin == picked)
            }
        }
    )
    val existing = style.getSourceAs<GeoJsonSource>(PIN_SOURCE)
    if (existing != null) {
        existing.setGeoJson(features)
        return
    }
    style.addSource(GeoJsonSource(PIN_SOURCE, features))
    val isPicked = Expression.toBool(Expression.get("picked"))
    style.addLayer(
        CircleLayer("$PIN_SOURCE-dots", PIN_SOURCE).withProperties(
            PropertyFactory.circleRadius(Expression.switchCase(isPicked, Expression.literal(16f), Expression.literal(13f))),
            PropertyFactory.circleColor(
                Expression.switchCase(
                    isPicked, Expression.color(AndroidColor.parseColor(PICKED_PIN_COLOR)),
                    Expression.color(AndroidColor.parseColor(PIN_COLOR))
                )
            ),
            PropertyFactory.circleSortKey(Expression.switchCase(isPicked, Expression.literal(1f), Expression.literal(0f))),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(2f)
        )
    )
    style.addLayer(
        SymbolLayer("$PIN_SOURCE-labels", PIN_SOURCE).withProperties(
            PropertyFactory.textField(Expression.get("label")),
            PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
            PropertyFactory.textSize(12f),
            PropertyFactory.textColor(
                Expression.switchCase(
                    isPicked, Expression.color(AndroidColor.parseColor(PICKED_LABEL_COLOR)),
                    Expression.color(AndroidColor.parseColor("#FFFFFF"))
                )
            ),
            PropertyFactory.symbolSortKey(Expression.switchCase(isPicked, Expression.literal(1f), Expression.literal(0f))),
            PropertyFactory.textAllowOverlap(true),
            PropertyFactory.textIgnorePlacement(true)
        )
    )
}

/** Fits the camera to the pins; with none, opens at [start], or shows the whole world. */
private fun frame(map: MapLibreMap, pins: List<MapPin>, start: Pair<Double, Double>?) {
    val update = when {
        pins.size > 1 -> CameraUpdateFactory.newLatLngBounds(
            LatLngBounds.Builder().apply { pins.forEach { include(LatLng(it.lat, it.lng)) } }.build(),
            96
        )
        pins.size == 1 -> CameraUpdateFactory.newLatLngZoom(LatLng(pins[0].lat, pins[0].lng), 14.0)
        start != null -> CameraUpdateFactory.newLatLngZoom(LatLng(start.first, start.second), 16.0)
        else -> CameraUpdateFactory.newLatLngZoom(LatLng(20.0, 0.0), 1.0)
    }
    map.moveCamera(update)
}
