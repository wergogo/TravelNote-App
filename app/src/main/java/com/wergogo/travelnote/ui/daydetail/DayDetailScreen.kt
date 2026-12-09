package com.wergogo.travelnote.ui.daydetail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.data.model.Expense
import com.wergogo.travelnote.data.model.ExpenseCategory
import com.wergogo.travelnote.data.model.Note
import com.wergogo.travelnote.ui.components.AppTopBar
import com.wergogo.travelnote.ui.components.AuthorTag
import com.wergogo.travelnote.ui.components.EmptyState
import com.wergogo.travelnote.ui.components.TripUnavailable
import com.wergogo.travelnote.ui.components.color
import com.wergogo.travelnote.ui.components.icon
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import com.wergogo.travelnote.util.dayLabel
import com.wergogo.travelnote.util.detail
import com.wergogo.travelnote.util.formatMoney
import com.wergogo.travelnote.util.generateDateKeys
import com.wergogo.travelnote.util.headline
import com.wergogo.travelnote.util.weekdayLabel
import kotlinx.coroutines.launch

@Composable
fun DayDetailScreen(
    tripId: String,
    dateKey: String,
    onAddEvent: () -> Unit,
    onEditEvent: (eventId: String) -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (expenseId: String) -> Unit,
    onAddNote: () -> Unit,
    onOpenDay: (dateKey: String) -> Unit,
    onTripGone: () -> Unit,
    onBack: () -> Unit
) {
    val app = LocalContext.current.applicationContext as TravelNoteApplication
    val vm: DayDetailViewModel = viewModel(key = "$tripId/$dateKey") {
        DayDetailViewModel(app.container.tripRepository, app.container.dayRepository, tripId, dateKey)
    }
    val trip by vm.trip.collectAsState()
    val events by vm.events.collectAsState()
    val expenses by vm.expenses.collectAsState()
    val notes by vm.notes.collectAsState()
    val tripMissing by vm.tripMissing.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    DayDetailContent(
        dateKey = dateKey,
        currency = trip?.currency ?: "USD",
        events = events,
        expenses = expenses,
        notes = notes,
        onAddEvent = onAddEvent,
        onEditEvent = onEditEvent,
        onAddExpense = onAddExpense,
        onEditExpense = onEditExpense,
        onAddNote = onAddNote,
        onDeleteEvent = { id -> coroutineScope.launch { vm.deleteEvent(id) } },
        onDeleteExpense = { id -> coroutineScope.launch { vm.deleteExpense(id) } },
        onDeleteNote = { id -> coroutineScope.launch { vm.deleteNote(id) } },
        tripDays = trip?.let { generateDateKeys(it.startDate, it.endDate) } ?: emptyList(),
        onOpenDay = onOpenDay,
        tripMissing = tripMissing,
        onTripGone = onTripGone,
        onBack = onBack
    )
}

/**
 * One day in design C: date chips to hop between days, the day's plans as a timeline, then
 * "Spent today" (every expense but stays), "Stay" (accommodation) and notes. Design A's floating
 * dock adds things: the coral button adds a plan, the icons beside it an expense or a note.
 */
