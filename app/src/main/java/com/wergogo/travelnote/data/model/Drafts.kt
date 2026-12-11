package com.wergogo.travelnote.data.model

data class TripDraft(
    val name: String,
    val destination: String,
    val startDate: String,       // "yyyy-MM-dd"
    val endDate: String,         // "yyyy-MM-dd"
    val totalBudget: Double,
    val currency: String,
    val visibility: TripVisibility,
    val coverId: String
)

data class EventDraft(
    val type: EventType,
    val time: String,            // "HH:mm"
    val cost: Double,
    // Route fields: flights upper-case their codes, other routes keep the text as typed
    val departFrom: String = "",
    val arriveAt: String = "",
    val carrier: String = "",
    val arrivalTime: String = "",   // "HH:mm" or blank
    val arrivesNextDay: Boolean = false,
    val booking: String = "",
    val title: String = "",
    val locationName: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    val placeAddress: String = "",
    val eventId: String? = null, // null = add, non-null = edit existing
    // Optional payer override (null = use current user)
    val authorId: String? = null,
    val authorNickname: String? = null,
    val authorAvatarId: String? = null
)

data class ExpenseDraft(
    val category: ExpenseCategory,
    val amount: Double,
    val description: String,
    val lat: Double? = null,
    val lng: Double? = null,
    val placeLabel: String = "",
    val placeAddress: String = "",
    val expenseId: String? = null, // null = add, non-null = edit existing
    // Optional payer override (null = use current user)
    val authorId: String? = null,
    val authorNickname: String? = null,
    val authorAvatarId: String? = null
)

data class NoteDraft(
    val text: String,
    val noteId: String? = null   // null = add, non-null = edit existing; its author stays the same
)
