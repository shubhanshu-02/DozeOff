# The ADB and TLS libraries look classes up by name.
-keep class io.github.muntashirakon.** { *; }
-keep class org.conscrypt.** { *; }
-keep class android.sun.** { *; }
-dontwarn org.conscrypt.**
-dontwarn android.sun.**
-dontwarn io.github.muntashirakon.**
