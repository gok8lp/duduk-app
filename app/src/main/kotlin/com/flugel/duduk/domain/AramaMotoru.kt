package com.flugel.duduk.domain

import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Kulup
import com.flugel.duduk.data.model.LigDurumu
import com.flugel.duduk.data.model.LigKaydi
import com.flugel.duduk.data.model.Salon
import com.flugel.duduk.data.model.SezonTakimi
import com.flugel.duduk.data.model.TbfFaaliyet
import com.flugel.duduk.data.model.TbfPuanGrubu
import com.flugel.duduk.data.repo.SalonBulucu

/**
 * Arama sonuçlarının varlık türü.
 * HLTV `Search` ekranındaki `Team · Player · Event · Match` karşılığıdır.
 */
enum class AramaSonucTuru(val etiket: String, val cogulEtiket: String) {
    TAKIM("Takım", "Takımlar"),
    HAKEM("Hakem", "Hakemler"),
    SALON("Salon", "Salonlar"),
    LIG("Lig", "Ligler"),
    MAC("Maç", "Maçlar"),
}

/**
 * Arama ekranındaki üst sekmeler (HLTV `All · Player · Team · Event` → Düdük `Tümü · Takım · Hakem · Salon · Lig · Maç`).
 */
enum class AramaSekmesi(val etiket: String, val tur: AramaSonucTuru?) {
    TUMU("Tümü", null),
    TAKIM("Takım", AramaSonucTuru.TAKIM),
    HAKEM("Hakem", AramaSonucTuru.HAKEM),
    SALON("Salon", AramaSonucTuru.SALON),
    LIG("Lig", AramaSonucTuru.LIG),
    MAC("Maç", AramaSonucTuru.MAC),
}

/**
 * Tekil arama sonucu.
 *
 * @property tur Sonucun ait olduğu kategori ([AramaSonucTuru]).
 * @property baslik Ekranda gösterilecek ana başlık (ör. takım adı, hakem adı, maç eşleşmesi).
 * @property altBaslik Yardımcı özet bilgisi (lig, sıra, maç sayısı, tarih/salon).
 * @property anahtar Yönlendirme için benzersiz kimlik (`ArsivMaci.anahtar`, takım/hakem/salon adı veya `tbf:<id>`).
 * @property puan Eşleşme kalitesi puanı (yüksek olan üstte sıralanır).
 */
data class AramaSonucu(
    val tur: AramaSonucTuru,
    val baslik: String,
    val altBaslik: String,
    val anahtar: String,
    val puan: Int = 0,
)

/**
 * Arama motoruna beslenen tüm gerçek veri kaynaklarının anlık görünümü.
 */
data class AramaVerisi(
    val maclar: Collection<ArsivMaci> = emptyList(),
    val puanDurumlari: Map<Long, List<TbfPuanGrubu>> = emptyMap(),
    val hakemler: List<HakemOzeti> = emptyList(),
    val salonlar: List<Salon> = emptyList(),
    val faaliyetler: List<TbfFaaliyet> = emptyList(),
    val dinamikLigler: Collection<LigKaydi> = emptyList(),
    val sezonTakimlari: List<SezonTakimi> = emptyList(),
    val kulupler: List<Kulup> = emptyList(),
)

/**
 * Tek sorgu ile takım, hakem, salon, lig ve maçlar üzerinde Türkçe karakter katlamalı
 * arama ve puanlama yapan saf domain motoru.
 *
 * Eşleşme puanlaması:
 * 1. Tam eşleşme (`1000`)
 * 2. Önek eşleşmesi (`760..850`)
 * 3. Kelime tam eşleşmesi (`700`) / kelime öneki (`560..620`)
 * 4. Çoklu kelime başlık eşleşmesi (`480..530`)
 * 5. Başlıkta içerir (`400`)
 * 6. Alt bilgi / yardımcı alanlarda eşleşme (`180..300`)
 */
