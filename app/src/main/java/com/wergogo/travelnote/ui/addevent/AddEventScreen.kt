package com.wergogo.travelnote.ui.addevent

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.data.model.Member
import com.wergogo.travelnote.ui.components.AppTopBar
import com.wergogo.travelnote.ui.components.FieldChrome
import com.wergogo.travelnote.ui.components.FieldPair
import com.wergogo.travelnote.ui.components.FormSaveBar
import com.wergogo.travelnote.ui.components.LocalUse24HourClock
import com.wergogo.travelnote.ui.components.OptionGrid
import com.wergogo.travelnote.ui.components.PayerSelector
import com.wergogo.travelnote.ui.components.PlaceField
import com.wergogo.travelnote.ui.components.eventTypeOptions
import com.wergogo.travelnote.ui.components.rememberDiscardGuard
import com.wergogo.travelnote.ui.components.rememberErrorScroll
import com.wergogo.travelnote.ui.components.supportingError
import com.wergogo.travelnote.ui.components.totalTextWidth
import com.wergogo.travelnote.ui.components.widestTextWidth
import com.wergogo.travelnote.ui.places.PlacePickerDialog
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import com.wergogo.travelnote.util.currencyPrefix
import com.wergogo.travelnote.util.displayTime
import com.wergogo.travelnote.util.displayTimeParts
import com.wergogo.travelnote.util.minutesOfDay
import com.wergogo.travelnote.util.normalizeTime
import com.wergogo.travelnote.util.timeOfDay

@Composable
fun AddEventScreen(
    tripId: String,
    dateKey: String,
    eventId: String?,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val app = LocalContext.current.applicationContext as TravelNoteApplication
    val vm: AddEventViewModel = viewModel(key = "$tripId/$dateKey/$eventId") {
        AddEventViewModel(
            app.container.dayRepository,
            app.container.tripRepository,
            app.container.authRepository,
            tripId, dateKey, eventId
        )
    }
    val members by vm.members.collectAsState()
    LaunchedEffect(vm.saved) { if (vm.saved) onSaved() }
    // Airport codes read best in capitals; station and place names are kept as typed.
    val routeInput: (String) -> String = { if (vm.eventType == EventType.FLIGHT) it.uppercase() else it }
    var choosingPlace by rememberSaveable { mutableStateOf(false) }
    if (choosingPlace) {
        PlacePickerDialog(
            tripId = tripId,
            dateKey = dateKey,
            onPick = { vm.usePlace(it); choosingPlace = false },
            onDismiss = { choosingPlace = false },
            onUseTyped = { vm.onLocationNameChange(it); choosingPlace = false }
        )
    }

    AddEventContent(
        isEditMode = vm.isEditMode,
        eventType = vm.eventType,
        onEventTypeChange = { vm.eventType = it },
        time = vm.time,
        onTimeChange = { vm.pickTime(it); vm.fieldEdited(PlanField.TIME) },
        nowChoice = vm.nowChoice,
        timePickerStart = vm.timePickerStart,
        departFrom = vm.departFrom,
        onDepartFromChange = { vm.departFrom = routeInput(it); vm.fieldEdited(PlanField.FROM) },
        arriveAt = vm.arriveAt,
        onArriveAtChange = { vm.arriveAt = routeInput(it); vm.fieldEdited(PlanField.TO) },
        carrier = vm.carrier,
        onCarrierChange = { vm.carrier = it },
        title = vm.title,
        onTitleChange = { vm.title = it; vm.fieldEdited(PlanField.TITLE) },
        locationName = vm.locationName,
        placeAddress = vm.placeAddress,
        onChoosePlace = { choosingPlace = true },
        onClearPlace = vm::clearPlace,
        cost = vm.cost,
        onCostChange = { vm.cost = it; vm.fieldEdited(PlanField.COST) },
        currency = vm.currency,
        arrivalTime = vm.arrivalTime,
        onArrivalTimeChange = { vm.pickArrival(it); vm.fieldEdited(PlanField.ARRIVAL) },
        arrivalPickerStart = vm.arrivalPickerStart,
        onClearArrival = { vm.clearArrival(); vm.fieldEdited(PlanField.ARRIVAL) },
        arrivesNextDay = vm.arrivesNextDay,
        onArrivesNextDayChange = { vm.arrivesNextDay = it },
        booking = vm.booking,
        onBookingChange = { vm.booking = it },
        members = members,
        selectedPayerId = vm.selectedPayerId,
        selectedPayerNickname = vm.selectedPayerNickname,
        onPayerSelected = { vm.selectPayer(it) },
        errorMessage = vm.errorMessage,
        fieldErrors = vm.fieldErrors,
        hasChanges = vm.hasChanges,
        isLoading = vm.isLoading,
        onSave = vm::submit,
        onBack = onBack
    )
}

