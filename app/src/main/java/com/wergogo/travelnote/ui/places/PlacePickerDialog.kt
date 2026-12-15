package com.wergogo.travelnote.ui.places

import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.data.model.Place
import com.wergogo.travelnote.ui.map.TravelMap
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import com.wergogo.travelnote.util.LocationHelper
import com.wergogo.travelnote.util.LocationHelper.LOCATION_PERMISSIONS
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.wergogo.travelnote.ui.map.MapTarget

/**
 * Choosing a place for the day [dateKey] of trip [tripId]: a search, the places already saved on
 * the trip, the phone's own position and the places near it. On today's page it finds the
 * position as it opens, asking for location permission first; on other days the search box comes
 * first, and Near me finds the position. Search leans toward the day's places, and works without
 * location. With [onUseTyped] (plans), what was typed can also be used as a name without a pin.
 */
@Composable
fun PlacePickerDialog(
    tripId: String,
    dateKey: String,
    onPick: (Place) -> Unit,
    onDismiss: () -> Unit,
    onUseTyped: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val app = context.applicationContext as TravelNoteApplication
    val vm: PlacePickerViewModel = viewModel(key = "place-picker/$tripId/$dateKey") {
        PlacePickerViewModel(
            app.container.placeSearch,
            dateKey = dateKey,
            loadTrip = { loadTripPlaces(app.container.tripRepository, app.container.dayRepository, tripId) }
        )
    }
    val scope = rememberCoroutineScope()

    // Android 12+ ignores a request for precise location alone, so ask for approximate and precise
    // together; either grant is enough.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            scope.launch { locate(context, vm) }
        } else {
            vm.onPositionUnavailable("Location is off for TravelNote, so places near you can't be shown.")
        }
    }
    val findPosition: () -> Unit = {
        val granted = LOCATION_PERMISSIONS.any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (granted) scope.launch { locate(context, vm) } else permissionLauncher.launch(LOCATION_PERMISSIONS)
    }
    LaunchedEffect(Unit) {
        if (vm.locatesOnOpen) findPosition()
    }

    var onMap by rememberSaveable { mutableStateOf(false) }
    var pickingPosition by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        if (onMap) {
            MapPickContent(
                start = vm.mapStart,
                query = vm.query,
                onQueryChange = vm::onQueryChange,
                suggestions = vm.results,
                chosen = vm.mapChosen,
                canSearch = vm.canSearch,
                onChoose = vm::chooseOnMap,
                onBack = { onMap = false },
                onUse = { lat, lng -> scope.launch { onPick(vm.useSpot(lat, lng)) } }
            )
            return@Dialog
        }
        PlacePickerContent(
            query = vm.query,
            onQueryChange = vm::onQueryChange,
            canSearch = vm.canSearch,
            results = vm.results,
            nearby = vm.nearby,
            nearbyShown = vm.nearbyShown,
            tripPlaces = vm.tripPlaces,
            searchNear = vm.searchNear,
            isLoading = vm.isLoading,
            message = vm.message,
            positionPlace = vm.positionPlace(),
            findingPositionAddress = vm.findingPositionAddress,
            onPickPosition = {
                // Saves the address there, looking it up first if it isn't known yet.
                if (!pickingPosition) {
                    pickingPosition = true
                    scope.launch { vm.pickPosition()?.let(onPick); pickingPosition = false }
                }
            },
            onNearMe = { vm.showNearby(); findPosition() },
            onPick = onPick,
            onUseTyped = onUseTyped,
            onShowOnMap = { vm.chooseOnMap(it); onMap = true },
            onPickOnMap = { vm.clearMapChoice(); onMap = true },
            onDismiss = onDismiss
        )
    }
}