object AramaMotoru {
    const val VARSAYILAN_TUR_BASINA_SINIR = 10
    const val MAKS_SON_ARAMA = 10

    private val U_BOSLUK_REGEX = Regex("""\bU\s+(\d+)\b""")
    private val U_BIRLESIK_REGEX = Regex("""\bU(\d+)\b""")

    private data class IndeksliOge(
        val sonuc: AramaSonucu,
        val birincilAlanlar: List<String>,
        val ikincilAlanlar: List<String>,
        val oncelik: Int = 0,
    )

    /**
     * Verilen [sorgu] ile [veri] içindeki tüm varlıkları arar.
     *
     * @param sekme [AramaSekmesi.TUMU] ise tüm kategorilerden tür başına [turBasinaSinir] kadar sonuç döner;
     *   belirli bir sekme seçilmişse yalnız o tür filtrelenir.
     * @param turBasinaSinir Tür başına en fazla döndürülecek sonuç sayısı.
     */
    fun ara(
        sorgu: String,
        veri: AramaVerisi,
        sekme: AramaSekmesi = AramaSekmesi.TUMU,
        turBasinaSinir: Int = VARSAYILAN_TUR_BASINA_SINIR,
    ): List<AramaSonucu> {
        val sorguKatli = AdKarsilastirma.katla(sorgu)
        if (sorguKatli.isEmpty() || turBasinaSinir <= 0) return emptyList()

        val hedefTurler = sekme.tur?.let { listOf(it) } ?: AramaSonucTuru.entries
        val sorguKelimeleri = sorguKatli.split(' ').filter { it.isNotEmpty() }
        val cikti = mutableListOf<AramaSonucu>()

        for (tur in hedefTurler) {
            val adaylar = ogeleriOlustur(tur, veri)
            val eslesenler = adaylar.mapNotNull { oge ->
                val puan = ogePuanla(sorguKatli, sorguKelimeleri, oge.birincilAlanlar, oge.ikincilAlanlar)
                if (puan > 0) oge to puan else null
            }.sortedWith(
                compareByDescending<Pair<IndeksliOge, Int>> { it.second }
                    .thenByDescending { it.first.oncelik }
                    .thenBy { it.first.sonuc.baslik },
            ).take(turBasinaSinir)
                .map { (oge, puan) -> oge.sonuc.copy(puan = puan) }

            cikti += eslesenler
        }

        return cikti
    }

    /**
     * Bir metnin [sorgu] ile eşleşen karakter aralıklarını (orijinal metin indeksleriyle) döndürür.
     * Türkçe karakter katlamalıdır (`"çankaya"` sorgusu `"Çankaya"` metninde `0..6` döner).
     */
    fun eslesenAraliklar(metin: String, sorgu: String): List<IntRange> {
        if (metin.isEmpty() || sorgu.isBlank()) return emptyList()
        val sorguKatli = AdKarsilastirma.katla(sorgu)
        if (sorguKatli.isEmpty()) return emptyList()

        val (katliMetin, indeksHaritasi) = katlaVeIndeksle(metin)
        if (katliMetin.isEmpty()) return emptyList()

        val araliklar = mutableListOf<IntRange>()
        // 1. Tam katlı sorguyu doğrudan metinde ara
        tumAltDiziAraliklari(katliMetin, sorguKatli, indeksHaritasi, araliklar)

        // 2. Doğrudan bulunamadıysa çoklu kelimeleri tek tek ara
        if (araliklar.isEmpty()) {
            val kelimeler = sorguKatli.split(' ').filter { it.isNotEmpty() }
            for (kelime in kelimeler) {
                tumAltDiziAraliklari(katliMetin, kelime, indeksHaritasi, araliklar)
            }
        }

        // 3. "U14" ↔ "U 14" gibi yaş kategorisi boşluk farklarını yakala
        if (araliklar.isEmpty()) {
            val yasEslesmeleri = U_BIRLESIK_REGEX.findAll(sorguKatli)
            for (eslesme in yasEslesmeleri) {
                val sayi = eslesme.groupValues[1]
                val uDeseni = Regex("""(?i)\bU\s*$sayi\b""")
                for (m in uDeseni.findAll(metin)) {
                    araliklar += m.range
                }
            }
        }

        return araliklariBirlestir(araliklar)
    }

