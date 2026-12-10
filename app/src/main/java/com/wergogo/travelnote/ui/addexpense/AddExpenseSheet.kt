package com.wergogo.travelnote.ui.addexpense

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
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
import com.wergogo.travelnote.ui.components.FormSaveBar
import com.wergogo.travelnote.ui.components.OptionGrid
import com.wergogo.travelnote.ui.components.PayerSelector
import com.wergogo.travelnote.ui.components.PlaceField
import com.wergogo.travelnote.ui.components.PrimaryButton
import com.wergogo.travelnote.ui.components.expenseCategoryOptions
import com.wergogo.travelnote.ui.components.rememberDiscardGuard
import com.wergogo.travelnote.ui.components.supportingError
import com.wergogo.travelnote.ui.places.PlacePickerDialog
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import com.wergogo.travelnote.util.currencyPrefix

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
        onAmountChange = { vm.amount = it; vm.amountEdited() },
        currency = vm.currency,
        description = vm.description,
        onDescriptionChange = { vm.description = it },
        placeLabel = vm.placeLabel,
        placeAddress = vm.placeAddress,
        members = members,
        selectedPayerId = vm.selectedPayerId,
        selectedPayerNickname = vm.selectedPayerNickname,
        onPayerSelected = { vm.selectPayer(it) },
        errorMessage = vm.errorMessage,
        amountError = vm.amountError,
        hasChanges = vm.hasChanges,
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
    currency: String = "",               // the trip's, for the amount field's symbol
    description: String,
    onDescriptionChange: (String) -> Unit,
    placeLabel: String,
    placeAddress: String = "",
    members: List<Member> = emptyList(),
    selectedPayerId: String = "",
    selectedPayerNickname: String = "",
    onPayerSelected: (Member) -> Unit = {},
    errorMessage: String?,
    amountError: String? = null,
    hasChanges: Boolean = false,         // leaving then asks first
    isLoading: Boolean,
    onChoosePlace: () -> Unit,
    onClearPlace: () -> Unit = {},
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    val leave = rememberDiscardGuard(hasChanges, if (isEditMode) "Discard your changes?" else "Discard this expense?", onBack)
    // After a save that found a problem with the amount, scroll back up to it.
    val amountInView = remember { BringIntoViewRequester() }
    LaunchedEffect(amountError) { if (amountError != null) amountInView.bringIntoView() }

    Scaffold(
        topBar = {
            AppTopBar(
                if (isEditMode) "Edit expense" else "New expense",
                onBack = leave
            )
        },
        // Save stays in reach under the form, above the keyboard.
        bottomBar = {
            FormSaveBar(if (isEditMode) "Save" else "Add expense", onSave, enabled = !isLoading, errorMessage = errorMessage)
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
                prefix = currencyPrefix(currency).takeIf { it.isNotEmpty() }?.let { { Text(it) } },
                isError = amountError != null,
                supportingText = supportingError(amountError),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().bringIntoViewRequester(amountInView)
            )

            // Description field
            OutlinedTextField(
                value = description,
                onValueChange = onDescriptionChange,
                label = { Text("Description (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Place: the same field as a plan's, a named spot from the picker
            PlaceField(
                name = placeLabel,
                address = placeAddress,
                onChoose = onChoosePlace,
                onClear = onClearPlace
            )

            // Payer selector
            if (members.size > 1) {
                PayerSelector(
                    members = members,
                    selectedPayerId = selectedPayerId,
                    selectedPayerNickname = selectedPayerNickname,
                    onPayerSelected = onPayerSelected
                )
            }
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
            currency = "EUR",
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
