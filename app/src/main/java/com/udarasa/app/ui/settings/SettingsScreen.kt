package com.udarasa.app.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MonitorHeart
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
import com.udarasa.app.ui.components.DataSourceText
import com.udarasa.app.ui.components.UdarasaTextField
import com.udarasa.app.ui.theme.UdarasaTheme
import com.udarasa.app.domain.pef.PefBaseline
import com.udarasa.app.util.toMonthYearLabel
import java.time.LocalDate
import java.util.Locale

@StringRes
fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}

private fun formatTime(hour: Int, minute: Int): String = String.format(Locale.ROOT, "%02d.%02d", hour, minute)

/** Layar Profil: hubungkan ViewModel ke tampilan. */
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
    val userSinceMillis = remember(context) { context.firstInstallTimeOrNull() }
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
        onSaveProfile = viewModel::saveProfile,
        onCancelEditProfile = viewModel::cancelEditProfile,
        onEditPefBest = viewModel::startEditPefBest,
        onEditPefBestChange = viewModel::onEditPefBestChange,
        onSavePefBest = viewModel::savePefBest,
        onCancelEditPefBest = viewModel::cancelEditPefBest,
        onRestartPefBaseline = viewModel::restartPefBaseline,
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
        onShowCalculationDetailsChange = viewModel::setShowCalculationDetails,
        userSinceMillis = userSinceMillis,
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

/**
 * Tanggal aplikasi pertama dipasang, untuk "Pengguna sejak …". Data Udarasa tidak ikut cadangan cloud, jadi
 * pasang ulang berarti mulai dari awal dan tanggal ini tetap cocok dengan data di perangkat.
 */
private fun Context.firstInstallTimeOrNull(): Long? = try {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
    }
    info.firstInstallTime.takeIf { it > 0 }
} catch (e: PackageManager.NameNotFoundException) {
    null
}

/** Tampilan Profil (tanpa logika). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    uiState: SettingsUiState,
    notificationPermissionGranted: Boolean,
    onEditProfile: () -> Unit,
    onEditNameChange: (String) -> Unit,
    onSaveProfile: () -> Unit,
    onCancelEditProfile: () -> Unit,
    onReminderTimeChange: (Int, Int) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    onEditPefBest: () -> Unit = {},
    onEditPefBestChange: (String) -> Unit = {},
    onSavePefBest: () -> Unit = {},
    onCancelEditPefBest: () -> Unit = {},
    onRestartPefBaseline: () -> Unit = {},
    onRevokeAiConsent: () -> Unit = {},
    onShowCalculationDetailsChange: (Boolean) -> Unit = {},
    userSinceMillis: Long? = null,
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
                ProfileCard(
                    preferences = preferences,
                    userSinceMillis = userSinceMillis,
                    onEdit = onEditProfile,
                    modifier = itemModifier,
                )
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
                    SettingsRow(
                        icon = { Icon(Icons.Outlined.MonitorHeart, contentDescription = null) },
                        title = stringResource(R.string.settings_pef_best_title),
                        subtitle = pefBestSubtitle(
                            personalBest = preferences.personalBestPef,
                            recheckDate = uiState.pefRecheckDate,
                            baselineDay = uiState.pefBaselineDay,
                        ),
                        onClick = onEditPefBest,
                    )
                    RowDivider()
                    SwitchRow(
                        icon = { Icon(Icons.Outlined.Notifications, contentDescription = null) },
                        title = stringResource(R.string.settings_notifications_title),
                        subtitle = stringResource(
                            if (notificationPermanentlyDenied) R.string.settings_notifications_denied else R.string.settings_notifications_body,
                        ),
                        checked = preferences.notificationsEnabled && notificationPermissionGranted,
                        onCheckedChange = onNotificationsChange,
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
                PrivacyCard(
                    consentGiven = preferences.aiConsentGiven,
                    onRevokeConsent = onRevokeAiConsent,
                    showCalculationDetails = preferences.showCalculationDetails,
                    onShowCalculationDetailsChange = onShowCalculationDetailsChange,
                    isDemoMode = uiState.isAiDemoMode,
                    versionName = versionName,
                    modifier = itemModifier,
                )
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
            onSave = onSaveProfile,
            onDismiss = onCancelEditProfile,
        )
    }
    uiState.editPefBest?.let { edit ->
        PefBestDialog(
            state = edit,
            onPefChange = onEditPefBestChange,
            onSave = onSavePefBest,
            onRestartSearch = onRestartPefBaseline,
            onDismiss = onCancelEditPefBest,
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
    if (showAboutDialog) {
        AboutDialog(versionName = versionName, onDismiss = { showAboutDialog = false })
    }
}

@Composable
private fun ProfileCard(
    preferences: UserPreferences,
    userSinceMillis: Long?,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                userSinceMillis?.let { since ->
                    Text(
                        text = stringResource(R.string.settings_user_since, since.toMonthYearLabel()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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

/** Baris dengan sakelar; seluruh baris dapat diketuk (target sentuh ≥ 48dp). [enabled] false → sakelar tidak bisa diubah. */
@Composable
private fun SwitchRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(icon)
        Spacer(Modifier.width(12.dp))
        RowTexts(title = title, subtitle = subtitle, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/**
 * Kartu bawah Profil: Izin Asisten AI (sakelar; mematikan = mencabut izin, memberi izin hanya dari layar
 * Asisten), sakelar Detail perhitungan, label mode demo, dan versi aplikasi.
 */
@Composable
private fun PrivacyCard(
    consentGiven: Boolean,
    onRevokeConsent: () -> Unit,
    showCalculationDetails: Boolean,
    onShowCalculationDetailsChange: (Boolean) -> Unit,
    isDemoMode: Boolean,
    versionName: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            SwitchRow(
                icon = { Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null) },
                title = stringResource(R.string.settings_ai_consent_title),
                subtitle = stringResource(
                    if (consentGiven) R.string.settings_ai_consent_given else R.string.settings_ai_consent_not_given,
                ),
                checked = consentGiven,
                enabled = consentGiven,
                onCheckedChange = { enabled -> if (!enabled) onRevokeConsent() },
            )
            SwitchRow(
                icon = { Icon(Icons.Outlined.Calculate, contentDescription = null) },
                title = stringResource(R.string.settings_details_title),
                subtitle = stringResource(R.string.settings_details_body),
                checked = showCalculationDetails,
                onCheckedChange = onShowCalculationDetailsChange,
            )
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isDemoMode) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_ai_demo_mode),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.settings_version, versionName),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Dialog "Tentang Udarasa": 3 kalimat, versi, lalu atribusi sumber data berlisensi (sama dengan dialog di Polusi). */
@Composable
private fun AboutDialog(versionName: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
        title = { Text(stringResource(R.string.settings_about_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.settings_about_dialog_body), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = stringResource(R.string.settings_version, versionName),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(stringResource(R.string.air_quality_data_source), style = MaterialTheme.typography.titleSmall)
                DataSourceText()
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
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
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_edit_profile_title)) },
        text = {
            UdarasaTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = stringResource(R.string.onboarding_name_label),
                isError = state.nameError != null,
                supportingText = state.nameError?.let { stringResource(it) },
            )
        },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** "500 L/menit · cek ulang Jun 2027" atau "Sedang dicari · hari 5 dari 14". */
