# Reglas ProGuard para Retrofit, Gson y Modelos de Dominio TeqRuta
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class com.teqmed.teqruta.model.** { *; }
-keep class com.teqmed.teqruta.data.remote.** { *; }
