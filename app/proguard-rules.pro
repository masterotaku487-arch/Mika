# R8 só remove código não usado; não renomeia (há reflexão, app_process e JNI por nome).
-dontobfuscate
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# Código do próprio app: entradas de app_process, Shizuku e AIDL são chamadas por nome
-keep class com.wangzan101.mika.** { *; }

# Bibliotecas com JNI ou reflexão
-keep class com.k2fsa.** { *; }
-keep class com.googlecode.** { *; }
-keep class org.webrtc.** { *; }
-keep class rikka.shizuku.** { *; }
-keep class * extends com.google.protobuf.GeneratedMessageLite { *; }

# Dependências opcionais que não fazem parte do APK
-dontwarn com.github.luben.zstd.**
-dontwarn org.brotli.dec.**
-dontwarn org.objectweb.asm.**
-dontwarn com.google.re2j.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn org.jspecify.**
-dontwarn javax.annotation.**
