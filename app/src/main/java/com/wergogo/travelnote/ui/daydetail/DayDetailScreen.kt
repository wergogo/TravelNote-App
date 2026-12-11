package com.wergogo.travelnote.ui.daydetail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import com.wergogo.travelnote.ui.components.LoadingBar
import com.wergogo.travelnote.ui.components.LocalUse24HourClock
import com.wergogo.travelnote.ui.components.TripUnavailable
import com.wergogo.travelnote.ui.components.color
import com.wergogo.travelnote.ui.components.icon
import com.wergogo.travelnote.ui.components.iconColor
import com.wergogo.travelnote.ui.components.label
import com.wergogo.travelnote.ui.components.widestTextWidth
import com.wergogo.travelnote.ui.theme.SelectedContainer
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import com.wergogo.travelnote.util.dayLabel
import com.wergogo.travelnote.util.detail
import com.wergogo.travelnote.util.displayTime
import com.wergogo.travelnote.util.displayTimeParts
import com.wergogo.travelnote.util.formatMoney
import com.wergogo.travelnote.util.generateDateKeys
import com.wergogo.travelnote.util.headline
import com.wergogo.travelnote.util.weekdayLabel

@Composable
fun DayDetailScreen(
    tripId: String,
    dateKey: String,
    onAddEvent: () -> Unit,
    onEditEvent: (eventId: String) -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (expenseId: String) -> Unit,
    onAddNote: () -> Unit,
    onEditNote: (noteId: String) -> Unit,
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
    val deleteMessage by vm.deleteMessage.collectAsState()
    val loaded by vm.loaded.collectAsState()

    DayDetailContent(
        dateKey = dateKey,
        currency = trip?.currency ?: "USD",
        events = events,
        expenses = expenses,
        notes = notes,
        loading = !loaded,
        onAddEvent = onAddEvent,
        onEditEvent = onEditEvent,
        onAddExpense = onAddExpense,
        onEditExpense = onEditExpense,
        onAddNote = onAddNote,
        onEditNote = onEditNote,
        onDeleteEntries = vm::deleteEntries,
        deleteMessage = deleteMessage,
        onDeleteMessageShown = vm::clearDeleteMessage,
        tripDays = trip?.let { generateDateKeys(it.startDate, it.endDate) } ?: emptyList(),
        onOpenDay = onOpenDay,
        tripMissing = tripMissing,
        onTripGone = onTripGone,
        onBack = onBack
    )
}