    /**
     * Son aramalar listesine yeni bir sorgu ekler:
     * tekrarsızdır (Türkçe katlamaya göre aynı terim güncellenip başa taşınır),
     * en yeni baştadır ve en çok [sinir] (varsayılan 10) öğe tutulur.
     */
    fun sonAramaEkle(
        mevcut: List<String>,
        yeniSorgu: String,
        sinir: Int = MAKS_SON_ARAMA,
    ): List<String> {
        val temiz = yeniSorgu.trim()
        if (temiz.isEmpty() || sinir <= 0) return mevcut.take(sinir.coerceAtLeast(0))
        val yeniKatli = AdKarsilastirma.katla(temiz)
        val kalanlar = mevcut.filter { oge ->
            val t = oge.trim()
            t.isNotEmpty() && AdKarsilastirma.katla(t) != yeniKatli
        }
        return (listOf(temiz) + kalanlar).take(sinir)
    }

    /** Son aramalar listesinden verilen [silinecek] öğeyi çıkarır. */
    fun sonAramaSil(mevcut: List<String>, silinecek: String): List<String> {
        val hedefKatli = AdKarsilastirma.katla(silinecek)
        return mevcut.filterNot { oge ->
            oge == silinecek || (hedefKatli.isNotEmpty() && AdKarsilastirma.katla(oge) == hedefKatli)
        }
    }

    /** Tüm son aramaları temizler. */
    fun sonAramalariTemizle(): List<String> = emptyList()

    // -----------------------------------------------------------------------------------------
    // Varlık indeksleme
    // -----------------------------------------------------------------------------------------

    private fun ogeleriOlustur(tur: AramaSonucTuru, veri: AramaVerisi): List<IndeksliOge> = when (tur) {
        AramaSonucTuru.TAKIM -> takimlariOlustur(veri)
        AramaSonucTuru.HAKEM -> hakemleriOlustur(veri)
        AramaSonucTuru.SALON -> salonlariOlustur(veri)
        AramaSonucTuru.LIG -> ligleriOlustur(veri)
        AramaSonucTuru.MAC -> maclariOlustur(veri)
    }

