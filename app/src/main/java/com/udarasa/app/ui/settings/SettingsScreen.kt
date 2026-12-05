package com.udarasa.app.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udarasa.app.BuildConfig
import com.udarasa.app.R
import com.udarasa.app.domain.model.ThemeMode
import com.udarasa.app.domain.model.UserPreferences
import com.udarasa.app.ui.onboarding.isNotificationPermissionGranted
import com.udarasa.app.ui.components.UdarasaTextField
import com.udarasa.app.ui.components.linkedStringResource
import com.udarasa.app.ui.theme.UdarasaTheme
import java.util.Locale

@StringRes
fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}

private fun formatTime(hour: Int, minute: Int): String = String.format(Locale.ROOT, "%02d.%02d", hour, minute)

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    var notificationGranted by remember { mutableStateOf(context.isNotificationPermissionGranted()) }
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var enableAfterSettings by rememberSaveable { mutableStateOf(false) }
    var pendingNotificationTest by rememberSaveable { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationGranted = granted
        if (!granted) {
            permanentlyDenied = activity?.let {
                !ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.POST_NOTIFICATIONS)
            } ?: false
        }
        if (pendingNotificationTest) {
            pendingNotificationTest = false
            if (granted) viewModel.runNotificationTestNow()
        } else {
            viewModel.setNotificationsEnabled(granted)
        }
    }
    LifecycleResumeEffect(Unit) {
        val grantedNow = context.isNotificationPermissionGranted()
        if (grantedNow && !notificationGranted) {
            permanentlyDenied = false
            if (enableAfterSettings) viewModel.setNotificationsEnabled(true)
        }
        enableAfterSettings = false
        notificationGranted = grantedNow
        onPauseOrDispose { }
    }
    val requestNotificationPermission = {
        if (permanentlyDenied) {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        } else {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val needsPermission = !notificationGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val snackbarHostState = remember { SnackbarHostState() }
    val message = uiState.messageRes?.let { stringResource(it) }
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }
    SettingsContent(
        uiState = uiState,
        notificationPermissionGranted = notificationGranted,
        onEditProfile = viewModel::startEditProfile,
        onEditNameChange = viewModel::onEditNameChange,
        onEditPefChange = viewModel::onEditPefChange,
        onSaveProfile = viewModel::saveProfile,
        onCancelEditProfile = viewModel::cancelEditProfile,
        onReminderTimeChange = viewModel::setReminderTime,
        onNotificationsChange = { enabled ->
            if (enabled && needsPermission) {
                enableAfterSettings = permanentlyDenied
                requestNotificationPermission()
            } else {
                viewModel.setNotificationsEnabled(enabled)
            }
        },
        onThemeModeChange = viewModel::setThemeMode,
        onRevokeAiConsent = viewModel::revokeAiConsent,
        onClearChatHistory = viewModel::clearChatHistory,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
        notificationPermanentlyDenied = permanentlyDenied && needsPermission,
        onTestNotifications = {
            if (needsPermission) {
                pendingNotificationTest = !permanentlyDenied
                requestNotificationPermission()
            } else {
                viewModel.runNotificationTestNow()
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    uiState: SettingsUiState,
    notificationPermissionGranted: Boolean,
    onEditProfile: () -> Unit,
    onEditNameChange: (String) -> Unit,
    onEditPefChange: (String) -> Unit,
    onSaveProfile: () -> Unit,
    onCancelEditProfile: () -> Unit,
    onReminderTimeChange: (Int, Int) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    onRevokeAiConsent: () -> Unit = {},
    onClearChatHistory: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    versionName: String = BuildConfig.VERSION_NAME,
    notificationPermanentlyDenied: Boolean = false,
    showDebugTools: Boolean = BuildConfig.DEBUG,
    onTestNotifications: () -> Unit = {},
) {
    val preferences = uiState.preferences
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }
    var showClearChatDialog by rememberSaveable { mutableStateOf(false) }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val itemModifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = itemModifier,
                )
                ProfileCard(preferences = preferences, onEdit = onEditProfile, modifier = itemModifier)
                SettingsCard(modifier = itemModifier) {
                    SettingsRow(
                        icon = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
                        title = stringResource(R.string.settings_reminder_title),
                        subtitle = stringResource(
                            R.string.settings_reminder_value,
                            formatTime(preferences.reminderHour, preferences.reminderMinute),
                        ),
                        onClick = { showTimePicker = true },
                    )
                    RowDivider()
                    NotificationRow(
                        checked = preferences.notificationsEnabled && notificationPermissionGranted,
                        onCheckedChange = onNotificationsChange,
                        subtitle = stringResource(
                            if (notificationPermanentlyDenied) R.string.settings_notifications_denied else R.string.settings_notifications_body,
                        ),
                    )
                    RowDivider()
                    SettingsRow(
                        icon = { Icon(Icons.Outlined.DarkMode, contentDescription = null) },
                        title = stringResource(R.string.settings_theme_title),
                        subtitle = stringResource(preferences.themeMode.labelRes()),
                        onClick = { showThemeDialog = true },
                    )
                    RowDivider()
                    SettingsRow(
                        icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                        title = stringResource(R.string.settings_about_title),
                        subtitle = stringResource(R.string.settings_about_body),
                        onClick = { showAboutDialog = true },
                    )
                }
                AssistantSettingsCard(
                    consentGiven = preferences.aiConsentGiven,
                    isDemoMode = uiState.isAiDemoMode,
                    onRevokeConsent = onRevokeAiConsent,
                    onClearHistory = { showClearChatDialog = true },
                    modifier = itemModifier,
                )
                DataSourceCard(versionName = versionName, modifier = itemModifier)
                if (showDebugTools) {
                    DebugToolsCard(onTestNotifications = onTestNotifications, modifier = itemModifier)
                }
            }
            SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }

    uiState.editProfile?.let { edit ->
        EditProfileDialog(
            state = edit,
            onNameChange = onEditNameChange,
            onPefChange = onEditPefChange,
            onSave = onSaveProfile,
            onDismiss = onCancelEditProfile,
        )
    }
    if (showTimePicker) {
        ReminderTimeDialog(
            initialHour = preferences.reminderHour,
            initialMinute = preferences.reminderMinute,
            onConfirm = { hour, minute ->
                onReminderTimeChange(hour, minute)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false },
        )
    }
    if (showThemeDialog) {
        ThemeDialog(
            selected = preferences.themeMode,
            onSelect = {
                onThemeModeChange(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }
    if (showClearChatDialog) {
        AlertDialog(
            onDismissRequest = { showClearChatDialog = false },
            icon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
            title = { Text(stringResource(R.string.assistant_clear_dialog_title)) },
            text = { Text(stringResource(R.string.assistant_clear_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearChatHistory()
                        showClearChatDialog = false
                    },
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
            title = { Text(stringResource(R.string.settings_about_title)) },
            text = { Text(stringResource(R.string.settings_about_dialog_body)) },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text(stringResource(R.string.action_close)) }
            },
        )
    }
}

@Composable
private fun ProfileCard(preferences: UserPreferences, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onEdit,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(56.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = preferences.userName.firstOrNull()?.uppercase() ?: "",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preferences.userName,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = preferences.personalBestPef?.let { stringResource(R.string.settings_pef_best, it) }
                        ?: stringResource(R.string.settings_pef_best_unset),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.settings_edit),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SettingsCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) { content() }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(modifier = Modifier.padding(start = 70.dp, end = 18.dp), color = MaterialTheme.colorScheme.surfaceContainer)
}

@Composable
private fun RowIcon(icon: @Composable () -> Unit) {
    Box(
        modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer) { icon() }
    }
}

