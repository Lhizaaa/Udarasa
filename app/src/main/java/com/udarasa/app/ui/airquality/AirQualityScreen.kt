package com.udarasa.app.ui.airquality

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.udarasa.app.R
import com.udarasa.app.data.repository.fake.FakeAirQualityRepository
import com.udarasa.app.domain.model.AqiCategory
import com.udarasa.app.ui.components.ActivityWindowCard
import com.udarasa.app.ui.components.AirQualityCard
import com.udarasa.app.ui.components.ForecastChip
import com.udarasa.app.ui.components.HeroSkyBackground
import com.udarasa.app.ui.components.linkedStringResource
import com.udarasa.app.ui.components.previewActivityAdvice
import com.udarasa.app.ui.onboarding.isGranted
import com.udarasa.app.ui.theme.UdarasaTheme
import com.udarasa.app.util.toDayLabel
import com.udarasa.app.util.toLocalDate
import com.udarasa.app.util.toShortDayLabel
import com.udarasa.app.util.toTimeLabel
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

private const val LOCATION_PERMISSION = Manifest.permission.ACCESS_COARSE_LOCATION

@Composable
fun AirQualityScreen(
    viewModel: AirQualityViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    var locationGranted by remember { mutableStateOf(context.isGranted(LOCATION_PERMISSION)) }
    var permissionAsked by rememberSaveable { mutableStateOf(false) }
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        locationGranted = granted
        if (granted) {
            permanentlyDenied = false
            viewModel.refresh()
        } else {
            permanentlyDenied = activity?.let {
                !ActivityCompat.shouldShowRequestPermissionRationale(it, LOCATION_PERMISSION)
            } ?: false
        }
    }
    LaunchedEffect(Unit) {
        if (!locationGranted && !permissionAsked) {
            permissionAsked = true
            locationLauncher.launch(LOCATION_PERMISSION)
        }
    }
    LifecycleResumeEffect(Unit) {
        val grantedNow = context.isGranted(LOCATION_PERMISSION)
        if (grantedNow && !locationGranted) {
            permanentlyDenied = false
            viewModel.refresh()
        }
        locationGranted = grantedNow
        onPauseOrDispose { }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val message = (uiState as? AirQualityUiState.Success)?.messageRes?.let { stringResource(it) }
    val retryLabel = stringResource(R.string.action_retry)
    LaunchedEffect(message) {
        message?.let {
            val result = snackbarHostState.showSnackbar(it, actionLabel = retryLabel, duration = SnackbarDuration.Long)
            viewModel.onMessageShown()
            if (result == SnackbarResult.ActionPerformed) viewModel.refresh()
        }
    }

    AirQualityContent(
        uiState = uiState,
        locationGranted = locationGranted,
        locationPermanentlyDenied = permanentlyDenied,
        onRefresh = viewModel::refresh,
        onActivityDurationChange = viewModel::onActivityDurationChange,
        onRequestLocation = {
            if (permanentlyDenied) {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
            } else {
                locationLauncher.launch(LOCATION_PERMISSION)
            }
        },
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@Composable
fun AirQualityContent(
    uiState: AirQualityUiState,
    locationGranted: Boolean,
    onRefresh: () -> Unit,
    onRequestLocation: () -> Unit,
    modifier: Modifier = Modifier,
    locationPermanentlyDenied: Boolean = false,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onActivityDurationChange: (Int) -> Unit = {},
) {
    val success = uiState as? AirQualityUiState.Success
    val category = success?.current?.usAqiPm25?.let(AqiCategory::fromUsAqi)
    val isRefreshing = when (uiState) {
        is AirQualityUiState.Success -> uiState.isRefreshing
        is AirQualityUiState.Error -> uiState.isRefreshing
        AirQualityUiState.Loading -> true
    }
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
            Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                HeroSkyBackground(category = category, height = 260.dp)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Header(isRefreshing = isRefreshing, onRefresh = onRefresh)
                    if (!locationGranted) {
                        PermissionCard(permanentlyDenied = locationPermanentlyDenied, onRequestLocation = onRequestLocation)
                    }
                    when (uiState) {
                        AirQualityUiState.Loading -> Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() }
                        is AirQualityUiState.Error -> ErrorCard(messageRes = uiState.messageRes, onRetry = onRefresh)
                        is AirQualityUiState.Success -> SuccessBody(
                            state = uiState,
                            onActivityDurationChange = onActivityDurationChange,
                        )
                    }
                    Text(
                        text = linkedStringResource(R.string.air_quality_attribution),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.air_quality_model_note),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun Header(isRefreshing: Boolean, onRefresh: () -> Unit, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "refresh")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1_000, easing = LinearEasing), RepeatMode.Restart),
        label = "refreshRotation",
    )
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.air_quality_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f),
        )
        FilledIconButton(
            onClick = onRefresh,
            enabled = !isRefreshing,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                disabledContainerColor = MaterialTheme.colorScheme.surface,
                disabledContentColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
            Icon(
                Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.air_quality_refresh),
                modifier = Modifier.graphicsLayer { rotationZ = if (isRefreshing) rotation else 0f },
            )
        }
    }
}

