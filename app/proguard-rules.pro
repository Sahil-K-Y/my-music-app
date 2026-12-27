-dontobfuscate
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,Exceptions,*Annotation*

# InnerTubeX, QuackJS, NewPipe, Rhino, Jsoup, NanoJSON
-keep class com.metrolist.** { *; }
-keep class meow.nyx.quackjs.** { *; }
-keep class org.schabi.newpipe.** { *; }
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.** { *; }
-keep class com.grack.nanojson.** { *; }
-keep class org.jsoup.** { *; }

# Ktor + kotlinx.serialization
-keep class io.ktor.** { *; }
-keep class * extends com.google.protobuf.GeneratedMessageLite { *; }
-keep @kotlinx.serialization.Serializable class com.ankush.spotify.** { *; }

# Native methods and WebView JS bridges
-keepclasseswithmembernames,includedescriptorclasses class * { native <methods>; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# JVM-only optional APIs referenced by Rhino/Ktor
-dontwarn com.sun.nio.file.SensitivityWatchEventModifier
-dontwarn java.beans.**
-dontwarn java.lang.management.**
-dontwarn javax.el.**
-dontwarn javax.script.**
-dontwarn jdk.dynalink.**
-dontwarn org.ietf.jgss.**
