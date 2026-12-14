package com.wergogo.travelnote.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wergogo.travelnote.BuildConfig
import com.wergogo.travelnote.R
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.ui.components.AppTopBar
import com.wergogo.travelnote.ui.components.AvatarPicker
import com.wergogo.travelnote.ui.components.BottomNavTab
import com.wergogo.travelnote.ui.components.PrimaryButton
import com.wergogo.travelnote.ui.components.SecondaryButton
import com.wergogo.travelnote.ui.components.TnTextButton
import com.wergogo.travelnote.ui.components.TravelNoteBottomNav
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import com.wergogo.travelnote.util.DefaultImages
import kotlinx.coroutines.launch
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink

@Composable
fun ProfileScreen(
    onLogout: () -> Unit,
    onChangePassword: () -> Unit,
    onTripsClick: () -> Unit
) {
    val app = LocalContext.current.applicationContext as TravelNoteApplication
    val vm: ProfileViewModel = viewModel {
        ProfileViewModel(app.container.authRepository, app.container.profileRepository)
    }
    val coroutineScope = rememberCoroutineScope()
    val profile by vm.profile.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAvatarPicker by remember { mutableStateOf(false) }

    // Show success message via Snackbar
    LaunchedEffect(vm.successMessage) {
        vm.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.successMessage = null
        }
    }

    if (showAvatarPicker) {
        AvatarPicker(
            selected = profile?.avatarId ?: "avatar_01",
            onSelect = { key ->
                showAvatarPicker = false
                coroutineScope.launch { vm.changeAvatar(key) }
            },
            onDismiss = { showAvatarPicker = false }
        )
    }

    ProfileContent(
        avatarId = profile?.avatarId ?: "avatar_01",
        editNickname = vm.editNickname,
        onNicknameChange = { vm.editNickname = it },
        errorMessage = vm.errorMessage,
        isLoading = vm.isLoading,
        onAvatarEdit = { showAvatarPicker = true },
        onSave = { coroutineScope.launch { vm.saveNickname() } },
        onLogout = {
            vm.logout()
            onLogout()
        },
        onChangePassword = onChangePassword,
        onTripsClick = onTripsClick,
        versionLabel = "${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}",
        snackbarHostState = snackbarHostState
    )
}

@Composable
internal fun ProfileContent(
    avatarId: String,
    editNickname: String,
    onNicknameChange: (String) -> Unit,
    errorMessage: String?,
    isLoading: Boolean,
    onAvatarEdit: () -> Unit,
    onSave: () -> Unit,
    onChangePassword: () -> Unit,
    onLogout: () -> Unit,
    onTripsClick: () -> Unit,
    versionLabel: String,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    Scaffold(
        topBar = { AppTopBar("Profile") },
        bottomBar = {
            TravelNoteBottomNav(
                selected = BottomNavTab.PROFILE,
                onTripsClick = onTripsClick,
                onProfileClick = { /* already on profile */ }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Avatar section
            Box(contentAlignment = Alignment.BottomEnd) {
                Image(
                    painter = painterResource(id = DefaultImages.avatar(avatarId)),
                    contentDescription = "Avatar",
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                SmallFloatingActionButton(
                    onClick = onAvatarEdit,
                    modifier = Modifier.size(28.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Change avatar",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = editNickname,
                onValueChange = onNicknameChange,
                label = { Text("Display name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            PrimaryButton(
                text = "Save changes",
                onClick = onSave,
                enabled = !isLoading
            )

            Spacer(modifier = Modifier.height(4.dp))

            TnTextButton(
                text = "Change password",
                onClick = onChangePassword
            )

            Spacer(modifier = Modifier.height(8.dp))

            SecondaryButton(
                text = "Sign out",
                onClick = onLogout
            )

            // App version, pinned to the bottom of the screen
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = versionLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // Freepik's free licence asks for a credit where its icons are used.
            Text(
                buildAnnotatedString {
                    append("Avatar icons by ")
                    withLink(LinkAnnotation.Url("https://www.freepik.com/", TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline)))) {
                        append("Freepik")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    TravelnoteTheme {
        ProfileContent(
            avatarId = "avatar_03",
            editNickname = "Jane Traveler",
            onNicknameChange = {},
            errorMessage = null,
            isLoading = false,
            onAvatarEdit = {},
            onSave = {},
            onChangePassword = {},
            onLogout = {},
            onTripsClick = {},
            versionLabel = "Travelnote 1.0.2"
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenErrorPreview() {
    TravelnoteTheme {
        ProfileContent(
            avatarId = "avatar_01",
            editNickname = "",
            onNicknameChange = {},
            errorMessage = "Display name can't be empty",
            isLoading = false,
            onAvatarEdit = {},
            onSave = {},
            onChangePassword = {},
            onLogout = {},
            onTripsClick = {},
            versionLabel = "Travelnote 1.0.2"
        )
    }
}
