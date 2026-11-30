package com.flugel.duduk.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.flugel.duduk.DudukApp
import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.DigerLigPuanGrubu
import com.flugel.duduk.data.model.Haber
import com.flugel.duduk.data.model.Salon
import com.flugel.duduk.data.model.TbfFaaliyet
import com.flugel.duduk.data.model.TbfPuanGrubu
import com.flugel.duduk.data.model.TbfPuanSatiri
import com.flugel.duduk.data.net.HaberAyristirici
import com.flugel.duduk.data.net.Http
import com.flugel.duduk.data.net.ZincirKaynak
import com.flugel.duduk.data.repo.DudukDeposu
import com.flugel.duduk.data.repo.SalonBulucu
import com.flugel.duduk.data.store.KullaniciAyarlari
import com.flugel.duduk.data.store.OnbellekVerisi
import com.flugel.duduk.data.store.VurguRengi
import com.flugel.duduk.domain.AramaMotoru
import com.flugel.duduk.domain.AramaSekmesi
import com.flugel.duduk.domain.AramaSonucu
import com.flugel.duduk.domain.AramaVerisi
import com.flugel.duduk.domain.EnIyiMacOgesi
import com.flugel.duduk.domain.EnIyiMaclar
import com.flugel.duduk.domain.FiksturSuzgec
import com.flugel.duduk.domain.HakemListeOgesi
import com.flugel.duduk.domain.HakemOzeti
import com.flugel.duduk.domain.HakemProfili
import com.flugel.duduk.domain.HakemProfiliHesaplayici
import com.flugel.duduk.domain.IstatistikHesaplayici
import com.flugel.duduk.domain.KazancHesaplayici
import com.flugel.duduk.domain.KazancRaporu
import com.flugel.duduk.domain.KisiselIstatistik
import com.flugel.duduk.domain.MacYildizHesaplayici
import com.flugel.duduk.domain.MacYildizi
import com.flugel.duduk.domain.TakimAnalizi
import com.flugel.duduk.domain.TakimAnaliziHesaplayici
import com.flugel.duduk.domain.UcretTablosu
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class DudukEkranDurumu(
    val hazir: Boolean = false,
    val arsiv: Arsiv = Arsiv(),
    val onbellek: OnbellekVerisi = OnbellekVerisi(),
    val ayarlar: KullaniciAyarlari = KullaniciAyarlari(),
    val ucretTablosu: UcretTablosu = UcretTablosu(),
    val yenileniyor: Boolean = false,
    val seciliPuanFaaliyetId: Long = 22328L,
    val tumHakemler: List<HakemOzeti> = emptyList(),
    val hakemListeOgeleri: List<HakemListeOgesi> = emptyList(),
    val kisiselIstatistik: KisiselIstatistik = KisiselIstatistik(
        KullaniciAyarlari.VARSAYILAN_HAKEM_ADI, 0, 0, 0, 0, 0,
        emptyMap(), emptyMap(), emptyMap(), emptyList(), emptyList(),
    ),
    val kazancRaporu: KazancRaporu? = null,
    val haber: HaberDurumu = HaberDurumu(),
    /** Etkin maçların v2 önem yıldızı (maç anahtarı → [MacYildizi]). */
    val macYildizlari: Map<String, MacYildizi> = emptyMap(),
    /** Ankara'nın önümüzdeki 7 günündeki en iyi maçları (b1 EnIyiMaclar). */
    val enIyiMaclar: List<EnIyiMacOgesi> = emptyList(),
    /** Fikstür ekranı için TR saat diliminde güncel gün. */
    val bugun: LocalDate = LocalDate.now(FiksturSuzgec.TR_SAAT_DILIMI),
    /** TBF dışı lig puan grupları (b5 — doğrulanmış kaynak yoksa boş kalır, sahte veri üretilmez). */
    val digerLigPuanGruplari: List<DigerLigPuanGrubu> = emptyList(),
)

/**
 * Haberler sekmesi durumu (a14). Kaynak: ankarabasket.org.tr ana sayfasındaki `section#haberler`
 * ([HaberAyristirici]); yalnız bellekte tutulur, kalıcı depoya yazılmaz (kullanıcı verisi değişmez).
 */