@Composable
private fun RowTexts(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(icon)
        Spacer(Modifier.width(12.dp))
        RowTexts(title = title, subtitle = subtitle, modifier = Modifier.weight(1f))
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NotificationRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon { Icon(Icons.Outlined.Notifications, contentDescription = null) }
        Spacer(Modifier.width(12.dp))
        RowTexts(
            title = stringResource(R.string.settings_notifications_title),
            subtitle = subtitle,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Bagian "Asisten AI": status persetujuan data (bisa dicabut), hapus riwayat chat, dan label mode demo. */
@Composable
private fun AssistantSettingsCard(
    consentGiven: Boolean,
    isDemoMode: Boolean,
    onRevokeConsent: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.settings_ai_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
        )
        SettingsCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RowIcon { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) }
                Spacer(Modifier.width(12.dp))
                RowTexts(
                    title = stringResource(R.string.settings_ai_consent_title),
                    subtitle = stringResource(
                        if (consentGiven) R.string.settings_ai_consent_given else R.string.settings_ai_consent_not_given,
                    ),
                    modifier = Modifier.weight(1f),
                )
                if (consentGiven) {
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = onRevokeConsent, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.settings_ai_revoke))
                    }
                }
            }
            RowDivider()
            SettingsRow(
                icon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                title = stringResource(R.string.assistant_clear_history),
                subtitle = stringResource(R.string.settings_ai_clear_history_body),
                onClick = onClearHistory,
            )
            if (isDemoMode) {
                RowDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RowIcon { Icon(Icons.Outlined.Science, contentDescription = null) }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.settings_ai_demo_mode),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DataSourceCard(versionName: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.settings_data_source_title), style = MaterialTheme.typography.titleSmall)
            Text(
                text = linkedStringResource(R.string.air_quality_attribution),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.settings_data_source_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.settings_version, versionName),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Hanya tampil di build debug (demo Expo): menjalankan kedua worker sekali tanpa menunggu jadwal. */
