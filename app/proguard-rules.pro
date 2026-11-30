# Preserve Kotlin metadata and Firebase / Play Services serialization hooks under R8
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*
-keepclassmembers class realskincare.app.data.** { *; }
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
