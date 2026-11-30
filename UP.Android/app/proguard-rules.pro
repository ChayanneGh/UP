# Keep Retrofit / OkHttp / Gson models
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.up.android.data.model.** { *; }
-dontwarn retrofit2.**
-keepattributes Signature,InnerClasses,EnclosingMethod
