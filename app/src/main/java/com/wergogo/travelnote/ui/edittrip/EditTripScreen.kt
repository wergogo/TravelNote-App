package com.wergogo.travelnote.ui.edittrip

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.data.model.TripVisibility
import com.wergogo.travelnote.ui.components.CoverPicker
import com.wergogo.travelnote.ui.createtrip.TripField
import com.wergogo.travelnote.ui.createtrip.TripFormContent
import com.wergogo.travelnote.ui.createtrip.TripDatesDialog
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import java.time.LocalDate

@Composable
fun EditTripScreen(
    tripId: String,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val app = LocalContext.current.applicationContext as TravelNoteApplication
    val vm: EditTripViewModel = viewModel(key = tripId) {
        EditTripViewModel(app.container.tripRepository, tripId)
    }
    LaunchedEffect(vm.saved) { if (vm.saved) onSaved() }
    var showCoverPicker by remember { mutableStateOf(false) }
    var choosingDates by remember { mutableStateOf(false) }

    TripFormContent(
        title = "Edit trip",
        coverId = vm.coverId,
        name = vm.name,
        onNameChange = { vm.name = it; vm.fieldEdited(TripField.NAME) },
        destination = vm.destination,
        onDestinationChange = { vm.destination = it },
        startDate = vm.startDate,
        endDate = vm.endDate,
        onDatesClick = { choosingDates = true },
        totalBudget = vm.totalBudget,
        onTotalBudgetChange = { vm.totalBudget = it; vm.fieldEdited(TripField.BUDGET) },
        currency = vm.currency,
        onCurrencyChange = { vm.currency = it },
        visibility = vm.visibility,
        onVisibilityChange = { vm.visibility = it },
        errorMessage = vm.errorMessage,
        fieldErrors = vm.fieldErrors,
        hasChanges = vm.hasChanges,
        isLoading = vm.isLoading,
        buttonText = "Save changes",
        onSubmit = vm::submit,
        onCoverClick = { showCoverPicker = true },
        onBack = onBack
    )

    // Start and end in one dialog, opening on the trip's dates
    if (choosingDates) {
        TripDatesDialog(
            startDate = vm.startDate,
            endDate = vm.endDate,
            onPick = { start, end ->
                vm.startDate = start
                vm.endDate = end
                vm.fieldEdited(TripField.DATES)
                choosingDates = false
            },
            onDismiss = { choosingDates = false }
        )
    }

    // Cover picker
    if (showCoverPicker) {
        CoverPicker(
            selected = vm.coverId,
            onSelect = { vm.coverId = it; showCoverPicker = false },
            onDismiss = { showCoverPicker = false }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EditTripScreenPreview() {
    TravelnoteTheme {
        TripFormContent(
            title = "Edit trip",
            coverId = "cover_city",
            name = "Summer in Paris",
            onNameChange = {},
            destination = "Paris, France",
            onDestinationChange = {},
            startDate = "2026-07-01",
            endDate = "2026-07-10",
            onDatesClick = {},
            totalBudget = "3000",
            onTotalBudgetChange = {},
            currency = "EUR",
            onCurrencyChange = {},
            visibility = TripVisibility.OPEN,
            onVisibilityChange = {},
            errorMessage = null,
            isLoading = false,
            buttonText = "Save changes",
            onSubmit = {},
            onCoverClick = {},
            onBack = {},
            today = LocalDate.of(2026, 6, 1)
        )
    }
}
