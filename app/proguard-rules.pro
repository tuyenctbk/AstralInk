# ProGuard / R8 rules for Astral Ink

# Preserve Firestore data models annotated with @Keep and their fields/constructors
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class com.example.data.model.** { *; }

# Keep Kotlin metadata & coroutines
-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations

# Preserve line numbers for readable crash reports
-keepattributes SourceFile,LineNumberTable
