package com.wergogo.travelnote.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow

/** The app's top bar. [titleVisible] fades the title in and out, for a page whose headline names it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    titleVisible: Boolean = true,
    actions: @Composable () -> Unit = {}
) {
    TopAppBar(
        title = {
            AnimatedVisibility(visible = titleVisible, enter = fadeIn(), exit = fadeOut()) {
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            }
        },
        actions = { actions() },
        // Same sand as the page, so the bar and the content read as one surface (design A).
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
    )
}

enum class BottomNavTab { TRIPS, PROFILE }

@Composable
fun TravelNoteBottomNav(
    selected: BottomNavTab,
    onTripsClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // The chosen tab's label stays dark: coral words on the bar would be too faint to read.
    val colors = NavigationBarItemDefaults.colors(selectedTextColor = MaterialTheme.colorScheme.onSurface)
    NavigationBar(modifier = modifier) {
        NavigationBarItem(
            selected = selected == BottomNavTab.TRIPS,
            onClick = onTripsClick,
            // A suitcase, filled when chosen (the label below names it).
            icon = {
                Icon(
                    if (selected == BottomNavTab.TRIPS) Icons.Filled.Luggage else Icons.Outlined.Luggage,
                    contentDescription = null
                )
            },
            label = { Text("Trips") },
            colors = colors
        )
        NavigationBarItem(
            selected = selected == BottomNavTab.PROFILE,
            onClick = onProfileClick,
            icon = {
                Icon(
                    if (selected == BottomNavTab.PROFILE) Icons.Filled.Person else Icons.Outlined.Person,
                    contentDescription = null
                )
            },
            label = { Text("Profile") },
            colors = colors
        )
    }
}
