package com.wergogo.travelnote.ui.addexpense

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.data.model.ExpenseCategory
import com.wergogo.travelnote.data.model.Member
import com.wergogo.travelnote.ui.components.AppTopBar
import com.wergogo.travelnote.ui.components.OptionGrid
import com.wergogo.travelnote.ui.components.PayerSelector
import com.wergogo.travelnote.ui.components.PrimaryButton
import com.wergogo.travelnote.ui.components.expenseCategoryOptions
import com.wergogo.travelnote.ui.places.PlacePickerDialog
import com.wergogo.travelnote.ui.theme.TravelnoteTheme

@Composable
fun AddExpenseSheet(
    tripId: String,
    dateKey: String,
    expenseId: String?,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val app = LocalContext.current.applicationContext as TravelNoteApplication
    val vm: AddExpenseViewModel = viewModel(key = "$tripId/$dateKey/${expenseId ?: "new"}") {
        AddExpenseViewModel(
            app.container.dayRepository,
            app.container.tripRepository,
            app.container.authRepository,
            tripId, dateKey, expenseId
        )
    }
    val members by vm.members.collectAsState()
    LaunchedEffect(vm.saved) { if (vm.saved) onSaved() }

    var choosingPlace by rememberSaveable { mutableStateOf(false) }
    if (choosingPlace) {
        PlacePickerDialog(
            onPick = { vm.usePlace(it); choosingPlace = false },
            onDismiss = { choosingPlace = false }
        )
    }

    AddExpenseContent(
        isEditMode = vm.isEditMode,
        category = vm.category,
        onCategoryChange = { vm.category = it },
        amount = vm.amount,
        onAmountChange = { vm.amount = it },
        description = vm.description,
        onDescriptionChange = { vm.description = it },
        placeLabel = vm.placeLabel,
        placeAddress = vm.placeAddress,
        members = members,
        selectedPayerId = vm.selectedPayerId,
        selectedPayerNickname = vm.selectedPayerNickname,
        onPayerSelected = { vm.selectPayer(it) },
        errorMessage = vm.errorMessage,
        isLoading = vm.isLoading,
        onChoosePlace = { choosingPlace = true },
        onClearPlace = vm::clearPlace,
        onSave = vm::submit,
        onBack = onBack
    )
}

@Composable
internal fun AddExpenseContent(
    isEditMode: Boolean,
    category: ExpenseCategory,
    onCategoryChange: (ExpenseCategory) -> Unit,
    amount: String,
    onAmountChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    placeLabel: String,
    placeAddress: String = "",
    members: List<Member> = emptyList(),
    selectedPayerId: String = "",
    selectedPayerNickname: String = "",
    onPayerSelected: (Member) -> Unit = {},
    errorMessage: String?,
    isLoading: Boolean,
    onChoosePlace: () -> Unit,
    onClearPlace: () -> Unit = {},
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            AppTopBar(
                if (isEditMode) "Edit Expense" else "Add Expense",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Category selector: every category visible at once, no scrolling
            Text("Category", style = MaterialTheme.typography.labelLarge)
            OptionGrid(
                options = expenseCategoryOptions(),
                selected = category,
                onSelect = onCategoryChange
            )

            // Amount field
            OutlinedTextField(
                value = amount,
                onValueChange = onAmountChange,
                label = { Text("Amount") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Description field
            OutlinedTextField(
                value = description,
                onValueChange = onDescriptionChange,
                label = { Text("Description (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Place: a named spot from the picker, or just the position
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    if (placeLabel.isBlank()) {
                        Text("No place", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text(placeLabel, style = MaterialTheme.typography.bodyMedium)
                        if (placeAddress.isNotBlank()) {
                            Text(placeAddress, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (placeLabel.isNotBlank()) TextButton(onClick = onClearPlace) { Text("Remove") }
                TextButton(onClick = onChoosePlace) { Text(if (placeLabel.isBlank()) "Add place" else "Change") }
            }

            // Payer selector
            if (members.size > 1) {
                PayerSelector(
                    members = members,
                    selectedPayerId = selectedPayerId,
                    selectedPayerNickname = selectedPayerNickname,
                    onPayerSelected = onPayerSelected
                )
            }

            // Error message
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Save button
            PrimaryButton(
                text = if (isEditMode) "Save Expense" else "Add Expense",
                enabled = !isLoading,
                onClick = onSave
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddExpenseSheetPreview() {
    TravelnoteTheme {
        AddExpenseContent(
            isEditMode = false,
            category = ExpenseCategory.FOOD,
            onCategoryChange = {},
            amount = "42.50",
            onAmountChange = {},
            description = "Dinner at Le Comptoir",
            onDescriptionChange = {},
            placeLabel = "Le Comptoir du Panthéon",
            placeAddress = "5 Rue Soufflot, 75005 Paris",
            members = listOf(
                Member(userId = "me", nickname = "Alice", avatarId = "avatar_01", role = "owner"),
                Member(userId = "u2", nickname = "Bob", avatarId = "avatar_03", role = "member")
            ),
            selectedPayerId = "me",
            selectedPayerNickname = "Alice",
            errorMessage = null,
            isLoading = false,
            onChoosePlace = {},
            onSave = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AddExpenseSheetEmptyPreview() {
    TravelnoteTheme {
        AddExpenseContent(
            isEditMode = false,
            category = ExpenseCategory.OTHER,
            onCategoryChange = {},
            amount = "",
            onAmountChange = {},
            description = "",
            onDescriptionChange = {},
            placeLabel = "",
            errorMessage = null,
            isLoading = false,
            onChoosePlace = {},
            onSave = {},
            onBack = {}
        )
    }
}

/** The largest font on a small phone: the category grid drops to two columns, so "Shopping" fits. */
@Preview(showBackground = true, widthDp = 360, heightDp = 640, fontScale = 2f)
@Composable
private fun AddExpenseLargeFontPreview() {
    TravelnoteTheme {
        AddExpenseContent(
            isEditMode = false,
            category = ExpenseCategory.ACCOMMODATION,
            onCategoryChange = {},
            amount = "120.00",
            onAmountChange = {},
            description = "Hotel Diamante K",
            onDescriptionChange = {},
            placeLabel = "",
            errorMessage = null,
            isLoading = false,
            onChoosePlace = {},
            onSave = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EditExpenseSheetPreview() {
    TravelnoteTheme {
        AddExpenseContent(
            isEditMode = true,
            category = ExpenseCategory.TRANSPORT,
            onCategoryChange = {},
            amount = "15.00",
            onAmountChange = {},
            description = "Metro pass",
            onDescriptionChange = {},
            placeLabel = "Gare du Nord, Paris",
            errorMessage = null,
            isLoading = false,
            onChoosePlace = {},
            onSave = {},
            onBack = {}
        )
    }
}
