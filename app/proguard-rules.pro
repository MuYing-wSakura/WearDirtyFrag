-keepclasseswithmembernames class * {
    native <methods>;
}

# Navigation 3 Android NavKeySerializer resolves route classes via Class.forName().
-keep class * implements androidx.navigation3.runtime.NavKey { *; }
-keep class * implements androidx.navigation3.runtime.NavKey$** { *; }
