package com.wergogo.travelnote.ui.tripoverview

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.data.model.Member
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.data.model.TripVisibility
import com.wergogo.travelnote.ui.components.AppTopBar
import com.wergogo.travelnote.ui.components.EmptyState
import com.wergogo.travelnote.ui.components.MemberAvatarRow
import com.wergogo.travelnote.ui.components.TripUnavailable
import com.wergogo.travelnote.ui.components.color
import com.wergogo.travelnote.ui.components.icon
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import com.wergogo.travelnote.ui.theme.Warning
import com.wergogo.travelnote.util.DefaultImages
import com.wergogo.travelnote.util.dayLabel
import com.wergogo.travelnote.util.formatMoney
import com.wergogo.travelnote.util.generateDateKeys
import com.wergogo.travelnote.util.headline
import com.wergogo.travelnote.util.tripDateRangeLabel
import com.wergogo.travelnote.util.weekdayLabel

@Composable
fun TripOverviewScreen(
    tripId: String,
    onDayClick: (dateKey: String) -> Unit,
    onEditTrip: () -> Unit,
    onMembersClick: () -> Unit,
    onTripGone: () -> Unit,
    onBack: () -> Unit
) {
    val app = LocalContext.current.applicationContext as TravelNoteApplication
    val vm: TripOverviewViewModel = viewModel(key = tripId) {
        TripOverviewViewModel(app.container.authRepository, app.container.tripRepository, app.container.dayRepository, tripId)
    }
    val trip by vm.trip.collectAsState()
    val members by vm.members.collectAsState()
    val spent by vm.spent.collectAsState()
    val daySummaries by vm.daySummaries.collectAsState()
    val tripMissing by vm.tripMissing.collectAsState()
    val currentUid = vm.currentUserId

    TripOverviewContent(
        trip = trip,
        members = members,
        spent = spent,
        daySummaries = daySummaries,
        isOwner = currentUid == trip?.ownerId,
        tripMissing = tripMissing,
        onDayClick = onDayClick,
        onEditTrip = onEditTrip,
        onMembersClick = onMembersClick,
        onTripGone = onTripGone,
        onBack = onBack
    )
}

/**
 * A trip's page in design A: the trip's name as a headline, a spent card with the cover, and a
 * two-column grid of days showing each day's first plan. The join code lives on the People page.
 * [onMapClick], when set, adds a Map button under the days.
 */
