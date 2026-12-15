package com.wergogo.travelnote.ui.tripoverview

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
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
import com.wergogo.travelnote.ui.components.LoadingBar
import com.wergogo.travelnote.ui.components.LocalUse24HourClock
import com.wergogo.travelnote.ui.components.MemberAvatarRow
import com.wergogo.travelnote.ui.components.TripPhasePill
import com.wergogo.travelnote.ui.components.TripUnavailable
import com.wergogo.travelnote.ui.components.icon
import com.wergogo.travelnote.ui.components.iconColor
import com.wergogo.travelnote.ui.components.widestTextWidth
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import com.wergogo.travelnote.ui.theme.Warning
import com.wergogo.travelnote.util.DefaultImages
import com.wergogo.travelnote.util.TripPhase
import com.wergogo.travelnote.util.dayLabel
import com.wergogo.travelnote.util.displayTime
import com.wergogo.travelnote.util.formatMoney
import com.wergogo.travelnote.util.generateDateKeys
import com.wergogo.travelnote.util.headline
import com.wergogo.travelnote.util.tripDateRangeLabel
import com.wergogo.travelnote.util.tripPhase
import com.wergogo.travelnote.util.weekdayLabel
import java.time.LocalDate

@Composable
fun TripOverviewScreen(
    tripId: String,
    onDayClick: (dateKey: String) -> Unit,
    onEditTrip: () -> Unit,
    onMembersClick: () -> Unit,
    onMapClick: () -> Unit,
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
    val plansLoaded by vm.plansLoaded.collectAsState()
    val currentUid = vm.currentUserId
    val today = remember { LocalDate.now() }

    TripOverviewContent(
        trip = trip,
        members = members,
        spent = spent,
        daySummaries = daySummaries,
        isOwner = currentUid == trip?.ownerId,
        today = today,
        tripMissing = tripMissing,
        plansLoaded = plansLoaded,
        onDayClick = onDayClick,
        onEditTrip = onEditTrip,
        onMembersClick = onMembersClick,
        onMapClick = onMapClick,
        onTripGone = onTripGone,
        onBack = onBack
    )
}

/**
 * A trip's page in design A, with its days as an agenda: one row per day with its plans and times,
 * runs of empty days folded into one line, and today highlighted (the page opens at it). The join
 * code lives on the People page. [onMapClick], when set, adds a Map button to the top bar, beside
 * People and Edit. The bar takes the trip's name once the headline scrolls away. Until
 * [plansLoaded], a progress bar stands in for the spending and the days.
 */
