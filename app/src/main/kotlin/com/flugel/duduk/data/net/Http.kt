package com.flugel.duduk.data.net

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Host başına istekler arasında en az [enAzAralikMs] bekletir (varsayılan 700 ms → saniyede ≤ ~1,4 istek).
 * Kaynak sitelere nazik davranmak için (docs §8 "Nezaket/oran sınırı").
 */
class HostHizSiniri(
    private val enAzAralikMs: Long = 700,
    private val saat: () -> Long = System::currentTimeMillis,
    private val uyu: (Long) -> Unit = { Thread.sleep(it) },
) : Interceptor {
    private val sonIstek = HashMap<String, Long>()
    private val kilitler = HashMap<String, Any>()

    private fun kilit(host: String): Any = synchronized(kilitler) { kilitler.getOrPut(host) { Any() } }

    override fun intercept(chain: Interceptor.Chain): Response {
        val host = chain.request().url.host
        synchronized(kilit(host)) {
            val once = synchronized(sonIstek) { sonIstek[host] }
            if (once != null) {
                val bekle = enAzAralikMs - (saat() - once)
                if (bekle > 0) uyu(bekle)
            }
            synchronized(sonIstek) { sonIstek[host] = saat() }
        }
        return chain.proceed(chain.request())
    }
}

class HttpHatasi(val kod: Int, mesaj: String) : IOException(mesaj)

object Http {
    const val KULLANICI_AJANI = "Duduk/0.1 (Android; kisisel hakem takip uygulamasi)"

    fun istemci(
        hizSiniri: HostHizSiniri = HostHizSiniri(),
        baglantiZamanAsimiSn: Long = 15,
        okumaZamanAsimiSn: Long = 30,
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(baglantiZamanAsimiSn, TimeUnit.SECONDS)
        .readTimeout(okumaZamanAsimiSn, TimeUnit.SECONDS)
        .callTimeout(okumaZamanAsimiSn * 2, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor(hizSiniri)
        .addInterceptor { ch ->
            ch.proceed(ch.request().newBuilder().header("User-Agent", KULLANICI_AJANI).build())
        }
        .build()

    /** Engelleyen GET; 2xx dışı yanıtta [HttpHatasi]. Çağıran IO iş parçacığında çalıştırmalı. */
    fun getir(istemci: OkHttpClient, url: String, basliklar: Map<String, String> = emptyMap()): String {
        val istek = Request.Builder().url(url).apply { basliklar.forEach { (k, v) -> header(k, v) } }.build()
        istemci.newCall(istek).execute().use { yanit ->
            if (!yanit.isSuccessful) throw HttpHatasi(yanit.code, "HTTP ${yanit.code}: $url")
            return yanit.body.string()
        }
    }
}
