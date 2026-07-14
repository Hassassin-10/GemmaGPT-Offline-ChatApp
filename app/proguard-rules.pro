# LiteRT-LM
-keep class com.google.ai.edge.litertlm.** { *; }
-dontwarn com.google.ai.edge.litertlm.**

# MediaPipe (kept for any transitive deps)
-keep class com.google.mediapipe.** { *; }
-dontwarn com.google.mediapipe.**

# TFLite / LiteRT
-keep class org.tensorflow.** { *; }
-keep class com.google.android.odml.** { *; }
-dontwarn org.tensorflow.**

# Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keepnames @dagger.hilt.android.lifecycle.HiltViewModel class * extends androidx.lifecycle.ViewModel

# Room
-keep class androidx.room.** { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.**

# Kotlin Coroutines
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**

# Kotlin Serialization
-keep class kotlin.reflect.jvm.internal.** { *; }

# WorkManager
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.CoroutineWorker

# Coil
-dontwarn coil.**

# Keep model data classes
-keep class com.gemmgpt.app.domain.model.** { *; }
-keep class com.gemmgpt.app.data.local.entity.** { *; }