@Composable
internal fun TripOverviewContent(
    trip: Trip?,
    members: List<Member>,
    spent: Double,
    daySummaries: Map<String, DaySummary>,
    isOwner: Boolean,
    tripMissing: Boolean = false,
    onDayClick: (dateKey: String) -> Unit,
    onEditTrip: () -> Unit,
    onMembersClick: () -> Unit,
    onMapClick: (() -> Unit)? = null,
    onTripGone: () -> Unit = {},
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            // The trip's name is the page headline, so the bar keeps only its actions.
            AppTopBar(
                title = "",
                onBack = onBack,
                actions = {
                    if (trip != null) {
                        if (isOwner) {
                            IconButton(onClick = onEditTrip) {
                                Icon(Icons.Default.Edit, "Edit trip")
                            }
                        }
                        IconButton(onClick = onMembersClick) {
                            Icon(Icons.Default.Group, "Members")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        when {
            tripMissing -> TripUnavailable(
                onBackToTrips = onTripGone,
                modifier = Modifier.padding(innerPadding).fillMaxSize()
            )
            trip == null -> EmptyState(
                message = "Loading trip...",
                modifier = Modifier.padding(innerPadding).fillMaxSize()
            )
            else -> LazyColumn(
                modifier = Modifier.padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { TripHeadline(trip) }
                item { SpentCard(trip = trip, spent = spent, members = members) }
                items(generateDateKeys(trip.startDate, trip.endDate).chunked(2)) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { dateKey ->
                            DayTile(
                                dateKey = dateKey,
                                firstPlan = daySummaries[dateKey]?.events?.firstOrNull(),
                                onClick = { onDayClick(dateKey) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                if (onMapClick != null) {
                    item {
                        Button(onClick = onMapClick) {
                            Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Map")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TripHeadline(trip: Trip) {
    Column(Modifier.padding(bottom = 4.dp)) {
        Text(trip.name, style = MaterialTheme.typography.displaySmall)
        val dates = tripDateRangeLabel(trip.startDate, trip.endDate)
        Text(
            text = if (trip.destination.isBlank()) dates else "${trip.destination} · $dates",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// Design A's organic "blob": the trip's cover inside soft, uneven corners.
private val CoverBlob = RoundedCornerShape(
    topStartPercent = 42, topEndPercent = 58, bottomEndPercent = 55, bottomStartPercent = 45
)

/** "Spent €1,140 of €2,400" with a meter and the members, next to the trip's cover. */
@Composable
private fun SpentCard(trip: Trip, spent: Double, members: List<Member>) {
    val budget = trip.totalBudget
    val overBudget = budget > 0 && spent > budget
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.large) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(DefaultImages.cover(trip.coverId)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(84.dp).clip(CoverBlob)
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "Spent",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row {
                    Text(
                        text = formatMoney(trip.currency, spent),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (overBudget) Warning else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.alignByBaseline()
                    )
                    if (budget > 0) {
                        Text(
                            text = " of ${formatMoney(trip.currency, budget)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                }
                if (budget > 0) {
                    val fraction = (spent / budget).coerceIn(0.0, 1.0).toFloat()
                    Box(
                        Modifier
                            .padding(top = 6.dp)
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .clip(RoundedCornerShape(50))
                                .background(if (overBudget) Warning else MaterialTheme.colorScheme.primary)
                        )
                    }
                }
                if (members.isNotEmpty()) {
                    MemberAvatarRow(members = members, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}

/** One day in the grid: "TUE", a big "07/28", and its first plan, or "Nothing yet". */
@Composable
private fun DayTile(dateKey: String, firstPlan: Event?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                weekdayLabel(dateKey).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                dayLabel(dateKey),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            if (firstPlan == null) {
                Text(
                    "Nothing yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        firstPlan.type.icon,
                        contentDescription = null,
                        tint = firstPlan.type.color,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        firstPlan.headline(),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private val previewMembers = listOf(
    Member(userId = "user1", nickname = "Alice", avatarId = "avatar_01", role = "owner"),
    Member(userId = "user2", nickname = "Bob", avatarId = "avatar_03", role = "member"),
    Member(userId = "user3", nickname = "Charlie", avatarId = "avatar_05", role = "member")
)

@Preview(showBackground = true)
@Composable
private fun TripOverviewPreview() {
    TravelnoteTheme {
        TripOverviewContent(
            trip = Trip(
                id = "trip1",
                name = "Summer in Paris",
                destination = "Paris, France",
                startDate = "2026-07-28",
                endDate = "2026-07-31",
                totalBudget = 2400.0,
                currency = "EUR",
                visibility = TripVisibility.OPEN,
                joinCode = "PAR123",
                coverId = "cover_city",
                ownerId = "user1",
                memberIds = listOf("user1", "user2", "user3")
            ),
            members = previewMembers,
            spent = 1140.0,
            daySummaries = mapOf(
                "2026-07-28" to DaySummary(
                    events = listOf(Event(id = "e1", type = EventType.FLIGHT, time = "08:00", departFrom = "JFK", arriveAt = "CDG"))
                ),
                "2026-07-29" to DaySummary(
                    events = listOf(Event(id = "e2", type = EventType.TRAIN, time = "08:10", departFrom = "Paris", arriveAt = "Lyon"))
                ),
                "2026-07-30" to DaySummary(
                    events = listOf(Event(id = "e3", type = EventType.ACTIVITY, time = "10:00", title = "Louvre"))
                )
            ),
            isOwner = true,
            onDayClick = {},
            onEditTrip = {},
            onMembersClick = {},
            onMapClick = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TripOverviewOverBudgetPreview() {
    TravelnoteTheme {
        TripOverviewContent(
            trip = Trip(
                id = "trip2",
                name = "Tokyo Adventure",
                destination = "",
                startDate = "2026-08-15",
                endDate = "2026-08-17",
                totalBudget = 5000.0,
                currency = "USD",
                visibility = TripVisibility.LOCKED,
                joinCode = "TKY456",
                coverId = "cover_mountains",
                ownerId = "other_user",
                memberIds = listOf("other_user", "user1")
            ),
            members = previewMembers.take(2),
            spent = 5200.0,
            daySummaries = emptyMap(),
            isOwner = false,
            onDayClick = {},
            onEditTrip = {},
            onMembersClick = {},
            onBack = {}
        )
    }
}
