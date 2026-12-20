# kotlinx.serialization: generierte Serializer behalten
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class app.clikr.** {
    *** Companion;
}
-keepclasseswithmembers class app.clikr.** {
    kotlinx.serialization.KSerializer serializer(...);
}
