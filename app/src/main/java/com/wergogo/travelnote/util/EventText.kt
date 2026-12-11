package com.wergogo.travelnote.util

import com.wergogo.travelnote.data.model.Event

/** What an event is, in a few words: "Paris → Lyon" for a route, the title for an activity. */
fun Event.headline(): String = if (type.isRoute) "$departFrom → $arriveAt" else title

/**
 * The line under [headline]: "TGV 6611 · arrives 10:06 · QX7R2" for a route, leaving out blank
 * parts, or the place for an activity. The arrival shows in the phone's 12- or 24-hour style.
 */
fun Event.detail(is24Hour: Boolean): String {
    if (!type.isRoute) return locationName
    val arrives = displayTime(arrivalTime, is24Hour)
    val arrival = when {
        arrivalTime.isBlank() -> ""
        arrivesNextDay -> "arrives $arrives (+1 day)"
        else -> "arrives $arrives"
    }
    return listOf(carrier, arrival, booking)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" · ")
}
