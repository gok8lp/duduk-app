package com.flugel.duduk.data.store

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.Salon
import com.flugel.duduk.data.model.TbfFaaliyet
import com.flugel.duduk.data.model.TbfPuanGrubu
import com.flugel.duduk.data.net.DudukJson
import com.flugel.duduk.domain.AramaMotoru
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import java.io.File
import java.time.LocalTime
import java.util.Locale

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "duduk_ayarlar")

@Serializable
enum class VurguRengi(val kod: String, val ad: String) {
    MAVI("mavi", "HLTV Mavi"),
    CAMGOBEGI("camgobegi", "Camgöbeği"),
    ALTIN("altin", "Altın"),
    YESIL("yesil", "Saha Yeşili"),
    ;

    companion object {
        fun koddan(kod: String?): VurguRengi =
            entries.firstOrNull { it.kod.equals(kod?.trim(), ignoreCase = true) } ?: MAVI
    }
}

@Serializable
data class KullaniciAyarlari(
    val hakemAdi: String = VARSAYILAN_HAKEM_ADI,
    /** Kural & işaret rehberinde yıldızlanan konu kimlikleri (v0.4.0). */
    val favoriKuralIdleri: Set<String> = emptySet(),
    /** Diğer lig fikstürlerinde yıldızlanan TBF faaliyet kimlikleri (v0.4.0). */
    val favoriLigIdleri: Set<Long> = emptySet(),
    /** Uygulama açıldığında gösterilecek ana sekme (KokEkran.rota; v0.4.0). */
    val acilisEkrani: String = "maclarim",
    /** Kaynaklarda adın hatalı/farklı girildiği bilinen yazımlar (ör. "AHMET GÖKALP AKSU"); bunlar da "ben" sayılır. */
    val hakemAdiAlternatifleri: List<String> = AdKarsilastirma.VARSAYILAN_TAKMA_ADLAR,
    val sezon: String = VARSAYILAN_SEZON,
    /** Planlanan Cloudflare adresi (ör. https://duduk.example.com). */
    val cloudflareUrl: String = VARSAYILAN_CLOUDFLARE_URL,
    /** Planlanan Tailscale adresi (ör. https://sunucu.ornek-tailnet.ts.net). */
    val tailscaleUrl: String = VARSAYILAN_TAILSCALE_URL,
    val sunucuAnahtari: String = "",
    val bildirimAcik: Boolean = true,
    val hatirlatma1GunOnce: Boolean = true,
    val hatirlatma2SaatOnce: Boolean = true,
    val sonSenkronZamaniMs: Long = 0L,
    val sonKaynakAdi: String = "",
    val sonHataMesaji: String = "",
    /** Görev / yeni hafta atama bildirimleri. */
    val bildirimTurGorev: Boolean = true,
    /** Maç saati, salon veya atama değişikliği / iptal bildirimleri. */
    val bildirimTurDegisiklik: Boolean = true,
    /** Oynanan görevli maçların skor ve sonuç bildirimleri. */
    val bildirimTurSonuc: Boolean = true,
    /** Özel maç öncesi hatırlatma süresi (dakika: 30, 60 veya 120). */
    val hatirlatmaZamaniDk: Int = VARSAYILAN_HATIRLATMA_ZAMANI_DK,
    /** Seçili arayüz vurgu rengi tercihi. */
    val vurguRengi: VurguRengi = VurguRengi.MAVI,
    /** Hareket ve geçiş animasyonlarını azaltma tercihi. */
    val animasyonlariAzalt: Boolean = false,
    /** Arka plan/açılış veri yenileme sıklığı (dakika: 0 = yalnız el ile, 15, 30, 60). */
    val veriYenilemeDakika: Int = VARSAYILAN_YENILEME_SIKLIGI_DK,
    /** Son yapılan aramalar (en yeni başta, en çok 10 öğe). */
    val sonAramalar: List<String> = emptyList(),
    /** İsteğe bağlı aylık maç hedefi (null ise Ben ekranında hedef halkası gizlenir). */
    val hedefAylikMac: Int? = null,
    /** İsteğe bağlı aylık kazanç hedefi TL (null ise Ben ekranında hedef halkası gizlenir). */
    val hedefAylikKazancTl: Int? = null,
    /** Maç günü sabah hatırlatması (varsayılan açık; saatsiz maçlarda da çalışır). */
    val hatirlatmaMacGunuSabah: Boolean = true,
    /** Maç günü sabah hatırlatma saati (0..23, varsayılan 08). */
    val hatirlatmaSabahSaat: Int = VARSAYILAN_SABAH_SAAT,
    /** Maç günü sabah hatırlatma dakikası (0..59, varsayılan 30). */
    val hatirlatmaSabahDakika: Int = VARSAYILAN_SABAH_DAKIKA,
) {
    fun sabahHatirlatmaSaati(): LocalTime = LocalTime.of(
        gecerliSabahSaat(hatirlatmaSabahSaat),
        gecerliSabahDakika(hatirlatmaSabahDakika),
    )

    fun sabahHatirlatmaMetni(): String = String.format(
        Locale.US,
        "%02d:%02d",
        gecerliSabahSaat(hatirlatmaSabahSaat),
        gecerliSabahDakika(hatirlatmaSabahDakika),
    )

    companion object {
        const val VARSAYILAN_HAKEM_ADI = "AHMET GÖKALP GÖKSU"
        const val VARSAYILAN_SEZON = "2026-2027"
        const val VARSAYILAN_CLOUDFLARE_URL = "https://duduk.example.com"
        const val VARSAYILAN_TAILSCALE_URL = "https://sunucu.ornek-tailnet.ts.net"
        const val VARSAYILAN_HATIRLATMA_ZAMANI_DK = 60
        const val VARSAYILAN_YENILEME_SIKLIGI_DK = 30
        const val VARSAYILAN_SABAH_SAAT = 8
        const val VARSAYILAN_SABAH_DAKIKA = 30
        val HATIRLATMA_ZAMANI_SECENEKLERI = listOf(30, 60, 120)
        val YENILEME_SIKLIGI_SECENEKLERI_DK = listOf(0, 15, 30, 60)
        val SABAH_HATIRLATMA_SECENEKLERI: List<Pair<Int, Int>> = listOf(
            7 to 30,
            8 to 0,
            8 to 30,
            9 to 0,
            9 to 30,
            10 to 0,
        )

        fun gecerliHatirlatmaZamani(dk: Int): Int =
            if (dk in HATIRLATMA_ZAMANI_SECENEKLERI) dk else VARSAYILAN_HATIRLATMA_ZAMANI_DK

        fun gecerliYenilemeSikligi(dk: Int): Int =
            if (dk in YENILEME_SIKLIGI_SECENEKLERI_DK) dk else VARSAYILAN_YENILEME_SIKLIGI_DK

        fun gecerliSabahSaat(saat: Int): Int =
            if (saat in 0..23) saat else VARSAYILAN_SABAH_SAAT

        fun gecerliSabahDakika(dakika: Int): Int =
            if (dakika in 0..59) dakika else VARSAYILAN_SABAH_DAKIKA
    }
}

