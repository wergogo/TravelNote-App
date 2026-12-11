package com.wergogo.travelnote.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private val DAY_LABEL = DateTimeFormatter.ofPattern("MM/dd")
// English month names, like the rest of the app, whatever the device language.
private val SHORT_DATE = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val FIELD_DATE = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
private val FIELD_DATE_WITH_YEAR = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH)

/** A trip day for display: "2026-07-28" → "07/28". Unreadable keys are shown as stored. */
fun dayLabel(dateKey: String): String = try {
    LocalDate.parse(dateKey).format(DAY_LABEL)
} catch (_: DateTimeParseException) {
    dateKey
}

/** A trip day's weekday for display: "2026-07-28" → "Tue", in English like the rest of the app. */
fun weekdayLabel(dateKey: String): String = try {
    LocalDate.parse(dateKey).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
} catch (_: DateTimeParseException) {
    ""
}

/** A trip's dates for display: "Jul 28 – Aug 13". If either date is unreadable, both are shown as stored. */
fun tripDateRangeLabel(startDate: String, endDate: String): String = try {
    "${LocalDate.parse(startDate).format(SHORT_DATE)} – ${LocalDate.parse(endDate).format(SHORT_DATE)}"
} catch (_: DateTimeParseException) {
    "$startDate – $endDate"
}

/** Every day of a trip as "yyyy-MM-dd", start and end included; empty if the range is invalid. */
fun generateDateKeys(startDate: String, endDate: String): List<String> {
    return try {
        val start = LocalDate.parse(startDate)
        val end = LocalDate.parse(endDate)
        generateSequence(start) { it.plusDays(1) }
            .takeWhile { !it.isAfter(end) }
            .map { it.toString() }
            .toList()
    } catch (_: DateTimeParseException) {
        emptyList()
    }
}

/** What to fix in a trip's "yyyy-MM-dd" date range, worded as what to do; null if it's valid. */
fun tripDatesError(startDate: String, endDate: String): String? {
    if (startDate.isBlank() || endDate.isBlank()) return "Choose the trip's dates"
    return try {
        if (LocalDate.parse(endDate).isBefore(LocalDate.parse(startDate))) {
            "End the trip on or after its first day"
        } else {
            null
        }
    } catch (_: DateTimeParseException) {
        "Choose the trip's dates again"
    }
}

/** Where today falls against a trip's dates. */
sealed interface TripPhase {
    data class Before(val daysToGo: Int) : TripPhase
    data class During(val day: Int, val totalDays: Int) : TripPhase
    data class After(val endDate: LocalDate) : TripPhase
}

/** The trip's phase on [today]; null if a date is unreadable or the range is reversed. */
fun tripPhase(startDate: String, endDate: String, today: LocalDate): TripPhase? = try {
    val start = LocalDate.parse(startDate)
    val end = LocalDate.parse(endDate)
    when {
        end.isBefore(start) -> null
        today.isBefore(start) -> TripPhase.Before(ChronoUnit.DAYS.between(today, start).toInt())
        today.isAfter(end) -> TripPhase.After(end)
        else -> TripPhase.During(
            day = ChronoUnit.DAYS.between(start, today).toInt() + 1,
            totalDays = ChronoUnit.DAYS.between(start, end).toInt() + 1
        )
    }
} catch (_: DateTimeParseException) {
    null
}

/** "Starts in 7 days", "Starts tomorrow", "Day 5 of 12", "Ended Jun 27". */
fun tripPhaseLabel(phase: TripPhase): String = when (phase) {
    is TripPhase.Before -> if (phase.daysToGo == 1) "Starts tomorrow" else "Starts in ${phase.daysToGo} days"
    is TripPhase.During -> "Day ${phase.day} of ${phase.totalDays}"
    is TripPhase.After -> "Ended ${phase.endDate.format(SHORT_DATE)}"
}

/**
 * A trip date in the trip form's fields: "Sat, Aug 1", with the year when it isn't [today]'s
 * ("Sat, Aug 1, 2027"). Blank stays blank; an unreadable date shows as stored.
 */
fun tripFieldDate(dateKey: String, today: LocalDate): String {
    if (dateKey.isBlank()) return ""
    return try {
        val date = LocalDate.parse(dateKey)
        date.format(if (date.year == today.year) FIELD_DATE else FIELD_DATE_WITH_YEAR)
    } catch (_: DateTimeParseException) {
        dateKey
    }
}

/** A "yyyy-MM-dd" day as the date picker counts it (UTC midnight, in millis); null if unreadable. */
fun dateKeyToPickerMillis(dateKey: String): Long? = try {
    LocalDate.parse(dateKey).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
} catch (_: DateTimeParseException) {
    null
}

/** A day picked in the date picker (UTC millis) as "yyyy-MM-dd". */
fun pickerMillisToDateKey(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
