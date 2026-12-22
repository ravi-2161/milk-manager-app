# Keep Firebase / ML Kit / Room / Compose reflection targets safe.
-keepattributes *Annotation*
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keep class com.google.mlkit.** { *; }
-keep class androidx.room.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.mlkit.**
