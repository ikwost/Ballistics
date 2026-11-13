# BallisticSpec ProGuard rules

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.SerializationKt
-keepclassmembers class * {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.eli.ballisticspec.** { *; }

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Koin - keep framework registration entry points
-keepnames class org.koin.core.** { *; }
-keep class org.koin.android.** { *; }
-dontwarn org.koin.**

# Room - keep entities, DAOs, and DB classes
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    *** getDatabase(...);
}
-dontwarn androidx.room.paging.**

# Navigation3 / Backstack
-keep class androidx.navigation3.** { *; }
-keep class * implements androidx.navigation3.runtime.NavKey { *; }

# Jetpack Compose - keep Preview annotation methods (R8 handles the rest)
-keepclassmembers class * {
    @androidx.compose.ui.tooling.preview.Preview <methods>;
}
-dontwarn androidx.compose.animation.tooling.**

# Open-Meteo JSON response DTOs
-keep class com.eli.ballisticspec.data.weather.OpenMeteoWeatherResponse** { *; }
-keep class com.eli.ballisticspec.data.weather.OpenMeteoCurrentData** { *; }

# Suppress warnings for internal reflection usages
-dontwarn kotlin.reflect.jvm.internal.**
