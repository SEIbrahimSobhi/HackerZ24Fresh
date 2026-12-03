# Keep only what reflection or the platform really needs. Everything else is
# renamed and stripped in the release build.

# JavaScript bridge called by the WebView by name.
-keepclassmembers class com.example.hackerz24.ui.browser.Bridge {
    @android.webkit.JavascriptInterface public *;
}
-keepnames class com.example.hackerz24.ui.browser.Bridge

# org.json is reflectively reachable from native code on some Android builds.
-keep class org.json.** { *; }
-dontwarn org.json.**

# BouncyCastle provider discovery and certificate classes.
-keep class org.bouncycastle.jce.provider.BouncyCastleProvider { *; }
-keep class org.bouncycastle.cert.** { *; }
-keep class org.bouncycastle.operator.** { *; }
-dontwarn org.bouncycastle.**

# Compose / Kotlin metadata needed at runtime.
-dontwarn kotlin.**
-keepattributes Signature, InnerClasses, EnclosingMethod, AnnotationDefault
-keepattributes *Annotation*
-dontwarn androidx.compose.**

# VpnService and FileProvider are instantiated by the platform.
-keep class com.example.hackerz24.vpn.CaptureVpnService { *; }
-keep class androidx.core.content.FileProvider { *; }

# Remove verbose Android logging from production without changing behaviour.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
