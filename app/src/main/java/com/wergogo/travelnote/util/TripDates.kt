package com.wergogo.travelnote.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.TextStyle
import java.util.Locale

private val DAY_LABEL = DateTimeFormatter.ofPattern("MM/dd")
private val SHORT_DATE = DateTimeFormatter.ofPattern("MMM d")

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

/** Validation message for a trip's "yyyy-MM-dd" date range, or null if it's valid. */
fun tripDatesError(startDate: String, endDate: String): String? {
    if (startDate.isBlank() || endDate.isBlank()) return "Dates are required"
    return try {
        if (LocalDate.parse(endDate).isBefore(LocalDate.parse(startDate))) {
            "End date cannot be before start date"
        } else {
            null
        }
    } catch (_: DateTimeParseException) {
        "Invalid date format"
    }
}
