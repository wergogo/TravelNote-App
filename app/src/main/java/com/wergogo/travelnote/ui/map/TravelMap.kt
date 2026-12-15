package com.wergogo.travelnote.ui.map

import android.graphics.RectF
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
import androidx.core.graphics.toColorInt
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
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/** A pin on a [TravelMap]: its position and the short label drawn on it ("1", "2" …). */
data class MapPin(val lat: Double, val lng: Double, val label: String)

/** Where a [TravelMap] should move to. Each new [serial] moves it again, even to the same spot. */
data class MapTarget(val lat: Double, val lng: Double, val zoom: Double = 17.0, val serial: Int = 0)

// OpenFreeMap's "Liberty" style: free, no key, no sign-up, commercial use allowed.
private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private const val PIN_SOURCE = "travelnote-pins"            // every pin but the picked one, grouped when they'd overlap
private const val PICKED_SOURCE = "travelnote-picked"       // the picked pin alone, drawn on top
private const val GROUP_LAYER = "$PIN_SOURCE-groups"
private const val GROUP_RADIUS_PX = 40                      // pins closer than this on screen join one group
private const val GROUP_MAX_ZOOM = 17                       // past street level, every pin shows on its own
private const val TAP_REACH_PX = 24f
private const val PIN_COLOR = "#0F6E6E"
private const val PICKED_PIN_COLOR = "#E76F51"        // coral: the place tapped in the list
private const val PICKED_LABEL_COLOR = "#3B0A00"      // dark on coral, like the theme's

/**
 * A MapLibre map with OpenFreeMap tiles. It shows [pins] and frames them whenever they change,
 * opens at [start] when there are none, centres on [focus] and draws its pin larger and in coral
 * when that changes, moves to [moveTo] when that changes, and reports where the map's centre
 * settles after a move ([onCenterChange], for dropping a pin). Zoomed out, pins that would overlap join one group labelled with their
 * numbers ("3–5"), and tapping a group zooms in until it splits. MapLibre's
 * attribution button credits OpenStreetMap and OpenFreeMap, as their terms ask. Previews and
 * screenshot tests can't run MapLibre's native code, so they draw a placeholder.
 */
@Composable
fun TravelMap(
    pins: List<MapPin>,
    modifier: Modifier = Modifier,
    start: Pair<Double, Double>? = null,
    focus: MapPin? = null,
    moveTo: MapTarget? = null,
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
            loaded.addOnMapClickListener { tap -> zoomIntoGroup(loaded, tap) }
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
    LaunchedEffect(map, moveTo) {
        val loaded = map ?: return@LaunchedEffect
        moveTo?.let { loaded.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.lat, it.lng), it.zoom)) }
    }
    AndroidView(factory = { mapView }, modifier = modifier)
}

/**
 * Splits [pins] for drawing: the picked pin on its own, so it is never grouped and stays on top,
 * and every other pin. Each carries its label and its number ("n"), which groups sum up.
 */
internal fun pinFeatures(pins: List<MapPin>, picked: MapPin?): Pair<FeatureCollection, FeatureCollection> {
    val features = pins.mapIndexed { i, pin ->
        pin to Feature.fromGeometry(Point.fromLngLat(pin.lng, pin.lat)).also {
            it.addStringProperty("label", pin.label)
            it.addNumberProperty("n", pin.label.toIntOrNull() ?: (i + 1))
        }
    }
    val (top, rest) = features.partition { (pin, _) -> pin == picked }
    return FeatureCollection.fromFeatures(rest.map { it.second }) to
        FeatureCollection.fromFeatures(top.take(1).map { it.second })
}

/**
 * Draws the pins as numbered teal dots. Pins that would overlap join one group, drawn as a larger
 * dot on a soft ring with the numbers it holds. [picked] is drawn last: larger, in coral and on
 * top. Each number belongs to its own dot's layer, so a dot on top always covers the numbers of
 * the dots under it. It reuses the sources once they exist.
 */