    private fun takimlariOlustur(veri: AramaVerisi): List<IndeksliOge> {
        data class TakimBirikim(
            var gorunenAd: String,
            var macSayisi: Int = 0,
            val ligler: LinkedHashSet<String> = linkedSetOf(),
            var puanOzeti: String? = null,
            var ilce: String? = null,
        )

        val harita = linkedMapOf<String, TakimBirikim>()
        fun al(ad: String): TakimBirikim? {
            val temiz = ad.trim()
            if (temiz.isEmpty()) return null
            val k = AdKarsilastirma.anahtar(temiz)
            return harita.getOrPut(k) { TakimBirikim(temiz) }
        }

        for (gruplar in veri.puanDurumlari.values) {
            for (g in gruplar) {
                for (s in g.standings) {
                    val b = al(s.takimAdi) ?: continue
                    if (g.grup.isNotBlank()) b.ligler += g.grup
                    if (b.puanOzeti == null) {
                        val av = if (s.averaj >= 0) "+${s.averaj}" else "${s.averaj}"
                        b.puanOzeti = "#${s.sira} · ${s.g}G/${s.m}M · Av $av"
                    }
                }
            }
        }

        for (m in veri.maclar) {
            if (!m.etkin) continue
            val lig = m.league.ifBlank { m.matchType }
            al(m.teamA)?.let {
                it.macSayisi++
                if (lig.isNotBlank()) it.ligler += lig
            }
            al(m.teamB)?.let {
                it.macSayisi++
                if (lig.isNotBlank()) it.ligler += lig
            }
        }

        for (st in veri.sezonTakimlari) {
            val ad = st.teamName?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            val b = al(ad) ?: continue
            if (st.league.isNotBlank()) b.ligler += st.league
        }

        for (kulup in veri.kulupler) {
            val b = al(kulup.name) ?: continue
            if (!kulup.district.isNullOrBlank()) b.ilce = kulup.district.trim()
        }

        return harita.values.map { b ->
            val altParcalar = buildList {
                b.puanOzeti?.let { add(it) }
                if (b.macSayisi > 0) add("${b.macSayisi} maç")
                val ligOzeti = b.ligler.take(2).joinToString(", ")
                if (ligOzeti.isNotEmpty()) add(ligOzeti)
                if (isEmpty() && !b.ilce.isNullOrBlank()) add(b.ilce!!)
            }
            val altBaslik = altParcalar.joinToString(" · ").ifEmpty { "Takım" }
            IndeksliOge(
                sonuc = AramaSonucu(
                    tur = AramaSonucTuru.TAKIM,
                    baslik = b.gorunenAd,
                    altBaslik = altBaslik,
                    anahtar = b.gorunenAd,
                ),
                birincilAlanlar = listOf(b.gorunenAd),
                ikincilAlanlar = b.ligler.toList() + listOfNotNull(b.ilce, b.puanOzeti),
                oncelik = b.macSayisi + if (b.puanOzeti != null) 5 else 0,
            )
        }
    }

    private fun hakemleriOlustur(veri: AramaVerisi): List<IndeksliOge> {
        val harita = linkedMapOf<String, IndeksliOge>()

        for (h in veri.hakemler) {
            val k = AdKarsilastirma.anahtar(h.ad)
            val pozisyonlar = buildString {
                append("${h.toplamMac} maç")
                append(" · 1H:${h.birinciHakemSayisi} 2H:${h.ikinciHakemSayisi}")
                if (h.ucuncuHakemSayisi > 0) append(" 3H:${h.ucuncuHakemSayisi}")
                h.enSikPartner?.let { append(" · Partner: ${it.hakemAdi}") }
            }
            harita[k] = IndeksliOge(
                sonuc = AramaSonucu(
                    tur = AramaSonucTuru.HAKEM,
                    baslik = h.ad,
                    altBaslik = pozisyonlar,
                    anahtar = h.ad,
                ),
                birincilAlanlar = listOf(h.ad),
                ikincilAlanlar = h.ligler.keys.toList(),
                oncelik = h.toplamMac,
            )
        }

        // Hakem listesi henüz verilmediyse veya eksikse maçlardaki hakemleri de indeksle
        val ekHakemSayac = linkedMapOf<String, Pair<String, MutableSet<String>>>()
        val ekMacSayisi = mutableMapOf<String, Int>()
        for (m in veri.maclar) {
            if (!m.etkin) continue
            val lig = m.league.ifBlank { m.matchType }
            for (ad in m.hakemListesi) {
                val k = AdKarsilastirma.anahtar(ad)
                if (k in harita) continue
                val kayit = ekHakemSayac.getOrPut(k) { ad.trim() to linkedSetOf() }
                if (lig.isNotBlank()) kayit.second += lig
                ekMacSayisi[k] = (ekMacSayisi[k] ?: 0) + 1
            }
        }
        for ((k, kayit) in ekHakemSayac) {
            val (ad, ligler) = kayit
            val macSayisi = ekMacSayisi[k] ?: 0
            val alt = buildList {
                if (macSayisi > 0) add("$macSayisi maç")
                val ligOzeti = ligler.take(2).joinToString(", ")
                if (ligOzeti.isNotEmpty()) add(ligOzeti)
            }.joinToString(" · ").ifEmpty { "Hakem" }
            harita[k] = IndeksliOge(
                sonuc = AramaSonucu(
                    tur = AramaSonucTuru.HAKEM,
                    baslik = ad,
                    altBaslik = alt,
                    anahtar = ad,
                ),
                birincilAlanlar = listOf(ad),
                ikincilAlanlar = ligler.toList(),
                oncelik = macSayisi,
            )
        }

        return harita.values.toList()
    }

