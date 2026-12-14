# Keep Moshi generated adapters and DTOs
-keepclassmembers class * {
    @com.squareup.moshi.Json *;
}
-keep class com.example.data.remote.** { *; }
-keep class com.example.domain.model.** { *; }
-keep class com.example.data.local.** { *; }
