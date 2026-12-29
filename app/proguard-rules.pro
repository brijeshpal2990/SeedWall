# SeedWall R8 / ProGuard production rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Domain models & Room entities / database
-keep class com.seedwall.app.domain.model.** { *; }
-keep class com.seedwall.app.data.db.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**

# WorkManager workers & receivers
-keep class com.seedwall.app.automation.** { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# ZXing QR generation & decoding
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# Kotlin coroutines & Compose stability
-dontwarn kotlinx.coroutines.**
-keepclassmembers class * {
    @androidx.annotation.Keep <methods>;
}
