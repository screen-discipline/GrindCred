# Add project specific ProGuard rules here.
-keepattributes *Annotation*
-keep class androidx.health.connect.** { *; }
-dontwarn androidx.health.connect.**
# Remove debug logs in release
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}