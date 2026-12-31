# SomaTrem ProGuard rules
-keepclassmembers class * {
    @androidx.room.Entity <fields>;
}
-keepattributes Signature,InnerClasses,EnclosingMethod
-keep class com.somatrem.app.data.model.** { *; }
-keep class com.somatrem.app.data.local.** { *; }
