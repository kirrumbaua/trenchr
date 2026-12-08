# Trenchr R8 / ProGuard rules (lean release APK with zero reflection breakage)
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations

# Keep Trenchr domain & widget receivers
-keep class sh.kakarot.trenchr.domain.** { *; }
-keep class sh.kakarot.trenchr.widget.** { *; }
-keep class sh.kakarot.trenchr.worker.** { *; }

# Keep Solana Mobile MWA & Seeker Connect
-keep class com.solanamobile.** { *; }
-keep class com.solana.mobilewalletadapter.** { *; }
-keep class com.funkatronics.** { *; }

# Keep CameraX & ML Kit Barcode / Text Recognition
-keep class androidx.camera.** { *; }
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.vision.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn okhttp3.**
-dontwarn okio.**
