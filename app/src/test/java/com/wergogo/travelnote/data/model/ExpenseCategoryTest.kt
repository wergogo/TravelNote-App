package com.wergogo.travelnote.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ExpenseCategoryTest {

    @Test
    fun `categories read as words, and accommodation reads Stay like its card`() {
        assertEquals(
            listOf("Food", "Transport", "Shopping", "Stay", "Other"),
            ExpenseCategory.entries.map { it.displayName() }
        )
    }
}
