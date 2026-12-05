# Preserve data models for Gson JSON backup serialization & Room
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.personal.todonote.data.model.** { *; }

# Gson generic type safety
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
