# Keep domain/data models and ProGuard-safe components as needed per app.
# [OPTIONAL:ROOM] -keep class com.muyu.app.data.local.** { *; }
# [OPTIONAL:WORK] -keep class * extends androidx.work.ListenableWorker { public <init>(android.content.Context, androidx.work.WorkerParameters); }
# [OPTIONAL:NETWORK] -dontwarn okhttp3.**
# [OPTIONAL:NETWORK] -dontwarn okio.**
