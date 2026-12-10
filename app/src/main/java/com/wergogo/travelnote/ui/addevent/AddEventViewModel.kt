package com.wergogo.travelnote.ui.addevent

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wergogo.travelnote.data.model.EventDraft
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.data.model.Member
import com.wergogo.travelnote.data.model.Place
import com.wergogo.travelnote.data.repository.AuthRepository
import com.wergogo.travelnote.data.repository.DayRepository
import com.wergogo.travelnote.data.repository.TripRepository
import com.wergogo.travelnote.ui.components.label
import com.wergogo.travelnote.util.amountInputText
import com.wergogo.travelnote.util.crossesMidnight
import com.wergogo.travelnote.util.defaultPlanTime
import com.wergogo.travelnote.util.normalizeTime
import com.wergogo.travelnote.util.oneHourAfter
import com.wergogo.travelnote.util.parseAmount
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalTime

private val TIME_SHAPE = Regex("""\d{1,2}:\d{2}""")

class AddEventViewModel(
    private val dayRepo: DayRepository,
    private val tripRepo: TripRepository,
    private val authRepo: AuthRepository,
    private val tripId: String,
    private val dateKey: String,
    private val editEventId: String?,   // null = adding new event
    private val clock: () -> LocalTime = { LocalTime.now() }
) : ViewModel() {

    var eventType by mutableStateOf(EventType.ACTIVITY)
    // "HH:mm"; the departure time for a route. A new plan starts at the current time.
    var time by mutableStateOf(if (editEventId == null) defaultPlanTime(clock()) else "")
    var cost by mutableStateOf("")
    // Route fields (flight, train, bus, ferry, car)
    var departFrom by mutableStateOf("")
    var arriveAt by mutableStateOf("")
    var carrier by mutableStateOf("")      // operator and number, e.g. "TGV 6611"
    var arrivalTime by mutableStateOf("")  // "HH:mm", optional
    var arrivesNextDay by mutableStateOf(false)
    var booking by mutableStateOf("")      // booking code or seat, optional
    // Activity fields
    var title by mutableStateOf("")
    var locationName by mutableStateOf("")   // the form edits it through onLocationNameChange
    var lat by mutableStateOf<Double?>(null)   // set when a place was picked
        private set
    var lng by mutableStateOf<Double?>(null)
        private set
    var placeAddress by mutableStateOf("")
        private set
    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)
    /** True once [submit] has saved the plan; the screen then closes. */
    var saved by mutableStateOf(false)
        private set
    private var saveJob: Job? = null

    // Payer selection
    private val _members = MutableStateFlow<List<Member>>(emptyList())
    val members: StateFlow<List<Member>> = _members.asStateFlow()

    var selectedPayerId by mutableStateOf(authRepo.currentUserId ?: "")
    var selectedPayerNickname by mutableStateOf("")
    var selectedPayerAvatarId by mutableStateOf("")

    val isEditMode: Boolean get() = editEventId != null

    /** The trip's currency, so the money field can show its symbol; blank until the trip arrives. */
    var currency by mutableStateOf("")
        private set

    init {
        viewModelScope.launch {
            tripRepo.observeTrip(tripId).collect { trip -> trip?.let { currency = it.currency } }
        }
        // Load trip members
        viewModelScope.launch {
            tripRepo.observeMembers(tripId).collect { memberList ->
                _members.value = memberList
                // Set default payer nickname from member list if not yet set
                if (selectedPayerNickname.isEmpty()) {
                    memberList.find { it.userId == selectedPayerId }?.let {
                        selectedPayerNickname = it.nickname
                        selectedPayerAvatarId = it.avatarId
                    }
                }
            }
        }

        // If editing, pre-load the event
        if (editEventId != null) {
            viewModelScope.launch {
                dayRepo.observeEvents(tripId, dateKey).first()
                    .find { it.id == editEventId }
                    ?.let { ev ->
                        eventType = ev.type
                        time = ev.time
                        cost = amountInputText(ev.cost)
                        departFrom = ev.departFrom
                        arriveAt = ev.arriveAt
                        carrier = ev.carrier
                        arrivalTime = ev.arrivalTime
                        arrivesNextDay = ev.arrivesNextDay
                        booking = ev.booking
                        title = ev.title
                        locationName = ev.locationName
                        lat = ev.lat
                        lng = ev.lng
                        placeAddress = ev.placeAddress
                        // Restore the original payer
                        selectedPayerId = ev.authorId
                        selectedPayerNickname = ev.authorNickname
                        selectedPayerAvatarId = ev.authorAvatarId
                    }
            }
        }
    }

    /** Pins the activity to a place from the picker. */
    fun usePlace(place: Place) {
        locationName = place.name
        lat = place.lat
        lng = place.lng
        placeAddress = place.address
    }

    /** Typed text describes the place in words only, so a picked position no longer applies. */
    fun onLocationNameChange(text: String) {
        locationName = text
        lat = null
        lng = null
        placeAddress = ""
    }

    /** The plan no longer has a place. */
    fun clearPlace() = onLocationNameChange("")

    /** The "Now" chip's time: the current time, rounded up to 5 minutes. */
    val nowChoice: String get() = defaultPlanTime(clock())

    /** Where the time dial opens: the current time of the plan, else now. */
    val timePickerStart: String get() = normalizeTime(time) ?: nowChoice

    /** Where a route's arrival dial opens: the arrival if set, else an hour after departure. */
    val arrivalPickerStart: String get() = normalizeTime(arrivalTime) ?: oneHourAfter(time) ?: nowChoice

    /** Sets the plan's time (a route's departure) from the dial or a chip. */
    fun pickTime(value: String) {
        time = value
        recheckNextDay()
    }

    fun pickArrival(value: String) {
        arrivalTime = value
        recheckNextDay()
    }

    fun clearArrival() {
        arrivalTime = ""
        arrivesNextDay = false
    }

    // An arrival earlier in the day than the departure must be the next day. The switch stays
    // on the form so a journey longer than a day can still be marked by hand.
    private fun recheckNextDay() {
        if (arrivalTime.isBlank()) return
        arrivesNextDay = crossesMidnight(time, arrivalTime)
    }

    fun selectPayer(member: Member) {
        selectedPayerId = member.userId
        selectedPayerNickname = member.nickname
        selectedPayerAvatarId = member.avatarId
    }

    /**
     * Saves in the ViewModel's scope, so turning the phone or leaving the screen doesn't cancel
     * it, and a second tap while saving does nothing. [saved] turns true when it worked.
     */
    fun submit() {
        if (saved || saveJob?.isActive == true) return
        saveJob = viewModelScope.launch { saved = save() }
    }

    suspend fun save(): Boolean {
        val route = eventType.isRoute
        val hasArrival = route && arrivalTime.isNotBlank()
        if (time.isBlank()) { errorMessage = "Time is required"; return false }
        timeProblem(time, name = "Time", rangeName = "time")?.let { errorMessage = it; return false }
        if (hasArrival) {
            timeProblem(arrivalTime, name = "Arrival", rangeName = "arrival time")
                ?.let { errorMessage = it; return false }
        }
        if (cost.isNotBlank() && parseAmount(cost) == null) {
            errorMessage = "Cost must be a valid number"
            return false
        }
        if (route && (departFrom.isBlank() || arriveAt.isBlank())) {
            errorMessage = "From and To are required"
            return false
        }
        if (!route && title.isBlank()) {
            errorMessage = "Title is required for activities"
            return false
        }
        isLoading = true
        errorMessage = null

        // Flights keep upper-case airport codes and flight numbers; other routes keep what was typed.
        fun routeText(value: String) =
            if (eventType == EventType.FLIGHT) value.uppercase().trim() else value.trim()
        val from = if (route) routeText(departFrom) else ""
        val to = if (route) routeText(arriveAt) else ""

        // Only set author override if a different member is selected
        val isSelf = selectedPayerId == authRepo.currentUserId
        val draft = EventDraft(
            type = eventType,
            time = normalizeTime(time) ?: time.trim(),   // validated above; store as "HH:mm"
            cost = parseAmount(cost) ?: 0.0,   // blank cost = free
            departFrom = from,
            arriveAt = to,
            carrier = if (route) routeText(carrier) else "",
            arrivalTime = if (hasArrival) normalizeTime(arrivalTime) ?: arrivalTime.trim() else "",
            arrivesNextDay = hasArrival && arrivesNextDay,
            booking = if (route) booking.trim() else "",
            // 1.0.2 shows a type it doesn't know as an activity with this title.
            title = if (route) "${eventType.label} · $from → $to" else title.trim(),
            locationName = locationName.trim(),
            lat = if (route) null else lat,
            lng = if (route) null else lng,
            placeAddress = if (route) "" else placeAddress,
            eventId = editEventId,
            authorId = if (!isSelf) selectedPayerId else null,
            authorNickname = if (!isSelf) selectedPayerNickname else null,
            authorAvatarId = if (!isSelf) selectedPayerAvatarId else null
        )
        val result = dayRepo.upsertEvent(tripId, dateKey, draft)
        isLoading = false
        if (result.isFailure) {
            errorMessage = result.exceptionOrNull()?.message ?: "Failed to save event"
            return false
        }
        return true
    }

    /** Null for a valid "H:mm" or "HH:mm" time, else the message to show. */
    private fun timeProblem(value: String, name: String, rangeName: String): String? {
        val text = value.trim()
        if (!text.matches(TIME_SHAPE)) return "$name must be in HH:mm format (e.g. 09:30)"
        val (h, m) = text.split(":").map { it.toIntOrNull() ?: -1 }
        if (h !in 0..23 || m !in 0..59) return "Invalid $rangeName — hours 0-23, minutes 0-59"
        return null
    }
}
