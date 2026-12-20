# WCBul Release ProGuard / R8 Rules

# Preserve line numbers for Play Console stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Honor explicit @androidx.annotation.Keep annotations
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep <fields>;
    @androidx.annotation.Keep <methods>;
    @androidx.annotation.Keep <init>(...);
}

# Room v5 Database, Entities, DAOs, and Migrations (incl. MIGRATION_4_5)
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.room.migration.Migration { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.local.** { *; }
-keepclassmembers class com.example.data.local.WcBulDatabase$Companion {
    public static final ** MIGRATION_1_2;
    public static final ** MIGRATION_2_3;
    public static final ** MIGRATION_3_4;
    public static final ** MIGRATION_4_5;
    *;
}
-keepclassmembers class com.example.data.local.WcBulDatabase {
    *;
}

# GZIPInputStream / JsonReader streaming importer & domain models
-keep class com.example.data.model.** { *; }
-keep class com.example.data.model.ToiletCategory { *; }
-keep class com.example.data.model.AccessScope { *; }
-keep class com.example.data.model.FeeStatus { *; }
-keep class com.example.data.model.WheelchairStatus { *; }
-keep class com.example.data.model.ToiletPlace { *; }
-keep class com.example.data.repository.BundledImportProgress { *; }
-keepclassmembers class * extends java.lang.Enum {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    public java.lang.String name();
}
-keepclassmembers class * extends kotlin.Enum {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    public java.lang.String name();
}

# Keep GZIP/JsonReader parsing methods intact for easier crash diagnostics
-keepclassmembers class com.example.data.repository.ToiletRepository {
    *** openBundledDatasetStream(...);
    *** readBundledToiletObject(...);
    *** importBundledDataset(...);
}

# Moshi & Kotlin Reflection models (Overpass / Nominatim)
-keep class com.squareup.moshi.** { *; }
-keep class com.example.data.remote.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}

# Retrofit & OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# osmdroid map engine
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# Billing placeholder skeleton
-keep class com.example.data.billing.** { *; }

# Coroutines
-dontwarn kotlinx.coroutines.**