data class HaberDurumu(
    val haberler: List<Haber> = emptyList(),
    val yukleniyor: Boolean = false,
    val hataMesaji: String? = null,
    val tumHaberlerUrl: String? = null,
    val denendi: Boolean = false,
)

class DudukViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DudukApp

    /**
     * Performans (v0.4.0): [DudukApp.depo] ilk erişimde arsiv.json + önbellek + gömülü katalog JSON'unu okuyup
     * ayrıştırır; ViewModel ana iş parçacığında oluşturulduğu için bu iş açılışta ekranı donduruyordu.
     * Depoya artık yalnız IO iş parçacığından ulaşılır; hazır olana kadar [durum] `hazir=false` (iskelet) kalır.
     */
    private suspend fun depoIO(): DudukDeposu = withContext(Dispatchers.IO) { app.depo }
    private val arsivAkisi: Flow<Arsiv> = flow { emitAll(depoIO().arsivFlow) }
    private val onbellekAkisi: Flow<OnbellekVerisi> = flow { emitAll(depoIO().onbellekFlow) }

    /** Ücret tablosu diskten IO'da okunur (null = henüz yüklenmedi); yazmalar sıralı tek kuyrukta. */
    private val diskYazici = Dispatchers.IO.limitedParallelism(1)
    private val _yenileniyor = MutableStateFlow(false)
    private val _ucretTablosu = MutableStateFlow<UcretTablosu?>(null)
    private val ucretAkisi: Flow<UcretTablosu> = _ucretTablosu.filterNotNull()
    private val _seciliFaaliyetId = MutableStateFlow(22328L)
    private val _haber = MutableStateFlow(HaberDurumu())
    private val _aramaSorgusu = MutableStateFlow("")
    val aramaSorgusu: StateFlow<String> = _aramaSorgusu.asStateFlow()

    private val _salonBulucu = MutableStateFlow(SalonBulucu(emptyList()))
    private var salonBulucuKaynagi: List<Salon>? = null
    val salonBulucuFlow: StateFlow<SalonBulucu> = _salonBulucu.asStateFlow()

    private companion object {
        val BOS_DURUM = DudukEkranDurumu()
    }

    private data class HesaplananIstatistikler(
        val tumHakemler: List<HakemOzeti>,
        val hakemListeOgeleri: List<HakemListeOgesi>,
        val kisisel: KisiselIstatistik,
        val kazanc: KazancRaporu,
    )

    private data class YildizVeEnIyi(
        val yildizlar: Map<String, MacYildizi>,
        val enIyiMaclar: List<EnIyiMacOgesi>,
    )

    /**
     * Maç önem yıldızları v2 toplu API ([MacYildizHesaplayici.hesaplaTumu]) ve Ankara'nın en iyi maçları
     * ([EnIyiMacOgesi]) yalnız arşiv maç haritası veya TBF puan tabloları değiştiğinde
     * [Dispatchers.Default] üzerinde tek geçişte yeniden hesaplanır; çift toplu hesap yapılmaz.
     */
    private val yildizVeEnIyiFlow: StateFlow<YildizVeEnIyi> = combine(
        arsivAkisi.map { it.maclar }.distinctUntilChanged(),
        onbellekAkisi.map { it.puanDurumlari }.distinctUntilChanged(),
    ) { macHaritasi, puanDurumlari ->
        val macListesi = macHaritasi.values
        val etkinler = macListesi.filter { it.etkin }
        val yildizlar = MacYildizHesaplayici.hesaplaTumu(
            maclar = etkinler,
            puanDurumlari = puanDurumlari,
            arsiv = macListesi,
        )
        val enIyiler = enIyiMaclariSec(
            etkinler = etkinler,
            yildizHaritasi = yildizlar,
        )
        YildizVeEnIyi(yildizlar = yildizlar, enIyiMaclar = enIyiler)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), YildizVeEnIyi(emptyMap(), emptyList()))

    private fun enIyiMaclariSec(
        etkinler: Collection<ArsivMaci>,
        yildizHaritasi: Map<String, MacYildizi>,
        bugun: LocalDate = LocalDate.now(FiksturSuzgec.TR_SAAT_DILIMI),
    ): List<EnIyiMacOgesi> {
        val sonGun = bugun.plusDays(EnIyiMaclar.VARSAYILAN_GUN_PENCERESI)
        return etkinler
            .asSequence()
            .filter { it.etkin && it.skor == null }
            .filter { mac ->
                val tarih = runCatching { LocalDate.parse(mac.date.trim()) }.getOrNull() ?: return@filter false
                !tarih.isBefore(bugun) && !tarih.isAfter(sonGun)
            }
            .distinctBy { it.anahtar }
            .mapNotNull { mac ->
                val y = yildizHaritasi[mac.anahtar] ?: return@mapNotNull null
                mac to y
            }
            .sortedWith(
                compareByDescending<Pair<ArsivMaci, MacYildizi>> { it.second.yildiz }
                    .thenByDescending { it.second.yuzdelik }
                    .thenByDescending { it.second.puan }
                    .thenBy { it.first.date }
                    .thenBy { it.first.time }
                    .thenBy { it.first.anahtar },
            )
            .take(EnIyiMaclar.VARSAYILAN_UST_SINIR)
            .mapIndexed { indeks, (mac, yildiz) ->
                val cipler = yildiz.gerekceler
                    .filterNot { it.startsWith("C kümesi tavanı") }
                    .ifEmpty { yildiz.gerekceler }
                    .take(3)
                EnIyiMacOgesi(
                    mac = mac,
                    yildiz = yildiz,
                    sira = indeks + 1,
                    ozetNeden = cipler.joinToString(" · "),
                    oneCikanGerekceler = cipler,
                )
            }
            .toList()
    }

    val macYildizlariFlow: StateFlow<Map<String, MacYildizi>> = yildizVeEnIyiFlow
        .map { it.yildizlar }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val istatistikFlow = combine(
        arsivAkisi.map { it.maclar }.distinctUntilChanged(),
        app.ayarlarDeposu.ayarlarFlow.map { it.hakemAdi }.distinctUntilChanged(),
        ucretAkisi,
    ) { macHaritasi, hakemAdi, ucret ->
        val macListesi = macHaritasi.values
        val tumHakemler = IstatistikHesaplayici.tumHakemler(macListesi)
        HesaplananIstatistikler(
            tumHakemler = tumHakemler,
            hakemListeOgeleri = HakemProfiliHesaplayici.listeOlustur(
                maclar = macListesi,
                yedekOzetler = tumHakemler,
            ),
            kisisel = IstatistikHesaplayici.kisiselIstatistik(macListesi, hakemAdi),
            kazanc = KazancHesaplayici.hesapla(macListesi, hakemAdi, ucret),
        )
    }.flowOn(Dispatchers.Default)
        // Performans (v0.4.0): tüm arşiv üzerindeki istatistik hesabı ilk ekranı (Maçlarım) bekletmesin;
        // null = henüz hesaplanmadı, İstatistik/Hakemler sekmeleri bir an sonra dolar.
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null as HesaplananIstatistikler?)

    @OptIn(FlowPreview::class)
    val aramaSonuclari: StateFlow<List<AramaSonucu>> = combine(
        _aramaSorgusu.debounce(120).distinctUntilChanged(),
        arsivAkisi,
        onbellekAkisi,
        istatistikFlow,
    ) { sorgu, arsiv, onbellek, ist ->
        if (sorgu.isBlank()) {
            emptyList()
        } else {
            val veri = AramaVerisi(
                maclar = arsiv.maclar.values,
                puanDurumlari = onbellek.puanDurumlari,
                hakemler = ist?.tumHakemler.orEmpty(),
                salonlar = onbellek.salonlar.ifEmpty { app.katalog.salonlar },
                faaliyetler = onbellek.faaliyetler.ifEmpty { app.katalog.faaliyetler },
                dinamikLigler = arsiv.ligler.values,
                sezonTakimlari = app.katalog.sezonTakimlari,
                kulupler = app.katalog.kulupler,
            )
            AramaMotoru.ara(sorgu, veri, sekme = AramaSekmesi.TUMU)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val durum: StateFlow<DudukEkranDurumu> = combine(
        arsivAkisi,
        onbellekAkisi,
        app.ayarlarDeposu.ayarlarFlow,
        combine(ucretAkisi, istatistikFlow, yildizVeEnIyiFlow) { ucret, ist, yildizVeEnIyi ->
            Triple(ucret, ist, yildizVeEnIyi)
        },
        combine(_yenileniyor, _seciliFaaliyetId, _haber) { y, f, h -> Triple(y, f, h) },
    ) { arsiv, onbellek, ayarlar, (ucret, istatistik, yildizVeEnIyi), (yenileniyor, faaliyetId, haber) ->
        // Salon dizini her durum yayınında değil, yalnız salon listesi değiştiğinde yeniden kurulur.
        val salonlar = onbellek.salonlar.ifEmpty { app.katalog.salonlar }
        if (salonlar !== salonBulucuKaynagi) {
            salonBulucuKaynagi = salonlar
            _salonBulucu.value = SalonBulucu(salonlar)
        }
        com.flugel.duduk.util.AcilisZamani.isaret("durum_hesaplandi")
        DudukEkranDurumu(
            hazir = true,
            arsiv = arsiv,
            onbellek = onbellek,
            ayarlar = ayarlar,
            ucretTablosu = ucret,
            yenileniyor = yenileniyor,
            seciliPuanFaaliyetId = faaliyetId,
            tumHakemler = istatistik?.tumHakemler.orEmpty(),
            hakemListeOgeleri = istatistik?.hakemListeOgeleri.orEmpty(),
            kisiselIstatistik = istatistik?.kisisel ?: BOS_DURUM.kisiselIstatistik,
            kazancRaporu = istatistik?.kazanc,
            haber = haber,
            macYildizlari = yildizVeEnIyi.yildizlar,
            enIyiMaclar = yildizVeEnIyi.enIyiMaclar,
            bugun = LocalDate.now(FiksturSuzgec.TR_SAAT_DILIMI),
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DudukEkranDurumu())

    init {
        viewModelScope.launch(Dispatchers.IO) { _ucretTablosu.value = app.ucretTablosuDeposu.oku() }
        // İlk açılışta arşiv boşsa veya yenileme süresi geçtiyse arka planda yenile;
        // veriYenilemeDakika == 0 (yalnız el ile) ise otomatik döngüyü atla.
        viewModelScope.launch(Dispatchers.IO) {
            val ilkAyar = app.ayarlarDeposu.oku()
            val gecen = System.currentTimeMillis() - ilkAyar.sonSenkronZamaniMs
            val ilkEsikMs = if (ilkAyar.veriYenilemeDakika > 0) {
                ilkAyar.veriYenilemeDakika * 60 * 1000L
            } else {
                Long.MAX_VALUE
            }
            if (app.depo.arsivFlow.value.maclar.isEmpty() || (ilkAyar.veriYenilemeDakika > 0 && gecen > ilkEsikMs)) {
                yenile(tbfZorla = false)
            }
            while (true) {
                val ayar = app.ayarlarDeposu.oku()
                val beklemeDk = if (ayar.veriYenilemeDakika > 0) ayar.veriYenilemeDakika else KullaniciAyarlari.VARSAYILAN_YENILEME_SIKLIGI_DK
                kotlinx.coroutines.delay(beklemeDk * 60 * 1000L)
                if (app.ayarlarDeposu.oku().veriYenilemeDakika > 0) {
                    yenile(tbfZorla = false)
                }
            }
        }
    }

    fun yenile(tbfZorla: Boolean = false) {
        if (_yenileniyor.value) return
        viewModelScope.launch(Dispatchers.IO) {
            _yenileniyor.value = true
            try {
                app.arkaPlanSenkronizeEt(tbfZorla = tbfZorla)
            } finally {
                _yenileniyor.value = false
            }
        }
    }

    /**
     * ankarabasket.org.tr ana sayfasındaki duyuruları çeker (DogrudanKaynak'ın kullandığı aynı sayfa;
     * /api yolu robots.txt'te yasaklı olduğu için çağrılmaz). Mevcut [Http] istemcisi ve host hız sınırı kullanılır.
     * Hata olursa eski liste korunur, mesaj gösterilir.
     */
    fun haberleriYenile() {
        if (_haber.value.yukleniyor) return
        _haber.value = _haber.value.copy(yukleniyor = true, hataMesaji = null)
        viewModelScope.launch(Dispatchers.IO) {
            val sonuc = runCatching {
                val html = Http.getir(app.httpIstemcisi, HaberAyristirici.VARSAYILAN_TABAN_URL.trimEnd('/') + "/")
                HaberAyristirici.ayristir(html) to HaberAyristirici.tumHaberlerBaglantisi(html)
            }
            _haber.value = sonuc.fold(
                onSuccess = { (liste, tumu) ->
                    HaberDurumu(haberler = liste, tumHaberlerUrl = tumu, denendi = true)
                },
                onFailure = { e ->
                    _haber.value.copy(
                        yukleniyor = false,
                        denendi = true,
                        hataMesaji = "Duyurular alınamadı: ${e.message ?: e.javaClass.simpleName}",
                    )
                },
            )
        }
    }

    /** Haberler sekmesi ilk açıldığında bir kez çeker. */
    fun haberleriGerekirseYukle() {
        val h = _haber.value
        if (!h.denendi && !h.yukleniyor) haberleriYenile()
    }

    fun puanFaaliyetiSec(faaliyetId: Long) {
        _seciliFaaliyetId.value = faaliyetId
        if (faaliyetId !in app.depo.onbellekFlow.value.puanDurumlari) {
            viewModelScope.launch(Dispatchers.IO) {
                _yenileniyor.value = true
                try {
                    val ayar = app.ayarlarDeposu.oku()
                    val zincir = ZincirKaynak.kur(
                        ayar.cloudflareUrl, ayar.tailscaleUrl, ayar.sunucuAnahtari,
                        app.httpIstemcisi, app.sunucuHttpIstemcisi,
                    )
                    runCatching { app.depo.puanDurumuYenile(zincir, faaliyetId) }
                } finally {
                    _yenileniyor.value = false
                }
            }
        }
    }

    fun macSiralamasi(mac: ArsivMaci): Pair<TbfPuanSatiri?, TbfPuanSatiri?> =
        app.depo.macTakimSiralamasi(mac)

    fun salonBul(salonAdi: String): Salon? = _salonBulucu.value.bul(salonAdi)

    fun faaliyetListesi(): List<TbfFaaliyet> =
        app.depo.onbellekFlow.value.faaliyetler.ifEmpty { app.katalog.faaliyetler }

    fun puanGruplari(faaliyetId: Long): List<TbfPuanGrubu> =
        app.depo.onbellekFlow.value.puanDurumlari[faaliyetId].orEmpty()

    fun ucretKalemiGuncelle(kod: String, yeniTutarTl: Int?) {
        val mevcut = _ucretTablosu.value ?: return
        val yeni = mevcut.kalemGuncelle(kod, yeniTutarTl)
        _ucretTablosu.value = yeni
        // Disk yazımı ana iş parçacığından alındı; tek kuyruk sırayı korur (son düzenleme son yazılır).
        viewModelScope.launch(diskYazici) { app.ucretTablosuDeposu.yaz(yeni) }
    }

    fun ucretTablosuSifirla() {
        _ucretTablosu.value = UcretTablosu()
        viewModelScope.launch(diskYazici) { app.ucretTablosuDeposu.sifirla() }
    }

    fun hakemAdiKaydet(ad: String, alternatifler: String) {
        viewModelScope.launch(Dispatchers.IO) { app.ayarlarDeposu.hakemAdiKaydet(ad, alternatifler) }
    }

    fun sunucuAyarlariKaydet(cloudflareUrl: String, tailscaleUrl: String, anahtar: String) {
        viewModelScope.launch(Dispatchers.IO) {
            app.ayarlarDeposu.sunucuKaydet(cloudflareUrl, tailscaleUrl, anahtar)
        }
    }

    fun bildirimTercihleriKaydet(acik: Boolean, birGunOnce: Boolean, ikiSaatOnce: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            app.ayarlarDeposu.bildirimTercihleriKaydet(acik, birGunOnce, ikiSaatOnce)
            app.acilisSonrasiPlanla()
        }
    }

    fun sabahHatirlatmaKaydet(acik: Boolean, saat: Int, dakika: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            app.ayarlarDeposu.sabahHatirlatmaKaydet(acik, saat, dakika)
            app.acilisSonrasiPlanla()
        }
    }

    fun bildirimTurleriKaydet(gorev: Boolean, degisiklik: Boolean, sonuc: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            app.ayarlarDeposu.bildirimTurleriKaydet(gorev, degisiklik, sonuc)
        }
    }

    fun hatirlatmaZamaniKaydet(dakikaOnce: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            app.ayarlarDeposu.hatirlatmaZamaniKaydet(dakikaOnce)
        }
    }

    fun vurguRengiKaydet(renk: VurguRengi) {
        viewModelScope.launch(Dispatchers.IO) {
            app.ayarlarDeposu.vurguRengiKaydet(renk)
        }
    }

    /** Seçili sezonun dağılım istatistikleri; [Dispatchers.Default] üzerinde hesaplanır. */
    suspend fun sezonDagilimiHesapla(sezon: String? = null): com.flugel.duduk.domain.SezonDagilimi =
        withContext(Dispatchers.Default) {
            val d = durum.value
            com.flugel.duduk.domain.SezonDagilimiHesaplayici.hesapla(
                maclar = d.arsiv.maclar.values,
                hakemAdi = d.ayarlar.hakemAdi,
                sezon = sezon?.takeIf { it.isNotBlank() } ?: d.ayarlar.sezon,
            )
        }

    fun mevcutSezonlariGetir(): List<String> {
        val d = durum.value
        return com.flugel.duduk.domain.SezonDagilimiHesaplayici.mevcutSezonlariBul(
            maclar = d.arsiv.maclar.values,
            hakemAdi = d.ayarlar.hakemAdi,
        )
    }

    /** v0.4.0: maç görev notları; depo IO'da yüklenir, ana iş parçacığı beklemez. */
    val macNotlari: StateFlow<Map<String, com.flugel.duduk.data.model.MacNotlari>> = flow {
        val d = withContext(Dispatchers.IO) { app.macNotuDeposu }
        d.yukle()
        emitAll(d.notlarFlow)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun macNotuKaydet(macAnahtari: String, metin: String) {
        viewModelScope.launch(diskYazici) { app.macNotuDeposu.notKaydet(macAnahtari, metin) }
    }

    fun macRaporuKaydet(rapor: com.flugel.duduk.data.model.MacRaporu) {
        viewModelScope.launch(diskYazici) { app.macNotuDeposu.raporKaydet(rapor) }
    }

    fun macNotuSil(macAnahtari: String) {
        viewModelScope.launch(diskYazici) { app.macNotuDeposu.notSil(macAnahtari) }
    }

    /** Dışa aktarılacak (dosyaAdı, içerik) çifti. */
    fun macRaporuMetni(mac: ArsivMaci, bicim: com.flugel.duduk.domain.DisaAktarmaBicimi): Pair<String, String> {
        val icerik = com.flugel.duduk.domain.MacRaporuDisaAktarici.tekMac(
            mac = mac,
            notlar = macNotlari.value[mac.anahtar],
            bicim = bicim,
            kullaniciAdi = durum.value.ayarlar.hakemAdi,
        )
        val tarih = runCatching { java.time.LocalDate.parse(mac.date.trim()) }.getOrNull()
        val ad = if (tarih != null) com.flugel.duduk.domain.MacRaporuDisaAktarici.dosyaAdi(tarih, bicim)
        else com.flugel.duduk.domain.MacRaporuDisaAktarici.dosyaAdi(bicim = bicim)
        return ad to icerik
    }

    /** Diğer lig fikstürleri: TBF faaliyet kataloğu (önbellek, yoksa gömülü katalog). */
    fun tbfFaaliyetleri(): List<com.flugel.duduk.data.model.TbfFaaliyet> =
        durum.value.onbellek.faaliyetler.ifEmpty { app.katalog.faaliyetler }

    private val ligFiksturOnbellegi = java.util.concurrent.ConcurrentHashMap<Long, List<com.flugel.duduk.data.model.TbfMac>>()

    /** Bir TBF liginin tüm haftalarını getirir (sunucu aynası → doğrudan kaynak zinciri); oturum içinde önbelleklenir. */
    suspend fun ligFiksturuGetir(faaliyetId: Long, zorla: Boolean): Result<List<com.flugel.duduk.data.model.TbfMac>> =
        withContext(Dispatchers.IO) {
            if (!zorla) ligFiksturOnbellegi[faaliyetId]?.let { return@withContext Result.success(it) }
            runCatching {
                val ayar = app.ayarlarDeposu.oku()
                val zincir = ZincirKaynak.kur(ayar.cloudflareUrl, ayar.tailscaleUrl, ayar.sunucuAnahtari, app.httpIstemcisi, app.sunucuHttpIstemcisi)
                zincir.tbfMaclar(faaliyetId, "*").also { ligFiksturOnbellegi[faaliyetId] = it }
            }
        }

    /** Arşivi seçilen dosyaya yazar; sonuç mesajı döner. */
    suspend fun arsiviDisaAktar(uri: android.net.Uri): String = withContext(Dispatchers.IO) {
        runCatching {
            val metin = com.flugel.duduk.domain.ArsivYedekleme.disaAktar(app.depo.arsivFlow.value)
            app.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(metin.toByteArray(Charsets.UTF_8)) }
            "Arşiv kaydedildi (${app.depo.arsivFlow.value.maclar.size} maç)"
        }.getOrElse { "Dışa aktarma başarısız: ${it.message ?: it.javaClass.simpleName}" }
    }

    /** Yedek dosyasını yerel arşive ekler; sonuç mesajı döner. */
    suspend fun arsiviIceAktar(uri: android.net.Uri): String = withContext(Dispatchers.IO) {
        runCatching {
            val metin = app.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
            var mesaj = ""
            app.depo.arsiviDonustur { yerel ->
                val s = com.flugel.duduk.domain.ArsivYedekleme.iceAktar(yerel, metin).getOrThrow()
                mesaj = "İçe aktarıldı: ${s.yeniMacSayisi} yeni maç (toplam ${s.toplamMac})"
                s.arsiv
            }
            mesaj
        }.getOrElse { "İçe aktarma başarısız: ${it.message ?: it.javaClass.simpleName}" }
    }

    fun acilisEkraniKaydet(rota: String) {
        viewModelScope.launch(Dispatchers.IO) { app.ayarlarDeposu.acilisEkraniKaydet(rota) }
    }

    fun favorileriSifirla() {
        viewModelScope.launch(Dispatchers.IO) { app.ayarlarDeposu.favorileriSifirla() }
    }

    /** Not ya da raporu olan tüm maçların tek Markdown dosyası: (dosyaAdı, içerik) ya da null. */
    fun tumRaporlarMetni(): Pair<String, String>? {
        val notlar = macNotlari.value
        if (notlar.isEmpty()) return null
        val maclar = durum.value.arsiv.maclar.values.filter { it.anahtar in notlar }
        val tarihler = maclar.mapNotNull { runCatching { java.time.LocalDate.parse(it.date.trim()) }.getOrNull() }
        val ilk = tarihler.minOrNull() ?: return null
        val son = tarihler.maxOrNull() ?: ilk
        val icerik = com.flugel.duduk.domain.MacRaporuDisaAktarici.tarihAraligi(
            maclar = maclar, notlarHaritasi = notlar, baslangic = ilk, bitis = son,
            kullaniciAdi = durum.value.ayarlar.hakemAdi,
        )
        return com.flugel.duduk.domain.MacRaporuDisaAktarici.aralikDosyaAdi(ilk, son) to icerik
    }

    fun ligFavoriDegistir(faaliyetId: Long) {
        viewModelScope.launch(Dispatchers.IO) { app.ayarlarDeposu.favoriLigDegistir(faaliyetId) }
    }

    fun kuralFavoriDegistir(kuralId: String) {
        viewModelScope.launch(Dispatchers.IO) { app.ayarlarDeposu.favoriKuralDegistir(kuralId) }
    }

    fun animasyonlariAzaltKaydet(azalt: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            app.ayarlarDeposu.animasyonlariAzaltKaydet(azalt)
        }
    }

    fun veriYenilemeSikligiKaydet(dakika: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            app.ayarlarDeposu.veriYenilemeSikligiKaydet(dakika)
        }
    }

    fun hedefleriKaydet(aylikMac: Int?, aylikKazancTl: Int?) {
        viewModelScope.launch(Dispatchers.IO) {
            app.ayarlarDeposu.hedefleriKaydet(aylikMac, aylikKazancTl)
        }
    }

    fun aramaSorgusuGuncelle(sorgu: String) {
        _aramaSorgusu.value = sorgu
    }

    fun sonAramaKaydet(sorgu: String) {
        if (sorgu.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            app.ayarlarDeposu.sonAramaEkle(sorgu)
        }
    }

    fun sonAramaSil(sorgu: String) {
        viewModelScope.launch(Dispatchers.IO) {
            app.ayarlarDeposu.sonAramaSil(sorgu)
        }
    }

    fun sonAramalariTemizle() {
        viewModelScope.launch(Dispatchers.IO) {
            app.ayarlarDeposu.sonAramalariTemizle()
        }
    }

    /** Ağır takım analizi hesabını [Dispatchers.Default] üzerinde çalıştırır. */
    suspend fun takimAnaliziHesapla(
        takimAdi: String,
        ligFiltresi: String? = null,
        grupFiltresi: String? = null,
        tbfFaaliyetId: Long? = null,
    ): TakimAnalizi = withContext(Dispatchers.Default) {
        val d = durum.value
        TakimAnaliziHesaplayici.hesapla(
            takimAdi = takimAdi,
            maclar = d.arsiv.maclar.values,
            puanDurumlari = d.onbellek.puanDurumlari,
            faaliyetler = faaliyetListesi(),
            takimLogolari = d.arsiv.takimLogolari,
            kullaniciAdi = d.ayarlar.hakemAdi,
            ligFiltresi = ligFiltresi,
            grupFiltresi = grupFiltresi,
            tbfFaaliyetId = tbfFaaliyetId,
        )
    }

    /** Ağır hakem profili hesabını [Dispatchers.Default] üzerinde çalıştırır. */
    suspend fun hakemProfiliHesapla(hakemAdi: String): HakemProfili = withContext(Dispatchers.Default) {
        val d = durum.value
        val ozet = d.tumHakemler.firstOrNull { AdKarsilastirma.tamEsit(hakemAdi, it.ad) }
        HakemProfiliHesaplayici.profilHesapla(
            maclar = d.arsiv.maclar.values,
            hakemAdi = hakemAdi,
            kullaniciAdi = d.ayarlar.hakemAdi,
            yedekOzet = ozet,
        )
    }

    suspend fun sunucudanBildirimTesti(): String = withContext(Dispatchers.IO) {
        val ayar = app.ayarlarDeposu.oku()
        if (!ayar.bildirimAcik) return@withContext "Önce uygulamadaki bildirimleri etkinleştirin."
        if (!app.bildirimYoneticisi.izinVarMi()) return@withContext "Android bildirim izni kapalı. Bildirim ayarlarını açın."
        try {
            val zincir = ZincirKaynak.kur(ayar.cloudflareUrl, ayar.tailscaleUrl, ayar.sunucuAnahtari, app.httpIstemcisi, app.sunucuHttpIstemcisi)
            val mesaj = zincir.bildirimTesti() ?: return@withContext "Sunucudan test mesajı alınamadı. İnternet ve sunucu ayarlarını kontrol edin."
            if (app.bildirimYoneticisi.testBildir(mesaj)) "Sunucu mesajı alındı ve bildirim gönderildi. Bildirim perdesini kontrol edin."
            else "Atama bildirim kanalı kapalı olabilir. Android bildirim ayarlarını kontrol edin."
        } catch (hata: Exception) {
            if (hata is CancellationException) throw hata
            "Sunucudan test mesajı alınamadı. İnternet ve sunucu ayarlarını kontrol edin."
        }
    }
}
