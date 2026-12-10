package com.wergogo.travelnote.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.data.model.TripVisibility
import com.wergogo.travelnote.ui.components.AppTopBar
import com.wergogo.travelnote.ui.components.BottomNavTab
import com.wergogo.travelnote.ui.components.EmptyState
import com.wergogo.travelnote.ui.components.PrimaryButton
import com.wergogo.travelnote.ui.components.SecondaryButton
import com.wergogo.travelnote.ui.components.TravelNoteBottomNav
import com.wergogo.travelnote.ui.components.TripCard
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import java.time.LocalDate

@Composable
fun HomeScreen(
    onTripClick: (String) -> Unit,
    onCreateTrip: () -> Unit,
    onJoinTrip: () -> Unit,
    onProfileClick: () -> Unit
) {
    val app = LocalContext.current.applicationContext as TravelNoteApplication
    val vm: HomeViewModel = viewModel {
        HomeViewModel(app.container.tripRepository)
    }
    val trips by vm.trips.collectAsState()
    val isLoading by vm.isLoading.collectAsState()
    val loadError by vm.loadError.collectAsState()

    HomeContent(
        trips = trips,
        isLoading = isLoading,
        loadError = loadError,
        onRetry = vm::retry,
        onTripClick = onTripClick,
        onCreateTrip = onCreateTrip,
        onJoinTrip = onJoinTrip,
        onProfileClick = onProfileClick
    )
}

/**
 * The trip list. Planning a trip is the main action, so it's the coral floating button; joining
 * with a friend's code sits in the top bar. [today] is a parameter for previews and tests.
 */
@Composable
internal fun HomeContent(
    trips: List<Trip>,
    isLoading: Boolean,
    loadError: String? = null,
    onRetry: () -> Unit = {},
    onTripClick: (String) -> Unit,
    onCreateTrip: () -> Unit,
    onJoinTrip: () -> Unit,
    onProfileClick: () -> Unit,
    today: LocalDate = LocalDate.now()
) {
    var selectedTab by remember { mutableStateOf(BottomNavTab.TRIPS) }

    Scaffold(
        topBar = {
            AppTopBar(title = "My trips", actions = {
                TextButton(onClick = onJoinTrip) { Text("Join with a code") }
            })
        },
        bottomBar = {
            TravelNoteBottomNav(
                selected = selectedTab,
                onTripsClick = { selectedTab = BottomNavTab.TRIPS },
                onProfileClick = { selectedTab = BottomNavTab.PROFILE; onProfileClick() }
            )
        },
        floatingActionButton = {
            // Material hides an extended button's text from TalkBack, so the icon carries the name.
            ExtendedFloatingActionButton(
                text = { Text("New trip") },
                icon = { Icon(Icons.Default.Add, contentDescription = "New trip") },
                onClick = onCreateTrip,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                loadError != null && trips.isEmpty() -> {
                    EmptyState(
                        message = loadError,
                        modifier = Modifier.align(Alignment.Center),
                        action = { PrimaryButton("Retry", onRetry) }
                    )
                }
                trips.isEmpty() -> {
                    // A new account's first screen: both ways into a trip.
                    EmptyState(
                        message = "Plan a trip, or join one with a code from a friend.",
                        modifier = Modifier.align(Alignment.Center),
                        action = {
                            PrimaryButton("Create a trip", onCreateTrip)
                            SecondaryButton("Join with a code", onJoinTrip)
                        }
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        // Room at the bottom so the last card can scroll above the floating button.
                        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // The list below may be out of date: say so and offer a retry.
                        if (loadError != null) {
                            item { LoadErrorBanner(message = loadError, onRetry = onRetry) }
                        }
                        items(trips) { trip ->
                            TripCard(
                                trip = trip,
                                onClick = { onTripClick(trip.id) },
                                today = today
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadErrorBanner(message: String, onRetry: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f).padding(vertical = 12.dp)
            )
            TextButton(onClick = onRetry) { Text("Retry") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenWithTripsPreview() {
    TravelnoteTheme {
        HomeContent(
            trips = listOf(
                Trip(
                    id = "1",
                    name = "Summer in Paris",
                    destination = "Paris, France",
                    startDate = "2026-07-01",
                    endDate = "2026-07-10",
                    totalBudget = 3000.0,
                    currency = "EUR",
                    visibility = TripVisibility.OPEN,
                    joinCode = "ABC123",
                    coverId = "cover_city",
                    ownerId = "user1",
                    memberIds = listOf("user1", "user2"),
                    createdAt = System.currentTimeMillis()
                ),
                Trip(
                    id = "2",
                    name = "Tokyo Adventure",
                    destination = "Tokyo, Japan",
                    startDate = "2026-08-15",
                    endDate = "2026-08-25",
                    totalBudget = 5000.0,
                    currency = "USD",
                    visibility = TripVisibility.LOCKED,
                    joinCode = "XYZ789",
                    coverId = "cover_mountains",
                    ownerId = "user1",
                    memberIds = listOf("user1", "user2", "user3"),
                    createdAt = System.currentTimeMillis()
                )
            ),
            isLoading = false,
            onTripClick = {},
            onCreateTrip = {},
            onJoinTrip = {},
            onProfileClick = {},
            today = LocalDate.of(2026, 7, 5)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenEmptyPreview() {
    TravelnoteTheme {
        HomeContent(
            trips = emptyList(),
            isLoading = false,
            onTripClick = {},
            onCreateTrip = {},
            onJoinTrip = {},
            onProfileClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenErrorPreview() {
    TravelnoteTheme {
        HomeContent(
            trips = emptyList(),
            isLoading = false,
            loadError = "Couldn't load your trips. Check your connection and try again.",
            onTripClick = {},
            onCreateTrip = {},
            onJoinTrip = {},
            onProfileClick = {}
        )
    }
}