@Composable
private fun DebugToolsCard(onTestNotifications: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.settings_debug_label).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = onTestNotifications,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.settings_debug_test_notifications))
        }
    }
}

@Composable
private fun EditProfileDialog(
    state: ProfileEditState,
    onNameChange: (String) -> Unit,
    onPefChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_edit_profile_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                UdarasaTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = stringResource(R.string.onboarding_name_label),
                    isError = state.nameError != null,
                    supportingText = state.nameError?.let { stringResource(it) },
                )
                UdarasaTextField(
                    value = state.pefText,
                    onValueChange = onPefChange,
                    label = stringResource(R.string.onboarding_pef_label),
                    isError = state.pefError != null,
                    supportingText = stringResource(state.pefError ?: R.string.onboarding_pef_hint),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(initialHour = initialHour, initialMinute = initialMinute, is24Hour = true)
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_reminder_dialog_title)) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        TimePicker(state = state)
    }
}

@Composable
private fun ThemeDialog(selected: ThemeMode, onSelect: (ThemeMode) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.DarkMode, contentDescription = null) },
        title = { Text(stringResource(R.string.settings_theme_title)) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(selected = mode == selected, onClick = { onSelect(mode) }, role = Role.RadioButton),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = mode == selected, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(mode.labelRes()), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

@PreviewLightDark
@Composable
private fun SettingsContentPreview() {
    UdarasaTheme {
        SettingsContent(
            uiState = SettingsUiState(
                isLoading = false,
                preferences = UserPreferences(
                    userName = "Raka",
                    personalBestPef = 500,
                    onboardingCompleted = true,
                    aiConsentGiven = true,
                ),
                isAiDemoMode = true,
            ),
            notificationPermissionGranted = true,
            onEditProfile = {}, onEditNameChange = {}, onEditPefChange = {}, onSaveProfile = {},
            onCancelEditProfile = {}, onReminderTimeChange = { _, _ -> }, onNotificationsChange = {},
            onThemeModeChange = {}, versionName = "1.0", showDebugTools = true,
        )
    }
}

@PreviewLightDark
@Composable
private fun SettingsEditProfilePreview() {
    UdarasaTheme {
        SettingsContent(
            uiState = SettingsUiState(
                isLoading = false,
                preferences = UserPreferences(userName = "Raka", personalBestPef = 500),
                editProfile = ProfileEditState(name = "Raka", pefText = "40", pefError = R.string.error_pef_invalid),
            ),
            notificationPermissionGranted = false,
            onEditProfile = {}, onEditNameChange = {}, onEditPefChange = {}, onSaveProfile = {},
            onCancelEditProfile = {}, onReminderTimeChange = { _, _ -> }, onNotificationsChange = {},
            onThemeModeChange = {}, versionName = "1.0", notificationPermanentlyDenied = true, showDebugTools = false,
        )
    }
}
