package com.flugel.duduk.util

import android.os.Process
import android.os.SystemClock
import android.util.Log
import java.util.concurrent.ConcurrentHashMap

/**
 * Açılış zaman damgaları (v0.4.1): süreç başlangıcından itibaren ms. Her ad yalnız bir kez yazılır.
 * `adb logcat -s DudukZaman` ile okunur; ölçüm betiği "içerik hazır" gecikmesinin parçalarını buradan çıkarır.
 */
object AcilisZamani {
    private val yazilanlar = ConcurrentHashMap.newKeySet<String>()

    fun gecen(): Long = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()

    /** JVM birim testlerinde Android saati/Log yoktur; işaret hiçbir zaman hata fırlatmaz. */
    fun isaret(ad: String) {
        if (yazilanlar.add(ad)) runCatching { Log.w("DudukZaman", "$ad +${gecen()}ms [${Thread.currentThread().name}]") }
    }
}
