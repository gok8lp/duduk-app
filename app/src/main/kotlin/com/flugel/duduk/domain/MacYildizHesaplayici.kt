package com.flugel.duduk.domain

import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.GrupAdi
import com.flugel.duduk.data.model.TbfPuanGrubu
import com.flugel.duduk.data.model.TbfPuanSatiri
import com.flugel.duduk.data.repo.LigAdi
import com.flugel.duduk.data.repo.LigCozucu
import com.flugel.duduk.data.repo.Normalizasyon
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Bir maçın HLTV tarzı (0–5 ★) önem/zorluk/çekişme yıldız hesabı v2 sonucu.
 *
 * @property yildiz 0 ile 5 aralığına kırpılmış nihai yıldız sayısı.
 * @property puan 0.0–100.0 aralığında bileşik zorluk ve çekişme puanı.
 * @property yuzdelik Maçın tüm maç dağılımındaki yüzdelik dilimi (`0.0..100.0`).
 * @property guven Veri zenginliği / güven katsayısı (`0.05..1.0`).
 * @property gerekceler Kısa, açıklayıcı Türkçe gerekçe listesi.
 * @property puanDurumuKullanildi TBF puan tablosunda iki takımın da eşleşip eşleşmediği.
 * @property sonKarsilasmaKullanildi Arşivde iki takım arasında skorlu geçmiş maç bulunup bulunmadığı.
 */
data class MacYildizi(
    val yildiz: Int,
    val puan: Double,
    val yuzdelik: Double,
    val guven: Double,
    val gerekceler: List<String>,
    val puanDurumuKullanildi: Boolean = false,
    val sonKarsilasmaKullanildi: Boolean = false,
) {
    /** HLTV "Star filter" karşılığı: en az 1 yıldızlı maç mı? */
    val yildizliMi: Boolean get() = yildiz >= VARSAYILAN_YILDIZ_FILTRE_ESIGI

    companion object {
        const val MIN_YILDIZ = 0
        const val MAX_YILDIZ = 5
        const val VARSAYILAN_YILDIZ_FILTRE_ESIGI = 1
    }
}

/**
 * Veriye dayalı ve açıklayıcı 0–5 yıldız hesaplayıcı (v2).
 *
 * Temel ilkeler:
 * 1. **Lig/küme ve yaş/cinsiyet seviyesi:** Ulusal/üst lig > Büyükler A > U18 A > U16 A > U14 A > U12/Minikler;
 *    her yaş içinde A > B > C küme hiyerarşisi uygulanır. C kümesi maçlarının varsayılan tavanı düşüktür
 *    (yalnız güçlü sinyallerle yükselir).
 * 2. **Çekişme & sıralama etkisi:** Sıra farkı, galibiyet yüzdesi farkı, sezon ortalama sayı farkı (averaj),
 *    arşivdeki önceki karşılaşma skor farkı ve play-off/düşme hattı yakınlığı birlikte değerlendirilir.
 * 3. **Veri azlığında orta değere çekme:** Veri eksikse güven katsayısı (`guven`) düşer ve çekişme puanı
 *    nötr orta değere çekilir.
 * 4. **Dağılıma göre yüzdelik normalizasyonu:** Toplu hesaplamada (`hesaplaTumu`) ham puan tüm maçların
 *    dağılımındaki yüzdeliğe çevrilir; 5★ en üst ~%5–10 (en çok %10), 4★ sonraki ~%15 bandındadır.
 */
object MacYildizHesaplayici {

    enum class LigSeviyesi(val etiket: String, val siraAgirligi: Int) {
        ULUSAL_UST("Üst Lig / Şampiyona", 5),
        BUYUKLER("Büyükler", 4),
        GENCLER_U18("Gençler / U18", 3),
        YILDIZLAR_U16("Yıldızlar / U16", 2),
        KUCUKLER_U14("Küçükler / U14", 1),
        MINIKLER_U12("Minikler / U12", 0),
    }

    internal enum class Cinsiyet { ERKEK, KADIN, BELIRSIZ }

    internal data class LigProfili(
        val seviye: LigSeviyesi,
        val kume: String?, // "A", "B", "C", "D" veya null
        val cinsiyet: Cinsiyet,
        val yasKodu: String?, // "U14", "U18", "BUYUKLER" ...
        val tabanPuan: Double,
        val etiket: String,
        val bilinenLig: Boolean,
        val ulusalLig: Boolean,
        val kisaKumeEtiketi: String,
    ) {
        val cKumesiMi: Boolean get() = kume == "C" || kume == "D"
        val altYasMinikMi: Boolean get() = seviye == LigSeviyesi.MINIKLER_U12
    }

    private data class HamSkorSonucu(
        val mac: ArsivMaci,
        val profil: LigProfili,
        val puan: Double,
        val guven: Double,
        val gucluSinyalVar: Boolean,
        val cKumesiTavaniUygulandi: Boolean,
        val puanDurumuKullanildi: Boolean,
        val sonKarsilasmaKullanildi: Boolean,
        val gerekceler: List<String>,
    )

    private data class TakimAverajOzeti(
        val macSayisi: Int,
        val ortalamaFark: Double,
    )

    val ASAMA_ANAHTARLARI: List<String> = listOf(
        "DORTLU FINAL",
        "FINAL FOUR",
        "YARI FINAL",
        "YARIFINAL",
        "CEYREK FINAL",
        "CEYREKFINAL",
        "PLAY OFF",
        "PLAYOFF",
        "FINAL",
    )

    private val ULUSAL_LIG_PUANLARI: List<Pair<String, Double>> = listOf(
        "EUROLEAGUE" to 45.0,
        "EUROCUP" to 44.0,
        "BSL" to 44.0,
        "SAMPIYONA" to 42.0,
        "KBSL" to 41.0,
        "TBL" to 41.0,
        "TKBL" to 39.0,
        "TB2L" to 39.0,
        "TEKERLEKLI SANDALYE SUPER LIGI" to 39.0,
        "TSBSL" to 39.0,
        "BGL" to 37.0,
        "BKL" to 37.0,
        "EBBL" to 36.0,
        "KBBL" to 36.0,
        "DEP" to 37.0,
    )

