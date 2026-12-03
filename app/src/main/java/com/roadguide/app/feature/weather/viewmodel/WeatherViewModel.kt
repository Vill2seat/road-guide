package com.roadguide.app.feature.weather.viewmodel

import android.content.Context
import android.net.ConnectivityManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roadguide.app.R
import com.roadguide.app.core.common.ScreenState
import com.roadguide.app.core.util.ErrorHandler
import com.roadguide.app.core.util.NoDataException
import com.roadguide.app.data.local.entity.EnvironmentalSample
import com.roadguide.app.data.source.LocationSource
import com.roadguide.app.domain.usecase.GetEnvironmentalSample
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val getEnvironmentalSample: GetEnvironmentalSample,
    private val locationSource: LocationSource,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScreenState>(ScreenState.Loading)
    val uiState: StateFlow<ScreenState> = _uiState.asStateFlow()

    private val _sample = MutableStateFlow<EnvironmentalSample?>(null)
    val sample: StateFlow<EnvironmentalSample?> = _sample.asStateFlow()

    private val _lat = MutableStateFlow(0.0)
    val lat: StateFlow<Double> = _lat.asStateFlow()

    private val _lon = MutableStateFlow(0.0)
    val lon: StateFlow<Double> = _lon.asStateFlow()

    init {
        loadWeatherForCurrentLocation()
    }

    /**
     * Загружает погоду для последней известной геопозиции устройства через
     * [LocationSource.getLastLocation]. Проверяет сеть и наличие геопозиции;
     * при отсутствии данных возвращает соответствующее состояние ошибки,
     * дефолтные координаты не подставляются.
     */
    private fun loadWeatherForCurrentLocation() {
        viewModelScope.launch {
            if (!isOnline()) {
                _uiState.value = ScreenState.NoNetwork(
                    context.getString(R.string.no_network_message)
                )
                return@launch
            }
            try {
                val location = locationSource.getLastLocation()
                if (location != null) {
                    loadEnvironmentalData(location.latitude, location.longitude)
                } else {
                    _uiState.value = ScreenState.NoLocation(
                        context.getString(R.string.no_location_message)
                    )
                }
            } catch (_: Exception) {
                _uiState.value = ErrorHandler.handleErrorAsState(
                    NoDataException("environment load failed")
                )
            }
        }
    }

    fun loadEnvironmentalData(lat: Double, lon: Double) {
        _lat.value = lat
        _lon.value = lon
        viewModelScope.launch {
            if (!isOnline()) {
                _uiState.value = ScreenState.NoNetwork(
                    context.getString(R.string.no_network_message)
                )
                return@launch
            }
            try {
                _uiState.value = ScreenState.Loading
                val sample = getEnvironmentalSample.invoke(lat, lon)
                _sample.value = sample
                _uiState.value = if (sample != null) {
                    ScreenState.Success
                } else {
                    ScreenState.NoData(context.getString(R.string.no_data_message))
                }
            } catch (_: Exception) {
                _uiState.value = ErrorHandler.handleErrorAsState(
                    NoDataException("environment load failed")
                )
            }
        }
    }

    fun refresh() {
        loadWeatherForCurrentLocation()
    }

    private fun isOnline(): Boolean {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return connectivityManager.activeNetworkInfo?.isConnected == true
    }
}