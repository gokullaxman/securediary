# ProGuard rules for SecureDiary
-keepattributes *Annotation*
-dontwarn net.sqlcipher.**
-keep class net.sqlcipher.** { *; }
-keep class androidx.sqlite.db.** { *; }
