# Fictionary Release R8 / ProGuard Rules

# Keep Kotlin metadata and kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep all Fictionary @Serializable models, sealed interfaces, enums, and Navigation 3 NavKey routes
-keep,includedescriptorclasses class com.example.fictionary.domain.**$$serializer { *; }
-keep,includedescriptorclasses class com.example.fictionary.network.**$$serializer { *; }
-keep,includedescriptorclasses class com.example.fictionary.packs.**$$serializer { *; }
-keep,includedescriptorclasses class com.example.fictionary.*Route** { *; }

-keepclassmembers class com.example.fictionary.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.fictionary.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep enum values used in serialization
-keepclassmembers enum com.example.fictionary.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve line numbers for Play Console crash stack traces (deobfuscated via mapping.txt)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
