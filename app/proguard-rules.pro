# ============================================================================
# Plantia AI — R8 / ProGuard rules
# Goal: obfuscate & shrink the app so the release APK resists decompilation and
# static analysis, while keeping everything that is accessed reflectively
# (Moshi JSON, Retrofit, Room) working at runtime.
# ============================================================================

# Do NOT keep source file / line numbers -> stack traces can't be mapped back to
# original code by a third party. (A mapping.txt is still produced locally under
# app/build/outputs/mapping/release/ so YOU can de-obfuscate your own crashes.)
-renamesourcefileattribute SourceFile

# Attributes required by reflection-based serialization & generics.
-keepattributes Signature, InnerClasses, EnclosingMethod, Exceptions
-keepattributes *Annotation*, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault
-keepattributes RuntimeVisibleTypeAnnotations, RuntimeInvisibleTypeAnnotations

# Kotlin metadata is required by Moshi's reflective (KotlinJsonAdapterFactory) path.
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-dontwarn kotlinx.coroutines.**

# ---------------------------------------------------------------------------
# Moshi (both codegen @JsonClass adapters and the reflective factory are used)
# ---------------------------------------------------------------------------
-keep class com.squareup.moshi.** { *; }
-keep interface com.squareup.moshi.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepnames @com.squareup.moshi.JsonClass class *
# Generated *JsonAdapter classes
-keep class **JsonAdapter {
    <init>(...);
    *;
}
-keepclassmembers class kotlin.reflect.jvm.internal.** { *; }

# ---------------------------------------------------------------------------
# Our own data models: (de)serialized by Moshi via reflection AND stored by Room.
# Keeping these classes + members is what makes JSON parsing survive obfuscation.
# The rest of the app (UI, repository logic, view models) IS obfuscated.
# ---------------------------------------------------------------------------
-keep class com.example.data.model.** { *; }
-keep class com.example.data.remote.** { *; }
-keep class com.example.data.billing.** { *; }

# ---------------------------------------------------------------------------
# Retrofit + OkHttp + Okio
# ---------------------------------------------------------------------------
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keepclasseswithmembers interface * { @retrofit2.http.* <methods>; }
-keep interface com.example.data.remote.GeminiApiService { *; }
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# ---------------------------------------------------------------------------
# Room
# ---------------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**

# ---------------------------------------------------------------------------
# Strip ALL logging from the release build (removes log strings & call sites,
# so no diagnostic info leaks and there is less to analyse).
# ---------------------------------------------------------------------------
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
    public static *** wtf(...);
}