    private val U_BOSLUK_REGEX = Regex("""\bU\s+(\d+)\b""")
    private val KUME_SONEK_REGEX = Regex("""\b([A-D])(?:\s+LIGI)?\s*$""")

    private const val CEKISME_ORTA_DEGER = 19.0
    private const val MAX_CEKISME_PUANI = 50.0
    private const val C_KUMESI_TAVAN_PUANI = 36.0
    private const val MINIK_TAVAN_PUANI = 36.0
    private const val BES_YILDIZ_PUAN_TABANI = 60.0
    private const val BES_YILDIZ_ORAN_SINIRI = 0.10
    private const val DORT_YILDIZ_PUAN_ESIGI = 64.0
    private const val YUKSEK_GUVEN_ESIGI = 0.65

    const val YAKIN_SIRA_FARKI_SINIRI = 2
    const val YAKIN_GALIBIYET_ORANI_FARKI_SINIRI = 0.15
    const val SON_MAC_YAKIN_SKOR_FARKI_SINIRI = 5

    /**
     * Tüm maçları dağılım (yüzdelik) bağlamında puanlar ve her maç için [MacYildizi] döndürür.
     *
     * @param maclar Yıldızı hesaplanacak maç kümesi.
     * @param puanGruplari Tüm TBF puan grupları.
     * @param arsiv Geçmiş karşılaşma (H2H) ve sezon averajı taraması için arşiv maçları.
     */
    @JvmOverloads
    fun hesaplaTumu(
        maclar: Collection<ArsivMaci>,
        puanGruplari: List<TbfPuanGrubu> = emptyList(),
        arsiv: Collection<ArsivMaci> = maclar,
    ): Map<String, MacYildizi> = hesaplaTumuDahili(
        maclar = maclar,
        puanHaritasi = null,
        duzGruplar = puanGruplari,
        arsiv = arsiv,
    )

    /**
     * Önbellekteki `faaliyetId -> List<TbfPuanGrubu>` haritasıyla toplu yıldız hesaplar.
     */
    fun hesaplaTumu(
        maclar: Collection<ArsivMaci>,
        puanDurumlari: Map<Long, List<TbfPuanGrubu>>,
        arsiv: Collection<ArsivMaci> = maclar,
    ): Map<String, MacYildizi> = hesaplaTumuDahili(
        maclar = maclar,
        puanHaritasi = puanDurumlari,
        duzGruplar = puanDurumlari.values.flatten(),
        arsiv = arsiv,
    )

    /**
     * Tek bir maçın zorluk ve çekişme yıldızını (0–5) hesaplar.
     * [arsiv] en az 10 maç içeriyorsa dağılım yüzdeliği aynı havuz üzerinden hesaplanır;
     * daha küçük havuzlarda kalibre edilmiş mutlak ölçekle harmanlanır.
     */
    @JvmOverloads
    fun hesapla(
        mac: ArsivMaci,
        puanGruplari: List<TbfPuanGrubu> = emptyList(),
        arsiv: Collection<ArsivMaci> = emptyList(),
    ): MacYildizi {
        val havuz = if (arsiv.size >= 10) {
            if (arsiv.any { it.anahtar == mac.anahtar }) arsiv else arsiv + mac
        } else {
            listOf(mac)
        }
        return hesaplaTumuDahili(
            maclar = havuz,
            puanHaritasi = null,
            duzGruplar = puanGruplari,
            arsiv = arsiv,
        ).getValue(mac.anahtar)
    }

    /**
     * Önbellekteki `faaliyetId -> List<TbfPuanGrubu>` haritasıyla tek maç çağrısı.
     */
    fun hesapla(
        mac: ArsivMaci,
        puanDurumlari: Map<Long, List<TbfPuanGrubu>>,
        arsiv: Collection<ArsivMaci> = emptyList(),
    ): MacYildizi {
        val havuz = if (arsiv.size >= 10) {
            if (arsiv.any { it.anahtar == mac.anahtar }) arsiv else arsiv + mac
        } else {
            listOf(mac)
        }
        return hesaplaTumuDahili(
            maclar = havuz,
            puanHaritasi = puanDurumlari,
            duzGruplar = puanDurumlari.values.flatten(),
            arsiv = arsiv,
        ).getValue(mac.anahtar)
    }