private suspend fun locate(context: Context, vm: PlacePickerViewModel) {
    val here = LocationHelper.getCurrentLocation(context)
    if (here != null) vm.onPosition(here.first, here.second)
    else vm.onPositionUnavailable("Couldn't find your position right now.")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlacePickerContent(
    query: String,
    onQueryChange: (String) -> Unit,
    canSearch: Boolean,
    results: List<Place>,            // search results, while there's text
    nearby: List<Place>,             // places around the phone, once Near you shows
    nearbyShown: Boolean,            // My position and Near you: today's page, or after Near me
    tripPlaces: List<Place> = emptyList(),   // places already saved on the trip, before typing
    searchNear: String? = null,      // where search looks first: "Kiyomizu Dera", "you"
    isLoading: Boolean,
    message: String?,
    positionPlace: Place?,
    onPick: (Place) -> Unit,
    findingPositionAddress: Boolean = false,
    onPickPosition: () -> Unit = { positionPlace?.let(onPick) },
    onNearMe: () -> Unit = {},
    onShowOnMap: (Place) -> Unit = {},   // a search result, to set its exact spot on the map
    onUseTyped: ((String) -> Unit)? = null,
    onPickOnMap: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val typing = query.isNotBlank()
    // Planning ahead, the search box comes first: the cursor waits in it as the picker opens.
    val searchFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (!nearbyShown) searchFocus.requestFocus() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Choose a place") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // A plan can name a place without a pin, so it gets the box even without a place service.
            if (canSearch || onUseTyped != null) {
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        placeholder = { Text(if (canSearch) "Search places or addresses" else "Name the place") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).focusRequester(searchFocus)
                    )
                }
            }
            if (canSearch && searchNear != null) {
                item {
                    Text(
                        "Searching near $searchNear",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                    )
                }
            }
            if (onUseTyped != null && query.isNotBlank()) {
                item {
                    PlaceRow(Icons.Default.EditLocationAlt, "Use “${query.trim()}”", "Without a pin on the map") {
                        onUseTyped(query.trim())
                    }
                }
            }
            if (message != null) {
                item {
                    Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
            if (!typing && nearbyShown && positionPlace != null) {
                item {
                    // The address once it's known; coordinates only without one.
                    val detail = if (findingPositionAddress) "Finding the address…"
                    else listOf(positionPlace.name, positionPlace.address).filter { it.isNotBlank() }.joinToString(", ")
                    PlaceRow(Icons.Default.MyLocation, "My position", detail, onClick = onPickPosition)
                }
            }
            if (!typing && !nearbyShown) {
                item { PlaceRow(Icons.Default.MyLocation, "Near me", "Find your position and places around it", onClick = onNearMe) }
            }
            if (!typing) {
                item { PlaceRow(Icons.Default.Map, "Pick on the map", "Move the map under the pin", onClick = onPickOnMap) }
            }
            if (!typing && tripPlaces.isNotEmpty()) {
                item {
                    Text("On this trip", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                }
                items(tripPlaces) { place ->
                    PlaceRow(Icons.Default.History, place.name, place.address) { onPick(place) }
                }
            }
            if (canSearch && (typing || nearbyShown)) {
                item {
                    Text(
                        if (typing) "Results" else "Near you",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (!typing && isLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 8.dp)) }
                if (!typing && !isLoading && message == null && positionPlace != null && nearby.isEmpty()) {
                    item {
                        Text(
                            "No places found within 500 m",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
                items(if (typing) results else nearby) { place ->
                    val detail = listOf(place.kind, distanceLabel(place.distanceMeters), place.address)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    val showOnMap: (@Composable () -> Unit)? = if (!typing) null else {
                        {
                            IconButton(onClick = { onShowOnMap(place) }) {
                                Icon(Icons.Outlined.Map, contentDescription = "Show ${place.name} on the map")
                            }
                        }
                    }
                    PlaceRow(Icons.Default.Place, place.name, detail, action = showOnMap) { onPick(place) }
                }
            }
            if (canSearch) {
                item { Attribution(Modifier.padding(top = 16.dp)) }
            }
        }
    }
}

@Composable
private fun PlaceRow(
    icon: ImageVector,
    title: String,
    detail: String,
    action: (@Composable () -> Unit)? = null,   // a button at the row's end
    onClick: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).clickable(onClick = onClick).padding(vertical = 10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (detail.isNotBlank()) {
                    Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        action?.invoke()
    }
}

/**
 * Pick on the map: a full-screen map with a pin fixed in the middle, and a search box over it.
 * Choosing a suggestion moves the map there; moving the map puts the pin on the exact spot, and
 * Use this spot takes it. A [chosen] place shows above the button. [map] draws the map (a stand-in
 * in tests, where MapLibre can't run).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MapPickContent(
    start: Pair<Double, Double>?,
    query: String,
    onQueryChange: (String) -> Unit,
    suggestions: List<Place>,
    chosen: Place?,
    canSearch: Boolean,
    onChoose: (Place) -> Unit,
    onBack: () -> Unit,
    onUse: (lat: Double, lng: Double) -> Unit,
    map: @Composable (
        start: Pair<Double, Double>?,
        moveTo: MapTarget?,
        onCenter: (lat: Double, lng: Double) -> Unit,
        modifier: Modifier
    ) -> Unit = { at, moveTo, onCenter, modifier ->
        TravelMap(pins = emptyList(), start = at, moveTo = moveTo, onCenterChange = onCenter, modifier = modifier)
    }
) {
    var center by remember { mutableStateOf(start) }
    var finding by remember { mutableStateOf(false) }
    var moveTo by remember { mutableStateOf<MapTarget?>(null) }
    // Suggestions show once the text is edited here, not for what was typed in the list.
    var suggesting by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pick on the map") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to the list") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding).fillMaxSize()) {
            map(start, moveTo, { lat, lng -> center = lat to lng }, Modifier.fillMaxSize())
            // The pin's tip marks the centre of the map.
            Icon(
                Icons.Default.Place,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.align(Alignment.Center).offset(y = (-22).dp).size(44.dp)
            )
            if (canSearch) {
                Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(12.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { onQueryChange(it); suggesting = true },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        placeholder = { Text("Search for a place") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (suggesting && query.isNotBlank() && suggestions.isNotEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp)) {
                                suggestions.take(MAP_SUGGESTIONS).forEach { place ->
                                    PlaceRow(Icons.Default.Place, place.name, place.address) {
                                        onChoose(place)
                                        moveTo = MapTarget(place.lat, place.lng, serial = (moveTo?.serial ?: 0) + 1)
                                        suggesting = false
                                        keyboard?.hide()
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 24.dp)
            ) {
                if (chosen != null) {
                    Surface(shape = MaterialTheme.shapes.medium, shadowElevation = 4.dp, modifier = Modifier.padding(bottom = 12.dp)) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Text(chosen.name, style = MaterialTheme.typography.titleSmall)
                            if (chosen.address.isNotBlank()) {
                                Text(chosen.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Move the map to set the exact spot", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Button(
                    onClick = { center?.let { finding = true; onUse(it.first, it.second) } },
                    enabled = center != null && !finding
                ) {
                    Text(if (finding) "Finding the address…" else "Use this spot")
                }
            }
        }
    }
}

private const val MAP_SUGGESTIONS = 5

/** The free Geoapify plan asks for a link to Geoapify near its data; OpenStreetMap is the source. */
@Composable
private fun Attribution(modifier: Modifier = Modifier) {
    val link = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
    Text(
        buildAnnotatedString {
            withLink(LinkAnnotation.Url("https://www.openstreetmap.org/copyright", link)) {
                append("© OpenStreetMap contributors")
            }
            append(" · ")
            withLink(LinkAnnotation.Url("https://www.geoapify.com/", link)) { append("Powered by Geoapify") }
        },
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

/** "40 m", "1.2 km". */
internal fun distanceLabel(meters: Double?): String = when {
    meters == null -> ""
    meters < 1000 -> "${meters.roundToInt()} m"
    else -> String.format(java.util.Locale.US, "%.1f km", meters / 1000)
}

@Preview(showBackground = true)
@Composable
private fun PlacePickerPreview() {
    TravelnoteTheme {
        PlacePickerContent(
            query = "",
            onQueryChange = {},
            canSearch = true,
            results = emptyList(),
            nearby = listOf(
                Place("Le Comptoir du Panthéon", "5 Rue Soufflot, Paris", 48.8463, 2.3447, kind = "Restaurant", distanceMeters = 40.0),
                Place("Panthéon", "Place du Panthéon, Paris", 48.8462, 2.3460, kind = "Sights", distanceMeters = 120.0)
            ),
            nearbyShown = true,
            tripPlaces = listOf(
                Place("Hôtel des Grands Hommes", "17 Place du Panthéon, Paris", 48.8467, 2.3445),
                Place("Gare de Lyon", "Place Louis-Armand, Paris", 48.8443, 2.3743)
            ),
            searchNear = "you",
            isLoading = false,
            message = null,
            positionPlace = Place("5 Rue Soufflot", "75005 Paris, France", 48.8462, 2.3464),
            onPick = {},
            onDismiss = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MapPickPreview() {
    TravelnoteTheme {
        MapPickContent(
            start = null,
            query = "fushimi inari",
            onQueryChange = {},
            suggestions = emptyList(),
            chosen = Place("Fushimi Inari Taisha", "Fukakusa, Fushimi-ku, Kyoto", 34.9671, 135.7727),
            canSearch = true,
            onChoose = {},
            onBack = {},
            onUse = { _, _ -> },
            // MapLibre can't draw in previews or screenshot tests.
            map = { _, _, _, modifier -> Box(modifier.background(MaterialTheme.colorScheme.tertiaryContainer)) }
        )
    }
}
