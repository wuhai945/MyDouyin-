# JNI entry points of libmydouyin_core.so are looked up by name.
-keep class dev.margbug.mydouyin.tv.core.CoreBridge { *; }
# kotlinx.serialization models cross the JSON boundary with the Go core.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class dev.margbug.mydouyin.tv.core.** { *; }
