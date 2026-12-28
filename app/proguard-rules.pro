# Preserve generic signatures, annotations, and inner classes for Serialization / Ktor / Hilt
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*

# Kotlinx Serialization
-dontnote kotlinx.serialization.SerializationKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.rockzz.music.**$$serializer { *; }
-keepclassmembers class com.rockzz.music.** {
    *** Companion;
}
-keepclasseswithmembers class com.rockzz.music.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class * implements kotlinx.serialization.KSerializer { *; }

# Ktor + OkHttp + ServiceLoader
-keep class io.ktor.** { *; }
-keepnames class io.ktor.** { *; }
-keep class * implements io.ktor.client.engine.HttpClientEngineFactory { *; }
-keep class * implements io.ktor.client.engine.HttpClientEngineContainer { *; }
-dontwarn io.ktor.**
-dontwarn kotlinx.atomicfu.**

-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**

# Coroutines
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Coil 3 ServiceLoader fetchers
-keep class coil3.** { *; }
-dontwarn coil3.**