class AyarlarDeposu internal constructor(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.dataStore)

    private object Anahtarlar {
        val HAKEM_ADI = stringPreferencesKey("hakem_adi")
        val FAVORI_KURAL_IDLERI = androidx.datastore.preferences.core.stringSetPreferencesKey("favori_kural_idleri")
        val FAVORI_LIG_IDLERI = androidx.datastore.preferences.core.stringSetPreferencesKey("favori_lig_idleri")
        val ACILIS_EKRANI = stringPreferencesKey("acilis_ekrani")
        /** Satır satır alternatif yazımlar; anahtar hiç yoksa varsayılan liste kullanılır. */
        val HAKEM_ADI_ALTERNATIFLERI = stringPreferencesKey("hakem_adi_alternatifleri")
        val SEZON = stringPreferencesKey("sezon")
        val CLOUDFLARE_URL = stringPreferencesKey("cloudflare_url")
        val TAILSCALE_URL = stringPreferencesKey("tailscale_url")
        val SUNUCU_ANAHTARI = stringPreferencesKey("sunucu_anahtari")
        val BILDIRIM_ACIK = booleanPreferencesKey("bildirim_acik")
        val HATIRLATMA_1GUN = booleanPreferencesKey("hatirlatma_1gun")
        val HATIRLATMA_2SAAT = booleanPreferencesKey("hatirlatma_2saat")
        val SON_SENKRON_MS = longPreferencesKey("son_senkron_ms")
        val SON_KAYNAK_ADI = stringPreferencesKey("son_kaynak_adi")
        val SON_HATA = stringPreferencesKey("son_hata")
        // Yeni anahtarlar (mevcut anahtarlar değiştirilmedi)
        val BILDIRIM_TUR_GOREV = booleanPreferencesKey("bildirim_tur_gorev")
        val BILDIRIM_TUR_DEGISIKLIK = booleanPreferencesKey("bildirim_tur_degisiklik")
        val BILDIRIM_TUR_SONUC = booleanPreferencesKey("bildirim_tur_sonuc")
        val HATIRLATMA_ZAMANI_DK = intPreferencesKey("hatirlatma_zamani_dk")
        val VURGU_RENGI = stringPreferencesKey("vurgu_rengi")
        val ANIMASYONLARI_AZALT = booleanPreferencesKey("animasyonlari_azalt")
        val VERI_YENILEME_DK = intPreferencesKey("veri_yenileme_dk")
        val SON_ARAMALAR = stringPreferencesKey("son_aramalar")
        val HEDEF_AYLIK_MAC = intPreferencesKey("hedef_aylik_mac")
        val HEDEF_AYLIK_KAZANC = intPreferencesKey("hedef_aylik_kazanc")
        val HATIRLATMA_MAC_GUNU_SABAH = booleanPreferencesKey("hatirlatma_mac_gunu_sabah")
        val HATIRLATMA_SABAH_SAAT = intPreferencesKey("hatirlatma_sabah_saat")
        val HATIRLATMA_SABAH_DAKIKA = intPreferencesKey("hatirlatma_sabah_dakika")
    }

    val ayarlarFlow: Flow<KullaniciAyarlari> = dataStore.data.map { p ->
        val alternatifler = p[Anahtarlar.HAKEM_ADI_ALTERNATIFLERI]?.let { alternatifleriAyristir(it) }
            ?: AdKarsilastirma.VARSAYILAN_TAKMA_ADLAR
        val sonAramalar = p[Anahtarlar.SON_ARAMALAR]?.let { raw ->
            runCatching { DudukJson.decodeFromString(ListSerializer(String.serializer()), raw) }.getOrNull()
        } ?: emptyList()
        // Ad eşleştirmesi her yerde (senkron, widget, hatırlatma, arayüz) bu listeyi kullanır; ayarlar her
        // okunduğunda güncellenir, böylece ayar okunmadan eşleştirme yapan bir yol kalmaz.
        AdKarsilastirma.takmaAdlariAyarla(alternatifler)
        KullaniciAyarlari(
            hakemAdi = p[Anahtarlar.HAKEM_ADI] ?: KullaniciAyarlari.VARSAYILAN_HAKEM_ADI,
            favoriKuralIdleri = p[Anahtarlar.FAVORI_KURAL_IDLERI] ?: emptySet(),
            favoriLigIdleri = p[Anahtarlar.FAVORI_LIG_IDLERI].orEmpty().mapNotNull { it.toLongOrNull() }.toSet(),
            acilisEkrani = p[Anahtarlar.ACILIS_EKRANI] ?: "maclarim",
            hakemAdiAlternatifleri = alternatifler,
            sezon = p[Anahtarlar.SEZON] ?: KullaniciAyarlari.VARSAYILAN_SEZON,
            cloudflareUrl = p[Anahtarlar.CLOUDFLARE_URL] ?: KullaniciAyarlari.VARSAYILAN_CLOUDFLARE_URL,
            tailscaleUrl = p[Anahtarlar.TAILSCALE_URL] ?: KullaniciAyarlari.VARSAYILAN_TAILSCALE_URL,
            sunucuAnahtari = p[Anahtarlar.SUNUCU_ANAHTARI] ?: "",
            bildirimAcik = p[Anahtarlar.BILDIRIM_ACIK] ?: true,
            hatirlatma1GunOnce = p[Anahtarlar.HATIRLATMA_1GUN] ?: true,
            hatirlatma2SaatOnce = p[Anahtarlar.HATIRLATMA_2SAAT] ?: true,
            sonSenkronZamaniMs = p[Anahtarlar.SON_SENKRON_MS] ?: 0L,
            sonKaynakAdi = p[Anahtarlar.SON_KAYNAK_ADI] ?: "",
            sonHataMesaji = p[Anahtarlar.SON_HATA] ?: "",
            bildirimTurGorev = p[Anahtarlar.BILDIRIM_TUR_GOREV] ?: true,
            bildirimTurDegisiklik = p[Anahtarlar.BILDIRIM_TUR_DEGISIKLIK] ?: true,
            bildirimTurSonuc = p[Anahtarlar.BILDIRIM_TUR_SONUC] ?: true,
            hatirlatmaZamaniDk = KullaniciAyarlari.gecerliHatirlatmaZamani(
                p[Anahtarlar.HATIRLATMA_ZAMANI_DK] ?: KullaniciAyarlari.VARSAYILAN_HATIRLATMA_ZAMANI_DK,
            ),
            vurguRengi = VurguRengi.koddan(p[Anahtarlar.VURGU_RENGI]),
            animasyonlariAzalt = p[Anahtarlar.ANIMASYONLARI_AZALT] ?: false,
            veriYenilemeDakika = KullaniciAyarlari.gecerliYenilemeSikligi(
                p[Anahtarlar.VERI_YENILEME_DK] ?: KullaniciAyarlari.VARSAYILAN_YENILEME_SIKLIGI_DK,
            ),
            sonAramalar = sonAramalar,
            hedefAylikMac = p[Anahtarlar.HEDEF_AYLIK_MAC]?.takeIf { it > 0 },
            hedefAylikKazancTl = p[Anahtarlar.HEDEF_AYLIK_KAZANC]?.takeIf { it > 0 },
            hatirlatmaMacGunuSabah = p[Anahtarlar.HATIRLATMA_MAC_GUNU_SABAH] ?: true,
            hatirlatmaSabahSaat = KullaniciAyarlari.gecerliSabahSaat(
                p[Anahtarlar.HATIRLATMA_SABAH_SAAT] ?: KullaniciAyarlari.VARSAYILAN_SABAH_SAAT,
            ),
            hatirlatmaSabahDakika = KullaniciAyarlari.gecerliSabahDakika(
                p[Anahtarlar.HATIRLATMA_SABAH_DAKIKA] ?: KullaniciAyarlari.VARSAYILAN_SABAH_DAKIKA,
            ),
        )
    }

    suspend fun oku(): KullaniciAyarlari = ayarlarFlow.first()

    suspend fun hakemAdiKaydet(ad: String, alternatifler: String? = null) {
        dataStore.edit {
            it[Anahtarlar.HAKEM_ADI] = ad.trim().ifEmpty { KullaniciAyarlari.VARSAYILAN_HAKEM_ADI }
            if (alternatifler != null) {
                it[Anahtarlar.HAKEM_ADI_ALTERNATIFLERI] = alternatifleriAyristir(alternatifler).joinToString("\n")
            }
        }
    }

    companion object {
        /** Satır ya da virgülle ayrılmış alternatif yazımlar → temiz liste. */
        fun alternatifleriAyristir(ham: String): List<String> =
            ham.split('\n', ',', ';').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    suspend fun sunucuKaydet(cloudflareUrl: String, tailscaleUrl: String, anahtar: String) {
        dataStore.edit {
            it[Anahtarlar.CLOUDFLARE_URL] = cloudflareUrl.trim()
            it[Anahtarlar.TAILSCALE_URL] = tailscaleUrl.trim()
            it[Anahtarlar.SUNUCU_ANAHTARI] = anahtar.trim()
        }
    }

    suspend fun bildirimTercihleriKaydet(acik: Boolean, birGunOnce: Boolean, ikiSaatOnce: Boolean) {
        dataStore.edit {
            it[Anahtarlar.BILDIRIM_ACIK] = acik
            it[Anahtarlar.HATIRLATMA_1GUN] = birGunOnce
            it[Anahtarlar.HATIRLATMA_2SAAT] = ikiSaatOnce
        }
    }

    suspend fun sabahHatirlatmaKaydet(acik: Boolean, saat: Int, dakika: Int) {
        dataStore.edit {
            it[Anahtarlar.HATIRLATMA_MAC_GUNU_SABAH] = acik
            it[Anahtarlar.HATIRLATMA_SABAH_SAAT] = KullaniciAyarlari.gecerliSabahSaat(saat)
            it[Anahtarlar.HATIRLATMA_SABAH_DAKIKA] = KullaniciAyarlari.gecerliSabahDakika(dakika)
        }
    }

    suspend fun bildirimTurleriKaydet(gorev: Boolean, degisiklik: Boolean, sonuc: Boolean) {
        dataStore.edit {
            it[Anahtarlar.BILDIRIM_TUR_GOREV] = gorev
            it[Anahtarlar.BILDIRIM_TUR_DEGISIKLIK] = degisiklik
            it[Anahtarlar.BILDIRIM_TUR_SONUC] = sonuc
        }
    }

    suspend fun hatirlatmaZamaniKaydet(dakikaOnce: Int) {
        dataStore.edit {
            it[Anahtarlar.HATIRLATMA_ZAMANI_DK] = KullaniciAyarlari.gecerliHatirlatmaZamani(dakikaOnce)
        }
    }

    suspend fun vurguRengiKaydet(renk: VurguRengi) {
        dataStore.edit {
            it[Anahtarlar.VURGU_RENGI] = renk.kod
        }
    }

    suspend fun acilisEkraniKaydet(rota: String) {
        dataStore.edit { it[Anahtarlar.ACILIS_EKRANI] = rota }
    }

    /** Kural ve lig favorilerini temizler. */
    suspend fun favorileriSifirla() {
        dataStore.edit {
            it.remove(Anahtarlar.FAVORI_KURAL_IDLERI)
            it.remove(Anahtarlar.FAVORI_LIG_IDLERI)
        }
    }

    /** Diğer lig fikstürü favorisini aç/kapat. */
    suspend fun favoriLigDegistir(faaliyetId: Long) {
        val kod = faaliyetId.toString()
        dataStore.edit { p ->
            val mevcut = p[Anahtarlar.FAVORI_LIG_IDLERI].orEmpty()
            p[Anahtarlar.FAVORI_LIG_IDLERI] = if (kod in mevcut) mevcut - kod else mevcut + kod
        }
    }

    /** Kural rehberi favorisini aç/kapat (yoksa ekler, varsa çıkarır). */
    suspend fun favoriKuralDegistir(kuralId: String) {
        val temiz = kuralId.trim()
        if (temiz.isEmpty()) return
        dataStore.edit { p ->
            val mevcut = p[Anahtarlar.FAVORI_KURAL_IDLERI].orEmpty()
            p[Anahtarlar.FAVORI_KURAL_IDLERI] = if (temiz in mevcut) mevcut - temiz else mevcut + temiz
        }
    }

    suspend fun animasyonlariAzaltKaydet(azalt: Boolean) {
        dataStore.edit {
            it[Anahtarlar.ANIMASYONLARI_AZALT] = azalt
        }
    }

    suspend fun veriYenilemeSikligiKaydet(dakika: Int) {
        dataStore.edit {
            it[Anahtarlar.VERI_YENILEME_DK] = KullaniciAyarlari.gecerliYenilemeSikligi(dakika)
        }
    }

    suspend fun sonAramaEkle(sorgu: String) {
        dataStore.edit { p ->
            val mevcut = p[Anahtarlar.SON_ARAMALAR]?.let { raw ->
                runCatching { DudukJson.decodeFromString(ListSerializer(String.serializer()), raw) }.getOrNull()
            } ?: emptyList()
            val guncel = AramaMotoru.sonAramaEkle(mevcut, sorgu)
            p[Anahtarlar.SON_ARAMALAR] = DudukJson.encodeToString(ListSerializer(String.serializer()), guncel)
        }
    }

    suspend fun sonAramaSil(sorgu: String) {
        dataStore.edit { p ->
            val mevcut = p[Anahtarlar.SON_ARAMALAR]?.let { raw ->
                runCatching { DudukJson.decodeFromString(ListSerializer(String.serializer()), raw) }.getOrNull()
            } ?: emptyList()
            val guncel = AramaMotoru.sonAramaSil(mevcut, sorgu)
            p[Anahtarlar.SON_ARAMALAR] = DudukJson.encodeToString(ListSerializer(String.serializer()), guncel)
        }
    }

    suspend fun sonAramalariTemizle() {
        dataStore.edit { p ->
            val guncel = AramaMotoru.sonAramalariTemizle()
            p[Anahtarlar.SON_ARAMALAR] = DudukJson.encodeToString(ListSerializer(String.serializer()), guncel)
        }
    }

    suspend fun hedefleriKaydet(aylikMac: Int?, aylikKazancTl: Int?) {
        dataStore.edit { p ->
            if (aylikMac != null && aylikMac > 0) p[Anahtarlar.HEDEF_AYLIK_MAC] = aylikMac else p.remove(Anahtarlar.HEDEF_AYLIK_MAC)
            if (aylikKazancTl != null && aylikKazancTl > 0) p[Anahtarlar.HEDEF_AYLIK_KAZANC] = aylikKazancTl else p.remove(Anahtarlar.HEDEF_AYLIK_KAZANC)
        }
    }

    suspend fun senkronSonucuKaydet(zamanMs: Long, kaynakAdi: String, hata: String = "") {
        dataStore.edit {
            if (zamanMs > 0L) it[Anahtarlar.SON_SENKRON_MS] = zamanMs
            if (kaynakAdi.isNotBlank()) it[Anahtarlar.SON_KAYNAK_ADI] = kaynakAdi
            it[Anahtarlar.SON_HATA] = hata
        }
    }
}

/** Puan durumu, salonlar ve TBF lig kataloğu için yerel önbellek dosyası. */
@Serializable
data class OnbellekVerisi(
    val sunucuArsivGuncellemeMs: Long = 0L,
    val salonlar: List<Salon> = emptyList(),
    val faaliyetler: List<TbfFaaliyet> = emptyList(),
    /** faaliyetId → puan grupları. */
    val puanDurumlari: Map<Long, List<TbfPuanGrubu>> = emptyMap(),
    val puanGuncellemeMs: Map<Long, Long> = emptyMap(),
    /** Bildirimi zaten gönderilmiş hatırlatma anahtarları ("macAnahtari|1GUN", "macAnahtari|SABAH", "macAnahtari|2SAAT"). */
    val gonderilenHatirlatmalar: Set<String> = emptySet(),
)

class OnbellekDeposu(klasor: File) {
    private val json = JsonDosyasi(File(klasor, "onbellek.json"), OnbellekVerisi.serializer()) { OnbellekVerisi() }
    fun oku(): OnbellekVerisi = json.oku()
    fun yaz(v: OnbellekVerisi) = json.yaz(v)
    fun guncelle(f: (OnbellekVerisi) -> OnbellekVerisi): OnbellekVerisi = json.guncelle(f)
}