    private fun hesaplaTumuDahili(
        maclar: Collection<ArsivMaci>,
        puanHaritasi: Map<Long, List<TbfPuanGrubu>>?,
        duzGruplar: List<TbfPuanGrubu>,
        arsiv: Collection<ArsivMaci>,
    ): Map<String, MacYildizi> {
        if (maclar.isEmpty()) return emptyMap()

        val takimAnahtarOnbellegi = HashMap<String, Pair<String, String>>()
        fun anahtarAl(ad: String): Pair<String, String> =
            takimAnahtarOnbellegi.getOrPut(ad) { Normalizasyon.takimAnahtari(ad) }

        val grupAnahtarOnbellegi = HashMap<TbfPuanGrubu, String>()
        for (g in duzGruplar) {
            grupAnahtarOnbellegi[g] = LigCozucu.grupAnahtari(g.grup)
        }

        // Arşivdeki skorlu maçlardan H2H ve sezon averaj özetlerini bir kez çıkar
        val skorluArsiv = arsiv.filter { it.etkin && it.skor != null && !it.skor.hukmen }
        val takimMacGecmisi = HashMap<String, MutableList<ArsivMaci>>()
        for (m in skorluArsiv) {
            val kA = anahtarAl(m.teamA).first
            val kB = anahtarAl(m.teamB).first
            if (kA.isNotEmpty()) takimMacGecmisi.getOrPut(kA) { mutableListOf() }.add(m)
            if (kB.isNotEmpty() && kB != kA) takimMacGecmisi.getOrPut(kB) { mutableListOf() }.add(m)
        }

        val grupSatirOnbellegi = HashMap<Pair<TbfPuanGrubu, String>, TbfPuanSatiri?>()
        fun satirBul(grup: TbfPuanGrubu, takimAdi: String): TbfPuanSatiri? =
            grupSatirOnbellegi.getOrPut(grup to takimAdi) { LigCozucu.takimSatiri(grup, takimAdi) }

        val benzersizMaclar = maclar.distinctBy { it.anahtar }
        val hamSonuclar = benzersizMaclar.map { mac ->
            val hedefGruplar = if (puanHaritasi != null) {
                mac.tbfFaaliyetId?.let { puanHaritasi[it] }?.takeIf { it.isNotEmpty() } ?: duzGruplar
            } else {
                duzGruplar
            }
            hamPuanHesapla(
                mac = mac,
                puanGruplari = hedefGruplar,
                grupAnahtarlari = grupAnahtarOnbellegi,
                satirBul = ::satirBul,
                takimMacGecmisi = takimMacGecmisi,
                anahtarAl = ::anahtarAl,
            )
        }

        val toplam = hamSonuclar.size
        val tumPuanlar = hamSonuclar.map { it.puan }

        // Her maç için dağılım yüzdeliğini hesapla (küçük örneklerde kalibre edilmiş mutlak ölçekle harmanla)
        val grupAgirligi = ((toplam - 1) / 14.0).coerceIn(0.0, 1.0)
        val yuzdelikler = hamSonuclar.map { ham ->
            val mutlak = mutlakYuzdelik(ham.puan)
            if (toplam <= 1) {
                mutlak
            } else {
                val kucuk = tumPuanlar.count { it < ham.puan }
                val esit = tumPuanlar.count { it == ham.puan }
                val grupYuzdelik = (100.0 * (kucuk + 0.5 * esit) / toplam).coerceIn(0.0, 100.0)
                grupAgirligi * grupYuzdelik + (1.0 - grupAgirligi) * mutlak
            }
        }

        // İlk yıldız ataması
        val yildizlar = hamSonuclar.indices.map { i ->
            val ham = hamSonuclar[i]
            val yuzdelik = yuzdelikler[i]
            ilkYildizBelirle(ham, yuzdelik)
        }.toIntArray()

        // 5★ oranı büyük havuzlarda en fazla %10 (ör. 100 maçta en fazla 10 maç) ile sınırlanır
        if (toplam >= 10) {
            val izinliBesYildiz = floor(toplam * BES_YILDIZ_ORAN_SINIRI).toInt().coerceAtLeast(1)
            val besYildizIndeksleri = yildizlar.indices
                .filter { yildizlar[it] == MacYildizi.MAX_YILDIZ }
                .sortedWith(
                    compareByDescending<Int> { hamSonuclar[it].puan }
                        .thenByDescending { yuzdelikler[it] }
                        .thenByDescending { hamSonuclar[it].guven }
                        .thenBy { hamSonuclar[it].mac.anahtar },
                )
            if (besYildizIndeksleri.size > izinliBesYildiz) {
                for (dusurulecek in besYildizIndeksleri.drop(izinliBesYildiz)) {
                    yildizlar[dusurulecek] = 4
                }
            }
        }

        val cikti = LinkedHashMap<String, MacYildizi>(toplam)
        for (i in hamSonuclar.indices) {
            val ham = hamSonuclar[i]
            cikti[ham.mac.anahtar] = MacYildizi(
                yildiz = yildizlar[i].coerceIn(MacYildizi.MIN_YILDIZ, MacYildizi.MAX_YILDIZ),
                puan = ((ham.puan * 10.0).roundToInt() / 10.0),
                yuzdelik = ((yuzdelikler[i] * 10.0).roundToInt() / 10.0),
                guven = ((ham.guven * 100.0).roundToInt() / 100.0),
                gerekceler = ham.gerekceler,
                puanDurumuKullanildi = ham.puanDurumuKullanildi,
                sonKarsilasmaKullanildi = ham.sonKarsilasmaKullanildi,
            )
        }
        return cikti
    }

    private fun ilkYildizBelirle(ham: HamSkorSonucu, yuzdelik: Double): Int {
        var yildiz = when {
            yuzdelik >= 92.0 && ham.puan >= BES_YILDIZ_PUAN_TABANI &&
                !ham.profil.cKumesiMi && !ham.profil.altYasMinikMi -> 5
            yuzdelik >= 77.0 && ham.puan >= 50.0 -> 4
            yuzdelik >= 52.0 -> 3
            yuzdelik >= 27.0 -> 2
            yuzdelik >= 9.0 -> 1
            else -> 0
        }

        // Üst lig yüksek puanlı zirve/final maçları küçük havuzda da en az 4★ alır
        if (!ham.profil.cKumesiMi && !ham.profil.altYasMinikMi && ham.puan >= DORT_YILDIZ_PUAN_ESIGI) {
            yildiz = maxOf(yildiz, 4)
        }

        // C kümesi varsayılan tavanı: çok güçlü sinyal yoksa en fazla 2★
        if (ham.profil.cKumesiMi) {
            yildiz = if (ham.gucluSinyalVar) {
                minOf(yildiz, 4)
            } else {
                minOf(yildiz, 2)
            }
        }

        // U12/Minikler tavanı
        if (ham.profil.altYasMinikMi && !ham.gucluSinyalVar) {
            yildiz = minOf(yildiz, 2)
        }

        return yildiz.coerceIn(MacYildizi.MIN_YILDIZ, MacYildizi.MAX_YILDIZ)
    }

    private fun mutlakYuzdelik(puan: Double): Double {
        val noktalar = listOf(
            0.0 to 1.0,
            15.0 to 6.0,
            26.0 to 20.0,
            36.0 to 44.0,
            48.0 to 68.0,
            60.0 to 82.0,
            72.0 to 93.0,
            85.0 to 98.0,
            100.0 to 99.9,
        )
        val p = puan.coerceIn(0.0, 100.0)
        for (i in 0 until noktalar.lastIndex) {
            val (x0, y0) = noktalar[i]
            val (x1, y1) = noktalar[i + 1]
            if (p <= x1) {
                val t = if (x1 > x0) (p - x0) / (x1 - x0) else 0.0
                return y0 + t * (y1 - y0)
            }
        }
        return 99.9
    }

