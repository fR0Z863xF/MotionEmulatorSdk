# Keep Xposed hook implementation and reflective access stable in consumer apps.
-keep class com.zhufucdev.me.xposed.** { *; }

# Preserve metadata used by Kotlin reflection and generated hook/runtime code.
-keepattributes *Annotation*,InnerClasses,EnclosingMethod,Signature
