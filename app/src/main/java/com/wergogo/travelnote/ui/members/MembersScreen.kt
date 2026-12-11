package com.wergogo.travelnote.ui.members

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.data.model.Member
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.data.model.TripVisibility
import com.wergogo.travelnote.ui.components.AppTopBar
import com.wergogo.travelnote.ui.components.rememberJoinCodeCopier
import com.wergogo.travelnote.ui.theme.Success
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import com.wergogo.travelnote.util.DefaultImages
import com.wergogo.travelnote.util.formatMoney

@Composable
fun MembersScreen(
    tripId: String,
    onBack: () -> Unit,
    onTripLeft: () -> Unit
) {
    val app = LocalContext.current.applicationContext as TravelNoteApplication
    val vm: MembersViewModel = viewModel(key = tripId) {
        MembersViewModel(app.container.authRepository, app.container.tripRepository, app.container.dayRepository, tripId)
    }
    val trip by vm.trip.collectAsState()
    val members by vm.members.collectAsState()
    val memberSpending by vm.memberSpending.collectAsState()
    val busy by vm.busy.collectAsState()
    val message by vm.message.collectAsState()
    val left by vm.left.collectAsState()
    // Back to the trip list only once leaving or deleting actually worked.
    LaunchedEffect(left) { if (left) onTripLeft() }
    val copyJoinCode = rememberJoinCodeCopier()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete this trip?") },
            text = { Text("This will permanently delete the trip for all members.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    vm.deleteTrip()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Keep") }
            }
        )
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Leave this trip?") },
            text = { Text("You will no longer have access to this trip.") },
            confirmButton = {
                TextButton(onClick = {
                    showLeaveDialog = false
                    vm.leaveTrip()
                }) { Text("Leave") }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) { Text("Stay") }
            }
        )
    }

    MembersContent(
        joinCode = trip?.joinCode ?: "",
        members = members,
        memberSpending = memberSpending,
        currency = trip?.currency ?: "USD",
        isOwner = vm.currentUserId == trip?.ownerId,
        onCopyCode = { trip?.joinCode?.takeIf { it.isNotBlank() }?.let(copyJoinCode) },
        onRegenerateCode = vm::regenerateJoinCode,
        onDeleteTrip = { showDeleteDialog = true },
        onLeaveTrip = { showLeaveDialog = true },
        busy = busy,
        message = message,
        onMessageShown = vm::clearMessage,
        onBack = onBack
    )
}

@Composable
internal fun MembersContent(
    joinCode: String,
    members: List<Member>,
    memberSpending: Map<String, Double> = emptyMap(),
    currency: String = "USD",
    isOwner: Boolean,
    onCopyCode: () -> Unit,
    onRegenerateCode: () -> Unit,
    onDeleteTrip: () -> Unit,
    onLeaveTrip: () -> Unit,
    busy: Boolean = false,
    message: String? = null,
    onMessageShown: () -> Unit = {},
    onBack: () -> Unit
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            onMessageShown()
        }
    }
    Scaffold(
        topBar = { AppTopBar("Members", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // Join Code section — only visible to trip owner
            if (isOwner) {
                item {
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Join code", style = MaterialTheme.typography.titleSmall)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = joinCode,
                                    style = MaterialTheme.typography.headlineMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onCopyCode) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
                                }
                                IconButton(onClick = onRegenerateCode, enabled = !busy) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Regenerate")
                                }
                            }
                        }
                    }
                }
            }

            // Section header
            item {
                Text(
                    text = "${members.size} Members",
                    style = MaterialTheme.typography.titleSmall
                )
            }

            // Member rows
            items(members) { member ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(DefaultImages.avatar(member.avatarId)),
                        contentDescription = member.nickname,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Column(Modifier.weight(1f)) {
                        Text(member.nickname, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = member.role,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val spent = memberSpending[member.userId] ?: 0.0
                    if (spent > 0) {
                        Text(
                            text = formatMoney(currency, spent),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Success
                        )
                    }
                }
            }

            // Bottom actions card
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (isOwner) {
                            OutlinedButton(
                                onClick = onDeleteTrip,
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text(if (busy) "Deleting…" else "Delete trip")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onLeaveTrip,
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (busy) "Leaving…" else "Leave trip")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MembersScreenOwnerPreview() {
    TravelnoteTheme {
        MembersContent(
            joinCode = "PAR123",
            members = listOf(
                Member(userId = "user1", nickname = "Alice", avatarId = "avatar_01", role = "owner", joinedAt = System.currentTimeMillis()),
                Member(userId = "user2", nickname = "Bob", avatarId = "avatar_03", role = "member", joinedAt = System.currentTimeMillis()),
                Member(userId = "user3", nickname = "Charlie", avatarId = "avatar_05", role = "member", joinedAt = System.currentTimeMillis()),
                Member(userId = "user4", nickname = "Diana", avatarId = "avatar_07", role = "member", joinedAt = System.currentTimeMillis())
            ),
            memberSpending = mapOf("user1" to 250.0, "user2" to 120.50, "user3" to 75.0),
            currency = "USD",
            isOwner = true,
            onCopyCode = {},
            onRegenerateCode = {},
            onDeleteTrip = {},
            onLeaveTrip = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MembersScreenMemberPreview() {
    TravelnoteTheme {
        MembersContent(
            joinCode = "PAR123",
            members = listOf(
                Member(userId = "user1", nickname = "Alice", avatarId = "avatar_01", role = "owner", joinedAt = System.currentTimeMillis()),
                Member(userId = "user2", nickname = "Bob", avatarId = "avatar_03", role = "member", joinedAt = System.currentTimeMillis())
            ),
            memberSpending = mapOf("user1" to 180.0, "user2" to 95.25),
            currency = "EUR",
            isOwner = false,
            onCopyCode = {},
            onRegenerateCode = {},
            onDeleteTrip = {},
            onLeaveTrip = {},
            onBack = {}
        )
    }
}
