# Release build rules (R8). Retrofit, OkHttp and kotlinx.serialization ship their own consumer rules;
# these lines only keep what reflection-based code needs.
-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, AnnotationDefault
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class com.blooddonation.donor.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.blooddonation.donor.**$$serializer { *; }
-keepclassmembers class com.blooddonation.donor.** { *** Companion; }
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
