package com.wergogo.travelnote.ui.addexpense

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wergogo.travelnote.data.model.ExpenseCategory
import com.wergogo.travelnote.data.model.ExpenseDraft
import com.wergogo.travelnote.data.model.Member
import com.wergogo.travelnote.data.model.Place
import com.wergogo.travelnote.data.repository.AuthRepository
import com.wergogo.travelnote.data.repository.DayRepository
import com.wergogo.travelnote.data.repository.TripRepository
import com.wergogo.travelnote.util.amountInputText
import com.wergogo.travelnote.util.parseAmount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class AddExpenseViewModel(
    private val dayRepo: DayRepository,
    private val tripRepo: TripRepository,
    private val authRepo: AuthRepository,
    private val tripId: String,
    private val dateKey: String,
    private val editExpenseId: String?
) : ViewModel() {

    var category by mutableStateOf(ExpenseCategory.OTHER)
    var amount by mutableStateOf("")
    var description by mutableStateOf("")
    var lat by mutableStateOf<Double?>(null)
    var lng by mutableStateOf<Double?>(null)
    var placeLabel by mutableStateOf("")
    var placeAddress by mutableStateOf("")
    var isLoading by mutableStateOf(false)
    /** Why saving failed (the connection, the rules); the amount's own problem is [amountError]. */
    var errorMessage by mutableStateOf<String?>(null)
    /** What to fix in the amount after the last save, shown under it; null when it's fine. */
    var amountError by mutableStateOf<String?>(null)
        private set
    /** True once [submit] has saved; the screen then closes. */
    var saved by mutableStateOf(false)
        private set
    private var saveJob: Job? = null

    // Payer selection
    private val _members = MutableStateFlow<List<Member>>(emptyList())
    val members: StateFlow<List<Member>> = _members.asStateFlow()

    var selectedPayerId by mutableStateOf(authRepo.currentUserId ?: "")
    var selectedPayerNickname by mutableStateOf("")
    var selectedPayerAvatarId by mutableStateOf("")

    // The form as it opened, or as an expense being edited loaded: anything else counts as a change.
    private data class Form(
        val category: ExpenseCategory, val amount: String, val description: String,
        val lat: Double?, val lng: Double?, val placeLabel: String, val payerId: String
    )
    private fun form() = Form(category, amount, description, lat, lng, placeLabel, selectedPayerId)
    private var opened by mutableStateOf(form())

    /** True when something was changed and not saved; leaving then asks first. */
    val hasChanges: Boolean get() = !saved && form() != opened

    val isEditMode: Boolean get() = editExpenseId != null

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
                if (selectedPayerNickname.isEmpty()) {
                    memberList.find { it.userId == selectedPayerId }?.let {
                        selectedPayerNickname = it.nickname
                        selectedPayerAvatarId = it.avatarId
                    }
                }
            }
        }

        if (editExpenseId != null) {
            viewModelScope.launch {
                dayRepo.observeExpenses(tripId, dateKey).first()
                    .find { it.id == editExpenseId }
                    ?.let { exp ->
                        category = exp.category
                        amount = amountInputText(exp.amount)
                        description = exp.description
                        lat = exp.lat
                        lng = exp.lng
                        placeLabel = exp.placeLabel
                        placeAddress = exp.placeAddress
                        // Restore the original payer
                        selectedPayerId = exp.authorId
                        selectedPayerNickname = exp.authorNickname
                        selectedPayerAvatarId = exp.authorAvatarId
                        opened = form()
                    }
            }
        }
    }

    fun selectPayer(member: Member) {
        selectedPayerId = member.userId
        selectedPayerNickname = member.nickname
        selectedPayerAvatarId = member.avatarId
    }

    /** Tags the expense with a place from the picker. */
    fun usePlace(place: Place) {
        lat = place.lat
        lng = place.lng
        placeLabel = place.name
        placeAddress = place.address
    }

    fun clearPlace() {
        lat = null
        lng = null
        placeLabel = ""
        placeAddress = ""
    }

    /**
     * Saves in the ViewModel's scope, so turning the phone or leaving the screen doesn't cancel
     * it, and a second tap while saving does nothing. [saved] turns true when it worked.
     */
    fun submit() {
        if (saved || saveJob?.isActive == true) return
        saveJob = viewModelScope.launch { saved = save() }
    }

    /** The amount's message goes once it's edited. */
    fun amountEdited() {
        amountError = null
    }

    suspend fun save(): Boolean {
        val amt = parseAmount(amount)
        if (amt == null || amt <= 0) { amountError = "Enter an amount, like 12.50"; return false }
        amountError = null
        isLoading = true
        errorMessage = null

        val isSelf = selectedPayerId == authRepo.currentUserId
        val result = dayRepo.addExpense(
            tripId, dateKey,
            ExpenseDraft(
                category = category,
                amount = amt,
                description = description.trim(),
                lat = lat,
                lng = lng,
                placeLabel = placeLabel,
                placeAddress = placeAddress,
                expenseId = editExpenseId,
                authorId = if (!isSelf) selectedPayerId else null,
                authorNickname = if (!isSelf) selectedPayerNickname else null,
                authorAvatarId = if (!isSelf) selectedPayerAvatarId else null
            )
        )
        isLoading = false
        if (result.isFailure) {
            errorMessage = result.exceptionOrNull()?.message ?: "Failed to save expense"
            return false
        }
        return true
    }
}
