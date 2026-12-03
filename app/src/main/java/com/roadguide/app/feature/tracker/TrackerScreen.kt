package com.roadguide.app.feature.tracker
import org.maplibre.android.maps.MapLibreMap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.roadguide.app.R
import com.roadguide.app.core.common.ScreenState
import com.roadguide.app.core.ui.components.EnvironmentMetric
import com.roadguide.app.core.ui.theme.ErrorPlaceholder
import com.roadguide.app.core.ui.theme.LoadingPlaceholder
import com.roadguide.app.core.ui.theme.RgColor
import com.roadguide.app.core.ui.theme.RgDimens
import com.roadguide.app.core.ui.theme.RgIcon
import com.roadguide.app.feature.tracker.viewmodel.TodayOverviewData
import com.roadguide.app.feature.tracker.viewmodel.TrackerViewModel
import com.roadguide.app.map.MapView
import com.roadguide.app.map.addLocationMarker
import com.roadguide.app.map.addRoutePolylines
import com.roadguide.app.map.focusCameraOnPoints
import com.roadguide.app.map.model.MapPoint
import com.roadguide.app.map.removeLocationMarker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import org.maplibre.android.camera.CameraUpdateFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerScreen(
    modifier: Modifier = Modifier,
    onOpenTimeline: () -> Unit = {},
    onOpenDailyReport: () -> Unit = {},
    onOpenMapSettings: () -> Unit = {},
    onOpenEnvironmentDetails: () -> Unit = {},
    onOpenPlanner: () -> Unit = {}
) {
    val trackerViewModel: TrackerViewModel = hiltViewModel()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val uiState by trackerViewModel.uiState.collectAsStateWithLifecycle(lifecycleOwner)
    val trackingEnabled by trackerViewModel.trackingEnabled.collectAsStateWithLifecycle(lifecycleOwner)
    val isPaused by trackerViewModel.isPaused.collectAsStateWithLifecycle(lifecycleOwner)
    val routeLineChunks by trackerViewModel.routeLineChunks.collectAsStateWithLifecycle(lifecycleOwner)
    val todayRoute by trackerViewModel.todayRoute.collectAsStateWithLifecycle(lifecycleOwner)
    val environmentalSample by trackerViewModel.environmentalSample.collectAsStateWithLifecycle(lifecycleOwner)
    val environmentalSampleError by trackerViewModel.environmentalSampleError.collectAsStateWithLifecycle(lifecycleOwner)
    val isEnvironmentalStale by trackerViewModel.isEnvironmentalStale.collectAsStateWithLifecycle(lifecycleOwner)
    val dailyReport by trackerViewModel.dailyReport.collectAsStateWithLifecycle(lifecycleOwner)
    val todayOverview by trackerViewModel.todayOverview.collectAsStateWithLifecycle(lifecycleOwner)
    val location by trackerViewModel.locationUpdates.collectAsStateWithLifecycle(lifecycleOwner)

    val mapReference = remember { mutableStateOf<MapLibreMap?>(null) }
    val sheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        skipHiddenState = true
    )
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)
    val sheetScope = rememberCoroutineScope()
    val sheetExpanded = sheetState.targetValue == SheetValue.Expanded
    val mapContentKey = Pair(todayRoute?.id, routeLineChunks)

    Scaffold(modifier = modifier.fillMaxSize()) { outerPadding ->
        when (val state = uiState) {
            ScreenState.Loading -> LoadingPlaceholder(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(outerPadding)
            )
            is ScreenState.Error -> ErrorPlaceholder(
                message = state.message,
                onRetry = { trackerViewModel.loadTrackingState() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(outerPadding)
            )
            is ScreenState.NoNetwork, is ScreenState.NoData, is ScreenState.NoLocation, is ScreenState.StaleData -> {
                val msg = when (state) {
                    is ScreenState.NoNetwork -> state.message
                    is ScreenState.NoData -> state.message
                    is ScreenState.NoLocation -> state.message
                    is ScreenState.StaleData -> state.message
                    else -> "Unknown error"
                }
                ErrorPlaceholder(
                    message = msg,
                    onRetry = { trackerViewModel.loadTrackingState() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(outerPadding)
                )
            }
            ScreenState.Success, ScreenState.Empty -> {
                BottomSheetScaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(outerPadding),
                    scaffoldState = scaffoldState,
                    sheetPeekHeight = RgDimens.SheetPeekCollapsed,
                    sheetShape = RoundedCornerShape(
                        topStart = RgDimens.RadiusSheet,
                        topEnd = RgDimens.RadiusSheet
                    ),
                    sheetContainerColor = MaterialTheme.colorScheme.background,
                    sheetContent = {
                        TrackerBottomSheet(
                            isExpanded = sheetExpanded,
                            todayRoute = todayRoute,
                            activityType = todayOverview.activityType,
                            environmentalSample = environmentalSample,
                            environmentalSampleError = environmentalSampleError,
                            isEnvironmentalStale = isEnvironmentalStale,
                            dailyReport = dailyReport,
                            onOpenTimeline = onOpenTimeline,
                            onOpenDailyReport = onOpenDailyReport,
                            onOpenEnvironmentDetails = onOpenEnvironmentDetails,
                            onRefreshEnvironment = trackerViewModel::refreshEnvironment
                        )
                    },
                    sheetDragHandle = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(vertical = 6.dp)
                                .clickable {
                                    sheetScope.launch {
                                        if (sheetState.targetValue == SheetValue.Expanded) {
                                            sheetState.partialExpand()
                                        } else {
                                            sheetState.expand()
                                        }
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(RgDimens.DragHandleWidth)
                                    .height(RgDimens.DragHandleHeight)
                                    .clip(RoundedCornerShape(RgDimens.RadiusFull))
                                    .background(RgColor.DragHandle)
                            )
                        }
                    }
                ) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        // Collapsed: map ends exactly at the always-visible
                        // handle strip (peek), no white gap. Expanded: sheet
                        // covers 70% of the screen.
                        val mapBottomPadding by animateDpAsState(
                            targetValue = if (sheetState.targetValue == SheetValue.Expanded)
                                maxHeight * 0.70f
                            else
                                RgDimens.SheetPeekCollapsed,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "sheetMapHeight"
                        )

                        MapView(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = mapBottomPadding),
                            mapContentKey = mapContentKey,
                            onMapUpdate = { map ->
                                mapReference.value = map
                                location?.let { map.addLocationMarker(context, it.latitude, it.longitude) }
                                    ?: map.removeLocationMarker()
                                map.addRoutePolylines(routeLineChunks)
                            },
                            onMapReady = { map ->
                                mapReference.value = map
                                val points = routeLineChunks.flatten()
                                if (points.isNotEmpty()) {
                                    map.focusCameraOnPoints(points)
                                } else {
                                    location?.let {
                                        map.focusCameraOnPoints(
                                            listOf(MapPoint(it.latitude, it.longitude))
                                        )
                                    }
                                }
                            }
                        )
                        if (sheetExpanded) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.28f))
                                    .clickable {
                                        sheetScope.launch { sheetState.partialExpand() }
                                    }
                            )
                        }
                        TrackingStatusPill(
                            enabled = trackingEnabled,
                            paused = isPaused,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(start = RgDimens.Space4, top = RgDimens.Space2)
                                .clickable {
                                    sheetScope.launch { sheetState.partialExpand() }
                                }
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(end = RgDimens.Space4, top = RgDimens.Space2),
                            verticalArrangement = Arrangement.spacedBy(RgDimens.Space2)
                        ) {
                            MapActionButton(
                                icon = RgIcon.Search,
                                description = stringResource(R.string.tracker_search_map),
                                onClick = onOpenPlanner
                            )
                            MapActionButton(
                                icon = RgIcon.Plus,
                                description = stringResource(R.string.map_zoom_in),
                                onClick = {
                                    mapReference.value?.animateCamera(
                                        CameraUpdateFactory.zoomIn(),
                                        250
                                    )
                                }
                            )
                            MapActionButton(
                                icon = RgIcon.Minus,
                                description = stringResource(R.string.map_zoom_out),
                                onClick = {
                                    mapReference.value?.animateCamera(
                                        CameraUpdateFactory.zoomOut(),
                                        250
                                    )
                                }
                            )
                            MapActionButton(
                                icon = RgIcon.Locate,
                                description = stringResource(R.string.tracker_locate_me),
                                onClick = {
                                    location?.let {
                                        mapReference.value?.focusCameraOnPoints(
                                            listOf(MapPoint(it.latitude, it.longitude))
                                        )
                                    }
                                }
                            )
                            MapActionButton(
                                icon = RgIcon.Layers,
                                description = stringResource(R.string.settings_map),
                                onClick = onOpenMapSettings
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackerBottomSheet(
    isExpanded: Boolean,
    todayRoute: com.roadguide.app.data.local.entity.Route?,
    activityType: String,
    environmentalSample: com.roadguide.app.data.local.entity.EnvironmentalSample?,
    environmentalSampleError: String?,
    isEnvironmentalStale: Boolean,
    dailyReport: com.roadguide.app.data.local.entity.DailyReport?,
    onOpenTimeline: () -> Unit,
    onOpenDailyReport: () -> Unit,
    onOpenEnvironmentDetails: () -> Unit,
    onRefreshEnvironment: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(
                fraction = if (isExpanded) 0.70f else 0.40f
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = RgDimens.Space4)
            .padding(bottom = RgDimens.Space6),
        verticalArrangement = Arrangement.spacedBy(RgDimens.Space4)
    ) {
        SectionHeader(stringResource(R.string.tracker_overview_title))
        OverviewCard(
            todayRoute = todayRoute,
            activityType = activityType,
            dailyReport = dailyReport,
            onOpenDailyReport = {},
            onOpenTimeline = {}
        )

        SectionHeader(stringResource(R.string.tracker_environment_title))
        EnvironmentCard(
            environmentalSample = environmentalSample,
            environmentalSampleError = environmentalSampleError,
            isEnvironmentalStale = isEnvironmentalStale,
            onOpenEnvironmentDetails = onOpenEnvironmentDetails
        )
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun OverviewCard(
    todayRoute: com.roadguide.app.data.local.entity.Route?,
    activityType: String,
    dailyReport: com.roadguide.app.data.local.entity.DailyReport?,
    onOpenDailyReport: () -> Unit,
    onOpenTimeline: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(RgDimens.Space3),
            horizontalArrangement = Arrangement.spacedBy(RgDimens.Space2)
        ) {
            OverviewMetric(
                value = todayRoute?.distanceMeters?.let {
                    String.format(Locale.getDefault(), "%.1f km", it / 1000.0)
                } ?: stringResource(R.string.value_unavailable),
                label = stringResource(R.string.tracker_metric_distance),
                modifier = Modifier.weight(1f)
            )
            OverviewMetric(
                value = todayRoute?.totalDurationSeconds?.let { formatDuration(it) }
                    ?: stringResource(R.string.value_unavailable),
                label = stringResource(R.string.tracker_metric_duration),
                modifier = Modifier.weight(1f)
            )
            OverviewMetric(
                value = stringResource(activityLabelRes(activityType)),
                label = stringResource(R.string.tracker_metric_activity),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun EnvironmentCard(
    environmentalSample: com.roadguide.app.data.local.entity.EnvironmentalSample?,
    environmentalSampleError: String?,
    isEnvironmentalStale: Boolean,
    onOpenEnvironmentDetails: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(RgDimens.Space4),
            verticalArrangement = Arrangement.spacedBy(RgDimens.Space2)
        ) {
            environmentalSampleError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } ?: environmentalSample?.let { sample ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(RgDimens.Space2)
                ) {
                    EnvironmentTile(
                        icon = RgIcon.Sun,
                        label = stringResource(R.string.tracker_temperature_label),
                        value = sample.temperatureCelsius?.let {
                            stringResource(R.string.tracker_temperature_value, it)
                        } ?: stringResource(R.string.value_unavailable)
                    )
                    EnvironmentTile(
                        icon = RgIcon.Wind,
                        label = stringResource(R.string.tracker_wind_label),
                        value = sample.windSpeedMs?.let {
                            stringResource(R.string.tracker_wind_value, it)
                        } ?: stringResource(R.string.value_unavailable)
                    )
                    EnvironmentTile(
                        icon = RgIcon.Cloud,
                        label = stringResource(R.string.tracker_cloud_label),
                        value = sample.cloudCoverPercent?.let {
                            stringResource(R.string.tracker_percent_value, it)
                        } ?: stringResource(R.string.value_unavailable)
                    )
                    EnvironmentTile(
                        icon = RgIcon.Droplets,
                        label = stringResource(R.string.tracker_fog_label),
                        value = sample.pm2_5?.let {
                            stringResource(R.string.tracker_pm25_value, it)
                        } ?: sample.relativeHumidityPercent?.let {
                            stringResource(R.string.tracker_humidity_value, it)
                        } ?: stringResource(R.string.value_unavailable)
                    )
                }
                Text(
                    stringResource(
                        R.string.tracker_environment_sample_time,
                        SimpleDateFormat("HH:mm", Locale.getDefault())
                            .format(Date(sample.timestamp))
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isEnvironmentalStale) {
                    Text(
                        text = stringResource(R.string.tracker_environment_stale),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } ?: Text(
                stringResource(R.string.tracker_environment_no_location),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onOpenEnvironmentDetails,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(stringResource(R.string.tracker_environment_details))
            }
        }
    }
}

@Composable
private fun EnvironmentTile(
    icon: RgIcon.IconData,
    label: String,
    value: String
) {
    Column(
        modifier = Modifier
            .width(112.dp)
            .clip(RoundedCornerShape(RgDimens.RadiusMedium))
            .background(RgColor.SurfaceVariant)
            .padding(RgDimens.Space3),
        verticalArrangement = Arrangement.spacedBy(RgDimens.Space2)
    ) {
        RgIcon.RgIconComposable(
            icon = icon.copy(color = RgColor.Primary),
            modifier = Modifier.size(RgDimens.IconMedium)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuickActionsRow(
    trackingEnabled: Boolean,
    isPaused: Boolean,
    onToggleTracking: (Boolean) -> Unit,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(RgDimens.Space2)
    ) {
        if (trackingEnabled) {
            ActionButton(
                icon = if (isPaused) RgIcon.Play else RgIcon.Pause,
                label = stringResource(if (isPaused) R.string.tracker_resume else R.string.tracker_pause),
                onClick = onPauseResume,
                containerColor = if (isPaused) RgColor.Primary else RgColor.PrimaryContainer,
                contentColor = if (isPaused) RgColor.OnPrimary else RgColor.OnSurface,
                modifier = Modifier.fillMaxWidth()
            )
            ActionButton(
                icon = RgIcon.Close,
                label = stringResource(R.string.tracker_stop),
                onClick = onStop,
                containerColor = RgColor.Primary,
                contentColor = RgColor.OnPrimary,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            ActionButton(
                icon = RgIcon.Play,
                label = stringResource(R.string.tracker_start),
                onClick = { onToggleTracking(true) },
                containerColor = RgColor.Primary,
                contentColor = RgColor.OnPrimary,
                modifier = Modifier.fillMaxWidth()
            )
        }
        ActionButton(
            icon = RgIcon.Refresh,
            label = stringResource(R.string.tracker_refresh),
            onClick = onRefresh,
            containerColor = RgColor.PrimaryContainer,
            contentColor = RgColor.OnSurface,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ActionButton(
    icon: RgIcon.IconData,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = RgColor.Primary,
    contentColor: Color = RgColor.OnPrimary
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(RgDimens.ButtonHeight),
        shape = RoundedCornerShape(RgDimens.RadiusButton),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        RgIcon.RgIconComposable(
            icon = icon.copy(color = contentColor),
            modifier = Modifier.size(RgDimens.IconMedium)
        )
        Spacer(Modifier.width(RgDimens.Space2))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

private fun activityLabelRes(activityType: String): Int = when (activityType) {
    "walking" -> R.string.timeline_event_walking
    "running" -> R.string.timeline_event_running
    "cycling" -> R.string.timeline_event_cycling
    "stationary" -> R.string.timeline_event_stop
    else -> R.string.value_unavailable
}

private fun aqiColorFor(aqi: Int): Color = when {
    aqi <= 20 -> RgColor.ExposureGood
    aqi <= 40 -> RgColor.ExposureModerate
    aqi <= 60 -> RgColor.ExposureHigh
    else -> RgColor.ExposureVeryHigh
}

private fun aqiBandLabelRes(aqi: Int): Int = when {
    aqi <= 20 -> R.string.aqi_band_good
    aqi <= 40 -> R.string.aqi_band_moderate
    aqi <= 60 -> R.string.aqi_band_high
    else -> R.string.aqi_band_very_high
}

private fun isValidAqi(value: Int): Boolean = value in 1..500

private fun formatDuration(seconds: Long): String {
    val totalMinutes = (seconds / 60).toInt()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) {
        "%dh%02dm".format(Locale.getDefault(), hours, minutes)
    } else {
        "%dm".format(Locale.getDefault(), minutes)
    }
}

@Composable
private fun OverviewMetric(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(RgDimens.RadiusSmall))
            .background(RgColor.SurfaceVariant)
            .padding(RgDimens.Space3),
        horizontalAlignment = Alignment.Start
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TrackingStatusPill(enabled: Boolean, paused: Boolean, modifier: Modifier = Modifier) {
    val label = when {
        !enabled -> stringResource(R.string.tracker_state_stopped)
        paused -> stringResource(R.string.tracker_state_paused)
        else -> stringResource(R.string.tracker_state_recording)
    }
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(RgDimens.RadiusFull),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = RgDimens.Space4, vertical = RgDimens.Space2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RgIcon.RgIconComposable(
                icon = RgIcon.CheckCircle.copy(
                    color = if (enabled && !paused) RgColor.Primary else RgColor.OnSurfaceVariant
                ),
                modifier = Modifier.size(RgDimens.IconSmall),
                contentDescription = null
            )
            Spacer(Modifier.width(RgDimens.Space2))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun MapActionButton(
    icon: RgIcon.IconData,
    description: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(RgDimens.TouchTargetMinimum)
    ) {
        Card(
            shape = CircleShape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = RgDimens.Elevation2)
        ) {
            Box(
                modifier = Modifier.size(RgDimens.MapControlCircleSize),
                contentAlignment = Alignment.Center
            ) {
                RgIcon.RgIconComposable(
                    icon = icon.copy(color = RgColor.Primary),
                    contentDescription = description
                )
            }
        }
    }
}
