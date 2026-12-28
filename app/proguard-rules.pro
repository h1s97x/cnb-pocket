# kotlinx.serialization：保留生成器与 serializer 字段
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

-keepclassmembers class **.*$$serializer {
    *;
}
-keepclassmembers classes {
    @kotlinx.serialization.SerialName <fields>;
    @kotlinx.serialization.Transient <fields>;
}
-keep,includedescriptorclasses class dev.h1s97x.cnbpocket.core.model.**$$serializer { *; }
-keepclassmembers class dev.h1s97x.cnbpocket.core.model.** {
    *** Companion;
}

# Retrofit：泛型签名与注解
-keepattributes Signature, Exceptions
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