@Composable
internal fun AddEventContent(
    isEditMode: Boolean,
    eventType: EventType,
    onEventTypeChange: (EventType) -> Unit,
    time: String,                        // "HH:mm"
    onTimeChange: (String) -> Unit,
    nowChoice: String = "",              // the "Now" chip's time
    timePickerStart: String = time,
    departFrom: String,
    onDepartFromChange: (String) -> Unit,
    arriveAt: String,
    onArriveAtChange: (String) -> Unit,
    carrier: String,
    onCarrierChange: (String) -> Unit,
    title: String,
    onTitleChange: (String) -> Unit,
    locationName: String,
    placeAddress: String = "",
    onChoosePlace: () -> Unit = {},
    onClearPlace: () -> Unit = {},
    cost: String,
    onCostChange: (String) -> Unit,
    currency: String = "",               // the trip's, for the cost field's symbol
    arrivalTime: String = "",
    onArrivalTimeChange: (String) -> Unit = {},
    arrivalPickerStart: String = arrivalTime,
    onClearArrival: () -> Unit = {},
    arrivesNextDay: Boolean = false,
    onArrivesNextDayChange: (Boolean) -> Unit = {},
    booking: String = "",
    onBookingChange: (String) -> Unit = {},
    members: List<Member> = emptyList(),
    selectedPayerId: String = "",
    selectedPayerNickname: String = "",
    onPayerSelected: (Member) -> Unit = {},
    errorMessage: String?,
    fieldErrors: Map<PlanField, String> = emptyMap(),
    hasChanges: Boolean = false,         // leaving then asks first
    isLoading: Boolean,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    val leave = rememberDiscardGuard(hasChanges, if (isEditMode) "Discard your changes?" else "Discard this plan?", onBack)
    val use24Hour = LocalUse24HourClock.current
    // After a save that found problems, scroll to the first one, in the order the form shows them.
    val errorOrder = if (eventType.isRoute) ROUTE_FIELDS else ACTIVITY_FIELDS
    val scrollTo = rememberErrorScroll(errorOrder, fieldErrors)
    fun at(field: PlanField) = scrollTo[field]?.let { Modifier.bringIntoViewRequester(it) } ?: Modifier
    var picking by rememberSaveable { mutableStateOf<TimePick?>(null) }
    when (picking) {
        TimePick.Time -> TimeDialog(
            start = timePickerStart,
            onPick = { onTimeChange(it); picking = null },
            onDismiss = { picking = null }
        )
        TimePick.Arrival -> TimeDialog(
            start = arrivalPickerStart,
            onPick = { onArrivalTimeChange(it); picking = null },
            onDismiss = { picking = null },
            onClear = if (arrivalTime.isBlank()) null else ({ onClearArrival(); picking = null })
        )
        null -> Unit
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = if (isEditMode) "Edit plan" else "New plan",
                onBack = leave
            )
        },
        // Save stays in reach under the form, above the keyboard.
        bottomBar = { FormSaveBar("Save plan", onSave, enabled = !isLoading, errorMessage = errorMessage) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Type selector
            Text("Type", style = MaterialTheme.typography.labelLarge)
            OptionGrid(
                options = eventTypeOptions(),
                selected = eventType,
                onSelect = onEventTypeChange
            )

            if (eventType.isRoute) {
                // 2. A route reads like a ticket: where from and to, then when it leaves and
                //    arrives, side by side when they fit. Tapping a time opens the clock dial.
                OutlinedTextField(
                    value = departFrom,
                    onValueChange = onDepartFromChange,
                    label = { Text("From") },
                    placeholder = { Text(eventType.placeHint) },
                    isError = PlanField.FROM in fieldErrors,
                    supportingText = supportingError(fieldErrors[PlanField.FROM]),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().then(at(PlanField.FROM))
                )
                OutlinedTextField(
                    value = arriveAt,
                    onValueChange = onArriveAtChange,
                    label = { Text("To") },
                    placeholder = { Text(eventType.placeHint) },
                    isError = PlanField.TO in fieldErrors,
                    supportingText = supportingError(fieldErrors[PlanField.TO]),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().then(at(PlanField.TO))
                )
                FieldPair(
                    fieldWidth = widestTextWidth(
                        listOf("Departs", "Arrives", displayTime("12:45", use24Hour)),
                        MaterialTheme.typography.bodyLarge
                    ) + FieldChrome,
                    first = { modifier ->
                        TimeField(
                            label = "Departs",
                            value = displayTime(time, use24Hour),
                            onClick = { picking = TimePick.Time },
                            error = fieldErrors[PlanField.TIME],
                            modifier = modifier.then(at(PlanField.TIME))
                        )
                    },
                    second = { modifier ->
                        TimeField(
                            label = "Arrives",
                            value = displayTime(arrivalTime, use24Hour),
                            onClick = { picking = TimePick.Arrival },
                            optional = true,
                            error = fieldErrors[PlanField.ARRIVAL],
                            modifier = modifier.then(at(PlanField.ARRIVAL))
                        )
                    }
                )
                // On its own row, under both times. It turns itself on when the arrival is
                // earlier than the departure; still a switch, for a journey longer than a day. Off
                // without an arrival. The whole row toggles it and names it for TalkBack.
                val hasArrival = arrivalTime.isNotBlank()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = arrivesNextDay,
                            enabled = hasArrival,
                            role = Role.Switch,
                            onValueChange = onArrivesNextDayChange
                        )
                ) {
                    Text(
                        "Arrives the next day",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasArrival) Color.Unspecified
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    )
                    Switch(checked = arrivesNextDay, onCheckedChange = null, enabled = hasArrival)
                }
                OutlinedTextField(
                    value = carrier,
                    onValueChange = onCarrierChange,
                    label = { Text("Operator and number") },
                    placeholder = { Text(eventType.carrierHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                // "Optional" goes under the field: in the label, it wrapped inside the empty field
                // at the largest font.
                OutlinedTextField(
                    value = booking,
                    onValueChange = onBookingChange,
                    label = { Text("Booking code or seat") },
                    supportingText = { Text("Optional") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                // 2. An activity: when it starts (the dial, or chips for the common times), what
                //    it is, and where.
                TimeField(
                    label = "Time",
                    value = displayTime(time, use24Hour),
                    onClick = { picking = TimePick.Time },
                    error = fieldErrors[PlanField.TIME],
                    modifier = Modifier.fillMaxWidth().then(at(PlanField.TIME))
                )
                TimeChips(
                    time = time,
                    nowChoice = nowChoice,
                    use24Hour = use24Hour,
                    onPick = onTimeChange,
                    onOther = { picking = TimePick.Time }
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    label = { Text("Title") },
                    isError = PlanField.TITLE in fieldErrors,
                    supportingText = supportingError(fieldErrors[PlanField.TITLE]),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().then(at(PlanField.TITLE))
                )
                // The same place field as an expense's; the picker also takes a typed name.
                PlaceField(
                    name = locationName,
                    address = placeAddress,
                    onChoose = onChoosePlace,
                    onClear = onClearPlace
                )
            }

            // 3. Cost field
            OutlinedTextField(
                value = cost,
                onValueChange = onCostChange,
                label = { Text("Cost") },
                prefix = currencyPrefix(currency).takeIf { it.isNotEmpty() }?.let { { Text(it) } },
                isError = PlanField.COST in fieldErrors,
                supportingText = supportingError(fieldErrors[PlanField.COST]),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().then(at(PlanField.COST))
            )

            // 4. Payer selector
            if (members.size > 1) {
                PayerSelector(
                    members = members,
                    selectedPayerId = selectedPayerId,
                    selectedPayerNickname = selectedPayerNickname,
                    onPayerSelected = onPayerSelected
                )
            }
        }
    }
}

// The fields in the order each kind of plan shows them, for scrolling to the first problem.
private val ROUTE_FIELDS = listOf(PlanField.FROM, PlanField.TO, PlanField.TIME, PlanField.ARRIVAL, PlanField.COST)
private val ACTIVITY_FIELDS = listOf(PlanField.TIME, PlanField.TITLE, PlanField.COST)

/** Which time the dial is open for. */
private enum class TimePick { Time, Arrival }

/** The activity chips besides Now: morning, noon and evening. */
private val PRESET_TIMES = listOf("09:00", "12:00", "19:00")

/**
 * A form field that shows a time and opens the dial when tapped anywhere on it. The text field
 * only gives the look; the layer on top takes the tap and tells TalkBack what the field holds.
 */
@Composable
private fun TimeField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    optional: Boolean = false,  // said to TalkBack while it's empty
    error: String? = null       // what to fix, shown under the field
) {
    Box(modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
            isError = error != null,
            supportingText = supportingError(error),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false }
                .clearAndSetSemantics { }
        )
        Box(
            Modifier
                .matchParentSize()
                .padding(top = 8.dp)   // the outline starts below the floating label
                .clip(OutlinedTextFieldDefaults.shape)
                .clickable(onClickLabel = "Change time", role = Role.Button, onClick = onClick)
                .semantics {
                    contentDescription = if (value.isNotEmpty()) "$label, $value"
                    else if (optional) "$label, optional, not set" else "$label, not set"
                    if (error != null) error(error)
                }
        )
    }
}

