-dontoptimize
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

-keep class com.diu.reader.model.** { *; }
-keep class com.diu.reader.data.** { *; }

-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
}
-keep,includedescriptorclasses class com.diu.reader.**$$serializer { *; }
-keepclassmembers class com.diu.reader.** {
    *** Companion;
}

-dontwarn kotlinx.serialization.**
-dontwarn org.jsoup.**
-dontwarn javax.annotation.**
-dontwarn java.lang.invoke.**
-dontwarn sun.misc.Unsafe
