package com.wergogo.travelnote.ui.tripoverview

import com.wergogo.travelnote.data.model.Event

/** One line of the trip page's agenda. */
sealed interface ItineraryItem {
    /** A day with its own row: one with plans, or today. */
    data class Day(val dateKey: String, val plans: List<Event>, val isToday: Boolean) : ItineraryItem

    /** Consecutive days with nothing planned, folded into one line. */
    data class EmptyRun(val firstDateKey: String, val lastDateKey: String, val days: Int) : ItineraryItem
}

/**
 * The trip's days in order, with each run of days that have no plans folded into one line, so a
 * long, half-planned trip stays short. Today ([todayKey]) always keeps its own row.
 */
fun itinerary(dateKeys: List<String>, plans: Map<String, List<Event>>, todayKey: String?): List<ItineraryItem> {
    val items = mutableListOf<ItineraryItem>()
    val run = mutableListOf<String>()
    fun closeRun() {
        if (run.isNotEmpty()) items += ItineraryItem.EmptyRun(run.first(), run.last(), run.size)
        run.clear()
    }
    for (key in dateKeys) {
        val dayPlans = plans[key].orEmpty()
        val isToday = key == todayKey
        if (dayPlans.isEmpty() && !isToday) {
            run += key
        } else {
            closeRun()
            items += ItineraryItem.Day(key, dayPlans, isToday)
        }
    }
    closeRun()
    return items
}
