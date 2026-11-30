package com.flugel.duduk.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.flugel.duduk.DudukApp
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.store.KullaniciAyarlari
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * WorkManager arka plan senkronizasyon ve hatırlatma işçisi (WorkManager 2.10.5).
 * Düzenli olarak atamaları, skorları ve yaklaşan maç hatırlatmalarını kontrol eder;
 * senkron sonrasında pil dostu tekil hatırlatma işini güncel ayarlarla yeniden planlar.
 */
class SenkronIsi(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as? DudukApp ?: return@withContext Result.success()
        val sonuc = app.arkaPlanSenkronizeEt()
        SenkronZamanlayici.hatirlatmalariKontrolEtVePlanla(app)
        if (sonuc) Result.success() else Result.retry()
    }
}

/**
 * Sıradaki en yakın maç hatırlatması (maç günü sabah / 1 gün önce / 2 saat önce) için çalışan hafif işçi.
 * Çalıştıktan sonra gönderilenleri işaretler ve sıradaki bir sonraki en yakın hatırlatmayı tek benzersiz iş olarak kurar.
 */
class HatirlatmaIsi(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as? DudukApp ?: return@withContext Result.success()
        SenkronZamanlayici.hatirlatmalariKontrolEtVePlanla(app)
        Result.success()
    }
}

object SenkronZamanlayici {
    private const val PERIYODIK_IS_ADI = "duduk_periyodik_senkron"
    private const val TEK_SEFERLIK_IS_ADI = "duduk_hemen_senkron"
    private const val SIRADAKI_HATIRLATMA_IS_ADI = "duduk_siradaki_hatirlatma"
    private const val ESKI_HATIRLATMA_ETIKETI = "duduk_mac_hatirlatma"

    /**
     * Periyodik kontrolü kurar (30 dakikada bir, ağ bağlantısı varken).
     * Telefon yeniden başlatıldığında (`BOOT_COMPLETED`) ve uygulama açılışında çağrılır.
     */
    fun periyodikKur(context: Context) {
        val kisit = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val istek = PeriodicWorkRequestBuilder<SenkronIsi>(30, TimeUnit.MINUTES)
            .setConstraints(kisit)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIYODIK_IS_ADI,
            ExistingPeriodicWorkPolicy.UPDATE,
            istek,
        )
    }

    fun hemenSenkronla(context: Context) {
        val kisit = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val istek = OneTimeWorkRequestBuilder<SenkronIsi>()
            .setConstraints(kisit)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            TEK_SEFERLIK_IS_ADI,
            ExistingWorkPolicy.KEEP,
            istek,
        )
    }

    /** Planlanmış tekil hatırlatma işini ve eski sürümden kalma çoklu hatırlatma işlerini iptal eder. */
    fun hatirlatmalariIptalEt(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(SIRADAKI_HATIRLATMA_IS_ADI)
        wm.cancelAllWorkByTag(ESKI_HATIRLATMA_ETIKETI)
    }

    /**
     * Kullanıcı ayarlarına göre pil dostu tek benzersiz hatırlatma işini kurar; bildirimler kapalıysa iptal eder.
     */
    fun hatirlatmalariPlanla(
        context: Context,
        maclar: Collection<ArsivMaci>,
        ayar: KullaniciAyarlari,
        gonderilenler: Set<String>,
    ) {
        if (!ayar.bildirimAcik) {
            hatirlatmalariIptalEt(context)
            return
        }
        hatirlatmalariPlanla(
            context = context,
            maclar = maclar,
            hakemAdi = ayar.hakemAdi,
            gonderilenler = gonderilenler,
            birGunAcik = ayar.hatirlatma1GunOnce,
            ikiSaatAcik = ayar.hatirlatma2SaatOnce,
            sabahAcik = ayar.hatirlatmaMacGunuSabah,
            sabahSaati = ayar.sabahHatirlatmaSaati(),
        )
    }

    /**
     * Pil dostu planlama: her maç için ayrı iş kuyruklamak yerine yalnız sıradaki en yakın hatırlatma için
     * tek benzersiz WorkManager işi (`ExistingWorkPolicy.REPLACE`) kurar. Exact alarm izni gerektirmez.
     * Gelecek hatırlatma yoksa mevcut işi iptal eder.
     */
    fun hatirlatmalariPlanla(
        context: Context,
        maclar: Collection<ArsivMaci>,
        hakemAdi: String,
        gonderilenler: Set<String>,
        birGunAcik: Boolean = true,
        ikiSaatAcik: Boolean = true,
        sabahAcik: Boolean = true,
        sabahSaati: LocalTime = HatirlatmaHesaplayici.VARSAYILAN_SABAH_SAATI,
    ) {
        val wm = WorkManager.getInstance(context)
        // Eski sürümlerde her maç için ayrı açılmış kalıntı işleri temizle
        wm.cancelAllWorkByTag(ESKI_HATIRLATMA_ETIKETI)

        val simdi = LocalDateTime.now(HatirlatmaHesaplayici.TR_SAAT_DILIMI)
        val siradaki = HatirlatmaHesaplayici.siradakiEnYakinHatirlatma(
            maclar = maclar,
            hakemAdi = hakemAdi,
            simdi = simdi,
            gonderilenler = gonderilenler,
            birGunAcik = birGunAcik,
            ikiSaatAcik = ikiSaatAcik,
            sabahAcik = sabahAcik,
            sabahSaati = sabahSaati,
        )
        if (siradaki == null) {
            wm.cancelUniqueWork(SIRADAKI_HATIRLATMA_IS_ADI)
            return
        }

        val istek = OneTimeWorkRequestBuilder<HatirlatmaIsi>()
            .setInitialDelay(siradaki.gecikmeDakika, TimeUnit.MINUTES)
            .addTag(SIRADAKI_HATIRLATMA_IS_ADI)
            .build()
        wm.enqueueUniqueWork(SIRADAKI_HATIRLATMA_IS_ADI, ExistingWorkPolicy.REPLACE, istek)
    }

    /**
     * Zamanı gelen hatırlatmaları güncel kullanıcı ayarlarıyla gönderir, işaretler ve ardından
     * sıradaki en yakın hatırlatmayı tek benzersiz iş olarak yeniden planlar.
     */
    suspend fun hatirlatmalariKontrolEtVePlanla(app: DudukApp) {
        val ayar = app.ayarlarDeposu.oku()
        if (!ayar.bildirimAcik) {
            hatirlatmalariIptalEt(app)
            return
        }
        val simdi = LocalDateTime.now(HatirlatmaHesaplayici.TR_SAAT_DILIMI)
        val maclar = app.depo.arsivFlow.value.maclar.values
        val adaylar = HatirlatmaHesaplayici.zamaniGelenler(
            maclar = maclar,
            hakemAdi = ayar.hakemAdi,
            simdi = simdi,
            gonderilenler = app.depo.onbellekFlow.value.gonderilenHatirlatmalar,
            birGunAcik = ayar.hatirlatma1GunOnce,
            ikiSaatAcik = ayar.hatirlatma2SaatOnce,
            sabahAcik = ayar.hatirlatmaMacGunuSabah,
            sabahSaati = ayar.sabahHatirlatmaSaati(),
        )
        for (aday in adaylar) {
            if (app.bildirimYoneticisi.hatirlatmaBildir(aday)) {
                app.depo.hatirlatmaGonderildiIsaretle(aday.anahtar)
            }
        }
        hatirlatmalariPlanla(
            context = app,
            maclar = maclar,
            ayar = ayar,
            gonderilenler = app.depo.onbellekFlow.value.gonderilenHatirlatmalar,
        )
    }
}
