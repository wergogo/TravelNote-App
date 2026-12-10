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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.wergogo.travelnote.ui.components.rememberDiscardGuard
import com.wergogo.travelnote.ui.components.rememberErrorScroll
import com.wergogo.travelnote.ui.components.supportingError
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import com.wergogo.travelnote.util.DefaultImages
import com.wergogo.travelnote.util.currencyPrefix
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import com.wergogo.travelnote.ui.components.FieldChrome
import com.wergogo.travelnote.ui.components.FieldPair
import com.wergogo.travelnote.ui.components.FormSaveBar
import com.wergogo.travelnote.ui.components.widestTextWidth
import com.wergogo.travelnote.util.tripFieldDate
import java.time.LocalDate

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
    var choosingDates by remember { mutableStateOf(false) }

    TripFormContent(
        title = "New trip",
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
        discardTitle = "Discard this trip?",
        isLoading = vm.isLoading,
        buttonText = "Create trip",
        onSubmit = vm::submit,
        onCoverClick = { showCoverPicker = true },
        onBack = onBack
    )

    // Start and end in one dialog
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

@Composable
internal fun TripFormContent(
    title: String,
    coverId: String,
    name: String,
    onNameChange: (String) -> Unit,
    destination: String,
    onDestinationChange: (String) -> Unit,
    startDate: String,
    endDate: String,
    onDatesClick: () -> Unit,
    totalBudget: String,
    onTotalBudgetChange: (String) -> Unit,
    currency: String,
    onCurrencyChange: (String) -> Unit,
    visibility: TripVisibility,
    onVisibilityChange: (TripVisibility) -> Unit,
    errorMessage: String?,
    fieldErrors: Map<TripField, String> = emptyMap(),
    hasChanges: Boolean = false,                   // leaving then asks first, with discardTitle
    discardTitle: String = "Discard your changes?",
    isLoading: Boolean,
    buttonText: String,
    onSubmit: () -> Unit,
    onCoverClick: () -> Unit,
    onBack: () -> Unit,
    today: LocalDate = LocalDate.now()   // dates in this year leave the year out
) {
    val leave = rememberDiscardGuard(hasChanges, discardTitle, onBack)
    // After a try that found problems, scroll to the first one.
    val scrollTo = rememberErrorScroll(TripField.entries, fieldErrors)
    Scaffold(
        topBar = { AppTopBar(title, onBack = leave) },
        // Create or Save stays in reach under the form, above the keyboard.
        bottomBar = { FormSaveBar(buttonText, onSubmit, enabled = !isLoading, errorMessage = errorMessage) }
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
                // A dark pill, so it reads on any cover.
                Surface(
                    onClick = onCoverClick,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, end = 14.dp, bottom = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Change cover", style = MaterialTheme.typography.labelLarge)
                    }
                }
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

            // 4. Dates: "Sat, Aug 1" on one line each, side by side when they fit, else stacked.
            //    Either opens one dialog for both; the message goes under both.
            val datesError = fieldErrors[TripField.DATES]
            val start = tripFieldDate(startDate, today)
            val end = tripFieldDate(endDate, today)
            FieldPair(
                fieldWidth = widestTextWidth(listOf("Start", "End", start, end), MaterialTheme.typography.bodyLarge) + FieldChrome,
                first = { modifier -> DateField("Start", start, datesError, onDatesClick, modifier) },
                second = { modifier -> DateField("End", end, datesError, onDatesClick, modifier) },
                modifier = Modifier.bringIntoViewRequester(scrollTo.getValue(TripField.DATES))
            )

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
        }
    }
}

/**
 * A trip date: tapping anywhere on it opens the dates dialog. The text field only gives the look;
 * the layer on top takes the tap and tells TalkBack the date, and any problem with it.
 */
@Composable
private fun DateField(label: String, value: String, error: String?, onClick: () -> Unit, modifier: Modifier) {
    Box(modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
            isError = error != null,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false }
                .clearAndSetSemantics { }
        )
        Box(
            Modifier
                .matchParentSize()
                .padding(top = 8.dp)   // the outline starts below the floating label
                .clip(OutlinedTextFieldDefaults.shape)
                .clickable(onClickLabel = "Choose the trip's dates", role = Role.Button, onClick = onClick)
                .semantics {
                    contentDescription = "$label, ${value.ifEmpty { "not set" }}"
                    if (error != null) error(error)
                }
        )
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
            endDate = "2026-08-10",
            onDatesClick = {},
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
            onBack = {},
            today = LocalDate.of(2026, 7, 1)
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
            endDate = "",
            onDatesClick = {},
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
            onBack = {},
            today = LocalDate.of(2026, 7, 1)
        )
    }
}

/** The largest font on a small phone: dates stay on one line, one above the other. */
@Preview(showBackground = true, widthDp = 360, heightDp = 640, fontScale = 2f)
@Composable
private fun CreateTripLargeFontPreview() {
    TravelnoteTheme {
        TripFormContent(
            title = "New trip",
            coverId = "cover_beach",
            name = "Summer Vacation",
            onNameChange = {},
            destination = "Bali, Indonesia",
            onDestinationChange = {},
            startDate = "2026-08-01",
            endDate = "2026-08-10",
            onDatesClick = {},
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
            onBack = {},
            today = LocalDate.of(2026, 7, 1)
        )
    }
}
