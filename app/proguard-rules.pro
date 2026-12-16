# Mantém as classes do player do YouTube usadas via JavaScript na WebView.
-keep class com.pierfrancescosoffritti.androidyoutubeplayer.** { *; }
-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }

# Servidor do painel dos pais (pequeno; mantém inteiro por segurança).
-keep class fi.iki.elonen.** { *; }
-dontwarn fi.iki.elonen.**
