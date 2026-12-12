# Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keep class retrofit2.Call { *; }
-keep interface retrofit2.Callback { *; }
-keep interface retrofit2.Response { *; }

# Gson serialization
-keep class com.google.gson.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# App DTO models (ensures Retrofit and Gson can deserialize API responses correctly)
-keep class com.up.android.data.model.** { *; }
-keepclassmembers class com.up.android.data.model.** {
    *;
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**
