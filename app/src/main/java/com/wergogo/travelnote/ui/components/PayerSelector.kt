package com.wergogo.travelnote.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wergogo.travelnote.data.model.Member
import com.wergogo.travelnote.util.DefaultImages

/**
 * Who paid, as a dropdown of the trip's members. "Paid by" is the field's own label, so TalkBack
 * reads it with the name, and the payer's avatar sits inside the field.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayerSelector(
    members: List<Member>,
    selectedPayerId: String,
    selectedPayerNickname: String,
    onPayerSelected: (Member) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val payerAvatarId = members.find { it.userId == selectedPayerId }?.avatarId

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedPayerNickname,
            onValueChange = {},
            readOnly = true,
            label = { Text("Paid by") },
            leadingIcon = payerAvatarId?.let { avatarId -> { Avatar(avatarId, 24.dp) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            singleLine = true
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            members.forEach { member ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(member.avatarId, 28.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(member.nickname)
                        }
                    },
                    onClick = {
                        onPayerSelected(member)
                        expanded = false
                    }
                )
            }
        }
    }
}

/** A member's round avatar; decoration, since their name is always printed beside it. */
@Composable
private fun Avatar(avatarId: String, size: Dp) {
    Image(
        painter = painterResource(DefaultImages.avatar(avatarId)),
        contentDescription = null,
        modifier = Modifier
            .size(size)
            .clip(CircleShape),
        contentScale = ContentScale.Crop
    )
}