private fun showPins(style: Style, pins: List<MapPin>, picked: MapPin?) {
    val (grouped, top) = pinFeatures(pins, picked)
    val existing = style.getSourceAs<GeoJsonSource>(PIN_SOURCE)
    if (existing != null) {
        existing.setGeoJson(grouped)
        style.getSourceAs<GeoJsonSource>(PICKED_SOURCE)?.setGeoJson(top)
        return
    }
    style.addSource(
        GeoJsonSource(
            PIN_SOURCE, grouped,
            GeoJsonOptions()
                .withCluster(true)
                .withClusterRadius(GROUP_RADIUS_PX)
                .withClusterMaxZoom(GROUP_MAX_ZOOM)
                .withClusterProperty("lo", Expression.literal("min"), Expression.get("n"))
                .withClusterProperty("hi", Expression.literal("max"), Expression.get("n"))
        )
    )
    style.addSource(GeoJsonSource(PICKED_SOURCE, top))

    val teal = Expression.color(PIN_COLOR.toColorInt())
    val isGroup = Expression.has("point_count")
    val label = groupLabel()
    val wide = Expression.gt(Expression.length(label), Expression.literal(4))
    style.addLayer(
        CircleLayer("$PIN_SOURCE-group-rings", PIN_SOURCE).withFilter(isGroup).withProperties(
            PropertyFactory.circleRadius(Expression.switchCase(wide, Expression.literal(27f), Expression.literal(23f))),
            PropertyFactory.circleColor(teal),
            PropertyFactory.circleOpacity(0.25f)
        )
    )
    style.addLayer(
        CircleLayer(GROUP_LAYER, PIN_SOURCE).withFilter(isGroup).withProperties(
            PropertyFactory.circleRadius(Expression.switchCase(wide, Expression.literal(21f), Expression.literal(17f))),
            PropertyFactory.circleColor(teal),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(2f)
        )
    )
    style.addLayer(numbers("$PIN_SOURCE-group-labels", PIN_SOURCE, label, "#FFFFFF").withFilter(isGroup))
    style.addLayer(
        CircleLayer("$PIN_SOURCE-dots", PIN_SOURCE).withFilter(Expression.not(isGroup)).withProperties(
            PropertyFactory.circleRadius(13f),
            PropertyFactory.circleColor(teal),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(2f)
        )
    )
    // Past the last grouping zoom, pins at one spot can still meet: then one number shows, not a jumble.
    style.addLayer(
        numbers("$PIN_SOURCE-labels", PIN_SOURCE, Expression.get("label"), "#FFFFFF", overlap = false)
            .withFilter(Expression.not(isGroup))
    )
    style.addLayer(
        CircleLayer("$PICKED_SOURCE-dot", PICKED_SOURCE).withProperties(
            PropertyFactory.circleRadius(16f),
            PropertyFactory.circleColor(Expression.color(PICKED_PIN_COLOR.toColorInt())),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(2f)
        )
    )
    style.addLayer(numbers("$PICKED_SOURCE-label", PICKED_SOURCE, Expression.get("label"), PICKED_LABEL_COLOR))
}

/** Bold pin numbers in [color]. With [overlap] false, a number that would land on another hides. */
private fun numbers(id: String, source: String, text: Expression, color: String, overlap: Boolean = true) =
    SymbolLayer(id, source).withProperties(
        PropertyFactory.textField(text),
        PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
        PropertyFactory.textSize(12f),
        PropertyFactory.textColor(color),
        PropertyFactory.textAllowOverlap(overlap),
        PropertyFactory.textIgnorePlacement(true)
    )

/**
 * A group's label, from the smallest and largest number in it ("lo", "hi") and how many pins it
 * holds: "3, 9" for two, "3–5" for a run, and "3 +4" for any other mix.
 */
private fun groupLabel(): Expression {
    val lo = Expression.toString(Expression.get("lo"))
    val hi = Expression.toString(Expression.get("hi"))
    val count = Expression.get("point_count")
    val others = Expression.subtract(count, Expression.literal(1))
    return Expression.switchCase(
        Expression.eq(count, Expression.literal(2)),
        Expression.concat(lo, Expression.literal(", "), hi),
        Expression.eq(Expression.subtract(Expression.get("hi"), Expression.get("lo")), others),
        Expression.concat(lo, Expression.literal("–"), hi),
        Expression.concat(lo, Expression.literal(" +"), Expression.toString(others))
    )
}

/** Zooms in on a tapped group until it splits. False when the tap wasn't on a group. */
private fun zoomIntoGroup(map: MapLibreMap, tap: LatLng): Boolean {
    val source = map.style?.getSourceAs<GeoJsonSource>(PIN_SOURCE) ?: return false
    val at = map.projection.toScreenLocation(tap)
    val near = RectF(at.x - TAP_REACH_PX, at.y - TAP_REACH_PX, at.x + TAP_REACH_PX, at.y + TAP_REACH_PX)
    val group = map.queryRenderedFeatures(near, GROUP_LAYER).firstOrNull() ?: return false
    val center = group.geometry() as? Point ?: return false
    val zoom = source.getClusterExpansionZoom(group).toDouble()
    map.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(center.latitude(), center.longitude()), zoom))
    return true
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
