# kotlinx.serialization: mantiene i serializer generati delle classi della libreria.
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class com.darkglassd3v.tabreader.logic.** {
    *** Companion;
}
-keepclasseswithmembers class com.darkglassd3v.tabreader.logic.** {
    kotlinx.serialization.KSerializer serializer(...);
}
