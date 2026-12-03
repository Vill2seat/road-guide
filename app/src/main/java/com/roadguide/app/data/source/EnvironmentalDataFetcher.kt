package com.roadguide.app.data.source

import timber.log.Timber
import com.roadguide.app.data.local.EnvironmentalValidator
import com.roadguide.app.data.local.entity.DataQuality
import com.roadguide.app.data.local.entity.EnvironmentalSample
import com.roadguide.app.mapper.EnvironmentalSampleMapper
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class EnvironmentalDataFetcher(
    private val openMeteoSource: OpenMeteoWeatherSource,
    private val airQualitySource: OpenMeteoAirQualitySource,
    private val validator: EnvironmentalValidator
) {

    suspend fun fetch(
        latitude: Double,
        longitude: Double,
        requestedTime: Long = System.currentTimeMillis()
    ): EnvironmentalSample? {
        Timber.d("fetching weather and air quality")
        val fetchedAt = System.currentTimeMillis()
        val (weather, airQuality) = coroutineScope {
            val weatherRequest = async { openMeteoSource.fetch(latitude, longitude) }
            val airQualityRequest = async {
                airQualitySource.fetch(latitude, longitude, requestedTime)
            }
            weatherRequest.await() to airQualityRequest.await()
        }

        val result = EnvironmentalDataResult(
            weather = weather,
            aqis = airQuality,
            fetchTimestamp = fetchedAt
        )
        val sample = EnvironmentalSampleMapper.mapToEnvironmentalSample(
            latitude, longitude, requestedTime, result
        )
        if (sample == null) {
            Timber.w("neither weather nor valid air-quality data was returned")
            return null
        }
        Timber.d("sample quality=${sample.dataQuality}, source=${sample.source}")

        return validator.validate(
            sample = sample,
            requestLat = latitude,
            requestLon = longitude,
            requestTime = requestedTime,
            now = result.fetchTimestamp
        )?.let { validatedQuality ->
            sample.copy(dataQuality = validatedQuality)
        }
    }
}