    private fun salonlariOlustur(veri: AramaVerisi): List<IndeksliOge> {
        data class SalonBirikim(
            val ad: String,
            val takmaAdlar: LinkedHashSet<String> = linkedSetOf(),
            var macSayisi: Int = 0,
            val konumVar: Boolean = false,
            val ligler: LinkedHashSet<String> = linkedSetOf(),
        )

        val bulucu = SalonBulucu(veri.salonlar)
        val harita = linkedMapOf<String, SalonBirikim>()

        for (s in veri.salonlar) {
            val k = AdKarsilastirma.anahtar(s.name)
            val b = harita.getOrPut(k) {
                SalonBirikim(
                    ad = s.name,
                    konumVar = s.lat != null && s.lng != null,
                )
            }
            b.takmaAdlar.addAll(s.aliases.filter { it.isNotBlank() })
        }

        for (m in veri.maclar) {
            if (!m.etkin || m.hall.isBlank()) continue
            val eslesen = bulucu.bul(m.hall)
            val kanonikAd = eslesen?.name ?: m.hall.trim()
            val k = AdKarsilastirma.anahtar(kanonikAd)
            val b = harita.getOrPut(k) {
                SalonBirikim(
                    ad = kanonikAd,
                    konumVar = eslesen?.lat != null && eslesen.lng != null,
                )
            }
            b.macSayisi++
            if (eslesen != null && AdKarsilastirma.anahtar(m.hall) != k) {
                b.takmaAdlar += m.hall.trim()
            }
            val lig = m.league.ifBlank { m.matchType }
            if (lig.isNotBlank()) b.ligler += lig
        }

        return harita.values.map { b ->
            val altParcalar = buildList {
                if (b.macSayisi > 0) add("${b.macSayisi} maç")
                if (b.konumVar) add("Konum kayıtlı")
                val takma = b.takmaAdlar.firstOrNull()
                if (!takma.isNullOrBlank()) add(takma)
            }
            IndeksliOge(
                sonuc = AramaSonucu(
                    tur = AramaSonucTuru.SALON,
                    baslik = b.ad,
                    altBaslik = altParcalar.joinToString(" · ").ifEmpty { "Salon" },
                    anahtar = b.ad,
                ),
                birincilAlanlar = listOf(b.ad),
                ikincilAlanlar = b.takmaAdlar.toList() + b.ligler.toList(),
                oncelik = b.macSayisi + if (b.konumVar) 2 else 0,
            )
        }
    }