@Composable
private fun pefBestSubtitle(personalBest: Int?, recheckDate: LocalDate?, baselineDay: Int?): String = when {
    personalBest != null && recheckDate != null ->
        stringResource(R.string.settings_pef_best_value_recheck, personalBest, recheckDate.toMonthYearLabel())
    personalBest != null -> stringResource(R.string.settings_pef_best_value, personalBest)
    baselineDay != null -> stringResource(R.string.settings_pef_best_searching, baselineDay, PefBaseline.TARGET_DAYS)
    else -> stringResource(R.string.settings_pef_best_unset)
}

/** Dialog angka tiupan terbaik: ubah manual, atau mulai pencarian ulang 2 minggu. */
@Composable
private fun PefBestDialog(
    state: PefBestEditState,
    onPefChange: (String) -> Unit,
    onSave: () -> Unit,
    onRestartSearch: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.MonitorHeart, contentDescription = null) },
        title = { Text(stringResource(R.string.settings_pef_best_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.settings_pef_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                UdarasaTextField(
                    value = state.pefText,
                    onValueChange = onPefChange,
                    label = stringResource(R.string.onboarding_pef_label),
                    isError = state.pefError != null,
                    supportingText = stringResource(state.pefError ?: R.string.onboarding_pef_hint),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                TextButton(onClick = onRestartSearch, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.settings_pef_dialog_restart))
                }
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
                    bestPefUpdatedAt = 1_796_418_000_000L,
                    onboardingCompleted = true,
                    aiConsentGiven = true,
                ),
                pefRecheckDate = LocalDate.of(2027, 6, 5),
                isAiDemoMode = true,
            ),
            notificationPermissionGranted = true,
            onEditProfile = {}, onEditNameChange = {}, onSaveProfile = {},
            onCancelEditProfile = {}, onReminderTimeChange = { _, _ -> }, onNotificationsChange = {},
            onThemeModeChange = {}, versionName = "1.0", showDebugTools = true, userSinceMillis = 1_796_418_000_000L,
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
                preferences = UserPreferences(userName = "Raka", pefBaselineStartedAt = 1_796_418_000_000L),
                pefBaselineDay = 5,
                editPefBest = PefBestEditState(pefText = "40", pefError = R.string.error_pef_invalid),
            ),
            notificationPermissionGranted = false,
            onEditProfile = {}, onEditNameChange = {}, onSaveProfile = {},
            onCancelEditProfile = {}, onReminderTimeChange = { _, _ -> }, onNotificationsChange = {},
            onThemeModeChange = {}, versionName = "1.0", notificationPermanentlyDenied = true, showDebugTools = false,
        )
    }
}