    private fun hamPuanHesapla(
        mac: ArsivMaci,
        puanGruplari: List<TbfPuanGrubu>,
        grupAnahtarlari: Map<TbfPuanGrubu, String>,
        satirBul: (TbfPuanGrubu, String) -> TbfPuanSatiri?,
        takimMacGecmisi: Map<String, List<ArsivMaci>>,
        anahtarAl: (String) -> Pair<String, String>,
    ): HamSkorSonucu {
        val gerekceler = mutableListOf<String>()
        val profil = ligProfiliCoz(mac.matchType, mac.league)
        gerekceler += profil.kisaKumeEtiketi

        var cekismeHam = 0.0
        var puanDurumuGuveni = 0.0
        var averajGuveni = 0.0
        var h2hGuveni = 0.0

        var cKumesiIcinGucluPuanDurumu = false
        var cKumesiIcinGucluH2H = false

        // 1. TBF puan durumu: sıra farkı, üst sıra gücü, galibiyet yüzdesi, sezon averajı, hat etkisi
        val eslesenPuan = puanDurumuEslestirDahili(mac, puanGruplari, grupAnahtarlari, satirBul)
        val puanDurumuKullanildi = eslesenPuan != null
        var puanDurumundanAverajGeldi = false

        if (eslesenPuan != null) {
            val (grup, evSatiri, depSatiri) = eslesenPuan
            val takimSayisi = grup.standings.size.coerceAtLeast(2)
            val evSira = if (evSatiri.sira > 0) evSatiri.sira else (grup.standings.indexOf(evSatiri) + 1)
            val depSira = if (depSatiri.sira > 0) depSatiri.sira else (grup.standings.indexOf(depSatiri) + 1)
            val minOynanan = minOf(
                if (evSatiri.o > 0) evSatiri.o else (evSatiri.g + evSatiri.m),
                if (depSatiri.o > 0) depSatiri.o else (depSatiri.g + depSatiri.m),
            )
            // İlk hafta (o=1) tabloları gürültülü olduğu için tam olgunluk 4 maçta başlar
            val olgunluk = (minOynanan / 4.0).coerceIn(0.25, 1.0)
            puanDurumuGuveni = 0.20 + 0.30 * olgunluk

            // 1a. Sıra farkı (0..12)
            val siraFarki = abs(evSira - depSira)
            val siraYakinlik = (1.0 - (siraFarki - 1).coerceAtLeast(0).toDouble() / (takimSayisi - 1)).coerceIn(0.0, 1.0)
            cekismeHam += 12.0 * siraYakinlik * olgunluk

            // 1b. Takım gücü / üst sıra (0..12)
            val ortalamaSira = (evSira + depSira) / 2.0
            val zirveYakinlik = (1.0 - (ortalamaSira - 1.0) / (takimSayisi - 1)).coerceIn(0.0, 1.0)
            val ikisiUstCeyrek = ustCeyrekteMi(evSira, takimSayisi) && ustCeyrekteMi(depSira, takimSayisi)
            val ikisiUstYari = ustYaridaMi(evSira, takimSayisi) && ustYaridaMi(depSira, takimSayisi)
            val bolgeBonusu = when {
                ikisiUstCeyrek -> 2.0
                ikisiUstYari -> 1.0
                else -> 0.0
            }
            cekismeHam += (10.0 * zirveYakinlik + bolgeBonusu) * olgunluk

            when {
                evSira <= 2 && depSira <= 2 -> gerekceler += "İlk 2 takım (#$evSira vs #$depSira)"
                ikisiUstCeyrek -> gerekceler += "Üst çeyrek (#$evSira vs #$depSira)"
                siraFarki <= YAKIN_SIRA_FARKI_SINIRI -> gerekceler += "Sıra farkı $siraFarki (#$evSira vs #$depSira)"
                else -> gerekceler += "Sıra #$evSira vs #$depSira"
            }

            // 1c. Galibiyet yüzdesi farkı (0..8)
            val evOran = galibiyetOrani(evSatiri)
            val depOran = galibiyetOrani(depSatiri)
            if (evOran != null && depOran != null) {
                val oranFarki = abs(evOran - depOran)
                val oranYakinlik = (1.0 - oranFarki).coerceIn(0.0, 1.0)
                cekismeHam += 8.0 * oranYakinlik * olgunluk
                if (oranFarki <= YAKIN_GALIBIYET_ORANI_FARKI_SINIRI && minOynanan >= 2) {
                    gerekceler += "Galibiyet oranı denk (%${(evOran * 100).roundToInt()} - %${(depOran * 100).roundToInt()})"
                }
            }

            // 1d. Sezon ortalama sayı farkları (0..8)
            val evOyn = if (evSatiri.o > 0) evSatiri.o else (evSatiri.g + evSatiri.m)
            val depOyn = if (depSatiri.o > 0) depSatiri.o else (depSatiri.g + depSatiri.m)
            if (evOyn > 0 && depOyn > 0 && (evSatiri.a > 0 || evSatiri.y > 0) && (depSatiri.a > 0 || depSatiri.y > 0)) {
                val evOrtFark = (evSatiri.a - evSatiri.y).toDouble() / evOyn
                val depOrtFark = (depSatiri.a - depSatiri.y).toDouble() / depOyn
                val averajFarki = abs(evOrtFark - depOrtFark)
                val averajDenklik = (1.0 - averajFarki / 25.0).coerceIn(0.0, 1.0)
                cekismeHam += 8.0 * averajDenklik * olgunluk
                puanDurumundanAverajGeldi = true
                averajGuveni = 0.15
                if (averajFarki <= 6.0 && minOynanan >= 2) {
                    gerekceler += "Sezon averajları yakın"
                }
            }

            // 1e. Play-off / düşme hattına etkisi (0..6)
            if (takimSayisi >= 4 && minOynanan >= 2) {
                val playoffSiniri = maxOf(2, takimSayisi / 3)
                val dusmeSiniri = takimSayisi - 2
                val puanFarki = abs(evSatiri.puan - depSatiri.puan)
                if (evSira <= playoffSiniri + 1 && depSira <= playoffSiniri + 1 &&
                    (evSira <= playoffSiniri || depSira <= playoffSiniri) && puanFarki <= 2
                ) {
                    cekismeHam += 6.0 * olgunluk
                    gerekceler += "Zirve / play-off hattı etkisi"
                } else if (takimSayisi >= 6 && evSira >= dusmeSiniri && depSira >= dusmeSiniri && puanFarki <= 2) {
                    cekismeHam += 3.5 * olgunluk
                    gerekceler += "Düşme hattı mücadelesi"
                }
            }

            if (minOynanan >= 3 && ikisiUstCeyrek && siraFarki <= 1) {
                cKumesiIcinGucluPuanDurumu = true
            }
        }

        // 1f. Puan durumundan averaj gelmediyse arşiv maçlarından sezon ortalama sayı farkını kontrol et
        if (!puanDurumundanAverajGeldi) {
            val evOzeti = takimArsivAveraji(mac.teamA, mac, takimMacGecmisi, anahtarAl)
            val depOzeti = takimArsivAveraji(mac.teamB, mac, takimMacGecmisi, anahtarAl)
            if (evOzeti != null && depOzeti != null) {
                val averajFarki = abs(evOzeti.ortalamaFark - depOzeti.ortalamaFark)
                val averajDenklik = (1.0 - averajFarki / 25.0).coerceIn(0.0, 1.0)
                cekismeHam += 6.0 * averajDenklik
                averajGuveni = 0.15
                if (averajFarki <= 6.0) {
                    gerekceler += "Sezon sayı farkları denk"
                }
            }
        }

        // 2. Arşivdeki önceki karşılaşma skor farkı (0..10)
        val sonMac = sonKarsilasmaBulDahili(mac, takimMacGecmisi, anahtarAl)
        val sonKarsilasmaKullanildi = sonMac?.skor != null
        if (sonMac?.skor != null) {
            val skor = sonMac.skor
            val fark = abs(skor.ev - skor.deplasman)
            h2hGuveni = 0.15
            val h2hPuan = when {
                fark <= 3 -> 10.0
                fark <= 5 -> 8.5
                fark <= 10 -> 6.0
                fark <= 15 -> 3.0
                else -> 0.0
            }
            cekismeHam += h2hPuan
            if (fark <= 10) {
                gerekceler += "Son maç $fark sayı fark (${skor.ev}-${skor.deplasman})"
            }
            if (fark <= 5) {
                cKumesiIcinGucluH2H = true
            }
        }

        // 3. Aşama (Play-off / Final / Yarı Final) — bilinen yapısal sinyal
        val asamaEtiketi = asamaTespitEt(mac)
        val asamaPuani = when (asamaEtiketi) {
            null -> 0.0
            "FINAL", "DORTLU FINAL", "FINAL FOUR" -> 12.0
            else -> 9.0
        }
        if (asamaEtiketi != null) {
            gerekceler += asamaGuzelEtiketi(asamaEtiketi)
        }

        // 4. Güven katsayısı ve veri azlığında orta değere çekme
        val bilinenLigGuveni = if (profil.bilinenLig) 0.20 else 0.05
        val veriGuvenToplami = puanDurumuGuveni + averajGuveni + h2hGuveni
        val guven = (bilinenLigGuveni + veriGuvenToplami).coerceIn(0.05, 1.0)
        val veriOrani = (veriGuvenToplami / 0.80).coerceIn(0.0, 1.0)

        val sinirliCekismeHam = cekismeHam.coerceIn(0.0, MAX_CEKISME_PUANI)
        val cekismeDuzeltilmis = veriOrani * sinirliCekismeHam + (1.0 - veriOrani) * CEKISME_ORTA_DEGER

        if (!puanDurumuKullanildi && !sonKarsilasmaKullanildi) {
            gerekceler += "Veri az · düşük güven"
        }

        var hamToplam = (profil.tabanPuan + cekismeDuzeltilmis + asamaPuani).coerceIn(0.0, 100.0)

        // C kümesi için güçlü sinyal değerlendirmesi ve varsayılan tavan
        val gucluSinyalVar = asamaEtiketi != null ||
            (guven >= YUKSEK_GUVEN_ESIGI && cKumesiIcinGucluPuanDurumu && (cKumesiIcinGucluH2H || sinirliCekismeHam >= 36.0)) ||
            (cKumesiIcinGucluPuanDurumu && cKumesiIcinGucluH2H)

        var cKumesiTavaniUygulandi = false
        if (profil.cKumesiMi && !gucluSinyalVar && hamToplam > C_KUMESI_TAVAN_PUANI) {
            hamToplam = C_KUMESI_TAVAN_PUANI
            cKumesiTavaniUygulandi = true
        } else if (profil.altYasMinikMi && !gucluSinyalVar && hamToplam > MINIK_TAVAN_PUANI) {
            hamToplam = MINIK_TAVAN_PUANI
        }

        if (cKumesiTavaniUygulandi) {
            gerekceler += "C kümesi tavanı"
        }

        return HamSkorSonucu(
            mac = mac,
            profil = profil,
            puan = hamToplam,
            guven = guven,
            gucluSinyalVar = gucluSinyalVar,
            cKumesiTavaniUygulandi = cKumesiTavaniUygulandi,
            puanDurumuKullanildi = puanDurumuKullanildi,
            sonKarsilasmaKullanildi = sonKarsilasmaKullanildi,
            gerekceler = gerekceler.distinct(),
        )
    }