/**
 * One day in design C: date chips to hop between days, the day's plans as a timeline, then
 * "Spent today" (every expense but stays), "Stay" (accommodation) and notes, each a white card.
 * Design A's floating dock adds things. Select (top right) or a long press on an entry starts
 * selecting, to delete several entries at once. [startSelected] opens in that mode (previews).
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    onDeleteEntries: (List<String>) -> Unit,
    onEditNote: (noteId: String) -> Unit = {},
    loading: Boolean = false,
    deleteMessage: String? = null,
    onDeleteMessageShown: () -> Unit = {},
    tripDays: List<String> = emptyList(),
    onOpenDay: (String) -> Unit = {},
    tripMissing: Boolean = false,
    onTripGone: () -> Unit = {},
    startSelected: List<String>? = null,
    onBack: () -> Unit
) {
    var selecting by rememberSaveable { mutableStateOf(startSelected != null) }
    val selection = rememberSaveable(
        saver = listSaver(save = { it.toList() }, restore = { it.toMutableStateList() })
    ) { (startSelected ?: emptyList()).toMutableStateList() }
    var confirming by remember { mutableStateOf(false) }

    // Entries deleted by another member drop out of the selection.
    val existing = events.map { EntryKeys.event(it.id) } + expenses.map { EntryKeys.expense(it.id) } +
        notes.map { EntryKeys.note(it.id) }
    val selected = selection.filter { it in existing }

    fun stopSelecting() {
        selecting = false
        selection.clear()
    }
    fun toggle(key: String) {
        if (key in selection) selection.remove(key) else selection.add(key)
    }
    // A tap edits an entry, or ticks it while selecting; a long press starts selecting with it ticked.
    fun tap(key: String, open: () -> Unit) = if (selecting) toggle(key) else open()
    fun longPress(key: String) {
        selecting = true
        if (key !in selection) selection.add(key)
    }
    BackHandler(enabled = selecting) { stopSelecting() }

    if (confirming) {
        ConfirmDelete(
            title = if (selected.size == 1) "Delete 1 entry?" else "Delete ${selected.size} entries?",
            text = "This can't be undone.",
            onConfirm = {
                confirming = false
                onDeleteEntries(selected)
                stopSelecting()
            },
            onDismiss = { confirming = false }
        )
    }

    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(deleteMessage) {
        deleteMessage?.let {
            snackbar.showSnackbar(it)
            onDeleteMessageShown()
        }
    }

    val weekday = weekdayLabel(dateKey)
    val hasEntries = existing.isNotEmpty()
    Scaffold(
        topBar = {
            if (selecting) {
                TopAppBar(
                    title = { Text(if (selected.isEmpty()) "Select entries" else "${selected.size} selected") },
                    navigationIcon = {
                        IconButton(onClick = ::stopSelecting) { Icon(Icons.Default.Close, "Stop selecting") }
                    },
                    actions = {
                        IconButton(onClick = { confirming = true }, enabled = selected.isNotEmpty()) {
                            Icon(Icons.Default.Delete, "Delete selected")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                )
            } else {
                AppTopBar(
                    title = if (weekday.isBlank()) dayLabel(dateKey) else "${dayLabel(dateKey)} · $weekday",
                    onBack = onBack,
                    actions = {
                        if (!tripMissing && hasEntries) {
                            IconButton(onClick = { selecting = true }) { Icon(Icons.Default.Checklist, "Select entries") }
                        }
                    }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (!tripMissing && !selecting) DayDock(onAddPlan = onAddEvent, onAddExpense = onAddExpense, onAddNote = onAddNote)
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
            if (tripDays.size > 1 && !selecting) DayChips(days = tripDays, selected = dateKey, onOpenDay = onOpenDay)
            // Until the day's entries first arrive, show progress, not "Nothing planned yet".
            if (loading) {
                LoadingBar()
                return@Column
            }

            val spending = expenses.filter { it.category != ExpenseCategory.ACCOMMODATION }
            val stays = expenses.filter { it.category == ExpenseCategory.ACCOMMODATION }
            if (!hasEntries) {
                EmptyDay(onAddPlan = onAddEvent, onAddExpense = onAddExpense, onAddNote = onAddNote)
                return@Column
            }
            LazyColumn(
                // Room at the bottom so the last entry can scroll above the dock.
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = DOCK_CLEARANCE),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (events.isNotEmpty()) {
                    item {
                        Column {
                            events.forEachIndexed { index, event ->
                                val key = EntryKeys.event(event.id)
                                TimelineStop(
                                    event = event,
                                    currency = currency,
                                    isLast = index == events.lastIndex,
                                    selecting = selecting,
                                    isSelected = key in selected,
                                    onClick = { tap(key) { onEditEvent(event.id) } },
                                    onLongClick = { longPress(key) }
                                )
                            }
                        }
                    }
                }
                if (spending.isNotEmpty()) {
                    item {
                        SectionBox(title = "Spent today") {
                            spending.forEach { expense ->
                                val key = EntryKeys.expense(expense.id)
                                ExpenseLine(expense, currency, selecting, key in selected,
                                    onClick = { tap(key) { onEditExpense(expense.id) } },
                                    onLongClick = { longPress(key) })
                            }
                            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            Row(Modifier.fillMaxWidth().padding(end = 12.dp)) {
                                Text("Total", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(
                                    formatMoney(currency, spending.sumOf { it.amount }),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
                if (stays.isNotEmpty()) {
                    item {
                        SectionBox(title = "Stay") {
                            stays.forEach { expense ->
                                val key = EntryKeys.expense(expense.id)
                                ExpenseLine(expense, currency, selecting, key in selected,
                                    onClick = { tap(key) { onEditExpense(expense.id) } },
                                    onLongClick = { longPress(key) })
                            }
                        }
                    }
                }
                if (notes.isNotEmpty()) {
                    item {
                        SectionBox(title = "Notes") {
                            notes.forEachIndexed { index, note ->
                                if (index > 0) {
                                    HorizontalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                val key = EntryKeys.note(note.id)
                                EntryRow(selecting, key in selected, onClick = { tap(key) { onEditNote(note.id) } }, onLongClick = { longPress(key) }) {
                                    Column(Modifier.weight(1f)) {
                                        Text(note.text, style = MaterialTheme.typography.bodyMedium)
                                        AuthorTag(note.authorAvatarId, note.authorNickname, note.createdAt)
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
        // The buttons say what they do: delete, or keep the entries.
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep") } }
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

/** A round tick shown on each entry while selecting. */
@Composable
private fun SelectMark(isSelected: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (isSelected) colors.primary else Color.Transparent)
            .border(1.5.dp, if (isSelected) colors.primary else colors.outline, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) Icon(Icons.Default.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(14.dp))
    }
}

