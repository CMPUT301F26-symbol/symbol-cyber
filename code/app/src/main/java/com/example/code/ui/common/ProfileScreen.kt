/*
 * ProfileScreen.kt
 * Profile screen shared by all app modes.
 * Allows the user to edit personal information and switch between available modes.
 * Available modes are derived from the loaded user's assigned roles.
 */

package com.example.code.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.code.R
import com.example.code.User
import com.example.code.navigation.AppMode

/**
 * Profile screen for viewing and editing the current user's information.
 *
 * @param user currently loaded user profile.
 * @param activeMode mode the app is in now.
 * @param availableModes modes the user may switch to.
 * @param isSaving whether a profile save is in progress.
 * @param errorMessage validation or persistence error to display.
 * @param onSaveProfile called when the user saves profile information.
 * @param onNotificationPreferenceChange saves a changed notification setting immediately.
 * @param onSwitchMode called when the user taps a different mode.
 */
@Composable
fun ProfileScreen(
    user: User,
    activeMode: AppMode,
    availableModes: List<AppMode>,
    isSaving: Boolean,
    errorMessage: String?,
    onSaveProfile: (String, String, String) -> Unit,
    onSwitchMode: (AppMode) -> Unit,
    modifier: Modifier = Modifier,
    onNotificationPreferenceChange: ((Boolean) -> Unit)? = null,
    onDeleteProfile: (() -> Unit)? = null,
) {
    var showPolicy by rememberSaveable { mutableStateOf(false) }
    val policyTitle = stringResource(R.string.policy_title)

    if (activeMode == AppMode.ENTRANT && showPolicy) {
        AlertDialog(
            onDismissRequest = { showPolicy = false },
            title = { Text(policyTitle) },
            text = {
                Text(
                    text = stringResource(R.string.policy_guidelines),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(onClick = { showPolicy = false }) {
                    Text(stringResource(R.string.policy_close))
                }
            },
        )
    }

    var confirmDeletion by remember(user.deviceId) { mutableStateOf(false) }
    if (confirmDeletion && onDeleteProfile != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDeletion = false },
            title = { Text("Delete your profile?") },
            text = { Text("This permanently removes your profile and your waitlist entries.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    confirmDeletion = false
                    onDeleteProfile()
                }, enabled = !isSaving) { Text("Delete profile") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirmDeletion = false }) { Text("Keep profile") }
            },
        )
    }

    var name by remember(user.deviceId, user.name) {
        mutableStateOf(user.name)
    }

    var email by remember(user.deviceId, user.email) {
        mutableStateOf(user.email)
    }

    var phoneNumber by remember(user.deviceId, user.phoneNumber) {
        mutableStateOf(user.phoneNumber)
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Profile",
            style = MaterialTheme.typography.headlineSmall,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        OutlinedTextField(
            value = phoneNumber,
            onValueChange = { phoneNumber = it },
            label = { Text("Phone number") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Button(
            onClick = {
                onSaveProfile(
                    name,
                    email,
                    phoneNumber,
                )
            },
            enabled = !isSaving,
        ) {
            if (isSaving) {
                CircularProgressIndicator()
            } else {
                Text("Save")
            }
        }

        if (onNotificationPreferenceChange != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Receive notifications")
                Switch(
                    checked = user.notificationsEnabled,
                    onCheckedChange = onNotificationPreferenceChange,
                    enabled = !isSaving,
                    modifier = Modifier
                        .testTag("notificationPreferenceSwitch")
                        .semantics { contentDescription = "Receive notifications" },
                )
            }
            Text(
                text = "Saves automatically. Turning this off stops new in-app " +
                    "notifications; existing messages remain visible.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Text(
            text = "Mode",
            style = MaterialTheme.typography.titleMedium,
        )

        Column(
            modifier = Modifier.selectableGroup(),
        ) {
            availableModes.forEach { mode ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = mode == activeMode,
                                onClick = { onSwitchMode(mode) },
                                role = Role.RadioButton,
                            )
                            .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = mode == activeMode,
                        onClick = null,
                    )

                    Text(
                        text = mode.label,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }

        Text(
            text = "Admin mode only shows for admin profiles.",
            style = MaterialTheme.typography.bodySmall,
        )

        if (activeMode == AppMode.ENTRANT) {
            TextButton(onClick = { showPolicy = true }) {
                Text(policyTitle)
            }
        }

        // AI use: Claude (Anthropic) helped add the accessibility mode settings.
        AccessibilitySettingsSection()

        if (onDeleteProfile != null) {
            androidx.compose.material3.TextButton(onClick = { confirmDeletion = true }, enabled = !isSaving) {
                Text("Delete profile", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
