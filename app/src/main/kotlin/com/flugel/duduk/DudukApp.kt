package com.flugel.duduk

import android.app.Application
import com.flugel.duduk.data.net.Http
import com.flugel.duduk.data.net.ZincirKaynak
import com.flugel.duduk.data.repo.DudukDeposu
import com.flugel.duduk.data.repo.GomuluKatalog
import com.flugel.duduk.data.store.ArsivDeposu
import com.flugel.duduk.data.store.AyarlarDeposu
import com.flugel.duduk.data.store.OnbellekDeposu
import com.flugel.duduk.domain.UcretTablosuDeposu
import com.flugel.duduk.notify.BildirimYoneticisi
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import com.flugel.duduk.sync.SenkronZamanlayici
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.time.Instant
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Uygulama sınıfı (Hilt/Room kullanılmadığı için bağımlılıklar burada tekil olarak tutulur).
 */
class DudukApp : Application(), androidx.work.Configuration.Provider {
    /** v0.4.0: maç görev notları ve maç sonu raporları (filesDir/mac-notlari.json); ilk erişim IO'da yapılır. */
    val macNotuDeposu: com.flugel.duduk.data.store.MacNotuDeposu by lazy {
        com.flugel.duduk.data.store.MacNotuDeposu(java.io.File(filesDir, com.flugel.duduk.data.store.MacNotuDeposu.DOSYA_ADI))
    }
    val uygulamaKapsami = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val httpIstemcisi: OkHttpClient by lazy { Http.istemci() }
    val sunucuHttpIstemcisi: OkHttpClient by lazy {
        Http.istemci(baglantiZamanAsimiSn = 4, okumaZamanAsimiSn = 8)
    }

    val veriKlasoru: File by lazy { File(filesDir, "duduk_veri").also { it.mkdirs() } }
    val ayarlarDeposu: AyarlarDeposu by lazy { AyarlarDeposu(this) }
    val arsivDeposu: ArsivDeposu by lazy { ArsivDeposu(veriKlasoru) }
    val onbellekDeposu: OnbellekDeposu by lazy { OnbellekDeposu(veriKlasoru) }
    val ucretTablosuDeposu: UcretTablosuDeposu by lazy { UcretTablosuDeposu(veriKlasoru) }
    val katalog: GomuluKatalog by lazy { GomuluKatalog.yukle(this) }
    val depo: DudukDeposu by lazy { DudukDeposu(arsivDeposu, onbellekDeposu, katalog) }
    val bildirimYoneticisi: BildirimYoneticisi by lazy { BildirimYoneticisi(this) }

    /** WorkManager istek üzerine başlatma (manifest'te WorkManagerInitializer kaldırıldı). */
    override val workManagerConfiguration: androidx.work.Configuration
        get() = androidx.work.Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.WARN)
            .build()

    /** Widget eklendiğinde senkron sonrası tetiklenecek kanca. */
    @Volatile
    var widgetGuncelleyici: (suspend () -> Unit)? = null

    override fun onCreate() {
        super.onCreate()
        com.flugel.duduk.util.AcilisZamani.isaret("uygulama_onCreate")
        widgetGuncelleyici = { com.flugel.duduk.widget.SiradakiMacWidget.tumunuGuncelle(this) }
        // Performans (v0.4.0, soğuk açılış): bildirim kanalları ve periyodik senkron işi ana iş parçacığını
        // bekletmesin; WorkManager da androidx.startup yerine ilk kullanımda (arka planda) başlatılır.
        uygulamaKapsami.launch {
            runCatching { bildirimYoneticisi.kanallariOlustur() }
            runCatching { SenkronZamanlayici.periyodikKur(this@DudukApp) }
        }
        // Performans (v0.4.0): arşiv/önbellek/katalog JSON'unu Activity açılırken arka planda ayrıştırmaya başla;
        // ViewModel depoya yalnız IO'dan eriştiği için ana iş parçacığı bu işi beklemez.
        uygulamaKapsami.launch { runCatching { depo; com.flugel.duduk.util.AcilisZamani.isaret("depo_hazir") } }
    }

    fun acilisSonrasiPlanla() {
        uygulamaKapsami.launch {
            val ayar = ayarlarDeposu.oku()
            // v0.4.0: tüm tercihlerle (sabah/2 saat/1 gün) tek benzersiz iş; bildirim kapalıysa iptal eder.
            SenkronZamanlayici.hatirlatmalariPlanla(
                context = this@DudukApp,
                maclar = depo.arsivFlow.value.maclar.values,
                ayar = ayar,
                gonderilenler = depo.onbellekFlow.value.gonderilenHatirlatmalar,
            )
        }
    }

    private val senkronKilidi = Mutex()

    /** Hem UI yenilemesinde hem WorkManager işinde kullanılan senkronizasyon akışı. */
    suspend fun arkaPlanSenkronizeEt(tbfZorla: Boolean = false): Boolean = senkronKilidi.withLock {
        val ayar = ayarlarDeposu.oku()
        val zincir = ZincirKaynak.kur(
            cloudflareUrl = ayar.cloudflareUrl,
            tailscaleUrl = ayar.tailscaleUrl,
            anahtar = ayar.sunucuAnahtari,
            istemci = httpIstemcisi,
            sunucuIstemcisi = sunucuHttpIstemcisi,
        )
        val simdi = Instant.now()
        val bugun = LocalDate.now(HatirlatmaHesaplayici.TR_SAAT_DILIMI)
        val rapor = depo.senkronizeEt(zincir, ayar.hakemAdi, bugun, simdi, tbfZorla)
        val kullanilanKaynak = zincir.sonKullanilan ?: rapor.kaynakAdi
        ayarlarDeposu.senkronSonucuKaydet(
            zamanMs = rapor.zamanMs,
            kaynakAdi = kullanilanKaynak,
            hata = rapor.hatalar.joinToString(" · "),
        )

        if (ayar.bildirimAcik) {
            // v0.4.0: ayarlardaki bildirim türü anahtarları artık gerçekten uygulanır.
            rapor.degisiklikler
                .filter { com.flugel.duduk.domain.BildirimTuruSuzgeci.izinli(it.tur, ayar.bildirimTurGorev, ayar.bildirimTurDegisiklik, ayar.bildirimTurSonuc) }
                .forEach { bildirimYoneticisi.degisiklikBildir(it) }
            SenkronZamanlayici.hatirlatmalariKontrolEtVePlanla(this)
        } else {
            SenkronZamanlayici.hatirlatmalariIptalEt(this)
        }
        runCatching { widgetGuncelleyici?.invoke() }
        rapor.hatalar.size < 2
    }

    suspend fun hatirlatmalariKontrolEt() {
        SenkronZamanlayici.hatirlatmalariKontrolEtVePlanla(this)
    }
}
