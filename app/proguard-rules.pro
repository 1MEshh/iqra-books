# Keep Kotlin & Compose models used with Firestore
-keepattributes Signature,InnerClasses,EnclosingMethod
-keep class com.iqra.books.data.model.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