    /**
     * `matchType` ve `league` alanlarından lig seviyesi, küme (A/B/C), yaş ve cinsiyet profilini çıkarır.
     */
    internal fun ligProfiliCoz(matchType: String, league: String): LigProfili {
        val katLig = normallestirKatla(league)
        val katTur = normallestirKatla(matchType)
        val birlesik = listOf(katLig, katTur).filter { it.isNotEmpty() }.joinToString(" ")

        // 1. Ulusal / Avrupa / Şampiyona kontrolü (Ör. BSL, KBSL, TBL, TKBL, Eurocup, ŞAMPİYONA)
        if (katTur.split(' ').any { it.startsWith("SAMPIYONA") }) {
            return LigProfili(
                seviye = LigSeviyesi.ULUSAL_UST,
                kume = null,
                cinsiyet = cinsiyetBelirle(birlesik),
                yasKodu = "SAMPIYONA",
                tabanPuan = 42.0,
                etiket = "Türkiye Şampiyonası",
                bilinenLig = true,
                ulusalLig = true,
                kisaKumeEtiketi = "Türkiye Şampiyonası",
            )
        }

        for ((anahtar, taban) in ULUSAL_LIG_PUANLARI) {
            val eslesti = if (" " in anahtar) {
                birlesik.contains(anahtar)
            } else {
                birlesik.split(' ').any { it == anahtar || (anahtar == "DEP" && it.startsWith("DEP")) }
            }
            if (eslesti) {
                val gosterim = league.trim().ifBlank { matchType.trim() }.ifBlank { anahtar }
                return LigProfili(
                    seviye = LigSeviyesi.ULUSAL_UST,
                    kume = null,
                    cinsiyet = cinsiyetBelirle(birlesik),
                    yasKodu = anahtar,
                    tabanPuan = taban,
                    etiket = gosterim,
                    bilinenLig = true,
                    ulusalLig = true,
                    kisaKumeEtiketi = "$gosterim (üst lig)",
                )
            }
        }

        // 2. Yerel / Okul / AGL / ABL / AA ayrıştırması
        val ayrismis = LigAdi.ayristir(league)
        val cinsiyet = when {
            ayrismis.cinsiyet == "ERKEK" -> Cinsiyet.ERKEK
            ayrismis.cinsiyet == "KADIN" -> Cinsiyet.KADIN
            else -> cinsiyetBelirle(birlesik)
        }
        val kume = ayrismis.sev ?: KUME_SONEK_REGEX.find(katLig)?.groupValues?.get(1)
        val yasKodu = ayrismis.yas ?: yasKoduBelirle(katLig, katTur)
        val seviye = yasSeviyesiBelirle(yasKodu, katLig, katTur)

        // Özel turnuvalar: ABL / AA / AGL
        val ozelTur = when {
            birlesik.split(' ').any { it == "ABL" } -> "ABL"
            birlesik.split(' ').any { it == "AA" } -> "AA"
            birlesik.split(' ').any { it == "AGL" } -> "AGL"
            else -> null
        }

        if (seviye == null && ozelTur == null) {
            return LigProfili(
                seviye = LigSeviyesi.KUCUKLER_U14,
                kume = kume,
                cinsiyet = cinsiyet,
                yasKodu = null,
                tabanPuan = 16.0,
                etiket = "Bilinmeyen lig",
                bilinenLig = false,
                ulusalLig = false,
                kisaKumeEtiketi = "Lig seviyesi belirsiz",
            )
        }

        val etkinSeviye = seviye ?: LigSeviyesi.BUYUKLER
        val cinsiyetEtkisi = when (cinsiyet) {
            Cinsiyet.ERKEK -> 2.0
            Cinsiyet.KADIN -> 0.0
            Cinsiyet.BELIRSIZ -> 1.0
        }

        val taban = when {
            ozelTur == "ABL" -> 22.0 + cinsiyetEtkisi
            ozelTur == "AA" -> 17.0 + cinsiyetEtkisi
            etkinSeviye == LigSeviyesi.BUYUKLER -> when (kume) {
                "A", null -> 33.0 + cinsiyetEtkisi
                "B" -> 23.0 + cinsiyetEtkisi
                else -> 13.0 + cinsiyetEtkisi
            }
            etkinSeviye == LigSeviyesi.GENCLER_U18 -> when (kume) {
                "A", null -> 27.0 + cinsiyetEtkisi
                "B" -> 18.0 + cinsiyetEtkisi
                else -> 10.0 + cinsiyetEtkisi
            }
            etkinSeviye == LigSeviyesi.YILDIZLAR_U16 -> when (kume) {
                "A", null -> 21.0 + cinsiyetEtkisi
                "B" -> 14.0 + cinsiyetEtkisi
                else -> 7.0 + cinsiyetEtkisi
            }
            etkinSeviye == LigSeviyesi.KUCUKLER_U14 -> when (kume) {
                "A", null -> 16.0 + cinsiyetEtkisi
                "B" -> 10.0 + cinsiyetEtkisi
                else -> 4.0 + cinsiyetEtkisi
            }
            else -> { // MINIKLER_U12 / AGL
                val aglKat = when {
                    "ELIT" in katLig -> 2.0
                    "PREMIUM" in katLig -> 0.0
                    "SUPER" in katLig -> -1.0
                    else -> 0.0
                }
                val baz = when (yasKodu) {
                    "U12" -> 9.0
                    "U11" -> 6.5
                    else -> 5.0
                }
                (baz + aglKat + cinsiyetEtkisi * 0.5).coerceAtLeast(3.0)
            }
        }

        val kisaEtiket = buildString {
            when (ozelTur) {
                "ABL" -> append("ABL özel lig")
                "AA" -> append("AA turnuvası")
                "AGL" -> append("${yasKodu ?: "AGL"} gelişim ligi")
                else -> {
                    val yasEtiket = when {
                        yasKodu == "U21" || yasKodu == "U20" || yasKodu == "UMIT" -> "Ümitler"
                        yasKodu == "BUYUKLER" -> "Büyükler"
                        yasKodu != null -> yasKodu
                        else -> etkinSeviye.etiket
                    }
                    append(yasEtiket)
                    if (cinsiyet == Cinsiyet.KADIN) append(" Kadın/Kız")
                    if (kume != null) append(" $kume kümesi")
                }
            }
        }

        return LigProfili(
            seviye = etkinSeviye,
            kume = kume,
            cinsiyet = cinsiyet,
            yasKodu = yasKodu,
            tabanPuan = taban,
            etiket = "${etkinSeviye.etiket}${kume?.let { " $it" } ?: ""}",
            bilinenLig = true,
            ulusalLig = false,
            kisaKumeEtiketi = kisaEtiket,
        )
    }

