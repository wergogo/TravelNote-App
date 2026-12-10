package com.wergogo.travelnote.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * A form's Save button, pinned under the form and lifted above the keyboard (or the navigation
 * bar), so it can always be reached while typing. Why the last save failed sits just above it.
 * Goes in the form's Scaffold as its bottomBar; the form above scrolls.
 */
@Composable
fun FormSaveBar(text: String, onClick: () -> Unit, enabled: Boolean = true, errorMessage: String? = null) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (errorMessage != null) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                PrimaryButton(text = text, onClick = onClick, enabled = enabled)
            }
        }
    }
}

/**
 * Leaving a form with something typed in it asks first: [title] ("Discard this plan?") with
 * Discard and Keep editing. Covers the system Back as well as the top bar's arrow, which should
 * call the returned function. Without changes it leaves at once ([onLeave]).
 */
@Composable
fun rememberDiscardGuard(hasChanges: Boolean, title: String, onLeave: () -> Unit): () -> Unit {
    var asking by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = hasChanges) { asking = true }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(title) },
            confirmButton = {
                TextButton(onClick = { asking = false; onLeave() }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }) { Text("Keep editing") }
            }
        )
    }
    return { if (hasChanges) asking = true else onLeave() }
}
