package com.wergogo.travelnote.ui.addexpense

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.wergogo.travelnote.data.model.ExpenseCategory
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A money field shows the trip's currency before the amount. */
@RunWith(RobolectricTestRunner::class)
class MoneyFieldTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the amount shows the trip's currency symbol`() {
        compose.setContent {
            TravelnoteTheme {
                AddExpenseContent(
                    isEditMode = false,
                    category = ExpenseCategory.FOOD,
                    onCategoryChange = {},
                    amount = "12.50",
                    onAmountChange = {},
                    currency = "EUR",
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

        compose.onNodeWithText("€", substring = true, useUnmergedTree = true).assertExists()
    }
}
