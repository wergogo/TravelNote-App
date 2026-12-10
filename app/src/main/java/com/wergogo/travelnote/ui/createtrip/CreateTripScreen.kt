package com.wergogo.travelnote.ui.createtrip

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.data.model.TripVisibility
import com.wergogo.travelnote.ui.components.AppTopBar
import com.wergogo.travelnote.ui.components.CoverPicker
import com.wergogo.travelnote.ui.components.CurrencyPicker
import com.wergogo.travelnote.ui.components.PrimaryButton
import com.wergogo.travelnote.ui.components.rememberErrorScroll
import com.wergogo.travelnote.ui.components.supportingError
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import com.wergogo.travelnote.util.DefaultImages
import com.wergogo.travelnote.util.currencyPrefix

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTripScreen(
    onTripCreated: (String) -> Unit,  // receives tripId
    onBack: () -> Unit
) {
    val app = LocalContext.current.applicationContext as TravelNoteApplication
    val vm: CreateTripViewModel = viewModel {
        CreateTripViewModel(app.container.tripRepository)
    }
    LaunchedEffect(vm.createdTripId) { vm.createdTripId?.let(onTripCreated) }
    var showCoverPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf<String?>(null) }  // "start" or "end"

    TripFormContent(
        title = "New trip",
        coverId = vm.coverId,
        name = vm.name,
        onNameChange = { vm.name = it; vm.fieldEdited(TripField.NAME) },
        destination = vm.destination,
        onDestinationChange = { vm.destination = it },
        startDate = vm.startDate,
        onStartDateClick = { showDatePicker = "start" },
        endDate = vm.endDate,
        onEndDateClick = { showDatePicker = "end" },
        totalBudget = vm.totalBudget,
        onTotalBudgetChange = { vm.totalBudget = it; vm.fieldEdited(TripField.BUDGET) },
        currency = vm.currency,
        onCurrencyChange = { vm.currency = it },
        visibility = vm.visibility,
        onVisibilityChange = { vm.visibility = it },
        errorMessage = vm.errorMessage,
        fieldErrors = vm.fieldErrors,
        isLoading = vm.isLoading,
        buttonText = "Create trip",
        onSubmit = vm::submit,
        onCoverClick = { showCoverPicker = true },
        onBack = onBack
    )

    // Date picker dialog
    if (showDatePicker != null) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = null },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val formatted = java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneId.of("UTC"))
                            .toLocalDate()
                            .toString()  // "yyyy-MM-dd"
                        if (showDatePicker == "start") vm.startDate = formatted
                        else vm.endDate = formatted
                        vm.fieldEdited(TripField.DATES)
                    }
                    showDatePicker = null
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = null }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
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

