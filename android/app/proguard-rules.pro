# Keep the JavaScript interface bridge methods (none currently, kept for safety)
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