// The widest times the rail may show, to size it.
private val RAIL_TIMES_24H = listOf("00:00", "12:45", "23:59")
private val RAIL_TIMES_12H = listOf("10:00", "12:45")

/** One plan on the timeline: its time on the rail, a dot in its category colour, and its card. */
@Composable
private fun TimelineStop(
    event: Event,
    currency: String,
    isLast: Boolean,
    selecting: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val shape = MaterialTheme.shapes.medium
    val use24Hour = LocalUse24HourClock.current
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        // "08:10", or "8:10" over a small "AM" so 12-hour times fit the same rail. The rail is as
        // wide as the widest time in the phone's font size, so large text never wraps it.
        val (clock, period) = displayTimeParts(event.time, use24Hour)
        val clockStyle = MaterialTheme.typography.labelLarge
        val periodStyle = MaterialTheme.typography.labelSmall
        val railWidth = maxOf(
            widestTextWidth(if (use24Hour) RAIL_TIMES_24H else RAIL_TIMES_12H, clockStyle),
            widestTextWidth(listOf("AM", "PM"), periodStyle)
        ) + 8.dp
        // The rail and the dot are read as part of the card (stopDescription), not on their own.
        Column(Modifier.width(railWidth).padding(top = 16.dp).clearAndSetSemantics { }) {
            Text(clock, style = clockStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
            if (period.isNotEmpty()) {
                Text(period, style = periodStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(32.dp).fillMaxHeight().clearAndSetSemantics { }
        ) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(event.type.color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(event.type.icon, contentDescription = null, tint = event.type.iconColor, modifier = Modifier.size(18.dp))
            }
            if (!isLast) {
                Box(Modifier.width(2.dp).weight(1f).background(MaterialTheme.colorScheme.outlineVariant))
            }
        }
        Spacer(Modifier.width(10.dp))
        // TalkBack reads the whole stop as one item: "11:00 AM, Bus, Cancún to Tulum, ADO 1203,
        // arrives 1:10 PM, $12.00, paid by Alice".
        val description = stopDescription(event, currency, use24Hour)
        Surface(
            shape = shape,
            color = if (isSelected) SelectedContainer else MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 10.dp)
                .clip(shape)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .clearAndSetSemantics {
                    contentDescription = description
                    if (selecting) selected = isSelected
                }
        ) {
            Row(Modifier.padding(start = 14.dp, top = 10.dp, end = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.Top) {
                if (selecting) SelectMark(isSelected, Modifier.padding(end = 10.dp))
                Column(Modifier.weight(1f)) {
                    Text(event.headline(), style = MaterialTheme.typography.titleSmall)
                    val line = listOf(event.detail(use24Hour), if (event.cost > 0) formatMoney(currency, event.cost) else "")
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    if (line.isNotBlank()) {
                        Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    AuthorTag(event.authorAvatarId, event.authorNickname, event.createdAt)
                }
            }
        }
    }
}

/**
 * A plan as one spoken line: its time, type, what it is, the details, the cost and who paid
 * (who added it, for a free plan). Arrows and dots are left to the screen.
 */
internal fun stopDescription(event: Event, currency: String, use24Hour: Boolean): String {
    val what = if (event.type.isRoute) "${event.departFrom} to ${event.arriveAt}" else event.title
    val who = event.authorNickname.takeIf { it.isNotBlank() }?.let { if (event.cost > 0) "paid by $it" else "by $it" }
    return listOf(
        displayTime(event.time, use24Hour),
        event.type.label,
        what,
        event.detail(use24Hour).replace(" · ", ", "),
        if (event.cost > 0) formatMoney(currency, event.cost) else "",
        who.orEmpty()
    ).filter { it.isNotBlank() }.joinToString(", ")
}

/** A white card with a title, for Spent today, Stay and Notes. */
@Composable
private fun SectionBox(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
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

/**
 * A row inside a card that can be tapped, long-pressed and ticked while selecting. Like a plan's
 * card, it shows its tick on the left and the selected fill.
 */
@Composable
private fun EntryRow(
    selecting: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(if (isSelected) SelectedContainer else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics { if (selecting) selected = isSelected }
            .padding(start = if (selecting) 8.dp else 0.dp, top = 4.dp, bottom = 4.dp)
    ) {
        if (selecting) {
            SelectMark(isSelected)
            Spacer(Modifier.width(10.dp))
        }
        content()
        Spacer(Modifier.width(12.dp))
    }
}

/** An expense in a card: its category icon, what it was and who paid, and the amount. */
@Composable
private fun ExpenseLine(
    expense: Expense,
    currency: String,
    selecting: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    EntryRow(selecting, isSelected, onClick, onLongClick) {
        Icon(
            expense.category.icon,
            contentDescription = expense.category.displayName(),
            tint = expense.category.iconColor,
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
    }
}

/**
 * An empty day: the dock's three buttons again, with their names, so the icons are learnt.
 * Centred above the dock, and scrollable when the phone is short or the font large.
 */
@Composable
private fun EmptyDay(onAddPlan: () -> Unit, onAddExpense: () -> Unit, onAddNote: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(top = 16.dp, bottom = DOCK_CLEARANCE),
            verticalArrangement = Arrangement.Center
        ) {
            EmptyState("Nothing planned yet", modifier = Modifier.fillMaxWidth()) {
                AddButton(Icons.Default.Add, "Add a plan", onAddPlan, coral = true)
                AddButton(Icons.Default.AttachMoney, "Add an expense", onAddExpense)
                AddButton(Icons.Default.EditNote, "Add a note", onAddNote)
            }
        }
    }
}

/** A full-width button with the dock's icon; [coral] for a plan, like the dock's own button. */
@Composable
private fun AddButton(icon: ImageVector, text: String, onClick: () -> Unit, coral: Boolean = false) {
    val content: @Composable RowScope.() -> Unit = {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
    if (coral) {
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            ),
            content = content
        )
    } else {
        OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/** Design A's floating dock: add an expense or a note, and the coral button adds a plan. A long press names each. */
@Composable
private fun DayDock(onAddPlan: () -> Unit, onAddExpense: () -> Unit, onAddNote: () -> Unit) {
    HorizontalFloatingToolbar(
        expanded = true,
        floatingActionButton = {
            WithTooltip("Add a plan") {
                FloatingToolbarDefaults.VibrantFloatingActionButton(
                    onClick = onAddPlan,
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add a plan")
                }
            }
        }
    ) {
        WithTooltip("Add an expense") {
            IconButton(onClick = onAddExpense) { Icon(Icons.Default.AttachMoney, contentDescription = "Add an expense") }
        }
        WithTooltip("Add a note") {
            IconButton(onClick = onAddNote) { Icon(Icons.Default.EditNote, contentDescription = "Add a note") }
        }
    }
}

/** Shows [text] above [content] on a long press: Material's plain tooltip. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WithTooltip(text: String, content: @Composable () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(text) } },
        state = rememberTooltipState(),
        content = content
    )
}

// Room under a list or an empty day, so the floating dock doesn't cover the last of it.
private val DOCK_CLEARANCE = 112.dp

private val previewDays = listOf("2026-06-21", "2026-06-22", "2026-06-23", "2026-06-24", "2026-06-25")

private val previewEvents = listOf(
    Event(id = "e1", type = EventType.BUS, time = "11:00", cost = 12.0,
        departFrom = "Cancún", arriveAt = "Tulum", carrier = "ADO 1203", arrivalTime = "13:10",
        authorNickname = "Alice", authorAvatarId = "avatar_01"),
    Event(id = "e2", type = EventType.ACTIVITY, time = "15:00", cost = 87.0, title = "Tulum ruins",
        locationName = "Zona Arqueológica", authorNickname = "Bob", authorAvatarId = "avatar_03")
)

private val previewExpenses = listOf(
    Expense(id = "x1", category = ExpenseCategory.FOOD, amount = 11.0, description = "Tacos al pastor",
        authorNickname = "Alice", authorAvatarId = "avatar_01"),
    Expense(id = "x2", category = ExpenseCategory.SHOPPING, amount = 22.0, description = "Market souvenirs",
        authorNickname = "Bob", authorAvatarId = "avatar_03"),
    Expense(id = "x3", category = ExpenseCategory.ACCOMMODATION, amount = 33.0, description = "Hotel Diamante K",
        authorNickname = "Alice", authorAvatarId = "avatar_01")
)

private val previewNotes = listOf(
    Note(id = "n1", text = "Bring cash for the colectivo back.", authorNickname = "Alice", authorAvatarId = "avatar_01")
)

@Preview(showBackground = true)
@Composable
private fun DayDetailScreenPreview() {
    TravelnoteTheme {
        DayDetailContent(
            dateKey = "2026-06-23",
            currency = "USD",
            events = previewEvents,
            expenses = previewExpenses,
            notes = previewNotes,
            onAddEvent = {},
            onEditEvent = {},
            onAddExpense = {},
            onEditExpense = {},
            onAddNote = {},
            onDeleteEntries = {},
            tripDays = previewDays,
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DayDetailSelectingPreview() {
    TravelnoteTheme {
        DayDetailContent(
            dateKey = "2026-06-23",
            currency = "USD",
            events = previewEvents,
            expenses = previewExpenses,
            notes = previewNotes,
            onAddEvent = {},
            onEditEvent = {},
            onAddExpense = {},
            onEditExpense = {},
            onAddNote = {},
            onDeleteEntries = {},
            tripDays = previewDays,
            startSelected = listOf(EntryKeys.event("e2"), EntryKeys.expense("x2")),
            onBack = {}
        )
    }
}

/** The largest font on a small phone: the time rail grows instead of wrapping "11:00 AM". */
@Preview(showBackground = true, widthDp = 360, heightDp = 640, fontScale = 2f)
@Composable
private fun DayDetailLargeFontPreview() {
    TravelnoteTheme {
        DayDetailContent(
            dateKey = "2026-06-23",
            currency = "USD",
            events = previewEvents,
            expenses = previewExpenses,
            notes = previewNotes,
            onAddEvent = {},
            onEditEvent = {},
            onAddExpense = {},
            onEditExpense = {},
            onAddNote = {},
            onDeleteEntries = {},
            tripDays = previewDays,
            onBack = {}
        )
    }
}

/** Before the day's entries arrive: progress, not "Nothing planned yet". */
@Preview(showBackground = true)
@Composable
private fun DayDetailLoadingPreview() {
    TravelnoteTheme {
        DayDetailContent(
            dateKey = "2026-06-23",
            currency = "USD",
            events = emptyList(),
            expenses = emptyList(),
            notes = emptyList(),
            onAddEvent = {},
            onEditEvent = {},
            onAddExpense = {},
            onEditExpense = {},
            onAddNote = {},
            onDeleteEntries = {},
            loading = true,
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
            dateKey = "2026-06-25",
            currency = "USD",
            events = emptyList(),
            expenses = emptyList(),
            notes = emptyList(),
            onAddEvent = {},
            onEditEvent = {},
            onAddExpense = {},
            onEditExpense = {},
            onAddNote = {},
            onDeleteEntries = {},
            tripDays = previewDays,
            onBack = {}
        )
    }
}