/**
 * One-tap times for an activity, then Other…, which opens the same dial as the Time field, so
 * nobody takes the chips for the only choices. The chip matching the time is ticked; Other… is
 * ticked for a time no chip offers. All five share one line where they fit; otherwise they break
 * three and two, so no chip sits alone on a line, and they wrap further at large font sizes.
 */
@Composable
private fun TimeChips(
    time: String,
    nowChoice: String,
    use24Hour: Boolean,
    onPick: (String) -> Unit,
    onOther: () -> Unit
) {
    val choices = listOf(nowChoice) + PRESET_TIMES
    val chosen = choices.indexOf(normalizeTime(time))   // the first match, so Now wins a tie
    val labels = listOf("Now") + PRESET_TIMES.map { chipLabel(it, use24Hour) } + OTHER_TIME
    val oneLine = totalTextWidth(labels, MaterialTheme.typography.labelLarge) +
        CHIP_CHROME * labels.size + CHIP_SPACING * (labels.size - 1)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CHIP_SPACING),
            maxItemsInEachRow = if (oneLine <= maxWidth) labels.size else 3
        ) {
            choices.forEachIndexed { index, choice ->
                FilterChip(
                    selected = index == chosen,
                    onClick = { onPick(choice) },
                    label = { Text(labels[index]) }
                )
            }
            FilterChip(selected = chosen == -1, onClick = onOther, label = { Text(OTHER_TIME) })
        }
    }
}

