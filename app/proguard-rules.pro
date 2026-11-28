# Verlaufsrechner — Release-Regeln
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod, Exception
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-dontwarn kotlinx.serialization.**
-keep,includedescriptorclasses class de.grokbotgames.rechner.**$$serializer { *; }
-keepclassmembers class de.grokbotgames.rechner.** {
    *** Companion;
}
-keepclasseswithmembers class de.grokbotgames.rechner.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class de.grokbotgames.rechner.data.** { *; }
-dontwarn androidx.compose.**
