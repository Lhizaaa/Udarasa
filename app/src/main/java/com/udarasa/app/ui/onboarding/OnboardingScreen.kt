package com.udarasa.app.ui.onboarding

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.saveable.rememberSaveable
import com.udarasa.app.ui.components.PefInfoLink
import com.udarasa.app.ui.components.PefInfoSheet
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udarasa.app.R
import com.udarasa.app.ui.components.UdarasaTextField
import com.udarasa.app.ui.theme.UdarasaTheme
import kotlinx.coroutines.launch

private const val PAGE_COUNT = 3
private const val PROFILE_PAGE = PAGE_COUNT - 1

/** Layar perkenalan: hubungkan ViewModel ke tampilan. */
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var locationGranted by remember { mutableStateOf(context.isGranted(Manifest.permission.ACCESS_COARSE_LOCATION)) }
    var notificationGranted by remember { mutableStateOf(context.isNotificationPermissionGranted()) }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        locationGranted = granted
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationGranted = granted
    }

    LaunchedEffect(uiState.isCompleted) {
        if (uiState.isCompleted) onFinished()
    }

    OnboardingContent(
        uiState = uiState,
        locationGranted = locationGranted,
        notificationGranted = notificationGranted,
        onNameChange = viewModel::onNameChange,
        onPefChange = viewModel::onPefChange,
        onPefUnknownChange = viewModel::onPefUnknownChange,
        onRequestLocation = { locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
        onRequestNotification = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onSave = viewModel::complete,
        modifier = modifier,
    )
}

/** Izin runtime sudah diberikan? Dipakai juga oleh layar Udara & Profil. */
internal fun Context.isGranted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/** POST_NOTIFICATIONS hanya perlu diminta di API 33+. */
internal fun Context.isNotificationPermissionGranted(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || isGranted(Manifest.permission.POST_NOTIFICATIONS)

/** Tampilan perkenalan (tanpa logika). */
@Composable
fun OnboardingContent(
    uiState: OnboardingUiState,
    locationGranted: Boolean,
    notificationGranted: Boolean,
    onNameChange: (String) -> Unit,
    onPefChange: (String) -> Unit,
    onRequestLocation: () -> Unit,
    onRequestNotification: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    onPefUnknownChange: (Boolean) -> Unit = {},
    initialPage: Int = 0,
) {
    val pagerState = rememberPagerState(initialPage = initialPage) { PAGE_COUNT }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val isProfilePage = pagerState.currentPage == PROFILE_PAGE

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.Top,
            ) { page ->
                when (page) {
                    0 -> IntroPage(
                        icon = Icons.Rounded.Air,
                        titleRes = R.string.onboarding_intro1_title,
                        bodyRes = R.string.onboarding_intro1_body,
                        pagerState = pagerState,
                    )
                    1 -> IntroPage(
                        icon = Icons.Rounded.MonitorHeart,
                        titleRes = R.string.onboarding_intro2_title,
                        bodyRes = R.string.onboarding_intro2_body,
                        pagerState = pagerState,
                    )
                    else -> ProfilePage(
                        uiState = uiState,
                        locationGranted = locationGranted,
                        notificationGranted = notificationGranted,
                        onNameChange = onNameChange,
                        onPefChange = onPefChange,
                        onPefUnknownChange = onPefUnknownChange,
                        onRequestLocation = onRequestLocation,
                        onRequestNotification = onRequestNotification,
                        onSave = onSave,
                    )
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Button(
                    onClick = {
                        if (isProfilePage) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSave()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    enabled = !uiState.isSaving,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(if (isProfilePage) R.string.onboarding_save else R.string.action_next))
                    }
                }
                if (!isProfilePage) {
                    TextButton(
                        onClick = { scope.launch { pagerState.animateScrollToPage(PROFILE_PAGE) } },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.action_skip))
                    }
                }
            }
        }
    }
}

@Composable
private fun IntroPage(
    icon: ImageVector,
    @StringRes titleRes: Int,
    @StringRes bodyRes: Int,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.size(40.dp))
        Illustration(icon = icon)
        Spacer(Modifier.size(28.dp))
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.size(12.dp))
        Text(
            text = stringResource(bodyRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        )
        Spacer(Modifier.size(16.dp))
        PageIndicator(pagerState = pagerState)
    }
}

@Composable
private fun Illustration(icon: ImageVector, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier.size(260.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.offset(x = 85.dp, y = (-80).dp).size(10.dp).background(MaterialTheme.colorScheme.secondary, CircleShape))
        Box(Modifier.offset(x = (-100).dp, y = (-56).dp).size(14.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), CircleShape))
        Box(Modifier.offset(x = (-86).dp, y = 85.dp).size(8.dp).background(accent, CircleShape))
        Box(Modifier.offset(x = 98.dp, y = 79.dp).size(16.dp).background(UdarasaTheme.colors.skySedang, CircleShape))
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(64.dp))
    }
}