    /** Eski/harici testler için kısa yardımcı: maçın lig seviyesini döndürür. */
    fun ligSeviyesiBelirle(matchType: String, league: String): LigSeviyesi =
        ligProfiliCoz(matchType, league).seviye

    private fun cinsiyetBelirle(katlanmis: String): Cinsiyet = when {
        "ERKEK" in katlanmis -> Cinsiyet.ERKEK
        "KADIN" in katlanmis || "KIZ" in katlanmis -> Cinsiyet.KADIN
        else -> Cinsiyet.BELIRSIZ
    }

    private fun yasKoduBelirle(katLig: String, katTur: String): String? {
        val birlesik = "$katLig $katTur"
        val uBul = Regex("""\bU(\d+)\b""").find(birlesik)
        if (uBul != null) return "U${uBul.groupValues[1]}"
        return when {
            "BUYUK" in birlesik || "UNILIG" in birlesik || "UNIVERSITE" in birlesik -> "BUYUKLER"
            "UMIT" in birlesik -> "UMIT"
            "GENC" in birlesik -> "U18"
            "YILDIZ" in birlesik -> "U16"
            "KUCUK" in birlesik -> "U14"
            "MINIK" in birlesik -> "U12"
            else -> null
        }
    }

    private fun yasSeviyesiBelirle(yasKodu: String?, katLig: String, katTur: String): LigSeviyesi? {
        val uSayi = yasKodu?.removePrefix("U")?.toIntOrNull()
        if (uSayi != null) {
            return when {
                uSayi >= 20 -> LigSeviyesi.BUYUKLER
                uSayi >= 17 -> LigSeviyesi.GENCLER_U18
                uSayi >= 15 -> LigSeviyesi.YILDIZLAR_U16
                uSayi >= 13 -> LigSeviyesi.KUCUKLER_U14
                else -> LigSeviyesi.MINIKLER_U12
            }
        }
        return when (yasKodu) {
            "BUYUKLER", "UMIT" -> LigSeviyesi.BUYUKLER
            else -> {
                val birlesik = "$katLig $katTur"
                when {
                    "GENC" in birlesik -> LigSeviyesi.GENCLER_U18
                    "YILDIZ" in birlesik -> LigSeviyesi.YILDIZLAR_U16
                    "KUCUK" in birlesik -> LigSeviyesi.KUCUKLER_U14
                    "MINIK" in birlesik || "AGL" in birlesik -> LigSeviyesi.MINIKLER_U12
                    else -> null
                }
            }
        }
    }

