package com.wergogo.travelnote.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wergogo.travelnote.ui.theme.TravelnoteTheme

/**
 * Where an entry happened, as one field on the plan and expense forms: the place's name and
 * address, or [label] while there's none. Tapping it opens the place picker ([onChoose]); the ✕
 * removes the place ([onClear]). It's outlined like the text fields around it.
 */
@Composable
fun PlaceField(
    name: String,
    address: String,
    onChoose: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Place (optional)"
) {
    val hasPlace = name.isNotBlank()
    Surface(
        shape = OutlinedTextFieldDefaults.shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clickable(onClickLabel = "Choose a place", role = Role.Button, onClick = onChoose)
                    .padding(start = 12.dp, top = 8.dp, end = 4.dp, bottom = 8.dp)
            ) {
                Icon(
                    Icons.Outlined.Place,
                    contentDescription = null,
                    tint = if (hasPlace) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    if (hasPlace) {
                        Text("Place", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (address.isNotBlank()) {
                            Text(
                                address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (hasPlace) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Default.Close, contentDescription = "Remove place")
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun PlaceFieldPreview() {
    TravelnoteTheme {
        Column(Modifier.padding(16.dp)) {
            PlaceField(name = "", address = "", onChoose = {}, onClear = {})
            Spacer(Modifier.height(12.dp))
            PlaceField(name = "Le Comptoir du Panthéon", address = "5 Rue Soufflot, 75005 Paris", onChoose = {}, onClear = {})
            Spacer(Modifier.height(12.dp))
            PlaceField(name = "Grandma's house", address = "", onChoose = {}, onClear = {})
        }
    }
}
