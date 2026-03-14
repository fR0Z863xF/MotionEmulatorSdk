# Keep plugin-side public/runtime entry APIs stable for consumer apps.
-keep class com.zhufucdev.me.plugin.** { *; }

# Preserve metadata for inheritance, reflection and serializer/runtime integration.
-keepattributes *Annotation*,InnerClasses,EnclosingMethod,Signature