    private fun normallestirKatla(metin: String): String =
        AdKarsilastirma.katla(metin).replace(U_BOSLUK_REGEX, "U$1")

    /**
     * Üst çeyrek: `sira <= max(1, floor(n / 4))`. `n < 4` için yalnız 1. sıra üst çeyrek sayılır.
     */
    internal fun ustCeyrekteMi(sira: Int, takimSayisi: Int): Boolean {
        if (sira <= 0 || takimSayisi < 2) return false
        val sinir = maxOf(1, takimSayisi / 4)
        return sira <= sinir
    }

    /**
     * Üst yarı: `sira <= max(1, floor(n / 2))`.
     */
    internal fun ustYaridaMi(sira: Int, takimSayisi: Int): Boolean {
        if (sira <= 0 || takimSayisi < 2) return false
        val sinir = maxOf(1, takimSayisi / 2)
        return sira <= sinir
    }

    private fun galibiyetOrani(satir: TbfPuanSatiri): Double? {
        val oynanan = if (satir.o > 0) satir.o else (satir.g + satir.m)
        if (oynanan <= 0) return null
        return satir.g.toDouble() / oynanan.toDouble()
    }

    private fun puanDurumuEslestirDahili(
        mac: ArsivMaci,
        puanGruplari: List<TbfPuanGrubu>,
        grupAnahtarlari: Map<TbfPuanGrubu, String>,
        satirBul: (TbfPuanGrubu, String) -> TbfPuanSatiri?,
    ): Triple<TbfPuanGrubu, TbfPuanSatiri, TbfPuanSatiri>? {
        if (puanGruplari.isEmpty() || mac.teamA.isBlank() || mac.teamB.isBlank()) return null
        val temizGrup = GrupAdi.normalle(mac.grup, mac.league)

        val dogrudanGrup = if (mac.league.isNotBlank()) {
            LigCozucu.puanGrubu(puanGruplari, mac.league, temizGrup)
                ?: LigCozucu.puanGrubu(puanGruplari, mac.league, mac.grup)
        } else null

        if (dogrudanGrup != null) {
            val ev = satirBul(dogrudanGrup, mac.teamA)
            val dep = satirBul(dogrudanGrup, mac.teamB)
            if (ev != null && dep != null && ev.takimAdi != dep.takimAdi) {
                return Triple(dogrudanGrup, ev, dep)
            }
        }

        val macLigAnahtari = LigCozucu.grupAnahtari(mac.league)
        for (adayGrup in puanGruplari) {
            val adayAnahtar = grupAnahtarlari[adayGrup] ?: LigCozucu.grupAnahtari(adayGrup.grup)
            val grupKisaMi = adayAnahtar.isEmpty() || adayAnahtar.split(' ').size <= 1
            val ligUyumluMu = macLigAnahtari.isEmpty() || grupKisaMi ||
                adayAnahtar.startsWith(macLigAnahtari) || macLigAnahtari.startsWith(adayAnahtar)
            if (!ligUyumluMu) continue

            val ev = satirBul(adayGrup, mac.teamA)
            val dep = satirBul(adayGrup, mac.teamB)
            if (ev != null && dep != null && ev.takimAdi != dep.takimAdi) {
                return Triple(adayGrup, ev, dep)
            }
        }
        return null
    }

