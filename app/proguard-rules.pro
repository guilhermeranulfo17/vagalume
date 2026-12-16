# Mantém as classes do player do YouTube usadas via JavaScript na WebView.
-keep class com.pierfrancescosoffritti.androidyoutubeplayer.** { *; }
-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }
