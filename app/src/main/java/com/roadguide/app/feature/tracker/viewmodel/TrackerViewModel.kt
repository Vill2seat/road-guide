package com.roadguide.app.feature.tracker.viewmodel

import android.content.Context
import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roadguide.app.R
import com.roadguide.app.core.common.ScreenState
import com.roadguide.app.data.local.ValidatorConstants
import com.roadguide.app.data.local.entity.DailyReport
import com.roadguide.app.data.local.entity.EnvironmentalSample
import com.roadguide.app.data.local.entity.LocationPoint
import com.roadguide.app.data.local.entity.Route
import com.roadguide.app.data.local.entity.RouteStatus
import com.roadguide.app.data.local.settings.TrackingPrefs
import com.roadguide.app.data.repository.EnvironmentalSampleRepository
import com.roadguide.app.data.repository.LocationPointRepository
import com.roadguide.app.data.repository.PrivacyZoneRepository
import com.roadguide.app.data.repository.RouteRepository
import com.roadguide.app.data.source.LocationSource
import com.roadguide.app.domain.model.LocationPointSummary
import com.roadguide.app.domain.usecase.GetEnvironmentalSample
import com.roadguide.app.domain.usecase.GetDailyReport
import com.roadguide.app.domain.usecase.GetTrackingSettings
import com.roadguide.app.domain.usecase.impl.PrivacyScope
import com.roadguide.app.domain.usecase.impl.PrivacyZonePolicy
import com.roadguide.app.service.TrackingServiceController
import com.roadguide.app.map.model.MapPoint
import com.roadguide.app.core.util.ErrorHandler
import com.roadguide.app.core.util.NoDataException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import javax.inject.Inject
import timber.log.Timber
import java.time.LocalDate

private const val UNKNOWN_SPEED_MPS = 0.0

/** Aggregated metrics for the Tracker bottom sheet "Today Overview" section. */
data class TodayOverviewData(
    val distanceMeters: Double = 0.0,
    val durationSeconds: Long = 0L,
    val activityType: String = "unknown"
)