@Composable
internal fun TripFormContent(
    title: String,
    coverId: String,
    name: String,
    onNameChange: (String) -> Unit,
    destination: String,
    onDestinationChange: (String) -> Unit,
    startDate: String,
    onStartDateClick: () -> Unit,
    endDate: String,
    onEndDateClick: () -> Unit,
    totalBudget: String,
    onTotalBudgetChange: (String) -> Unit,
    currency: String,
    onCurrencyChange: (String) -> Unit,
    visibility: TripVisibility,
    onVisibilityChange: (TripVisibility) -> Unit,
    errorMessage: String?,
    fieldErrors: Map<TripField, String> = emptyMap(),
    isLoading: Boolean,
    buttonText: String,
    onSubmit: () -> Unit,
    onCoverClick: () -> Unit,
    onBack: () -> Unit
) {
    // After a try that found problems, scroll to the first one.
    val scrollTo = rememberErrorScroll(TripField.entries, fieldErrors)
    Scaffold(
        topBar = { AppTopBar(title, onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Cover image preview + change button
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(MaterialTheme.shapes.medium)
            ) {
                Image(
                    painter = painterResource(DefaultImages.cover(coverId)),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                TextButton(
                    onClick = onCoverClick,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) { Text("Change cover", color = Color.White) }
            }

            // 2. Trip name
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text("Trip name") },
                isError = TripField.NAME in fieldErrors,
                supportingText = supportingError(fieldErrors[TripField.NAME]),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().bringIntoViewRequester(scrollTo.getValue(TripField.NAME))
            )

            // 3. Destination
            OutlinedTextField(
                value = destination,
                onValueChange = onDestinationChange,
                label = { Text("Destination") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // 4. Date row, with its message under both dates
            val datesError = fieldErrors[TripField.DATES]
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.bringIntoViewRequester(scrollTo.getValue(TripField.DATES))
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = {},
                        label = { Text("Start") },
                        readOnly = true,
                        isError = datesError != null,
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Pick start date"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { onStartDateClick() })
                }
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = {},
                        label = { Text("End") },
                        readOnly = true,
                        isError = datesError != null,
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Pick end date"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { onEndDateClick() })
                }
            }

            if (datesError != null) {
                Text(
                    datesError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }

            // 5. Budget row: the two fields share the width so "Currency" never wraps
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = totalBudget,
                    onValueChange = onTotalBudgetChange,
                    label = { Text("Budget") },
                    // Follows the currency chosen beside it.
                    prefix = currencyPrefix(currency).takeIf { it.isNotEmpty() }?.let { { Text(it) } },
                    isError = TripField.BUDGET in fieldErrors,
                    supportingText = supportingError(fieldErrors[TripField.BUDGET]),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.1f).bringIntoViewRequester(scrollTo.getValue(TripField.BUDGET))
                )
                CurrencyPicker(
                    currency = currency,
                    onCurrencyChange = onCurrencyChange,
                    modifier = Modifier.weight(1f)
                )
            }

            // 6. Who can join: one switch that says what it allows. The whole row toggles it.
            val open = visibility == TripVisibility.OPEN
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = open,
                        role = Role.Switch,
                        onValueChange = { onVisibilityChange(if (it) TripVisibility.OPEN else TripVisibility.LOCKED) }
                    )
                    .padding(vertical = 4.dp)
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Others can join with the code", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "The code is on the trip's Members page.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = open, onCheckedChange = null)
            }

            // 7. Why creating or saving failed (a field's own problem shows at that field)
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // 8. Submit button
            PrimaryButton(
                text = buttonText,
                enabled = !isLoading,
                onClick = onSubmit
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CreateTripScreenPreview() {
    TravelnoteTheme {
        TripFormContent(
            title = "New trip",
            coverId = "cover_beach",
            name = "Summer Vacation",
            onNameChange = {},
            destination = "Bali, Indonesia",
            onDestinationChange = {},
            startDate = "2026-08-01",
            onStartDateClick = {},
            endDate = "2026-08-10",
            onEndDateClick = {},
            totalBudget = "2500",
            onTotalBudgetChange = {},
            currency = "USD",
            onCurrencyChange = {},
            visibility = TripVisibility.OPEN,
            onVisibilityChange = {},
            errorMessage = null,
            isLoading = false,
            buttonText = "Create trip",
            onSubmit = {},
            onCoverClick = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CreateTripScreenEmptyPreview() {
    TravelnoteTheme {
        TripFormContent(
            title = "New trip",
            coverId = "cover_mountains",
            name = "",
            onNameChange = {},
            destination = "",
            onDestinationChange = {},
            startDate = "",
            onStartDateClick = {},
            endDate = "",
            onEndDateClick = {},
            totalBudget = "",
            onTotalBudgetChange = {},
            currency = "USD",
            onCurrencyChange = {},
            visibility = TripVisibility.OPEN,
            onVisibilityChange = {},
            errorMessage = null,
            isLoading = false,
            buttonText = "Create trip",
            onSubmit = {},
            onCoverClick = {},
            onBack = {}
        )
    }
}
