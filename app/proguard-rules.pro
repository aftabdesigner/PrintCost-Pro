-keep class com.printcostpro.** { *; }
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keepclassmembers class * {
    @androidx.room.* <methods>;
}
-keep class com.android.billingclient.** { *; }
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keepattributes *Annotation*, InnerClasses, Signature, Exception
-keepclassmembers class kotlinx.serialization.** { *; }
