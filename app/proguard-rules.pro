# Keep Shizuku reflection target (Shizuku.newProcess)
-keep class rikka.shizuku.Shizuku {
    private static rikka.shizuku.ShizukuRemoteProcess newProcess(java.lang.String[], java.lang.String[], java.lang.String);
}
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }

# Keep ZXing QR encoder internals
-keep class com.google.zxing.** { *; }
