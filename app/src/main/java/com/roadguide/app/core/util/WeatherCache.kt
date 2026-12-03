package com.roadguide.app.core.util

import com.roadguide.app.data.local.entity.EnvironmentalSample
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherCache @Inject constructor() {
    private val cache = object : LinkedHashMap<String, EnvironmentalSample>(
        MAX_ENTRIES,
        0.75f,
        true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, EnvironmentalSample>?): Boolean =
            size > MAX_ENTRIES
    }
    private val expiryTime = 90L * 60 * 1000
    private val lock = Any()

    fun get(key: String): EnvironmentalSample? {
        synchronized(lock) {
            val sample = cache[key] ?: return null
            if (System.currentTimeMillis() - sample.timestamp >= expiryTime) {
                cache.remove(key)
                return null
            }
            return sample
        }
    }

    fun save(key: String, sample: EnvironmentalSample) {
        synchronized(lock) {
            cache[key] = sample
        }
    }

    fun clear() {
        synchronized(lock) {
            cache.clear()
        }
    }

    private companion object {
        const val MAX_ENTRIES = 50
    }
}
