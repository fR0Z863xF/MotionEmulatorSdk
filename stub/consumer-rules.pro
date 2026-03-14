# Keep stub data/api classes stable for consumer apps and protocol/serialization usage.
-keep class com.zhufucdev.me.stub.** { *; }

# Preserve metadata commonly relied on by Kotlin/serialization ecosystems.
-keepattributes *Annotation*,InnerClasses,EnclosingMethod,Signature