@Composable
private fun PageIndicator(pagerState: PagerState, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.onboarding_page_indicator, pagerState.currentPage + 1, PAGE_COUNT)
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(PAGE_COUNT) { index ->
            val selected = index == pagerState.currentPage
            val width by animateDpAsState(if (selected) 24.dp else 8.dp, label = "dotWidth")
            val color by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                label = "dotColor",
            )
            Box(Modifier.size(width = width, height = 8.dp).background(color, CircleShape))
        }
    }
}

@Composable
private fun ProfilePage(
    uiState: OnboardingUiState,
    locationGranted: Boolean,
    notificationGranted: Boolean,
    onNameChange: (String) -> Unit,
    onPefChange: (String) -> Unit,
    onPefUnknownChange: (Boolean) -> Unit,
    onRequestLocation: () -> Unit,
    onRequestNotification: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPefInfo by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.size(12.dp))
        Text(
            text = stringResource(R.string.onboarding_step).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(stringResource(R.string.onboarding_profile_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = stringResource(R.string.onboarding_profile_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        UdarasaTextField(
            value = uiState.name,
            onValueChange = onNameChange,
            label = stringResource(R.string.onboarding_name_label),
            isError = uiState.nameError != null,
            supportingText = uiState.nameError?.let { stringResource(it) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        UdarasaTextField(
            value = if (uiState.pefUnknown) stringResource(R.string.onboarding_pef_unknown_value) else uiState.pefText,
            onValueChange = onPefChange,
            label = stringResource(R.string.onboarding_pef_label),
            enabled = !uiState.pefUnknown,
            isError = uiState.pefError != null,
            supportingText = if (uiState.pefUnknown) null else stringResource(uiState.pefError ?: R.string.onboarding_pef_hint),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSave() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(value = uiState.pefUnknown, role = Role.Checkbox, onValueChange = onPefUnknownChange),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = uiState.pefUnknown, onCheckedChange = null)
            Spacer(Modifier.size(12.dp))
            Text(stringResource(R.string.onboarding_pef_unknown), style = MaterialTheme.typography.bodyMedium)
        }
        AnimatedVisibility(visible = uiState.pefUnknown) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.medium)
                    .padding(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(Modifier.size(12.dp))
                Text(
                    text = stringResource(R.string.onboarding_pef_unknown_info),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        PefInfoLink(onClick = { showPefInfo = true })
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                Text(
                    text = stringResource(R.string.onboarding_permissions_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                )
                PermissionRow(
                    icon = Icons.Rounded.LocationOn,
                    titleRes = R.string.onboarding_permission_location_title,
                    bodyRes = R.string.onboarding_permission_location_body,
                    granted = locationGranted,
                    onClick = onRequestLocation,
                )
                PermissionRow(
                    icon = Icons.Rounded.Notifications,
                    titleRes = R.string.onboarding_permission_notification_title,
                    bodyRes = R.string.onboarding_permission_notification_body,
                    granted = notificationGranted,
                    onClick = onRequestNotification,
                )
            }
        }
        uiState.saveError?.let { error ->
            Text(stringResource(error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.size(8.dp))
    }
    if (showPefInfo) {
        PefInfoSheet(onDismiss = { showPefInfo = false })
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    @StringRes titleRes: Int,
    @StringRes bodyRes: Int,
    granted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = !granted, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(titleRes), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(bodyRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!granted) {
                Text(
                    text = stringResource(R.string.onboarding_permission_request),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (granted) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = stringResource(R.string.onboarding_permission_granted),
                tint = UdarasaTheme.colors.zoneGreen,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun OnboardingIntroPreview() {
    UdarasaTheme {
        OnboardingContent(
            uiState = OnboardingUiState(),
            locationGranted = false,
            notificationGranted = false,
            onNameChange = {}, onPefChange = {}, onRequestLocation = {}, onRequestNotification = {}, onSave = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun OnboardingPefUnknownPreview() {
    UdarasaTheme {
        OnboardingContent(
            uiState = OnboardingUiState(name = "Raka", pefUnknown = true),
            locationGranted = true,
            notificationGranted = true,
            onNameChange = {}, onPefChange = {}, onRequestLocation = {}, onRequestNotification = {}, onSave = {},
            initialPage = PROFILE_PAGE,
        )
    }
}

@PreviewLightDark
@Composable
private fun OnboardingProfilePreview() {
    UdarasaTheme {
        OnboardingContent(
            uiState = OnboardingUiState(name = "Raka", pefText = "500"),
            locationGranted = true,
            notificationGranted = false,
            onNameChange = {}, onPefChange = {}, onRequestLocation = {}, onRequestNotification = {}, onSave = {},
            initialPage = PROFILE_PAGE,
        )
    }
}
