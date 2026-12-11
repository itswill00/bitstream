# ---------------------------------------------------------------------------
# Bitstream release rules (R8: shrink + obfuscate)
#
# R8 renames the app's own classes (com.bitstream.app.**) and removes unused
# code. Everything that is resolved by name at runtime is kept below: the
# CloudStream extension API (extensions are loaded with a DexClassLoader and
# call into it by name), the reflection-driven JSON/JS libraries, and the Kotlin
# metadata that kotlin-reflect reads.
# ---------------------------------------------------------------------------

# Keep annotations, generics and source info. Kotlin metadata and serialization
# annotations (for example @SerialName) must survive, and LineNumberTable keeps
# crash reports usable (map them with build/outputs/mapping/release/mapping.txt).
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, Exceptions
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# ---------------------------------------------------------------------------
# CloudStream extension API + host compatibility layer. Extensions are compiled
# against these exact names and resolved through DexClassLoader, so they must
# not be renamed or removed.
# ---------------------------------------------------------------------------
-keep class com.lagradost.** { *; }
-keep interface com.lagradost.** { *; }
-keep enum com.lagradost.** { *; }
-dontwarn com.lagradost.**

# Kotlin metadata and reflection (kotlin-reflect is used by the extension API).
-keep class kotlin.Metadata { *; }
-keep class kotlin.reflect.** { *; }
-dontwarn kotlin.reflect.**

# kotlinx.serialization: keep the generated serializers and companions.
-keepclassmembers class kotlinx.serialization.** { *; }
-keepclasseswithmembers class com.lagradost.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.lagradost.**$$serializer { *; }
-dontwarn kotlinx.serialization.**

# Enums are read through values()/valueOf() in places; keep those entry points.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Jackson (reflection-based JSON parsing in the extension API / NiceHttp).
-keep class com.fasterxml.jackson.** { *; }
-keep interface com.fasterxml.jackson.** { *; }
-dontwarn com.fasterxml.jackson.**

# Rhino (the JavaScript runtime extractors use).
-keep class org.mozilla.javascript.** { *; }
-dontwarn org.mozilla.javascript.**

# HTML parsers.
-keep class org.jsoup.** { *; }
-keep class com.fleeksoft.ksoup.** { *; }
-dontwarn org.jsoup.**
-dontwarn com.fleeksoft.ksoup.**

# NewPipe extractor loads some classes reflectively.
-keep class org.schabi.newpipe.extractor.** { *; }
-dontwarn org.schabi.newpipe.extractor.**

# Cryptography bundle.
-keep class org.kotlincrypto.** { *; }
-dontwarn org.kotlincrypto.**

# Optional HTTP/TLS platforms these libraries probe at runtime; they are not on
# the classpath, so silence the warnings.
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn org.slf4j.**

# App entry points referenced from the manifest (AGP keeps these already, this
# makes the intent explicit) and BuildConfig for the bug report screen.
-keep class com.bitstream.app.BitstreamApp { *; }
-keep class com.bitstream.app.MainActivity { *; }
-keep class com.bitstream.app.BuildConfig { *; }