    private fun ligleriOlustur(veri: AramaVerisi): List<IndeksliOge> {
        val ogeler = mutableListOf<IndeksliOge>()
        val gorulenAnahtarlar = HashSet<String>()

        for (f in veri.faaliyetler) {
            val takimSayisi = veri.puanDurumlari[f.kimlik]?.sumOf { it.standings.size } ?: 0
            val altParcalar = buildList {
                add("TBF")
                val yasCins = listOf(f.yasGrubu, f.cinsiyet).filter { it.isNotBlank() }.joinToString(" ")
                if (yasCins.isNotEmpty()) add(yasCins)
                if (f.sezonAdi.isNotBlank()) add(f.sezonAdi)
                if (takimSayisi > 0) add("$takimSayisi takım")
            }
            val anahtar = "tbf:${f.kimlik}"
            if (gorulenAnahtarlar.add(anahtar)) {
                ogeler += IndeksliOge(
                    sonuc = AramaSonucu(
                        tur = AramaSonucTuru.LIG,
                        baslik = f.faaliyetAdi,
                        altBaslik = altParcalar.joinToString(" · "),
                        anahtar = anahtar,
                    ),
                    birincilAlanlar = listOf(f.faaliyetAdi),
                    ikincilAlanlar = listOf(f.yasGrubu, f.cinsiyet, f.sezonAdi, f.il).filter { it.isNotBlank() },
                    oncelik = takimSayisi + 1,
                )
            }
        }

        data class LigBirikim(
            val matchType: String,
            val league: String,
            var macSayisi: Int = 0,
            var durum: LigDurumu? = null,
            val gruplar: LinkedHashSet<String> = linkedSetOf(),
        )

        val ligHaritasi = linkedMapOf<String, LigBirikim>()
        fun ligKaydiAl(matchType: String, league: String): LigBirikim {
            val k = "${AdKarsilastirma.anahtar(matchType)}|${AdKarsilastirma.anahtar(league)}"
            return ligHaritasi.getOrPut(k) { LigBirikim(matchType.trim(), league.trim()) }
        }

        for (d in veri.dinamikLigler) {
            if (d.league.isBlank()) continue
            val b = ligKaydiAl(d.matchType, d.league)
            b.durum = d.durum
            if (!d.grup.isNullOrBlank()) b.gruplar += d.grup
        }

        for (m in veri.maclar) {
            if (!m.etkin || m.league.isBlank()) continue
            val b = ligKaydiAl(m.matchType, m.league)
            b.macSayisi++
            if (!m.grup.isNullOrBlank()) b.gruplar += m.grup
        }

        for (b in ligHaritasi.values) {
            val anahtar = "lig:${b.matchType}|${b.league}"
            if (!gorulenAnahtarlar.add(anahtar)) continue
            val durumMetni = when (b.durum) {
                LigDurumu.ESLESTI -> "TBF eşleşti"
                LigDurumu.KATALOGDA -> "Katalog"
                LigDurumu.TANINMAYAN -> "Diğer lig"
                null -> null
            }
            val altParcalar = buildList {
                if (b.matchType.isNotBlank()) add(b.matchType)
                if (b.macSayisi > 0) add("${b.macSayisi} maç")
                if (durumMetni != null) add(durumMetni)
            }
            ogeler += IndeksliOge(
                sonuc = AramaSonucu(
                    tur = AramaSonucTuru.LIG,
                    baslik = b.league,
                    altBaslik = altParcalar.joinToString(" · ").ifEmpty { "Lig" },
                    anahtar = anahtar,
                ),
                birincilAlanlar = listOf(b.league),
                ikincilAlanlar = listOf(b.matchType) + b.gruplar.map { "Grup $it" },
                oncelik = b.macSayisi,
            )
        }

        return ogeler
    }

    private fun maclariOlustur(veri: AramaVerisi): List<IndeksliOge> {
        return veri.maclar.asSequence()
            .filter { it.etkin }
            .map { m ->
                val skor = m.skor
                val baslik = if (skor != null) {
                    "${m.teamA} ${skor.ev}-${skor.deplasman} ${m.teamB}"
                } else {
                    "${m.teamA} - ${m.teamB}"
                }
                val tarihSaat = listOf(m.date, m.time).filter { it.isNotBlank() }.joinToString(" ")
                val lig = buildString {
                    append(m.league.ifBlank { m.matchType })
                    if (!m.grup.isNullOrBlank()) append(" (${m.grup})")
                }
                val altBaslik = listOf(tarihSaat, lig, m.hall)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifEmpty { m.matchNumber }

                IndeksliOge(
                    sonuc = AramaSonucu(
                        tur = AramaSonucTuru.MAC,
                        baslik = baslik,
                        altBaslik = altBaslik,
                        anahtar = m.anahtar,
                    ),
                    birincilAlanlar = listOf(
                        "${m.teamA} ${m.teamB}",
                        m.teamA,
                        m.teamB,
                        m.matchNumber,
                    ).filter { it.isNotBlank() },
                    ikincilAlanlar = listOf(
                        m.league,
                        m.matchType,
                        m.hall,
                        m.date,
                    ).filter { it.isNotBlank() } + m.hakemListesi,
                    oncelik = if (skor == null) 2 else 1,
                )
            }.toList()
    }

