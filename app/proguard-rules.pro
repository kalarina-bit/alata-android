# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class cc.skysparkle.alata.**$$serializer { *; }
-keepclassmembers class cc.skysparkle.alata.** { *** Companion; }
-keepclasseswithmembers class cc.skysparkle.alata.** { kotlinx.serialization.KSerializer serializer(...); }
