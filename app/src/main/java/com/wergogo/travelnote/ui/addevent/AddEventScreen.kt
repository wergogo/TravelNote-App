package com.wergogo.travelnote.ui.addevent

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.data.model.Member
import com.wergogo.travelnote.ui.components.AppTopBar
import com.wergogo.travelnote.ui.components.OptionGrid
import com.wergogo.travelnote.ui.components.PayerSelector
import com.wergogo.travelnote.ui.components.PrimaryButton
import com.wergogo.travelnote.ui.components.eventTypeOptions
import com.wergogo.travelnote.ui.places.PlacePickerDialog
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import kotlinx.coroutines.launch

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
    val coroutineScope = rememberCoroutineScope()
    val members by vm.members.collectAsState()
    // Airport codes read best in capitals; station and place names are kept as typed.
    val routeInput: (String) -> String = { if (vm.eventType == EventType.FLIGHT) it.uppercase() else it }
    var choosingPlace by rememberSaveable { mutableStateOf(false) }
    if (choosingPlace) {
        PlacePickerDialog(
            onPick = { vm.usePlace(it); choosingPlace = false },
            onDismiss = { choosingPlace = false }
        )
    }

    AddEventContent(
        isEditMode = vm.isEditMode,
        eventType = vm.eventType,
        onEventTypeChange = { vm.eventType = it },
        time = vm.time,
        onTimeChange = { vm.time = it },
        departFrom = vm.departFrom,
        onDepartFromChange = { vm.departFrom = routeInput(it) },
        arriveAt = vm.arriveAt,
        onArriveAtChange = { vm.arriveAt = routeInput(it) },
        carrier = vm.carrier,
        onCarrierChange = { vm.carrier = it },
        title = vm.title,
        onTitleChange = { vm.title = it },
        locationName = vm.locationName,
        onLocationNameChange = vm::onLocationNameChange,
        onChoosePlace = { choosingPlace = true },
        cost = vm.cost,
        onCostChange = { vm.cost = it },
        arrivalTime = vm.arrivalTime,
        onArrivalTimeChange = { vm.arrivalTime = it },
        arrivesNextDay = vm.arrivesNextDay,
        onArrivesNextDayChange = { vm.arrivesNextDay = it },
        booking = vm.booking,
        onBookingChange = { vm.booking = it },
        members = members,
        selectedPayerId = vm.selectedPayerId,
        selectedPayerNickname = vm.selectedPayerNickname,
        onPayerSelected = { vm.selectPayer(it) },
        errorMessage = vm.errorMessage,
        isLoading = vm.isLoading,
        onSave = {
            coroutineScope.launch {
                if (vm.save()) onSaved()
            }
        },
        onBack = onBack
    )
}

@Composable
internal fun AddEventContent(
    isEditMode: Boolean,
    eventType: EventType,
    onEventTypeChange: (EventType) -> Unit,
    time: String,
    onTimeChange: (String) -> Unit,
    departFrom: String,
    onDepartFromChange: (String) -> Unit,
    arriveAt: String,
    onArriveAtChange: (String) -> Unit,
    carrier: String,
    onCarrierChange: (String) -> Unit,
    title: String,
    onTitleChange: (String) -> Unit,
    locationName: String,
    onLocationNameChange: (String) -> Unit,
    onChoosePlace: () -> Unit = {},
    cost: String,
    onCostChange: (String) -> Unit,
    arrivalTime: String = "",
    onArrivalTimeChange: (String) -> Unit = {},
    arrivesNextDay: Boolean = false,
    onArrivesNextDayChange: (Boolean) -> Unit = {},
    booking: String = "",
    onBookingChange: (String) -> Unit = {},
    members: List<Member> = emptyList(),
    selectedPayerId: String = "",
    selectedPayerNickname: String = "",
    onPayerSelected: (Member) -> Unit = {},
    errorMessage: String?,
    isLoading: Boolean,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            AppTopBar(
                title = if (isEditMode) "Edit Event" else "New Event",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Type selector
            Text("Event type", style = MaterialTheme.typography.labelLarge)
            OptionGrid(
                options = eventTypeOptions(),
                selected = eventType,
                onSelect = onEventTypeChange
            )

            // 2. Time: when the activity starts, or when the route departs
            OutlinedTextField(
                value = time,
                onValueChange = onTimeChange,
                label = { Text(if (eventType.isRoute) "Departs (HH:mm)" else "Time (HH:mm)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // 3. Route fields: flight, train, bus, ferry, car
            if (eventType.isRoute) {
                OutlinedTextField(
                    value = departFrom,
                    onValueChange = onDepartFromChange,
                    label = { Text("From") },
                    placeholder = { Text(eventType.placeHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = arriveAt,
                    onValueChange = onArriveAtChange,
                    label = { Text("To") },
                    placeholder = { Text(eventType.placeHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = arrivalTime,
                        onValueChange = onArrivalTimeChange,
                        label = { Text("Arrives (optional)") },
                        placeholder = { Text("HH:mm") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Text("Next day", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = arrivesNextDay, onCheckedChange = onArrivesNextDayChange)
                }
                OutlinedTextField(
                    value = carrier,
                    onValueChange = onCarrierChange,
                    label = { Text("Operator and number") },
                    placeholder = { Text(eventType.carrierHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = booking,
                    onValueChange = onBookingChange,
                    label = { Text("Booking code or seat (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 4. Activity fields
            if (eventType == EventType.ACTIVITY) {
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    label = { Text("Activity Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = locationName,
                    onValueChange = onLocationNameChange,
                    label = { Text("Location (optional)") },
                    trailingIcon = {
                        IconButton(onClick = onChoosePlace) {
                            Icon(Icons.Default.Place, contentDescription = "Choose a place")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 5. Cost field
            OutlinedTextField(
                value = cost,
                onValueChange = onCostChange,
                label = { Text("Cost") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // 6. Payer selector
            if (members.size > 1) {
                PayerSelector(
                    members = members,
                    selectedPayerId = selectedPayerId,
                    selectedPayerNickname = selectedPayerNickname,
                    onPayerSelected = onPayerSelected
                )
            }

            // 7. Error message
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // 8. Save button
            PrimaryButton(
                text = "Save Event",
                enabled = !isLoading,
                onClick = onSave
            )
        }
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
            onLocationNameChange = {},
            cost = "25.00",
            onCostChange = {},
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
            onLocationNameChange = {},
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
            onLocationNameChange = {},
            cost = "54.00",
            onCostChange = {},
            arrivalTime = "10:06",
            booking = "QX7R2, seat 41",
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
            onLocationNameChange = {},
            cost = "17.00",
            onCostChange = {},
            errorMessage = null,
            isLoading = false,
            onSave = {},
            onBack = {}
        )
    }
}
