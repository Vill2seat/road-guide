package com.roadguide.app

import android.app.Application
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.ProcessLifecycleOwner
import dagger.hilt.android.HiltAndroidApp
import org.maplibre.android.MapLibre
import timber.log.Timber

@HiltAndroidApp
class RoadGuideApplication : Application() {
    var mapLibreInitialized: Boolean = false

    override fun onCreate() {
        super.onCreate()

        // Temporary: Always use DebugTree until BuildConfig is properly generated
        Timber.plant(Timber.DebugTree())
        
        /*
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        } else {
            Timber.plant(object : Timber.Tree() {
                override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
                    if (priority >= Log.ERROR) {
                        Log.e(tag ?: "RoadGuide", message, t)
                    }
                }
            })
        }
        */

        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: androidx.lifecycle.LifecycleOwner) {
                // App foregrounded
            }
        })

        try {
            System.loadLibrary("maplibre")
            MapLibre.getInstance(this)
            mapLibreInitialized = true
        } catch (e: Throwable) {
            mapLibreInitialized = false
            Timber.e(e, "MapLibre SDK initialization failed")
        }
    }

    fun isMapLibreInitialized(): Boolean = mapLibreInitialized
}
