-keep class com.iamhk.bit.notify.ReminderWorker { *; }
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-dontwarn org.jetbrains.annotations.**
