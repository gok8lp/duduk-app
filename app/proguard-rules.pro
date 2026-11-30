# Düdük — R8 kuralları (release).
# kotlinx.serialization, OkHttp, WorkManager, Glance, Compose ve AndroidX kendi tüketici kurallarını
# AAR/JAR içinde getirir; burada yalnız uygulamaya özgü ekler var.

# Çökme yığınları okunabilir kalsın (mapping.txt ile çözülür).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Hata mesajlarında e.javaClass.simpleName kullanılıyor (ör. duyuru yükleme hatası): istisna adları korunsun.
-keepnames class * extends java.lang.Throwable

# @Serializable sınıfların ürettiği serializer'lar (kotlinx.serialization kuralları zaten tutar; ek güvenlik).
-keepclassmembers @kotlinx.serialization.Serializable class com.flugel.duduk.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.flugel.duduk.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# WorkManager 2.10 (Room) — R8 tam modunda WorkDatabase_Impl'in argümansız kurucusu siliniyordu ve uygulama
# açılışta InitializationProvider içinde çöküyordu (emülatörde 2026-11-24 ölçümünde yakalandı). Room veritabanı
# uygulamaları yansıma ile örneklenir; kurucuları korunmalı.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class * extends androidx.work.ListenableWorker { <init>(android.content.Context, androidx.work.WorkerParameters); }
