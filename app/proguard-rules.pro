# Keep kotlinx.serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class nl.larsmickey.malsegeluiden.data.remote.**$$serializer { *; }
-keepclassmembers class nl.larsmickey.malsegeluiden.data.remote.** {
    *** Companion;
}
-keepclasseswithmembers class nl.larsmickey.malsegeluiden.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}
