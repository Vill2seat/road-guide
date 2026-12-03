package com.roadguide.app.feature.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.roadguide.app.R
import com.roadguide.app.core.common.ScreenState
import com.roadguide.app.core.ui.components.MetricRow
import com.roadguide.app.core.ui.theme.ErrorPlaceholder
import com.roadguide.app.core.ui.theme.LoadingPlaceholder
import com.roadguide.app.core.ui.theme.RgColor
import com.roadguide.app.core.ui.theme.RgDimens
import com.roadguide.app.core.ui.theme.RgIcon
import com.roadguide.app.data.local.entity.DataQuality
import com.roadguide.app.data.local.entity.EnvironmentalSample
import com.roadguide.app.feature.weather.viewmodel.WeatherViewModel

@Composable
fun WeatherScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {}
) {
    val weatherViewModel: WeatherViewModel = hiltViewModel()

    val uiState by weatherViewModel.uiState.collectAsStateWithLifecycle()
    val sample by weatherViewModel.sample.collectAsStateWithLifecycle()

    val uiStateValue = uiState

    Scaffold(
        modifier = modifier.fillMaxSize()
    ) { padding ->
        androidx.compose.foundation.layout.Box(modifier = Modifier.padding(padding)) {
            when (uiStateValue) {
                ScreenState.Loading -> LoadingPlaceholder(modifier = Modifier.fillMaxSize())
                is ScreenState.Error -> ErrorPlaceholder(
                    message = uiStateValue.message,
                    onRetry = { weatherViewModel.refresh() },
                    modifier = Modifier.fillMaxSize()
                )
                ScreenState.Success, ScreenState.Empty -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = RgDimens.Space4)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onBack) {
                                RgIcon.RgIconComposable(
                                    icon = RgIcon.Back,
                                    contentDescription = stringResource(R.string.common_back)
                                )
                            }
                            Text(
                                text = stringResource(R.string.environment_details_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.size(RgDimens.Space2))

                        val currentSample = sample
                        if (currentSample == null) {
                            Text(
                                text = stringResource(R.string.environment_no_data),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = stringResource(
                                    R.string.environment_sample_location,
                                    formatLocation(currentSample.latitude, currentSample.longitude)
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.size(RgDimens.Space6))
                            WeatherHeaderCard(sample = currentSample)
                            Spacer(modifier = Modifier.size(RgDimens.Space6))
                            WeatherDetailsCard(sample = currentSample)
                            Spacer(modifier = Modifier.size(RgDimens.Space6))

                            Button(
                                onClick = { weatherViewModel.refresh() },
                                shape = RoundedCornerShape(RgDimens.RadiusButton),
                                colors = ButtonDefaults.buttonColors(containerColor = RgColor.Primary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.weather_refresh), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
                else -> {
                    val msg = when (uiStateValue) {
                        is ScreenState.NoNetwork -> uiStateValue.message
                        is ScreenState.NoData -> uiStateValue.message
                        is ScreenState.NoLocation -> uiStateValue.message
                        is ScreenState.StaleData -> uiStateValue.message
                        else -> "Unknown error"
                    }
                    ErrorPlaceholder(
                        message = msg,
                        onRetry = { weatherViewModel.refresh() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherHeaderCard(sample: EnvironmentalSample) {
    val aqi = sample.europeanAqi?.takeIf(::isValidAqi)
        ?: sample.usAqi?.takeIf(::isValidAqi)
    val aqiColor = aqi?.let(::aqiColorFor) ?: MaterialTheme.colorScheme.onSurfaceVariant
    val aqiLabel = aqi?.let { aqiBandLabel(it) }
        ?: stringResource(R.string.air_quality_insufficient)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RgDimens.RadiusCard),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(RgDimens.Space4)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column() {
                    Text(
                        text = stringResource(R.string.air_quality_card_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = aqi?.toString()
                            ?: stringResource(R.string.air_quality_insufficient),
                        style = MaterialTheme.typography.headlineMedium,
                        color = aqiColor
                    )
                    Text(
                        text = aqiLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = sample.dataQuality.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = qualityColorFor(sample.dataQuality)
                    )
                    Text(
                        text = sample.source.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherDetailsCard(sample: EnvironmentalSample) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RgDimens.RadiusCard),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(RgDimens.Space4)
        ) {
            Text(
                text = stringResource(R.string.weather_conditions_card_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.size(RgDimens.Space5))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricRow(
                    label = stringResource(R.string.temperature_label),
                    value = sample.temperatureCelsius?.let { "${it.toInt()}C" } ?: stringResource(R.string.value_unavailable)
                )
                MetricRow(
                    label = stringResource(R.string.feels_like_label),
                    value = sample.apparentTemperatureCelsius?.let { "${it.toInt()}C" } ?: stringResource(R.string.value_unavailable)
                )
                MetricRow(
                    label = stringResource(R.string.humidity_label),
                    value = sample.relativeHumidityPercent?.let { "${it.toInt()}%" } ?: stringResource(R.string.value_unavailable)
                )
            }

            Spacer(modifier = Modifier.size(RgDimens.Space2))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricRow(
                    label = stringResource(R.string.wind_label),
                    value = sample.windSpeedMs?.let { stringResource(R.string.wind_speed_value_ms, it) } ?: stringResource(R.string.value_unavailable)
                )
                MetricRow(
                    label = stringResource(R.string.cloud_cover_label),
                    value = sample.cloudCoverPercent?.let { "${it.toInt()}%" } ?: stringResource(R.string.value_unavailable)
                )
                MetricRow(
                    label = stringResource(R.string.uv_index_label),
                    value = sample.uvIndex?.let { "${it.toInt()}" } ?: stringResource(R.string.value_unavailable)
                )
            }
        }
    }
}

private fun formatLocation(lat: Double, lon: Double): String {
    val latText = if (lat != 0.0) lat.toString().take(6) else "—"
    val lonText = if (lon != 0.0) lon.toString().take(6) else "—"
    return "$latText, $lonText"
}

private fun isValidAqi(value: Int): Boolean = value in 1..500

private fun aqiColorFor(aqi: Int): Color {
    return when (aqi) {
        in 0..50 -> RgColor.ExposureGood
        in 51..100 -> RgColor.ExposureModerate
        in 101..150 -> RgColor.ExposureHigh
        else -> RgColor.ExposureVeryHigh
    }
}

@Composable
private fun aqiBandLabel(aqi: Int): String {
    return when (aqi) {
        in 0..50 -> stringResource(R.string.aqi_band_good)
        in 51..100 -> stringResource(R.string.aqi_band_moderate)
        in 101..150 -> stringResource(R.string.aqi_band_high)
        else -> stringResource(R.string.aqi_band_very_high)
    }
}

private fun qualityColorFor(quality: DataQuality): Color {
    return when (quality) {
        DataQuality.HIGH -> RgColor.ExposureGood
        DataQuality.MEDIUM -> RgColor.ExposureModerate
        DataQuality.LOW -> RgColor.ExposureHigh
        DataQuality.UNKNOWN, DataQuality.STALE, DataQuality.OUT_OF_RANGE -> RgColor.OnSurfaceVariant
    }

}
