package com.wergogo.travelnote.data.model

/** What an event is. Every type except [ACTIVITY] is a journey from A to B: a "route". */
enum class EventType {
    ACTIVITY, FLIGHT, TRAIN, BUS, FERRY, CAR;

    val isRoute: Boolean get() = this != ACTIVITY

    companion object {
        /** Reads a stored "flight", "train" …; anything else, or nothing, is an activity, as in 1.0.2. */
        fun fromStored(value: String?): EventType =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: ACTIVITY
    }
}

enum class ExpenseCategory {
    FOOD, TRANSPORT, SHOPPING, ACCOMMODATION, OTHER;

    /** The category as people read it. Accommodation reads "Stay", like its card on the day screen. */
    fun displayName(): String =
        if (this == ACCOMMODATION) "Stay" else name.lowercase().replaceFirstChar { it.uppercase() }
}

enum class TripVisibility { OPEN, LOCKED }

data class UserProfile(
    val id: String = "",
    val email: String = "",
    val nickname: String = "",
    val avatarId: String = "avatar_01",
    val createdAt: Long = 0L
)

data class Trip(
    val id: String = "",
    val name: String = "",
    val destination: String = "",
    val startDate: String = "",   // "yyyy-MM-dd"
    val endDate: String = "",     // "yyyy-MM-dd"
    val totalBudget: Double = 0.0,
    val currency: String = "USD",
    val visibility: TripVisibility = TripVisibility.OPEN,
    val joinCode: String = "",
    val coverId: String = "cover_mountains",
    val ownerId: String = "",
    val memberIds: List<String> = emptyList(),
    val createdAt: Long = 0L
)

data class Member(
    val userId: String = "",
    val nickname: String = "",
    val avatarId: String = "avatar_01",
    val role: String = "member",  // "owner" | "member"
    val joinedAt: Long = 0L
)

data class Day(
    val date: String = "",         // "yyyy-MM-dd"
    val stayName: String = "",
    val stayCost: Double = 0.0
)

data class Event(
    val id: String = "",
    val type: EventType = EventType.ACTIVITY,
    val time: String = "",         // "HH:mm"
    val cost: Double = 0.0,
    // Route fields (flight, train, bus, ferry, car)
    val departFrom: String = "",
    val arriveAt: String = "",
    val carrier: String = "",          // operator and number, e.g. "TGV 6611"
    val arrivalTime: String = "",      // "HH:mm", optional
    val arrivesNextDay: Boolean = false,
    val booking: String = "",          // booking code or seat, optional
    // Activity fields (a route also stores a readable title, which 1.0.2 shows)
    val title: String = "",
    val locationName: String = "",     // place name, or text typed by hand
    val lat: Double? = null,           // set when the place was picked
    val lng: Double? = null,
    val placeAddress: String = "",
    // Author snapshot
    val authorId: String = "",
    val authorNickname: String = "",
    val authorAvatarId: String = "",
    val createdAt: Long = 0L
)

data class Expense(
    val id: String = "",
    val category: ExpenseCategory = ExpenseCategory.OTHER,
    val amount: Double = 0.0,
    val description: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    val placeLabel: String = "",       // place name (older entries: "48.8462, 2.3464")
    val placeAddress: String = "",
    val authorId: String = "",
    val authorNickname: String = "",
    val authorAvatarId: String = "",
    val createdAt: Long = 0L
)

data class Note(
    val id: String = "",
    val text: String = "",
    val authorId: String = "",
    val authorNickname: String = "",
    val authorAvatarId: String = "",
    val createdAt: Long = 0L
)
