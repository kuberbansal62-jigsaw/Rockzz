# Keep Kotlinx Serialization classes & companions
-keepattributes *Annotation*, InnerClasses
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

# Ktor CIO / coroutines
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn kotlinx.atomicfu.**
