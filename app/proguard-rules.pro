# Сохраняем модели Room
-keep class com.roadguide.app.data.local.entity.** { *; }

# Сохраняем Hilt
-keep class dagger.hilt.** { *; }
-keep class dagger.** { *; }
-keep class androidx.hilt.** { *; }

# Сохраняем Compose
-keep class androidx.compose.runtime.** { *; }
-keep class androidx.compose.ui.** { *; }

# Сохраняем MapLibre
-keep class org.maplibre.** { *; }

# Сохраняем Timber
-keep class timber.log.** { *; }

# Сохраняем OkHttp
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# Сохраняем Coil
-keep class coil.** { *; }

# Сохраняем Play Services Location
-keep class com.google.android.gms.location.** { *; }