private const val OTHER_TIME = "Other…"
// A filter chip's room around its label (8dp of padding and 8dp of spacing a side), and the gap
// between chips: to tell whether the five chips fit one line.
private val CHIP_CHROME = 32.dp
private val CHIP_SPACING = 8.dp

/** "9 AM" for a whole hour on a 12-hour phone, so the chips fit one line; else as shown elsewhere. */
private fun chipLabel(time: String, use24Hour: Boolean): String {
    val (clock, period) = displayTimeParts(time, use24Hour)
    return if (period.isNotEmpty() && clock.endsWith(":00")) "${clock.removeSuffix(":00")} $period"
    else displayTime(time, use24Hour)
}

/**
 * Android's clock dial for one time, opening at [start] ("HH:mm"). Its keyboard button switches
 * to number boxes, for typing a time off a ticket. [onClear] adds Clear, for an optional time.
 */
@Composable
private fun TimeDialog(
    start: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    onClear: (() -> Unit)? = null
) {
    val startMinutes = minutesOfDay(start) ?: 0
    val state = rememberTimePickerState(
        initialHour = startMinutes / 60,
        initialMinute = startMinutes % 60,
        is24Hour = LocalUse24HourClock.current
    )
    var mode by remember { mutableStateOf(TimePickerDisplayMode.Picker) }
    // A phone on its side can be too short for the dial; the number boxes always fit.
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val shown = if (windowHeight >= TimePickerDialogDefaults.MinHeightForTimePicker) mode else TimePickerDisplayMode.Input
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { TimePickerDialogDefaults.Title(displayMode = shown) },
        confirmButton = {
            TextButton(onClick = { onPick(timeOfDay(state.hour, state.minute)) }) { Text("OK") }
        },
        dismissButton = {
            Row {
                if (onClear != null) TextButton(onClick = onClear) { Text("Clear") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
        modeToggleButton = {
            if (shown == mode) {
                TimePickerDialogDefaults.DisplayModeToggle(
                    onDisplayModeChange = {
                        mode = if (mode == TimePickerDisplayMode.Picker) TimePickerDisplayMode.Input
                        else TimePickerDisplayMode.Picker
                    },
                    displayMode = mode
                )
            }
        }
    ) {
        if (shown == TimePickerDisplayMode.Picker) TimePicker(state = state) else TimeInput(state = state)
    }
}

/** What goes in a route's From and To fields. */
private val EventType.placeHint: String
    get() = when (this) {
        EventType.FLIGHT -> "Airport, e.g. JFK"
        EventType.TRAIN -> "Station"
        EventType.BUS -> "Stop or station"
        EventType.FERRY -> "Port"
        EventType.CAR -> "Place"
        EventType.ACTIVITY -> ""
    }

/** An example operator and number for each kind of route. */
private val EventType.carrierHint: String
    get() = when (this) {
        EventType.FLIGHT -> "e.g. AF 007"
        EventType.TRAIN -> "e.g. TGV 6611"
        EventType.BUS -> "e.g. Bus 42"
        EventType.FERRY -> "e.g. Sailing 7"
        EventType.CAR -> "e.g. Rental car"
        EventType.ACTIVITY -> ""
    }

@Preview(showBackground = true)
@Composable
private fun AddEventActivityPreview() {
    TravelnoteTheme {
        AddEventContent(
            isEditMode = false,
            eventType = EventType.ACTIVITY,
            onEventTypeChange = {},
            time = "14:30",
            nowChoice = "14:30",
            onTimeChange = {},
            departFrom = "",
            onDepartFromChange = {},
            arriveAt = "",
            onArriveAtChange = {},
            carrier = "",
            onCarrierChange = {},
            title = "Visit Eiffel Tower",
            onTitleChange = {},
            locationName = "Champ de Mars, Paris",
            cost = "25.00",
            onCostChange = {},
            currency = "EUR",
            members = listOf(
                Member(userId = "me", nickname = "Alice", avatarId = "avatar_01", role = "owner"),
                Member(userId = "u2", nickname = "Bob", avatarId = "avatar_03", role = "member")
            ),
            selectedPayerId = "me",
            selectedPayerNickname = "Alice",
            errorMessage = null,
            isLoading = false,
            onSave = {},
            onBack = {}
        )
    }
}

/** A small phone: the five time chips break three and two, with no chip alone on a line. */
@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun AddEventActivitySmallPhonePreview() {
    TravelnoteTheme {
        AddEventContent(
            isEditMode = false,
            eventType = EventType.ACTIVITY,
            onEventTypeChange = {},
            time = "14:30",
            nowChoice = "14:30",
            onTimeChange = {},
            departFrom = "",
            onDepartFromChange = {},
            arriveAt = "",
            onArriveAtChange = {},
            carrier = "",
            onCarrierChange = {},
            title = "Visit Eiffel Tower",
            onTitleChange = {},
            locationName = "Champ de Mars",
            placeAddress = "5 Avenue Anatole France, Paris",
            cost = "25.00",
            onCostChange = {},
            currency = "EUR",
            errorMessage = null,
            isLoading = false,
            onSave = {},
            onBack = {}
        )
    }
}

/** Saved with problems: each shows under its own field. */
@Preview(showBackground = true)
@Composable
private fun AddEventErrorsPreview() {
    TravelnoteTheme {
        AddEventContent(
            isEditMode = false,
            eventType = EventType.BUS,
            onEventTypeChange = {},
            time = "07:45",
            onTimeChange = {},
            departFrom = "Cancún",
            onDepartFromChange = {},
            arriveAt = "",
            onArriveAtChange = {},
            carrier = "",
            onCarrierChange = {},
            title = "",
            onTitleChange = {},
            locationName = "",
            cost = "12,5,0",
            onCostChange = {},
            currency = "USD",
            errorMessage = null,
            fieldErrors = mapOf(
                PlanField.TO to "Add where it arrives",
                PlanField.COST to "Enter a cost like 12.50, or leave it empty"
            ),
            isLoading = false,
            onSave = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AddEventFlightPreview() {
    TravelnoteTheme {
        AddEventContent(
            isEditMode = false,
            eventType = EventType.FLIGHT,
            onEventTypeChange = {},
            time = "08:00",
            onTimeChange = {},
            departFrom = "JFK",
            onDepartFromChange = {},
            arriveAt = "CDG",
            onArriveAtChange = {},
            carrier = "AF007",
            onCarrierChange = {},
            title = "",
            onTitleChange = {},
            locationName = "",
            cost = "450.00",
            onCostChange = {},
            arrivalTime = "21:35",
            errorMessage = null,
            isLoading = false,
            onSave = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AddEventTrainPreview() {
    TravelnoteTheme {
        AddEventContent(
            isEditMode = false,
            eventType = EventType.TRAIN,
            onEventTypeChange = {},
            time = "08:10",
            onTimeChange = {},
            departFrom = "Paris Gare de Lyon",
            onDepartFromChange = {},
            arriveAt = "Lyon Part-Dieu",
            onArriveAtChange = {},
            carrier = "TGV 6611",
            onCarrierChange = {},
            title = "",
            onTitleChange = {},
            locationName = "",
            cost = "54.00",
            onCostChange = {},
            currency = "EUR",
            arrivalTime = "10:06",
            booking = "QX7R2, seat 41",
            errorMessage = null,
            isLoading = false,
            onSave = {},
            onBack = {}
        )
    }
}

/** The largest font on a small phone, as one long capture: the time fields and Next day each get a row. */
@Preview(showBackground = true, widthDp = 360, heightDp = 1500, fontScale = 2f)
@Composable
private fun AddEventTrainLargeFontPreview() {
    TravelnoteTheme {
        AddEventContent(
            isEditMode = false,
            eventType = EventType.TRAIN,
            onEventTypeChange = {},
            time = "22:40",
            onTimeChange = {},
            departFrom = "Paris Gare de Lyon",
            onDepartFromChange = {},
            arriveAt = "Milano Centrale",
            onArriveAtChange = {},
            carrier = "Frecciarossa 9241",
            onCarrierChange = {},
            title = "",
            onTitleChange = {},
            locationName = "",
            cost = "54.00",
            onCostChange = {},
            currency = "EUR",
            arrivalTime = "06:05",
            arrivesNextDay = true,
            errorMessage = null,
            isLoading = false,
            onSave = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EditEventPreview() {
    TravelnoteTheme {
        AddEventContent(
            isEditMode = true,
            eventType = EventType.ACTIVITY,
            onEventTypeChange = {},
            time = "10:00",
            onTimeChange = {},
            departFrom = "",
            onDepartFromChange = {},
            arriveAt = "",
            onArriveAtChange = {},
            carrier = "",
            onCarrierChange = {},
            title = "Louvre Museum",
            onTitleChange = {},
            locationName = "Rue de Rivoli, Paris",
            cost = "17.00",
            onCostChange = {},
            errorMessage = null,
            isLoading = false,
            onSave = {},
            onBack = {}
        )
    }
}
