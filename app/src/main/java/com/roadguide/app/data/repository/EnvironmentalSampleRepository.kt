package com.roadguide.app.data.repository

import com.roadguide.app.data.local.dao.EnvironmentalSampleDao
import com.roadguide.app.data.local.EnvironmentalValidator
import com.roadguide.app.data.local.entity.EnvironmentalSample
import com.roadguide.app.data.local.entity.DataQuality
import com.roadguide.app.data.local.settings.TrackingPrefs
import com.roadguide.app.core.util.WeatherCache
import com.roadguide.app.data.source.EnvironmentalDataFetcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import javax.inject.Inject
import java.util.Locale

interface EnvironmentalSampleRepository {
    suspend fun insert(sample: EnvironmentalSample): Long

    fun observeAll(): Flow<List<EnvironmentalSample>>

    fun getLatest(): Flow<EnvironmentalSample?>

    suspend fun deleteOlderThan(cutoff: Long): Int

    /**
     * Fetches environmental data for given coordinates from remote sources,
     * validates quality, and persists to local database.
     * Returns the saved sample or null if no data could be fetched.
     */
    suspend fun fetchAndSave(
        lat: Double,
        lon: Double,
        requestedTime: Long = System.currentTimeMillis()
    ): EnvironmentalSample?

    /**
     * Returns true if internet was available at least once today.
     */
    suspend fun wasInternetAvailableToday(): Boolean
}

class EnvironmentalSampleRepositoryImpl(
    private val dao: EnvironmentalSampleDao,
    private val fetcher: EnvironmentalDataFetcher,
    private val trackingPrefs: TrackingPrefs,
    private val validator: EnvironmentalValidator,
    private val cache: WeatherCache
) :
    EnvironmentalSampleRepository {

    private val inFlightMutex = Mutex()
    private val inFlight = mutableMapOf<String, Deferred<EnvironmentalSample?>>()
    private val fetchScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override suspend fun insert(sample: EnvironmentalSample): Long = dao.insert(sample)

    override fun observeAll(): Flow<List<EnvironmentalSample>> =
        dao.observeAll().flowOn(Dispatchers.IO)

    override fun getLatest(): Flow<EnvironmentalSample?> =
        dao.observeLatest().flowOn(Dispatchers.IO)

    override suspend fun deleteOlderThan(cutoff: Long): Int = dao.deleteOlderThan(cutoff)

    override suspend fun fetchAndSave(
        lat: Double,
        lon: Double,
        requestedTime: Long
    ): EnvironmentalSample? {
        val key = cacheKey(lat, lon, requestedTime)
        val cached = cache.get(key)
        if (cached != null) {
            return cached
        }

        val deferred = inFlightMutex.withLock {
            inFlight[key]?.takeIf { it.isActive } ?: fetchScope.async {
                fetchAndSaveInternal(lat, lon, requestedTime, key)
            }.also { inFlight[key] = it }
        }

        return try {
            deferred.await()
        } finally {
            inFlightMutex.withLock {
                if (inFlight[key] === deferred) inFlight.remove(key)
            }
        }
    }

    private suspend fun fetchAndSaveInternal(
        lat: Double,
        lon: Double,
        requestedTime: Long,
        key: String
    ): EnvironmentalSample? {
        val now = System.currentTimeMillis()
        val dbCached = dao.findNearest(
            lat = lat,
            lon = lon,
            time = requestedTime,
            delta = CACHE_COORDINATE_DELTA_DEGREES,
            window = CACHE_SAMPLE_TIME_WINDOW_MS
        ).take(1).firstOrNull()
        if (dbCached != null && now - dbCached.fetchedAt in 0L..CACHE_MAX_AGE_MS) {
            val quality = validator.validate(
                sample = dbCached,
                requestLat = lat,
                requestLon = lon,
                requestTime = requestedTime,
                now = now
            )
            if (quality != null && quality != DataQuality.STALE &&
                quality != DataQuality.OUT_OF_RANGE && quality != DataQuality.UNKNOWN
            ) {
                val validated = dbCached.copy(dataQuality = quality)
                cache.save(key, validated)
                return validated
            }
        }

        val sample = fetcher.fetch(lat, lon, requestedTime)
        if (sample == null) {
            Timber.d("no valid sample for requested location and time")
            return null
        }

        val quality = validator.validate(
            sample = sample,
            requestLat = lat,
            requestLon = lon,
            requestTime = requestedTime,
            now = System.currentTimeMillis()
        )
        if (quality == null || quality == DataQuality.STALE ||
            quality == DataQuality.OUT_OF_RANGE
        ) {
            Timber.w("fetched sample rejected by validation")
            return null
        }

        val validatedSample = sample.copy(dataQuality = quality)
        val id = dao.insert(validatedSample)
        Timber.d("saved environmental sample")
        cache.save(key, validatedSample.copy(id = id))
        return validatedSample.copy(id = id)
    }

    private fun cacheKey(lat: Double, lon: Double, time: Long): String {
        val bucket = time / CACHE_TIME_BUCKET_MS
        val latBucket = String.format(Locale.US, "%.2f", lat)
        val lonBucket = String.format(Locale.US, "%.2f", lon)
        return "$latBucket,$lonBucket,$bucket"
    }

    override suspend fun wasInternetAvailableToday(): Boolean {
        return trackingPrefs.wasInternetAvailableToday()
    }

    private companion object {
        const val CACHE_COORDINATE_DELTA_DEGREES = 0.3
        const val CACHE_MAX_AGE_MS = 15 * 60 * 1000L
        const val CACHE_SAMPLE_TIME_WINDOW_MS = 30 * 60 * 1000L
        const val CACHE_TIME_BUCKET_MS = 15 * 60 * 1000L
    }
}
