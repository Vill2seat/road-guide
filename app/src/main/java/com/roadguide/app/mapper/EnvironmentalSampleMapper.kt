package com.roadguide.app.mapper

import com.roadguide.app.data.local.entity.DataQuality
import com.roadguide.app.data.local.entity.DataSource
import com.roadguide.app.data.local.entity.EnvironmentalSample
import com.roadguide.app.data.source.EnvironmentalDataResult

object EnvironmentalSampleMapper {
    private const val MAX_WEATHER_TIME_OFFSET_MS = 90 * 60 * 1_000L

    fun mapToEnvironmentalSample(
        latitude: Double,
        longitude: Double,
        requestedTime: Long,
        result: EnvironmentalDataResult
    ): EnvironmentalSample? {
        val weather = result.weather?.takeIf {
            kotlin.math.abs(it.timestamp - requestedTime) <= MAX_WEATHER_TIME_OFFSET_MS
        }
        val airQuality = result.aqis
        if (weather == null && airQuality == null) return null

        val sample = EnvironmentalSample(
            latitude = latitude,
            longitude = longitude,
            timestamp = airQuality?.timestamp ?: weather?.timestamp ?: result.fetchTimestamp,
            pm2_5 = airQuality?.pm2_5 ?: weather?.pm2_5,
            pm10 = airQuality?.pm10 ?: weather?.pm10,
            nitrogenDioxide = airQuality?.nitrogenDioxide ?: weather?.nitrogenDioxide,
            ozone = airQuality?.ozone ?: weather?.ozone,
            sulphurDioxide = airQuality?.sulphurDioxide ?: weather?.sulphurDioxide,
            carbonMonoxide = airQuality?.carbonMonoxide ?: weather?.carbonMonoxide,
            usAqi = airQuality?.usAqi,
            europeanAqi = airQuality?.europeanAqi ?: weather?.europeanAqi,
            temperatureCelsius = weather?.temperatureCelsius,
            apparentTemperatureCelsius = weather?.apparentTemperatureCelsius,
            relativeHumidityPercent = weather?.relativeHumidityPercent,
            windSpeedMs = weather?.windSpeedMs,
            windDirectionDegrees = weather?.windDirectionDegrees,
            precipitationMm = weather?.precipitationMm,
            rainMm = weather?.rainMm,
            cloudCoverPercent = weather?.cloudCoverPercent,
            uvIndex = weather?.uvIndex,
            source = if (airQuality != null) DataSource.OPEN_METEO_AQ else DataSource.OPEN_METEO,
            dataQuality = DataQuality.LOW,
            fetchedAt = result.fetchTimestamp
        )

        val hasAqi = sample.usAqi?.let { it in 0..500 } == true ||
            sample.europeanAqi?.let { it in 0..500 } == true
        val hasPollutant = sample.hasValidPollutantData()
        val quality = when {
            hasAqi && hasPollutant -> DataQuality.HIGH
            sample.hasValidAirQualityData() -> DataQuality.MEDIUM
            else -> DataQuality.LOW
        }

        return sample.copy(dataQuality = quality)
    }
}
