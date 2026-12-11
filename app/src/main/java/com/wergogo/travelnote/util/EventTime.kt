package com.wergogo.travelnote.util

import com.wergogo.travelnote.data.model.Event
import java.time.LocalTime
import java.util.Locale

private val TIME_OF_DAY = Regex("""(\d{1,2}):(\d{2})""")

/** Minutes since midnight for an "H:mm" or "HH:mm" time, or null if it isn't a valid time of day. */
fun minutesOfDay(time: String): Int? {
    val match = TIME_OF_DAY.matchEntire(time.trim()) ?: return null
    val hours = match.groupValues[1].toInt()
    val minutes = match.groupValues[2].toInt()
    if (hours > 23 || minutes > 59) return null
    return hours * 60 + minutes
}

/** "9:03" → "09:03", so times also sort correctly as text; null if [raw] isn't a valid time of day. */
fun normalizeTime(raw: String): String? =
    minutesOfDay(raw)?.let { String.format(Locale.ROOT, "%02d:%02d", it / 60, it % 60) }

/**
 * Earliest event first, by actual time of day. Times saved before 1.0.2 may be unpadded ("9:03"),
 * so they're compared as numbers, not text. Unreadable times go last; ties keep creation order.
 */
val EventChronology: Comparator<Event> =
    compareBy<Event> { minutesOfDay(it.time) ?: Int.MAX_VALUE }.thenBy { it.createdAt }

private const val MINUTES_PER_DAY = 24 * 60

private fun hhmm(minutes: Int) = String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60)

/** A new plan's time: [now] rounded up to the next 5 minutes ("14:07" → "14:10"; 23:58 → "00:00"). */
fun defaultPlanTime(now: LocalTime): String {
    val minutes = now.hour * 60 + now.minute
    return hhmm(((minutes + 4) / 5 * 5) % MINUTES_PER_DAY)
}

/** One hour after [time], wrapping past midnight; where a route's arrival picker opens. */
fun oneHourAfter(time: String): String? = minutesOfDay(time)?.let { hhmm((it + 60) % MINUTES_PER_DAY) }

/** True when the arrival is earlier in the day than the departure, so it must be the next day. */
fun crossesMidnight(departure: String, arrival: String): Boolean {
    val leaves = minutesOfDay(departure) ?: return false
    val arrives = minutesOfDay(arrival) ?: return false
    return arrives < leaves
}

/** A picked hour and minute as stored: "08:05". */
fun timeOfDay(hour: Int, minute: Int): String = hhmm(hour * 60 + minute)

/** A stored "HH:mm" time in the phone's style: "08:10", or "8:10 AM". Unreadable times show as stored. */
fun displayTime(time: String, is24Hour: Boolean): String {
    val (clock, period) = displayTimeParts(time, is24Hour)
    return if (period.isEmpty()) clock else "$clock $period"
}

/** [displayTime] as the clock and "AM" or "PM" (blank in 24-hour style), to set on two lines. */
fun displayTimeParts(time: String, is24Hour: Boolean): Pair<String, String> {
    val minutes = minutesOfDay(time) ?: return time to ""
    if (is24Hour) return hhmm(minutes) to ""
    val hour = minutes / 60
    val twelve = if (hour % 12 == 0) 12 else hour % 12
    return String.format(Locale.ROOT, "%d:%02d", twelve, minutes % 60) to (if (hour < 12) "AM" else "PM")
}
