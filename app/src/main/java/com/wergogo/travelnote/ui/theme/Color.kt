package com.wergogo.travelnote.ui.theme

import androidx.compose.ui.graphics.Color

// Primary — deep teal
val Primary = Color(0xFF0F6E6E)
val OnPrimary = Color(0xFFFFFFFF)
val PrimaryContainer = Color(0xFF9FF0EC)
val OnPrimaryContainer = Color(0xFF00201F)

// Secondary — warm coral (used for FAB, CTAs, spend accent)
val Secondary = Color(0xFFE76F51)
// Dark brown on coral (5.5:1): white on coral is 3.1:1, too faint for words.
val OnSecondary = Color(0xFF3B0A00)

// Secondary container — light coral, for selected chips and tonal buttons
val SecondaryContainer = Color(0xFFFFDBD1)
val OnSecondaryContainer = Color(0xFF3B0A00)

// Tertiary — transport teal
val Tertiary = Color(0xFF2A9D8F)
val OnTertiary = Color(0xFFFFFFFF)
val TertiaryContainer = Color(0xFFC8EEE8)
val OnTertiaryContainer = Color(0xFF00201C)

// Backgrounds
val Background = Color(0xFFFBF8F4)   // warm off-white / sand
val Surface = Color(0xFFFFFFFF)
val SurfaceVariant = Color(0xFFEFEAE2)
// Card and sheet surfaces: sand tints instead of Material's default lavender
val SurfaceContainerLowest = Color(0xFFFFFFFF)
val SurfaceContainerLow = Color(0xFFF8F5F0)
val SurfaceContainer = Color(0xFFF4F0EA)
val SurfaceContainerHigh = Color(0xFFF1ECE5)
val SurfaceContainerHighest = Color(0xFFEDE7DF)
val Outline = Color(0xFF8A8479)
val OutlineVariant = Color(0xFFD9D2C7)

// Text
val OnSurface = Color(0xFF1C1B17)
val OnSurfaceVariant = Color(0xFF6B665C)  // muted text

// Semantic
val Success = Color(0xFF2E7D5B)   // under budget
val Warning = Color(0xFFBA3E0C)   // over budget: 4.6:1 on the spent card, so small words can use it
val Error = Color(0xFFB3261E)

// Category chip colors
val CategoryFood = Color(0xFFE76F51)
val CategoryTransport = Color(0xFF2A9D8F)
val CategoryShopping = Color(0xFF9C6ADE)
val CategoryStay = Color(0xFF0F6E6E)
val CategoryOther = Color(0xFF6B665C)

// Deeper shades of the lighter category colours, for icons. They keep 3.6:1 or more on white,
// on a pale tint of their own colour and on the selected fill (icons need 3:1). Stay and Other
// are dark enough already.
val CategoryFoodIcon = Color(0xFFBB5A42)
val CategoryTransportIcon = Color(0xFF238478)
val CategoryShoppingIcon = Color(0xFF8E60CA)

// Fill of a selected entry while selecting: light coral like the selection bar, and light
// enough for muted text (4.7:1) and the category icons.
val SelectedContainer = Color(0xFFFFE4DC)