@Composable
private fun SuccessBody(state: AirQualityUiState.Success, onActivityDurationChange: (Int) -> Unit) {
    val placeName = state.placeName ?: stringResource(R.string.air_quality_place_fallback)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.air_quality_updated, placeName, state.current.observedAt.toTimeLabel()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AirQualityCard(airQuality = state.current, placeName = state.placeName, modifier = Modifier.fillMaxWidth())
        WhoGuidelineCard()
        state.activityAdvice?.let { advice ->
            ActivityWindowCard(advice = advice, onDurationChange = onActivityDurationChange)
        }
        Text(stringResource(R.string.air_quality_forecast_title), style = MaterialTheme.typography.titleMedium)
        if (state.forecast.isEmpty()) {
            Text(
                text = stringResource(R.string.air_quality_forecast_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val gap = 8.dp
                val visibleChips = state.forecast.size.coerceIn(1, FORECAST_VISIBLE_DAYS)
                val chipWidth = ((maxWidth - gap * (visibleChips - 1)) / visibleChips).coerceAtLeast(FORECAST_CHIP_MIN_WIDTH)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(state.forecast, key = { it.date.toEpochDay() }) { day ->
                        ForecastChip(
                            dayLabel = day.date.toShortDayLabel(),
                            maxPm25 = day.maxPm25,
                            averagePm25 = day.averagePm25,
                            category = day.maxUsAqiPm25?.let(AqiCategory::fromUsAqi),
                            accessibilityDayLabel = day.date.toDayLabel(),
                            modifier = Modifier.widthIn(min = chipWidth).animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WhoGuidelineCard(modifier: Modifier = Modifier) {
    InfoCard(text = stringResource(R.string.air_quality_who_guideline), modifier = modifier)
}

@Composable
private fun InfoCard(text: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun PermissionCard(permanentlyDenied: Boolean, onRequestLocation: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.air_quality_permission_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(
                    if (permanentlyDenied) R.string.air_quality_permission_denied_body else R.string.air_quality_permission_body,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onRequestLocation) {
                Text(
                    stringResource(
                        if (permanentlyDenied) R.string.air_quality_permission_settings else R.string.air_quality_permission_action,
                    ),
                )
            }
        }
    }
}

@Composable
private fun ErrorCard(messageRes: Int, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.air_quality_error_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(messageRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
        }
    }
}

private fun previewSuccess(): AirQualityUiState = runBlocking {
    val now = System.currentTimeMillis()
    val zone = ZoneId.systemDefault()
    val repository = FakeAirQualityRepository(now)
    val latest = requireNotNull(repository.observeLatest().first()) { "Data contoh udara kosong" }
    toAirQualityUiState(
        latest = latest,
        forecast = repository.observeForecast().first(),
        refresh = AirQualityRefreshState(hasAttempted = true, placeName = "Sleman"),
        today = now.toLocalDate(zone),
        zone = zone,
        activityAdvice = previewActivityAdvice(controlScore = 2),
    )
}

@Preview(name = "Font 1.3", fontScale = 1.3f, showBackground = true)
@PreviewLightDark
@Composable
private fun AirQualityContentPreview() {
    UdarasaTheme {
        AirQualityContent(uiState = previewSuccess(), locationGranted = true, onRefresh = {}, onRequestLocation = {})
    }
}

@PreviewLightDark
@Composable
private fun AirQualityContentErrorPreview() {
    UdarasaTheme {
        AirQualityContent(
            uiState = AirQualityUiState.Error(R.string.air_quality_no_location, isRefreshing = false),
            locationGranted = false,
            locationPermanentlyDenied = true,
            onRefresh = {},
            onRequestLocation = {},
        )
    }
}

private const val FORECAST_VISIBLE_DAYS = 5
private val FORECAST_CHIP_MIN_WIDTH = 56.dp
