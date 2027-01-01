# Keep Kotlinx Serialization generated serializers and models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.mistrialog.fieldsofmistria.data.model.**$$serializer { *; }
-keepclassmembers class com.mistrialog.fieldsofmistria.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.mistrialog.fieldsofmistria.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room entities & generated database implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
