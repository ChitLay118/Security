# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# ---------------------------------------------------------------------------
# Notes for enabling R8 minification later (isMinifyEnabled = true in release):
# ---------------------------------------------------------------------------
# Most modern Jetpack libraries (Compose, Room, WorkManager, DataStore, Coil,
# kotlinx.serialization) ship consumer ProGuard rules inside their AARs.
# If you turn on isMinifyEnabled = true, test a signed release APK/AAB and
# consider uncommenting the rules below if obfuscation causes runtime issues:
#
# -keepattributes SourceFile,LineNumberTable
# -keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
#
# kotlinx.serialization (used for Navigation Compose type-safe routes):
# -if @kotlinx.serialization.Serializable class **
# -keepclassmembers class <1> {
#     static <1>$Companion Companion;
# }
# -keepclassmembers class **$$serializer {
#     *;
# }
#
# Room entities (prevent stripping column/constructor metadata):
# -keep class * extends androidx.room.RoomDatabase
# -keep @androidx.room.Entity class * { *; }

