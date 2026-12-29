# Reglas ProGuard / R8 para Kotlinx Serialization y Media3
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class ar.comunicarte.lafan969.data.model.**$$serializer { *; }
-keepclassmembers class ar.comunicarte.lafan969.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class ar.comunicarte.lafan969.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
