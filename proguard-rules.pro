# Keep kotlinx serialization models and companion serializers
-keepattributes *Annotation*,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keepclassmembers class * {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,allowobfuscation,allowshrinking class * {
    <init>(...);
}
-dontwarn kotlinx.serialization.**

# OkHttp & Ktor client rules
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn io.ktor.**
-dontwarn org.slf4j.**

# Keep Glass Sky domain, API, updater, and notification classes
-keep class com.glasssky.weather.data.model.** { *; }
-keep class com.glasssky.weather.data.updater.** { *; }
-keep class com.glasssky.weather.data.notifications.** { *; }
-keep class com.glasssky.weather.ui.screens.map.** { *; }