    private fun takimArsivAveraji(
        takimAdi: String,
        hedefMac: ArsivMaci,
        takimMacGecmisi: Map<String, List<ArsivMaci>>,
        anahtarAl: (String) -> Pair<String, String>,
    ): TakimAverajOzeti? {
        if (takimAdi.isBlank()) return null
        val (kAd, _) = anahtarAl(takimAdi)
        val adaylar = takimMacGecmisi[kAd].orEmpty()
        if (adaylar.size < 2) return null

        val hedefYas = if (hedefMac.league.isNotBlank()) LigAdi.ayristir(hedefMac.league).yas else null
        var macSayisi = 0
        var toplamFark = 0

        for (gecmis in adaylar) {
            val skor = gecmis.skor ?: continue
            if (gecmis.anahtar == hedefMac.anahtar) continue
            if (hedefMac.date.isNotBlank() && gecmis.date > hedefMac.date) continue
            val gecmisYas = if (gecmis.league.isNotBlank()) LigAdi.ayristir(gecmis.league).yas else null
            if (hedefYas != null && gecmisYas != null && hedefYas != gecmisYas) continue

            val evMi = ayniTakimMi(takimAdi, gecmis.teamA)
            val depMi = if (!evMi) ayniTakimMi(takimAdi, gecmis.teamB) else false
            if (!evMi && !depMi) continue

            toplamFark += if (evMi) (skor.ev - skor.deplasman) else (skor.deplasman - skor.ev)
            macSayisi++
        }
        if (macSayisi < 2) return null
        return TakimAverajOzeti(macSayisi = macSayisi, ortalamaFark = toplamFark.toDouble() / macSayisi)
    }

    /**
     * Arşivde iki takım arasında oynanmış (skorlu ve hükmen olmayan) en son karşılaşmayı bulur.
     */
    internal fun sonKarsilasmaBul(mac: ArsivMaci, arsiv: Collection<ArsivMaci>): ArsivMaci? {
        if (arsiv.isEmpty() || mac.teamA.isBlank() || mac.teamB.isBlank()) return null
        val gecmis = arsiv.filter { it.etkin && it.skor != null && !it.skor.hukmen }
        val harita = HashMap<String, MutableList<ArsivMaci>>()
        for (m in gecmis) {
            val kA = Normalizasyon.takimAnahtari(m.teamA).first
            if (kA.isNotEmpty()) harita.getOrPut(kA) { mutableListOf() }.add(m)
        }
        return sonKarsilasmaBulDahili(mac, harita) { Normalizasyon.takimAnahtari(it) }
    }

    private fun sonKarsilasmaBulDahili(
        mac: ArsivMaci,
        takimMacGecmisi: Map<String, List<ArsivMaci>>,
        anahtarAl: (String) -> Pair<String, String>,
    ): ArsivMaci? {
        if (takimMacGecmisi.isEmpty() || mac.teamA.isBlank() || mac.teamB.isBlank()) return null
        val kA = anahtarAl(mac.teamA).first
        val kB = anahtarAl(mac.teamB).first
        val havuz = (takimMacGecmisi[kA].orEmpty() + takimMacGecmisi[kB].orEmpty()).distinctBy { it.anahtar }
        if (havuz.isEmpty()) return null

        val macYas = if (mac.league.isNotBlank()) LigAdi.ayristir(mac.league).yas else null
        val adaylar = havuz.filter { gecmis ->
            if (!gecmis.etkin) return@filter false
            val skor = gecmis.skor ?: return@filter false
            if (skor.hukmen) return@filter false
            if (gecmis === mac || (gecmis.anahtar == mac.anahtar && mac.skor != null)) return@filter false

            val gecmisYas = if (gecmis.league.isNotBlank()) LigAdi.ayristir(gecmis.league).yas else null
            if (macYas != null && gecmisYas != null && macYas != gecmisYas) return@filter false

            val duzEslesme = ayniTakimMi(mac.teamA, gecmis.teamA) && ayniTakimMi(mac.teamB, gecmis.teamB)
            val tersEslesme = ayniTakimMi(mac.teamA, gecmis.teamB) && ayniTakimMi(mac.teamB, gecmis.teamA)
            duzEslesme || tersEslesme
        }

        if (adaylar.isEmpty()) return null
        val oncekiler = if (mac.date.isNotBlank()) {
            adaylar.filter { it.date <= mac.date }.ifEmpty { adaylar }
        } else {
            adaylar
        }
        return oncekiler.maxByOrNull { "${it.date} ${it.time}" }
    }

    private fun ayniTakimMi(ad1: String, ad2: String): Boolean {
        if (ad1.isBlank() || ad2.isBlank()) return false
        if (AdKarsilastirma.tamEsit(ad1, ad2)) return true
        return Normalizasyon.takimBenzerligi(ad1, ad2) >= 0.70
    }

    /**
     * Lig, grup veya hafta adında play-off / final / yarı final / çeyrek final aşaması varsa
     * eşleşen aşama etiketini döndürür. ("ÖN ELEME" hariç tutulur.)
     */
    internal fun asamaTespitEt(mac: ArsivMaci): String? {
        val birlesik = listOfNotNull(mac.league, mac.grup, mac.week, mac.matchType)
            .joinToString(" ") { AdKarsilastirma.katla(it) }
            .replace("ON ELEME", " ")
        if (birlesik.isBlank()) return null

        val kelimeler = birlesik.split(' ').filter { it.isNotEmpty() }
        for (anahtar in ASAMA_ANAHTARLARI) {
            val bulundu = if (" " in anahtar) {
                birlesik.contains(anahtar)
            } else {
                kelimeler.any { it == anahtar || it.startsWith(anahtar) }
            }
            if (bulundu) return anahtar
        }
        return null
    }

    private fun asamaGuzelEtiketi(anahtar: String): String = when (anahtar) {
        "DORTLU FINAL", "FINAL FOUR" -> "Dörtlü Final"
        "YARI FINAL", "YARIFINAL" -> "Yarı Final"
        "CEYREK FINAL", "CEYREKFINAL" -> "Çeyrek Final"
        "PLAY OFF", "PLAYOFF" -> "Play-Off"
        "FINAL" -> "Final"
        else -> anahtar
    }
}
