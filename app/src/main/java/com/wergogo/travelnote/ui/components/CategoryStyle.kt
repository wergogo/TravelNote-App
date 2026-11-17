package com.wergogo.travelnote.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalActivity
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.data.model.ExpenseCategory
import com.wergogo.travelnote.ui.theme.CategoryFood
import com.wergogo.travelnote.ui.theme.CategoryOther
import com.wergogo.travelnote.ui.theme.CategoryShopping
import com.wergogo.travelnote.ui.theme.CategoryStay
import com.wergogo.travelnote.ui.theme.CategoryTransport
import com.wergogo.travelnote.ui.theme.Secondary

// One place for each category's color and icon, so chips, grids and lists always agree.

val ExpenseCategory.color: Color
    get() = when (this) {
        ExpenseCategory.FOOD -> CategoryFood
        ExpenseCategory.TRANSPORT -> CategoryTransport
        ExpenseCategory.SHOPPING -> CategoryShopping
        ExpenseCategory.ACCOMMODATION -> CategoryStay
        ExpenseCategory.OTHER -> CategoryOther
    }

val ExpenseCategory.icon: ImageVector
    get() = when (this) {
        ExpenseCategory.FOOD -> Icons.Default.Restaurant
        ExpenseCategory.TRANSPORT -> Icons.Default.DirectionsBus
        ExpenseCategory.SHOPPING -> Icons.Default.ShoppingBag
        ExpenseCategory.ACCOMMODATION -> Icons.Default.Hotel
        ExpenseCategory.OTHER -> Icons.Default.MoreHoriz
    }

val EventType.label: String
    get() = when (this) {
        EventType.ACTIVITY -> "Activity"
        EventType.FLIGHT -> "Flight"
    }

val EventType.color: Color
    get() = when (this) {
        EventType.ACTIVITY -> Secondary
        EventType.FLIGHT -> CategoryTransport
    }

val EventType.icon: ImageVector
    get() = when (this) {
        EventType.ACTIVITY -> Icons.Default.LocalActivity
        EventType.FLIGHT -> Icons.Default.Flight
    }