@HiltViewModel
class TrackerViewModel @Inject constructor(
    private val getTrackingSettings: GetTrackingSettings,
    private val trackingServiceController: TrackingServiceController,
    private val trackingPrefs: TrackingPrefs,
    private val environmentalSampleRepository: EnvironmentalSampleRepository,
    private val locationSource: LocationSource,
    private val locationPointRepository: LocationPointRepository,
    private val routeRepository: RouteRepository,
    private val privacyZoneRepository: PrivacyZoneRepository,
    private val getDailyReport: GetDailyReport,
    private val getEnvironmentalSample: GetEnvironmentalSample,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScreenState>(ScreenState.Loading)
    val uiState: StateFlow<ScreenState> = _uiState.asStateFlow()

    private val _trackingEnabled = MutableStateFlow(false)
    val trackingEnabled: StateFlow<Boolean> = _trackingEnabled.asStateFlow()

    private val _currentRoutePoints = MutableStateFlow<List<LocationPointSummary>>(emptyList())
    val currentRoutePoints: StateFlow<List<LocationPointSummary>> = _currentRoutePoints.asStateFlow()

    private val _todayRoute = MutableStateFlow<Route?>(null)
    val todayRoute: StateFlow<Route?> = _todayRoute.asStateFlow()

    private val _todayOverview = MutableStateFlow(TodayOverviewData())
    val todayOverview: StateFlow<TodayOverviewData> = _todayOverview.asStateFlow()

    private val _routeLineChunks = MutableStateFlow<List<List<MapPoint>>>(emptyList())
    val routeLineChunks: StateFlow<List<List<MapPoint>>> = _routeLineChunks.asStateFlow()

    private val _environmentalSample = MutableStateFlow<EnvironmentalSample?>(null)
    val environmentalSample: StateFlow<EnvironmentalSample?> = _environmentalSample.asStateFlow()

    private val _environmentalSampleError = MutableStateFlow<String?>(null)
    val environmentalSampleError: StateFlow<String?> = _environmentalSampleError.asStateFlow()

    private val _isEnvironmentalStale = MutableStateFlow(false)
    val isEnvironmentalStale: StateFlow<Boolean> = _isEnvironmentalStale.asStateFlow()

    private val _dailyReport = MutableStateFlow<DailyReport?>(null)
    val dailyReport: StateFlow<DailyReport?> = _dailyReport.asStateFlow()

    private val _locationUpdates = MutableStateFlow<Location?>(null)
    val locationUpdates: StateFlow<Location?> = _locationUpdates.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    init {
        loadTrackingState()
        observeTodayData()
        observeLatestEnvironment()
        observeTodayReport()
        collectLocationUpdates()
    }

    fun loadTrackingState() {
        viewModelScope.launch {
            try {
                val state = getTrackingSettings.invoke()
                val preferences = trackingPrefs.preferencesFlow.take(1).firstOrNull()
                    ?: return@launch
                _uiState.value = ScreenState.Success
                _trackingEnabled.value = state.trackingEnabled
                _isPaused.value = preferences.trackingPaused
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = ErrorHandler.handleErrorAsState(e)
            }
        }
    }

    private fun observeTodayData() {
        viewModelScope.launch {
            try {
                val routesFlow = combine(
                    combine(
                        routeRepository.observeByStatus(RouteStatus.IN_PROGRESS),
                        routeRepository.observeByStatus(RouteStatus.PAUSED)
                    ) { inProgress, paused -> inProgress + paused },
                    routeRepository.getByDate(LocalDate.now().toString())
                ) { activeRoutes, todayRoutes ->
                    (activeRoutes + todayRoutes).distinctBy(Route::id)
                }
                routesFlow.flatMapLatest { routes ->
                    val route = routes.maxByOrNull(Route::startTime)
                    val pointsFlow = route?.let {
                        locationPointRepository.observeByRoute(it.id)
                    } ?: flowOf(emptyList())
                    combine(pointsFlow, privacyZoneRepository.observeActiveZones()) { routePoints, activeZones ->
                        val visiblePoints = PrivacyZonePolicy.filterPoints(
                            routePoints,
                            activeZones,
                            PrivacyScope.HISTORY
                        )
                        val (routeLines, finalLine) = visiblePoints.fold(
                            emptyList<List<MapPoint>>() to emptyList<MapPoint>()
                        ) { (accLines, accLine), point ->
                            val previous = accLine.lastOrNull()
                            val newLine = if (previous != null && PrivacyZonePolicy.excludesPath(
                                previous.latitude, previous.longitude,
                                point.latitude, point.longitude,
                                activeZones, PrivacyScope.HISTORY
                            )) {
                                if (accLine.size >= 2) {
                                    accLines + listOf(accLine) to listOf(MapPoint(point.latitude, point.longitude))
                                } else {
                                    accLines to listOf(MapPoint(point.latitude, point.longitude))
                                }
                            } else {
                                accLines to accLine + MapPoint(point.latitude, point.longitude)
                            }
                            newLine
                        }
                        val allRouteLines = if (finalLine.size >= 2) {
                            routeLines + listOf(finalLine)
                        } else {
                            routeLines
                        }

                        val summaries = visiblePoints.map { point ->
                            LocationPointSummary(
                                id = point.id,
                                latitude = point.latitude,
                                longitude = point.longitude,
                                timestamp = point.timestamp,
                                activityType = point.speedMetersPerSecond?.let { speed ->
                                    when {
                                        speed < 0.5f -> "stationary"
                                        speed < 2.0f -> "walking"
                                        speed < 6.0f -> "running"
                                        else -> "cycling"
                                    }
                                } ?: "unknown",
                                speedMps = point.speedMetersPerSecond?.toDouble() ?: UNKNOWN_SPEED_MPS
                            )
                        }
                        val visibleRoute = route?.let { storedRoute ->
                            if (
                                routePoints.isEmpty() &&
                                activeZones.any { it.isActive && it.excludeFromHistory }
                            ) {
                                null
                            } else if (routePoints.isNotEmpty()) {
                                storedRoute.copy(
                                    distanceMeters = PrivacyZonePolicy.recordedDistanceMeters(
                                        routePoints,
                                        activeZones
                                    ),
                                    totalDurationSeconds = PrivacyZonePolicy.recordedDurationSeconds(
                                        routePoints,
                                        activeZones
                                    )
                                )
                            } else {
                                storedRoute
                            }
                        }
                        Triple(visibleRoute, summaries, allRouteLines)
                    }
                }.collect { (route, points, lines) ->
                    _todayRoute.value = route
                    _currentRoutePoints.value = points
                    _routeLineChunks.value = lines
                    _todayOverview.value = TodayOverviewData(
                        distanceMeters = route?.distanceMeters ?: 0.0,
                        durationSeconds = route?.totalDurationSeconds ?: 0L,
                        activityType = points.lastOrNull()?.activityType ?: "unknown"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Failed to observe today's tracker data")
                _uiState.value = ErrorHandler.handleErrorAsState(e)
            }
        }
    }

    private fun observeLatestEnvironment() {
        viewModelScope.launch {
            try {
                environmentalSampleRepository.getLatest().collect { sample ->
                    _environmentalSample.value = sample
                    _isEnvironmentalStale.value = isStale(sample)
                    _environmentalSampleError.value = null
                    if (sample == null || isStale(sample)) {
                        refreshEnvironment()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Failed to observe latest environment")
                _uiState.value = ErrorHandler.handleErrorAsState(
                    NoDataException(context.getString(R.string.environment_load_failed))
                )
            }
        }
    }

    /**
     * Запрашивает свежие данные погоды/AQI: последняя известная геопозиция через
     * [LocationSource.getLastLocation] → [GetEnvironmentalSample]. При отсутствии
     * геопозиции или данных — устанавливает сообщение об ошибке из строковых ресурсов,
     * дефолтные координаты не подставляются.
     */
    fun refreshEnvironment() {
        viewModelScope.launch {
            try {
                val location = locationSource.getLastLocation()
                if (location != null) {
                    val sample = getEnvironmentalSample.invoke(location.latitude, location.longitude)
                    _environmentalSample.value = sample
                    _isEnvironmentalStale.value = isStale(sample)
                    _environmentalSampleError.value = if (sample == null) {
                        context.getString(R.string.tracker_environment_no_data)
                    } else {
                        null
                    }
                } else {
                    _environmentalSample.value = null
                    _isEnvironmentalStale.value = false
                    _environmentalSampleError.value = context.getString(R.string.tracker_environment_no_location)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _environmentalSample.value = null
                _isEnvironmentalStale.value = false
                _environmentalSampleError.value =
                    context.getString(R.string.environment_load_failed)
            }
        }
    }

    private fun isStale(sample: EnvironmentalSample?): Boolean {
        if (sample == null) return true
        val ageMs = System.currentTimeMillis() - sample.timestamp
        val maxAgeMs = ValidatorConstants.MAX_ENV_DATA_AGE_HOURS.toLong() * 3600L * 1000L
        return ageMs > maxAgeMs
    }

    private fun observeTodayReport() {
        viewModelScope.launch {
            try {
                getDailyReport.observeByDate(LocalDate.now().toString()).collect { report ->
                    _dailyReport.value = report
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Failed to observe today's report")
                _uiState.value = ErrorHandler.handleErrorAsState(e)
            }
        }
    }

    private fun collectLocationUpdates() {
        viewModelScope.launch {
            try {
                combine(
                    locationSource.locationUpdates,
                    privacyZoneRepository.observeActiveZones()
                ) { location, activeZones ->
                    val decision = PrivacyZonePolicy.decisionAt(
                        location.latitude,
                        location.longitude,
                        activeZones
                    )
                    location.takeUnless { decision.excludeFromHistory }
                }.collect { location ->
                    _locationUpdates.value = location
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _locationUpdates.value = null
                _uiState.value = ErrorHandler.handleErrorAsState(e)
            }
        }
    }

    fun toggleTracking(enabled: Boolean) {
        viewModelScope.launch {
            try {
                trackingServiceController.setTrackingEnabled(enabled)
                val state = getTrackingSettings.invoke()
                _trackingEnabled.value = state.trackingEnabled
                _isPaused.value = false
                _uiState.value = ScreenState.Success
            } catch (e: Exception) {
                _uiState.value = ErrorHandler.handleErrorAsState(e)
            }
        }
    }

    fun startTracking() {
        toggleTracking(true)
    }

    fun stopTracking() {
        toggleTracking(false)
    }

    fun pauseTracking() {
        viewModelScope.launch {
            try {
                trackingServiceController.pauseTracking()
                _isPaused.value = true
                _uiState.value = ScreenState.Success
            } catch (e: Exception) {
                _uiState.value = ErrorHandler.handleErrorAsState(e)
            }
        }
    }

    fun resumeTracking() {
        viewModelScope.launch {
            try {
                trackingServiceController.resumeTracking()
                _isPaused.value = false
                _uiState.value = ScreenState.Success
            } catch (e: Exception) {
                _uiState.value = ErrorHandler.handleErrorAsState(e)
            }
        }
    }

}
