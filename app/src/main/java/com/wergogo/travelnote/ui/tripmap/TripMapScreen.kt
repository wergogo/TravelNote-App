package com.wergogo.travelnote.ui.tripmap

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.ui.components.AppTopBar
import com.wergogo.travelnote.ui.components.EmptyState
import com.wergogo.travelnote.ui.components.LocalUse24HourClock
import com.wergogo.travelnote.ui.map.MapPin
import com.wergogo.travelnote.ui.map.TravelMap
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import com.wergogo.travelnote.util.dayLabel
import com.wergogo.travelnote.util.displayTime
import com.wergogo.travelnote.util.formatMoney
import com.wergogo.travelnote.util.weekdayLabel

@Composable
fun TripMapScreen(tripId: String, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as TravelNoteApplication
    val vm: TripMapViewModel = viewModel(key = "map/$tripId") {
        TripMapViewModel(app.container.tripRepository, app.container.dayRepository, tripId)
    }
    val trip by vm.trip.collectAsState()
    val stops by vm.stops.collectAsState()
    val isLoading by vm.isLoading.collectAsState()

    TripMapContent(
        tripName = trip?.name.orEmpty(),
        currency = trip?.currency ?: "USD",
        stops = stops,
        isLoading = isLoading,
        onBack = onBack
    )
}

/**
 * The trip's places on a map: numbered pins, day chips to show one day, and the numbered places
 * under the map; tapping one centres the map on it. [map] draws the map (a placeholder in previews).
 */
@Composable
internal fun TripMapContent(
    tripName: String,
    currency: String,
    stops: List<MapStop>,
    isLoading: Boolean,
    onBack: () -> Unit,
    map: @Composable (pins: List<MapPin>, focus: MapPin?, modifier: Modifier) -> Unit = { pins, focus, modifier ->
        TravelMap(pins = pins, focus = focus, modifier = modifier)
    }
) {
    var day by rememberSaveable { mutableStateOf<String?>(null) }   // null: all days
    var focus by remember { mutableStateOf<MapPin?>(null) }
    val shown = stops.filter { day == null || it.dateKey == day }
    val pins = shown.mapIndexed { i, stop -> MapPin(stop.lat, stop.lng, "${i + 1}") }

    Scaffold(
        topBar = { AppTopBar(title = if (tripName.isBlank()) "Map" else "$tripName map", onBack = onBack) }
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).fillMaxSize()) {
            when {
                isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                stops.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    EmptyState("No places yet. Choose a place for a plan or an expense, and it shows up here.")
                }
                else -> {
                    val days = stops.map { it.dateKey }.distinct()
                    if (days.size > 1) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            item { DayChip("All days", day == null) { day = null; focus = null } }
                            items(days) { key -> DayChip(dayLabel(key), day == key) { day = key; focus = null } }
                        }
                    }
                    map(pins, focus, Modifier.fillMaxWidth().weight(1.2f))
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        itemsIndexed(shown, key = { _, stop -> stop.key }) { i, stop ->
                            StopRow(i + 1, stop, currency, showDay = day == null) { focus = pins[i] }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

/** "1  Hotel check-in / Tue 06/16 · 15:00 · Hotel Diamante K", numbered like its pin. */
@Composable
private fun StopRow(number: Int, stop: MapStop, currency: String, showDay: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp)
    ) {
        Box(
            Modifier.size(28.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("$number", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stop.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val detail = listOf(
                if (showDay) "${weekdayLabel(stop.dateKey)} ${dayLabel(stop.dateKey)}" else "",
                displayTime(stop.time, LocalUse24HourClock.current),
                stop.amount?.let { formatMoney(currency, it) } ?: "",
                stop.detail
            ).filter { it.isNotBlank() }.joinToString(" · ")
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private val previewStops = listOf(
    MapStop("event:e1", "2026-06-16", "15:00", "Hotel check-in", "Hotel Diamante K", 21.13, -86.74),
    MapStop("expense:x1", "2026-06-17", "", "Tacos al pastor", "El Fish Fritanga", 21.14, -86.75, amount = 11.0),
    MapStop("event:e2", "2026-06-20", "09:30", "Snorkel, Isla Mujeres", "Playa Norte", 21.26, -86.75),
    MapStop("event:e3", "2026-06-23", "15:00", "Tulum ruins", "Zona Arqueológica", 20.21, -87.43)
)

@Preview(showBackground = true)
@Composable
private fun TripMapPreview() {
    TravelnoteTheme {
        TripMapContent(
            tripName = "Cancún",
            currency = "USD",
            stops = previewStops,
            isLoading = false,
            onBack = {},
            map = { _, _, modifier -> Box(modifier.background(MaterialTheme.colorScheme.tertiaryContainer)) }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TripMapEmptyPreview() {
    TravelnoteTheme {
        TripMapContent(tripName = "Cancún", currency = "USD", stops = emptyList(), isLoading = false, onBack = {})
    }
}
