package com.wergogo.travelnote.ui.createtrip

import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import com.wergogo.travelnote.util.dateKeyToPickerMillis
import com.wergogo.travelnote.util.pickerMillisToDateKey

/**
 * A trip's first and last day in one dialog: Material's date range picker, opening on the trip's
 * dates (this month for a new trip), so the end can't come before the start. OK keeps the range;
 * a single day picked is a one-day trip.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDatesDialog(
    startDate: String,
    endDate: String,
    onPick: (start: String, end: String) -> Unit,
    onDismiss: () -> Unit
) {
    val start = dateKeyToPickerMillis(startDate)
    val end = dateKeyToPickerMillis(endDate)?.takeIf { start != null && it >= start }
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = start,
        initialSelectedEndDateMillis = end,
        initialDisplayedMonthMillis = start
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedStartDateMillis?.let { first ->
                        onPick(pickerMillisToDateKey(first), pickerMillisToDateKey(state.selectedEndDateMillis ?: first))
                    }
                },
                enabled = state.selectedStartDateMillis != null
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        DateRangePicker(state = state)
    }
}