@Composable
internal fun DayDetailContent(
    dateKey: String,
    currency: String,
    events: List<Event>,
    expenses: List<Expense>,
    notes: List<Note>,
    onAddEvent: () -> Unit,
    onEditEvent: (eventId: String) -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (expenseId: String) -> Unit,
    onAddNote: () -> Unit,
    onDeleteEvent: (String) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    tripDays: List<String> = emptyList(),
    onOpenDay: (String) -> Unit = {},
    tripMissing: Boolean = false,
    onTripGone: () -> Unit = {},
    onBack: () -> Unit
) {
    // Delete confirmation state
    var deleteEventId by remember { mutableStateOf<String?>(null) }
    var deleteExpenseId by remember { mutableStateOf<String?>(null) }
    var deleteNoteId by remember { mutableStateOf<String?>(null) }

    deleteEventId?.let { id ->
        ConfirmDelete("Delete Event", "Are you sure you want to delete this event?",
            onConfirm = { deleteEventId = null; onDeleteEvent(id) }, onDismiss = { deleteEventId = null })
    }
    deleteExpenseId?.let { id ->
        ConfirmDelete("Delete Expense", "Are you sure you want to delete this expense?",
            onConfirm = { deleteExpenseId = null; onDeleteExpense(id) }, onDismiss = { deleteExpenseId = null })
    }
    deleteNoteId?.let { id ->
        ConfirmDelete("Delete Note", "Are you sure you want to delete this note?",
            onConfirm = { deleteNoteId = null; onDeleteNote(id) }, onDismiss = { deleteNoteId = null })
    }

    val weekday = weekdayLabel(dateKey)
    Scaffold(
        topBar = {
            AppTopBar(
                title = if (weekday.isBlank()) dayLabel(dateKey) else "${dayLabel(dateKey)} · $weekday",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (!tripMissing) DayDock(onAddPlan = onAddEvent, onAddExpense = onAddExpense, onAddNote = onAddNote)
        },
        floatingActionButtonPosition = FabPosition.Center
    ) { innerPadding ->
        if (tripMissing) {
            TripUnavailable(
                onBackToTrips = onTripGone,
                modifier = Modifier.fillMaxSize().padding(innerPadding)
            )
            return@Scaffold
        }
        Column(Modifier.padding(innerPadding)) {
            if (tripDays.size > 1) DayChips(days = tripDays, selected = dateKey, onOpenDay = onOpenDay)

            val spending = expenses.filter { it.category != ExpenseCategory.ACCOMMODATION }
            val stays = expenses.filter { it.category == ExpenseCategory.ACCOMMODATION }
            if (events.isEmpty() && expenses.isEmpty() && notes.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    EmptyState("Nothing planned yet. Use the buttons below to add a plan, an expense or a note.")
                }
                return@Column
            }
            LazyColumn(
                // Room at the bottom so the last entry can scroll above the dock.
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (events.isNotEmpty()) {
                    item {
                        Column {
                            events.forEachIndexed { index, event ->
                                TimelineStop(
                                    event = event,
                                    currency = currency,
                                    isLast = index == events.lastIndex,
                                    onClick = { onEditEvent(event.id) },
                                    onDelete = { deleteEventId = event.id }
                                )
                            }
                        }
                    }
                }
                if (spending.isNotEmpty()) {
                    item {
                        SectionBox(title = "Spent today") {
                            spending.forEach { expense ->
                                ExpenseLine(expense, currency,
                                    onClick = { onEditExpense(expense.id) },
                                    onDelete = { deleteExpenseId = expense.id })
                            }
                            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            Row(Modifier.fillMaxWidth()) {
                                Text("Total", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(
                                    formatMoney(currency, spending.sumOf { it.amount }),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.width(48.dp))   // lines up with the amounts above the delete buttons
                            }
                        }
                    }
                }
                if (stays.isNotEmpty()) {
                    item {
                        SectionBox(title = "Stay") {
                            stays.forEach { expense ->
                                ExpenseLine(expense, currency,
                                    onClick = { onEditExpense(expense.id) },
                                    onDelete = { deleteExpenseId = expense.id })
                            }
                        }
                    }
                }
                if (notes.isNotEmpty()) {
                    item {
                        SectionBox(title = "Notes") {
                            notes.forEachIndexed { index, note ->
                                if (index > 0) {
                                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                Row(verticalAlignment = Alignment.Top) {
                                    Column(Modifier.weight(1f)) {
                                        Text(note.text, style = MaterialTheme.typography.bodyMedium)
                                        AuthorTag(note.authorAvatarId, note.authorNickname, note.createdAt)
                                    }
                                    IconButton(onClick = { deleteNoteId = note.id }) {
                                        Icon(Icons.Default.Delete, "Delete note", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmDelete(title: String, text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Delete") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** The trip's days as chips, so you can hop to another day without going back. */
@Composable
private fun DayChips(days: List<String>, selected: String, onOpenDay: (String) -> Unit) {
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (days.indexOf(selected) - 1).coerceAtLeast(0)
    )
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        items(days) { day ->
            FilterChip(
                selected = day == selected,
                onClick = { if (day != selected) onOpenDay(day) },
                label = { Text(dayLabel(day)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    }
}

/** One plan on the timeline: its time on the rail, a dot in its category colour, and its card. */
@Composable
private fun TimelineStop(event: Event, currency: String, isLast: Boolean, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Text(
            event.time,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(48.dp).padding(top = 16.dp)
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(32.dp).fillMaxHeight()
        ) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(event.type.color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(event.type.icon, contentDescription = event.type.name, tint = event.type.color, modifier = Modifier.size(18.dp))
            }
            if (!isLast) {
                Box(Modifier.width(2.dp).weight(1f).background(MaterialTheme.colorScheme.outlineVariant))
            }
        }
        Spacer(Modifier.width(10.dp))
        Surface(
            onClick = onClick,
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.weight(1f).padding(bottom = 10.dp)
        ) {
            Row(Modifier.padding(start = 14.dp, top = 10.dp, bottom = 8.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(event.headline(), style = MaterialTheme.typography.titleSmall)
                    val line = listOf(event.detail(), if (event.cost > 0) formatMoney(currency, event.cost) else "")
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    if (line.isNotBlank()) {
                        Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    AuthorTag(event.authorAvatarId, event.authorNickname, event.createdAt)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, "Delete event", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** A sand box with a title, for Spent today, Stay and Notes. */
@Composable
private fun SectionBox(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.large
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, top = 14.dp, end = 4.dp, bottom = 14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

/** An expense in a box: its category icon, what it was and who paid, and the amount. Tap to edit. */
@Composable
private fun ExpenseLine(expense: Expense, currency: String, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Icon(
            expense.category.icon,
            contentDescription = expense.category.displayName(),
            tint = expense.category.color,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                expense.description.ifBlank { expense.category.displayName() },
                style = MaterialTheme.typography.bodyMedium
            )
            AuthorTag(expense.authorAvatarId, expense.authorNickname, expense.createdAt)
        }
        Text(
            formatMoney(currency, expense.amount),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, "Delete expense", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Design A's floating dock: add an expense or a note, and the coral button adds a plan. */
@Composable
private fun DayDock(onAddPlan: () -> Unit, onAddExpense: () -> Unit, onAddNote: () -> Unit) {
    HorizontalFloatingToolbar(
        expanded = true,
        floatingActionButton = {
            FloatingToolbarDefaults.VibrantFloatingActionButton(
                onClick = onAddPlan,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add a plan")
            }
        }
    ) {
        IconButton(onClick = onAddExpense) { Icon(Icons.Default.AttachMoney, contentDescription = "Add an expense") }
        IconButton(onClick = onAddNote) { Icon(Icons.Default.EditNote, contentDescription = "Add a note") }
    }
}

private val previewDays = listOf("2026-07-28", "2026-07-29", "2026-07-30", "2026-07-31", "2026-08-01")

@Preview(showBackground = true)
@Composable
private fun DayDetailScreenPreview() {
    TravelnoteTheme {
        DayDetailContent(
            dateKey = "2026-07-29",
            currency = "EUR",
            events = listOf(
                Event(id = "e1", type = EventType.TRAIN, time = "08:10", cost = 54.0,
                    departFrom = "Paris", arriveAt = "Lyon Part-Dieu", carrier = "TGV 6611", arrivalTime = "10:06",
                    authorNickname = "Alice", authorAvatarId = "avatar_01"),
                Event(id = "e2", type = EventType.ACTIVITY, time = "11:30", title = "Vieux Lyon walking tour",
                    locationName = "Meet at Saint-Jean", authorNickname = "Bob", authorAvatarId = "avatar_03"),
                Event(id = "e3", type = EventType.ACTIVITY, time = "15:00", title = "Basilique de Fourvière",
                    locationName = "Fourvière hill", authorNickname = "Bob", authorAvatarId = "avatar_03"),
                Event(id = "e4", type = EventType.TRAIN, time = "19:40", cost = 48.0,
                    departFrom = "Lyon", arriveAt = "Paris Gare de Lyon", carrier = "TGV 6630",
                    authorNickname = "Alice", authorAvatarId = "avatar_01")
            ),
            expenses = listOf(
                Expense(id = "x1", category = ExpenseCategory.FOOD, amount = 38.0, description = "Lunch at Les Halles",
                    authorNickname = "Alice", authorAvatarId = "avatar_01"),
                Expense(id = "x2", category = ExpenseCategory.TRANSPORT, amount = 6.0, description = "Funicular",
                    authorNickname = "Bob", authorAvatarId = "avatar_03"),
                Expense(id = "x3", category = ExpenseCategory.SHOPPING, amount = 9.0, description = "Postcards",
                    authorNickname = "Bob", authorAvatarId = "avatar_03"),
                Expense(id = "x4", category = ExpenseCategory.ACCOMMODATION, amount = 120.0, description = "Hôtel du Marais",
                    authorNickname = "Alice", authorAvatarId = "avatar_01")
            ),
            notes = listOf(
                Note(id = "n1", text = "Bring the museum pass.", authorNickname = "Alice", authorAvatarId = "avatar_01")
            ),
            onAddEvent = {},
            onEditEvent = {},
            onAddExpense = {},
            onEditExpense = {},
            onAddNote = {},
            onDeleteEvent = {},
            onDeleteExpense = {},
            onDeleteNote = {},
            tripDays = previewDays,
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DayDetailScreenEmptyPreview() {
    TravelnoteTheme {
        DayDetailContent(
            dateKey = "2026-07-31",
            currency = "EUR",
            events = emptyList(),
            expenses = emptyList(),
            notes = emptyList(),
            onAddEvent = {},
            onEditEvent = {},
            onAddExpense = {},
            onEditExpense = {},
            onAddNote = {},
            onDeleteEvent = {},
            onDeleteExpense = {},
            onDeleteNote = {},
            tripDays = previewDays,
            onBack = {}
        )
    }
}