    // -----------------------------------------------------------------------------------------
    // Puanlama & Türkçe karakter katlama yardımcıları
    // -----------------------------------------------------------------------------------------

    private fun ogePuanla(
        sorguKatli: String,
        sorguKelimeleri: List<String>,
        birincilAlanlar: List<String>,
        ikincilAlanlar: List<String>,
    ): Int {
        var enYuksek = 0
        for (alan in birincilAlanlar) {
            val p = alanPuanla(sorguKatli, sorguKelimeleri, alan, birincilMi = true)
            if (p > enYuksek) enYuksek = p
        }
        for (alan in ikincilAlanlar) {
            val p = alanPuanla(sorguKatli, sorguKelimeleri, alan, birincilMi = false)
            if (p > enYuksek) enYuksek = p
        }

        // Çoklu kelimeler farklı alanlara dağılmışsa (ör. "cankaya u14" → takım + lig)
        if (enYuksek == 0 && sorguKelimeleri.size > 1) {
            val tumAlanlarKatli = (birincilAlanlar + ikincilAlanlar)
                .map { AdKarsilastirma.katla(it) }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
            val tumuKompakt = kompaktU(tumAlanlarKatli)
            val sorguKompakt = sorguKelimeleri.map { kompaktU(it) }
            if (sorguKompakt.all { kelime -> tumuKompakt.contains(kelime) }) {
                enYuksek = 210
            }
        }
        return enYuksek
    }

    private fun alanPuanla(
        sorguKatli: String,
        sorguKelimeleri: List<String>,
        hamAlan: String,
        birincilMi: Boolean,
    ): Int {
        val alanKatli = AdKarsilastirma.katla(hamAlan)
        if (alanKatli.isEmpty()) return 0

        val dogrudan = tekFormPuanla(sorguKatli, sorguKelimeleri, alanKatli, birincilMi)
        val kompaktSorgu = kompaktU(sorguKatli)
        val kompaktAlan = kompaktU(alanKatli)
        if (kompaktSorgu == sorguKatli && kompaktAlan == alanKatli) return dogrudan

        val kompaktKelimeler = kompaktSorgu.split(' ').filter { it.isNotEmpty() }
        val kompaktPuan = tekFormPuanla(kompaktSorgu, kompaktKelimeler, kompaktAlan, birincilMi)
        // Birebir boşluk eşleşmesi varsa onu koru; yoksa kompakt U14↔U 14 eşleşmesine hafifçe düşük puan ver
        return maxOf(dogrudan, if (kompaktPuan > 0) (kompaktPuan - 20).coerceAtLeast(1) else 0)
    }

    private fun tekFormPuanla(
        sorguKatli: String,
        sorguKelimeleri: List<String>,
        alanKatli: String,
        birincilMi: Boolean,
    ): Int {
        if (birincilMi) {
            if (alanKatli == sorguKatli) return 1000
            if (alanKatli.startsWith(sorguKatli)) {
                val farkCeza = (alanKatli.length - sorguKatli.length).coerceAtMost(90)
                return 850 - farkCeza
            }
            val kelimeler = alanKatli.split(' ').filter { it.isNotEmpty() }
            if (kelimeler.any { it == sorguKatli }) return 700
            val onekEslesen = kelimeler.filter { it.startsWith(sorguKatli) }
            if (onekEslesen.isNotEmpty()) {
                val enKisaFark = onekEslesen.minOf { it.length - sorguKatli.length }.coerceAtMost(60)
                return 620 - enKisaFark
            }
            if (sorguKelimeleri.size > 1) {
                if (sorguKelimeleri.all { sk -> kelimeler.any { it.startsWith(sk) } }) return 530
                if (sorguKelimeleri.all { sk -> alanKatli.contains(sk) }) return 480
            }
            if (alanKatli.contains(sorguKatli)) return 400
            return 0
        } else {
            if (alanKatli == sorguKatli) return 300
            if (alanKatli.startsWith(sorguKatli)) return 260
            val kelimeler = alanKatli.split(' ').filter { it.isNotEmpty() }
            if (kelimeler.any { it.startsWith(sorguKatli) }) return 230
            if (sorguKelimeleri.size > 1 && sorguKelimeleri.all { alanKatli.contains(it) }) return 210
            if (alanKatli.contains(sorguKatli)) return 180
            return 0
        }
    }