@Composable
internal fun TripOverviewContent(
    trip: Trip?,
    members: List<Member>,
    spent: Double,
    daySummaries: Map<String, DaySummary>,
    isOwner: Boolean,
    today: LocalDate,
    tripMissing: Boolean = false,
    plansLoaded: Boolean = true,
    onDayClick: (dateKey: String) -> Unit,
    onEditTrip: () -> Unit,
    onMembersClick: () -> Unit,
    onMapClick: (() -> Unit)? = null,
    onTripGone: () -> Unit = {},
    onBack: () -> Unit
) {
    val listState = rememberLazyListState()
    // The name is the page's headline; once that scrolls away (the page often opens at today),
    // the bar shows it, so the trip is always named.
    val headlineGone by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    Scaffold(
        topBar = {
            AppTopBar(
                title = trip?.name.orEmpty(),
                titleVisible = headlineGone,
                onBack = onBack,
                actions = {
                    if (trip != null) {
                        if (onMapClick != null) {
                            IconButton(onClick = onMapClick) {
                                Icon(Icons.Default.Map, "Map")
                            }
                        }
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
            trip == null -> LoadingBar(Modifier.padding(innerPadding))
            else -> {
                val phase = tripPhase(trip.startDate, trip.endDate, today)
                val todayKey = if (phase is TripPhase.During) today.toString() else null
                val agenda = remember(trip.startDate, trip.endDate, daySummaries, todayKey) {
                    itinerary(
                        generateDateKeys(trip.startDate, trip.endDate),
                        daySummaries.mapValues { it.value.events },
                        todayKey
                    )
                }
                // A trip with no plans yet says how to start, under the spent card.
                val noPlansYet = agenda.none { it is ItineraryItem.Day && it.plans.isNotEmpty() }
                LaunchedEffect(trip.id, todayKey, plansLoaded) {
                    // Open at today once the days are known, with the row before it peeking in.
                    // Above the agenda: the headline, the spent card and, maybe, the hint.
                    if (!plansLoaded) return@LaunchedEffect
                    val todayRow = agenda.indexOfFirst { it is ItineraryItem.Day && it.isToday }
                    val itemsAbove = if (noPlansYet) 3 else 2
                    if (todayRow >= 2) listState.scrollToItem(todayRow + itemsAbove - 1)
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.padding(innerPadding),
                    contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item { TripHeadline(trip, phase) }
                    // Until every day has answered, progress instead of $0.00 and "nothing planned".
                    if (!plansLoaded) {
                        item { LoadingBar(sideMargin = 0.dp) }   // the list has its own margins
                        return@LazyColumn
                    }
                    item { SpentCard(trip = trip, spent = spent, members = members) }
                    if (noPlansYet) {
                        item {
                            Text(
                                "Tap a day to add plans",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                            )
                        }
                    }
                    items(agenda) { entry ->
                        when (entry) {
                            is ItineraryItem.Day -> AgendaDay(entry, onClick = { onDayClick(entry.dateKey) })
                            is ItineraryItem.EmptyRun -> EmptyDays(entry, onClick = { onDayClick(entry.firstDateKey) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TripHeadline(trip: Trip, phase: TripPhase?) {
    Column(Modifier.padding(bottom = 4.dp)) {
        Text(trip.name, style = MaterialTheme.typography.displaySmall)
        val dates = tripDateRangeLabel(trip.startDate, trip.endDate)
        Text(
            text = if (trip.destination.isBlank()) dates else "${trip.destination} · $dates",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (phase != null) TripPhasePill(phase, Modifier.padding(top = 8.dp))
    }
}

// Design A's organic "blob": the trip's cover inside soft, uneven corners.
private val CoverBlob = RoundedCornerShape(
    topStartPercent = 42, topEndPercent = 58, bottomEndPercent = 55, bottomStartPercent = 45
)

/** "Spent €1,140 of €2,400" with a meter, what's left or over, and the members, next to the trip's cover. */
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
                    // Said in words too, not by the orange alone.
                    Text(
                        text = if (overBudget) "${formatMoney(trip.currency, spent - budget)} over"
                        else "${formatMoney(trip.currency, budget - spent)} left",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (overBudget) FontWeight.SemiBold else null,
                        color = if (overBudget) Warning else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (members.isNotEmpty()) {
                    MemberAvatarRow(members = members, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}

private const val PLANS_SHOWN = 4

// From this font size up, a day row has no room for a date column beside its plans.
private const val STACKED_FONT_SCALE = 1.5f

// The widest labels the agenda's columns may show, to size them.
private val WEEKDAYS = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
private val AGENDA_TIMES_24H = listOf("00:00", "12:45", "23:59")
private val AGENDA_TIMES_12H = listOf("10:00 AM", "12:45 PM")

/**
 * A day's row: "TUE 06/16" beside its plans with their times. Today's row is teal, with a label.
 * At 150% font and up, the date goes on top and each plan's time sits above its name, so names
 * keep the row's whole width instead of shrinking to a few letters.
 */
@Composable
private fun AgendaDay(day: ItineraryItem.Day, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val content = if (day.isToday) colors.onPrimary else colors.onSurface
    // On today's teal row, even the quieter text stays full white to be read.
    val muted = if (day.isToday) colors.onPrimary else colors.onSurfaceVariant
    val dateColor = if (day.isToday) content else colors.primary
    val weekdayStyle = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp)
    val dateStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black)
    val stacked = LocalDensity.current.fontScale >= STACKED_FONT_SCALE
    Surface(
        onClick = onClick,
        color = if (day.isToday) colors.primary else colors.surface,
        contentColor = content,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (stacked) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            weekdayLabel(day.dateKey).uppercase(),
                            style = weekdayStyle,
                            color = muted,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.alignByBaseline()
                        )
                        Text(
                            dayLabel(day.dateKey),
                            style = dateStyle,
                            color = dateColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                    if (day.isToday) TodayLabel()
                }
                DayPlans(day, content, muted, stacked = true)
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // As wide as the widest weekday and date in the phone's font size, so every row
                // lines up and large text never wraps "06/20".
                val dateWidth = maxOf(widestTextWidth(WEEKDAYS, weekdayStyle), widestTextWidth(listOf("00/00"), dateStyle))
                Column(Modifier.width(dateWidth)) {
                    Text(
                        weekdayLabel(day.dateKey).uppercase(),
                        style = weekdayStyle,
                        color = muted,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(dayLabel(day.dateKey), style = dateStyle, color = dateColor, maxLines = 1, softWrap = false)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (day.isToday) TodayLabel()
                    DayPlans(day, content, muted, stacked = false)
                }
            }
        }
    }
}

@Composable
private fun TodayLabel() {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.onPrimary, contentColor = colors.primary, shape = CircleShape) {
        Text("Today", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp))
    }
}

/**
 * A day's first plans with their times and icons, then "+2 more". Side by side, the times share
 * a column; [stacked], each time and icon sit above the plan's name, which may take two lines.
 */
@Composable
private fun DayPlans(day: ItineraryItem.Day, content: Color, muted: Color, stacked: Boolean) {
    if (day.plans.isEmpty()) {
        Text("Nothing planned yet", style = MaterialTheme.typography.bodyMedium, color = muted)
    }
    val use24Hour = LocalUse24HourClock.current
    val timeStyle = MaterialTheme.typography.bodySmall
    // As wide as "12:45 PM" in the phone's font size: measured, because large text grows faster
    // than a fixed width would, and AM or PM was cut off.
    val timeWidth = if (stacked) null else widestTextWidth(if (use24Hour) AGENDA_TIMES_24H else AGENDA_TIMES_12H, timeStyle)
    day.plans.take(PLANS_SHOWN).forEach { plan ->
        val time = displayTime(plan.time, use24Hour)
        val iconTint = if (day.isToday) content else plan.type.iconColor
        if (timeWidth == null) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(time, style = timeStyle, color = muted, maxLines = 1, softWrap = false)
                    Icon(plan.type.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
                }
                Text(plan.headline(), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(time, style = timeStyle, color = muted, maxLines = 1, softWrap = false, modifier = Modifier.width(timeWidth))
                Icon(plan.type.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
                Text(plan.headline(), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    if (day.plans.size > PLANS_SHOWN) {
        Text("+${day.plans.size - PLANS_SHOWN} more", style = MaterialTheme.typography.bodySmall, color = muted)
    }
}

/**
 * "06/17 – 06/19 · 3 days, nothing planned", in a dashed outline; opens the first of those days.
 * The chevron says it can be tapped.
 */
@Composable
private fun EmptyDays(run: ItineraryItem.EmptyRun, onClick: () -> Unit) {
    val outline = MaterialTheme.colorScheme.outline
    val text = if (run.days == 1) {
        "${dayLabel(run.firstDateKey)} · nothing planned"
    } else {
        "${dayLabel(run.firstDateKey)} – ${dayLabel(run.lastDateKey)} · ${run.days} days, nothing planned"
    }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .drawBehind {
                drawRoundRect(
                    color = outline,
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
                    )
                )
            }
            .padding(start = 14.dp, top = 12.dp, end = 8.dp, bottom = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val previewMembers = listOf(
    Member(userId = "user1", nickname = "Alice", avatarId = "avatar_01", role = "owner"),
    Member(userId = "user2", nickname = "Bob", avatarId = "avatar_03", role = "member"),
    Member(userId = "user3", nickname = "Charlie", avatarId = "avatar_05", role = "member")
)

private val cancun = Trip(
    id = "trip1",
    name = "Cancún",
    destination = "Cancún, Mexico",
    startDate = "2026-06-16",
    endDate = "2026-06-27",
    totalBudget = 2500.0,
    currency = "USD",
    visibility = TripVisibility.OPEN,
    joinCode = "CUN123",
    coverId = "cover_beach",
    ownerId = "user1",
    memberIds = listOf("user1", "user2", "user3")
)

private val cancunPlans = mapOf(
    "2026-06-16" to DaySummary(events = listOf(Event(id = "e1", time = "15:00", title = "Hotel check-in"))),
    "2026-06-20" to DaySummary(
        events = listOf(
            Event(id = "e2", time = "09:30", title = "Snorkel, Isla Mujeres"),
            Event(id = "e3", time = "19:00", title = "Dinner downtown")
        )
    ),
    "2026-06-23" to DaySummary(
        events = listOf(
            Event(id = "e4", type = EventType.BUS, time = "11:00", departFrom = "Cancún", arriveAt = "Tulum"),
            Event(id = "e5", time = "15:00", title = "Tulum ruins")
        )
    )
)

@Preview(showBackground = true)
@Composable
private fun TripOverviewPreview() {
    TravelnoteTheme {
        TripOverviewContent(
            trip = cancun,
            members = previewMembers,
            spent = 885.0,
            daySummaries = cancunPlans,
            isOwner = true,
            today = LocalDate.of(2026, 6, 20),
            onDayClick = {},
            onEditTrip = {},
            onMembersClick = {},
            onMapClick = {},
            onBack = {}
        )
    }
}

/** The largest font on a small phone: times keep their AM and PM, and dates stay on one line. */
@Preview(showBackground = true, widthDp = 360, heightDp = 640, fontScale = 2f)
@Composable
private fun TripOverviewLargeFontPreview() {
    TravelnoteTheme {
        TripOverviewContent(
            trip = cancun,
            members = previewMembers,
            spent = 885.0,
            daySummaries = cancunPlans,
            isOwner = true,
            today = LocalDate.of(2026, 6, 20),
            onDayClick = {},
            onEditTrip = {},
            onMembersClick = {},
            onMapClick = {},
            onBack = {}
        )
    }
}

/** Before the trip's days answer: the name, then progress instead of $0.00 and empty days. */
@Preview(showBackground = true)
@Composable
private fun TripOverviewLoadingPreview() {
    TravelnoteTheme {
        TripOverviewContent(
            trip = cancun,
            members = previewMembers,
            spent = 0.0,
            daySummaries = emptyMap(),
            isOwner = true,
            today = LocalDate.of(2026, 6, 20),
            plansLoaded = false,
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
private fun TripOverviewUpcomingPreview() {
    TravelnoteTheme {
        TripOverviewContent(
            trip = cancun,
            members = previewMembers,
            spent = 0.0,
            daySummaries = emptyMap(),
            isOwner = false,
            today = LocalDate.of(2026, 6, 9),
            onDayClick = {},
            onEditTrip = {},
            onMembersClick = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TripOverviewOverBudgetPreview() {
    TravelnoteTheme {
        TripOverviewContent(
            trip = cancun.copy(name = "Tokyo Adventure", destination = "", startDate = "2026-08-15", endDate = "2026-08-17", totalBudget = 5000.0),
            members = previewMembers.take(2),
            spent = 5200.0,
            daySummaries = emptyMap(),
            isOwner = false,
            today = LocalDate.of(2026, 9, 1),
            onDayClick = {},
            onEditTrip = {},
            onMembersClick = {},
            onBack = {}
        )
    }
}