    private fun kompaktU(katliMetin: String): String =
        U_BOSLUK_REGEX.replace(katliMetin, "U$1")

    private fun katlaVeIndeksle(metin: String): Pair<String, IntArray> {
        val sb = StringBuilder(metin.length)
        val indeksler = ArrayList<Int>(metin.length)
        var oncekiBosluk = true

        for (i in metin.indices) {
            val k = karakterKatla(metin[i])
            if (k == ' ') {
                if (!oncekiBosluk) {
                    sb.append(' ')
                    indeksler.add(i)
                    oncekiBosluk = true
                }
            } else {
                sb.append(k)
                indeksler.add(i)
                oncekiBosluk = false
            }
        }
        if (sb.isNotEmpty() && sb.last() == ' ') {
            sb.deleteCharAt(sb.length - 1)
            indeksler.removeAt(indeksler.size - 1)
        }
        return sb.toString() to indeksler.toIntArray()
    }

    private fun karakterKatla(c: Char): Char = when (c) {
        'ç', 'Ç' -> 'C'
        'ğ', 'Ğ' -> 'G'
        'ı', 'I', 'i', 'İ', 'î', 'Î', 'ì', 'Ì', 'í', 'Í' -> 'I'
        'ö', 'Ö', 'ô', 'Ô', 'ò', 'Ò', 'ó', 'Ó' -> 'O'
        'ş', 'Ş' -> 'S'
        'ü', 'Ü', 'û', 'Û', 'ù', 'Ù', 'ú', 'Ú' -> 'U'
        'â', 'Â', 'à', 'À', 'á', 'Á', 'ä', 'Ä' -> 'A'
        'ê', 'Ê', 'è', 'È', 'é', 'É', 'ë', 'Ë' -> 'E'
        in 'a'..'z' -> (c.code - 32).toChar()
        in 'A'..'Z', in '0'..'9' -> c
        else -> ' '
    }

    private fun tumAltDiziAraliklari(
        katliMetin: String,
        aranan: String,
        indeksHaritasi: IntArray,
        hedef: MutableList<IntRange>,
    ) {
        if (aranan.isEmpty()) return
        var bas = 0
        while (bas <= katliMetin.length - aranan.length) {
            val bulunan = katliMetin.indexOf(aranan, bas)
            if (bulunan < 0) break
            val orijinalBas = indeksHaritasi[bulunan]
            val orijinalBit = indeksHaritasi[bulunan + aranan.length - 1]
            hedef += (orijinalBas..orijinalBit)
            bas = bulunan + aranan.length
        }
    }

    private fun araliklariBirlestir(araliklar: List<IntRange>): List<IntRange> {
        if (araliklar.size <= 1) return araliklar
        val sirali = araliklar.sortedBy { it.first }
        val sonuc = mutableListOf<IntRange>()
        var guncel = sirali.first()
        for (i in 1 until sirali.size) {
            val sonraki = sirali[i]
            guncel = if (sonraki.first <= guncel.last + 1) {
                guncel.first..maxOf(guncel.last, sonraki.last)
            } else {
                sonuc += guncel
                sonraki
            }
        }
        sonuc += guncel
        return sonuc
    }
}
