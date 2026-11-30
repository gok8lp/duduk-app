package com.flugel.duduk.domain

import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.ArsivMaci
import java.text.Collator
import java.util.Locale

/** Hakemler listesinde rol süzgeci. */
enum class HakemRolFiltresi(val etiket: String) {
    TUMU("Tümü"),
    BASHAKEM("Başhakem"),
    YARDIMCI("Yardımcı"),
    MASA("Masa"),
}

/** Hakemler listesinde sıralama ölçütü. */
enum class HakemSiralama(val etiket: String) {
    MAC_SAYISI("Maç Sayısı"),
    AD("Ad (A–Z)"),
    SON_MAC("Son Maç"),
}

/** Hakemler listesindeki tek bir görevli özeti (arşiv veya HakemOzeti kaynaklı). */
data class HakemListeOgesi(
    val ad: String,
    val aramaAnahtari: String,
    val ilkHarf: String,
    val toplamMac: Int,
    val hakemMacSayisi: Int,
    val birinciHakemSayisi: Int,
    val ikinciHakemSayisi: Int,
    val ucuncuHakemSayisi: Int,
    val masaSayisi: Int,
    val sonMacTarihi: String?,
    val sonMacSaati: String?,
    val ligler: Map<String, Int>,
    val enSikPartner: PartnerSayisi?,
    val tumPartnerler: List<PartnerSayisi>,
) {
    val yardimciHakemSayisi: Int get() = ikinciHakemSayisi + ucuncuHakemSayisi
    val basHakemMi: Boolean get() = birinciHakemSayisi > 0
    val yardimciMi: Boolean get() = yardimciHakemSayisi > 0
    val masaGorevlisiMi: Boolean get() = masaSayisi > 0
}

/** Hakemin/görevlinin görev aldığı tek bir maç kaydı. */
data class HakemMacKaydi(
    val mac: ArsivMaci,
    val roller: List<String>,
    val birinciHakemMi: Boolean,
    val yardimciHakemMi: Boolean,
    val masadaMi: Boolean,
    val partnerler: List<String>,
) {
    val rolOzeti: String get() = roller.joinToString(" · ")
}

/** Aylık görev yoğunluğu (Canvas çubuk grafiği için). */
data class AylikMacSayisi(
    val ayAnahtari: String,
    val kisaEtiket: String,
    val macSayisi: Int,
    val hakemSayisi: Int,
    val masaSayisi: Int,
)

/** Bir hakemin/görevlinin tam profil özeti. */
data class HakemProfili(
    val ad: String,
    val toplamMac: Int,
    val hakemMacSayisi: Int,
    val masaMacSayisi: Int,
    val birinciHakemSayisi: Int,
    val ikinciHakemSayisi: Int,
    val ucuncuHakemSayisi: Int,
    val birlikteGorevSayisi: Int,
    val benzersizPartnerSayisi: Int,
    val kullaniciIleBirlikteMacSayisi: Int,
    val sonMacTarihi: String?,
    val ilkMacTarihi: String?,
    val maclar: List<HakemMacKaydi>,
    val ligDagilimi: Map<String, Int>,
    val salonDagilimi: Map<String, Int>,
    val partnerler: List<PartnerSayisi>,
    val aylikDagilim: List<AylikMacSayisi>,
    val rolDagilimi: Map<String, Int>,
)

/**
 * Arşiv maç verisinden hakem listesi ve hakem profili için saf alan hesapları.
 * Sahte veri üretmez; yalnızca etkin ([ArsivMaci.etkin]) kayıtlardan hesaplar.
 */
object HakemProfiliHesaplayici {

    private val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")

    val TURKCE_HARFLER: List<String> = listOf(
        "A", "B", "C", "Ç", "D", "E", "F", "G", "H", "I", "İ",
        "J", "K", "L", "M", "N", "O", "Ö", "P", "R", "S", "Ş",
        "T", "U", "Ü", "V", "Y", "Z",
    )

    private val AY_ADLARI_KISA = listOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara",
    )

    private class ListeBirikim(var gorunenAd: String) {
        val macAnahtarlari = LinkedHashSet<String>()
        val hakemMacAnahtarlari = LinkedHashSet<String>()
        var p1 = 0
        var p2 = 0
        var p3 = 0
        var masa = 0
        var sonTarih: String? = null
        var sonSaat: String? = null
        val ligler = mutableMapOf<String, Int>()
        val partnerler = mutableMapOf<String, Int>()

        fun tarihGuncelle(tarih: String, saat: String) {
            if (tarih.isBlank()) return
            val mevcut = (sonTarih.orEmpty()) + " " + (sonSaat.orEmpty())
            val aday = "$tarih $saat"
            if (sonTarih == null || aday > mevcut) {
                sonTarih = tarih
                sonSaat = saat.takeIf { it.isNotBlank() }
            }
        }
    }

    /**
     * Etkin maçlardan tüm hakem ve masa görevlilerinin liste özetini çıkarır.
     * [maclar] boşsa [yedekOzetler] uyumluluk yedeği olarak dönüştürülür.
     */
    fun listeOlustur(
        maclar: Collection<ArsivMaci>,
        yedekOzetler: List<HakemOzeti> = emptyList(),
    ): List<HakemListeOgesi> {
        val etkinler = maclar.filter { it.etkin }
        if (etkinler.isEmpty()) {
            return yedekOzetler.map { o ->
                HakemListeOgesi(
                    ad = o.ad,
                    aramaAnahtari = AdKarsilastirma.katla(o.ad),
                    ilkHarf = basHarfCikar(o.ad),
                    toplamMac = o.toplamMac,
                    hakemMacSayisi = o.toplamMac,
                    birinciHakemSayisi = o.birinciHakemSayisi,
                    ikinciHakemSayisi = o.ikinciHakemSayisi,
                    ucuncuHakemSayisi = o.ucuncuHakemSayisi,
                    masaSayisi = 0,
                    sonMacTarihi = null,
                    sonMacSaati = null,
                    ligler = o.ligler,
                    enSikPartner = o.enSikPartner,
                    tumPartnerler = o.tumPartnerler,
                )
            }
        }

        val birikim = linkedMapOf<String, ListeBirikim>()
        fun al(hamAd: String): Pair<String, ListeBirikim> {
            val k = AdKarsilastirma.anahtar(hamAd)
            val b = birikim.getOrPut(k) { ListeBirikim(hamAd.trim()) }
            return k to b
        }

        for (m in etkinler) {
            val hakemPoz = m.hakemler.mapIndexedNotNull { idx, ham ->
                val temiz = ham.trim()
                if (temiz.isEmpty()) null else (idx + 1) to al(temiz)
            }
            val masaGorevlileri = m.masa.mapNotNull { ham ->
                val temiz = ham.trim()
                if (temiz.isEmpty()) null else al(temiz)
            }

            val macHakemAnahtarlari = hakemPoz.map { it.second.first }
            val macMasaAnahtarlari = masaGorevlileri.map { it.first }
            val tumGorevliler = LinkedHashMap<String, ListeBirikim>()
            hakemPoz.forEach { (_, pair) -> tumGorevliler[pair.first] = pair.second }
            masaGorevlileri.forEach { (k, b) -> tumGorevliler[k] = b }

            val ligAdi = m.league.ifBlank { m.matchType }

            for ((_, b) in tumGorevliler) {
                if (b.macAnahtarlari.add(m.anahtar)) {
                    b.tarihGuncelle(m.date, m.time)
                    if (ligAdi.isNotBlank()) {
                        b.ligler[ligAdi] = (b.ligler[ligAdi] ?: 0) + 1
                    }
                }
            }

            for ((poz, pair) in hakemPoz) {
                val (k, b) = pair
                b.hakemMacAnahtarlari.add(m.anahtar)
                when (poz) {
                    1 -> b.p1++
                    2 -> b.p2++
                    3 -> b.p3++
                }
                for (digerK in macHakemAnahtarlari) {
                    if (digerK != k) {
                        b.partnerler[digerK] = (b.partnerler[digerK] ?: 0) + 1
                    }
                }
            }

            for ((k, b) in masaGorevlileri) {
                b.masa++
                // Hakem aynı maçta hakem değilse masa arkadaşlarını partner olarak say
                if (k !in macHakemAnahtarlari) {
                    for (digerK in macMasaAnahtarlari) {
                        if (digerK != k) {
                            b.partnerler[digerK] = (b.partnerler[digerK] ?: 0) + 1
                        }
                    }
                }
            }
        }

        return birikim.entries.map { (_, b) ->
            val partnerler = b.partnerler.entries
                .sortedWith(
                    compareByDescending<Map.Entry<String, Int>> { it.value }
                        .thenBy { birikim[it.key]?.gorunenAd ?: it.key },
                )
                .map { PartnerSayisi(birikim[it.key]?.gorunenAd ?: it.key, it.value) }
            val liglerSirali = b.ligler.entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .associate { it.key to it.value }

            ListeSonucuSatiri(
                ad = b.gorunenAd,
                toplamMac = b.macAnahtarlari.size,
                hakemMacSayisi = b.hakemMacAnahtarlari.size,
                birinciHakemSayisi = b.p1,
                ikinciHakemSayisi = b.p2,
                ucuncuHakemSayisi = b.p3,
                masaSayisi = b.masa,
                sonMacTarihi = b.sonTarih,
                sonMacSaati = b.sonSaat,
                ligler = liglerSirali,
                tumPartnerler = partnerler,
            )
        }.sortedWith(
            compareByDescending<HakemListeOgesi> { it.toplamMac }
                .thenByDescending { it.birinciHakemSayisi }
                .thenBy { it.ad },
        )
    }

    private fun ListeSonucuSatiri(
        ad: String,
        toplamMac: Int,
        hakemMacSayisi: Int,
        birinciHakemSayisi: Int,
        ikinciHakemSayisi: Int,
        ucuncuHakemSayisi: Int,
        masaSayisi: Int,
        sonMacTarihi: String?,
        sonMacSaati: String?,
        ligler: Map<String, Int>,
        tumPartnerler: List<PartnerSayisi>,
    ): HakemListeOgesi = HakemListeOgesi(
        ad = ad,
        aramaAnahtari = AdKarsilastirma.katla(ad),
        ilkHarf = basHarfCikar(ad),
        toplamMac = toplamMac,
        hakemMacSayisi = hakemMacSayisi,
        birinciHakemSayisi = birinciHakemSayisi,
        ikinciHakemSayisi = ikinciHakemSayisi,
        ucuncuHakemSayisi = ucuncuHakemSayisi,
        masaSayisi = masaSayisi,
        sonMacTarihi = sonMacTarihi,
        sonMacSaati = sonMacSaati,
        ligler = ligler,
        enSikPartner = tumPartnerler.firstOrNull(),
        tumPartnerler = tumPartnerler,
    )

    /** Veride gerçekten bulunan rol filtrelerini döndürür. */
    fun mevcutRoller(ogeler: List<HakemListeOgesi>): List<HakemRolFiltresi> = buildList {
        add(HakemRolFiltresi.TUMU)
        if (ogeler.any { it.basHakemMi }) add(HakemRolFiltresi.BASHAKEM)
        if (ogeler.any { it.yardimciMi }) add(HakemRolFiltresi.YARDIMCI)
        if (ogeler.any { it.masaGorevlisiMi }) add(HakemRolFiltresi.MASA)
    }

    /** En sık görülen liglerden başlayarak mevcut lig listesini döndürür. */
    fun mevcutLigler(ogeler: List<HakemListeOgesi>): List<String> {
        val sayac = mutableMapOf<String, Int>()
        for (o in ogeler) {
            for ((lig, adet) in o.ligler) {
                sayac[lig] = (sayac[lig] ?: 0) + adet
            }
        }
        return sayac.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }
    }

    /** Listedeki mevcut baş harf kümesi (Türkçe harf duyarlı). */
    fun mevcutBasHarfler(ogeler: List<HakemListeOgesi>): Set<String> =
        ogeler.mapNotNullTo(linkedSetOf()) { it.ilkHarf.takeIf(String::isNotBlank) }

    /** Arama (Türkçe katlama), rol, lig, harf filtresi ve sıralama uygular. */
    fun listeFiltreleVeSirala(
        ogeler: List<HakemListeOgesi>,
        arama: String = "",
        rolFiltresi: HakemRolFiltresi = HakemRolFiltresi.TUMU,
        ligFiltresi: String? = null,
        harfFiltresi: String? = null,
        siralama: HakemSiralama = HakemSiralama.MAC_SAYISI,
    ): List<HakemListeOgesi> {
        val aramaKatli = AdKarsilastirma.katla(arama)
        val temizLig = ligFiltresi?.takeIf { it.isNotBlank() }
        val temizHarf = harfFiltresi?.takeIf { it.isNotBlank() }

        val suzulmus = ogeler.filter { o ->
            val rolUygun = when (rolFiltresi) {
                HakemRolFiltresi.TUMU -> true
                HakemRolFiltresi.BASHAKEM -> o.basHakemMi
                HakemRolFiltresi.YARDIMCI -> o.yardimciMi
                HakemRolFiltresi.MASA -> o.masaGorevlisiMi
            }
            val ligUygun = temizLig == null || o.ligler.containsKey(temizLig)
            val harfUygun = temizHarf == null || o.ilkHarf == temizHarf
            val aramaUygun = aramaKatli.isEmpty() || o.aramaAnahtari.contains(aramaKatli)
            rolUygun && ligUygun && harfUygun && aramaUygun
        }

        return when (siralama) {
            HakemSiralama.MAC_SAYISI -> suzulmus.sortedWith(
                compareByDescending<HakemListeOgesi> {
                    if (rolFiltresi == HakemRolFiltresi.MASA) it.masaSayisi
                    else if (rolFiltresi == HakemRolFiltresi.BASHAKEM) it.birinciHakemSayisi
                    else it.toplamMac
                }.thenByDescending { it.toplamMac }.thenBy { it.ad },
            )
            HakemSiralama.AD -> {
                val collator = Collator.getInstance(TR_LOCALE).apply { strength = Collator.PRIMARY }
                suzulmus.sortedWith { a, b ->
                    val c = collator.compare(a.ad, b.ad)
                    if (c != 0) c else a.ad.compareTo(b.ad)
                }
            }
            HakemSiralama.SON_MAC -> suzulmus.sortedWith(
                compareByDescending<HakemListeOgesi> { it.sonMacTarihi.orEmpty() }
                    .thenByDescending { it.sonMacSaati.orEmpty() }
                    .thenByDescending { it.toplamMac }
                    .thenBy { it.ad },
            )
        }
    }

    /**
     * Seçilen hakem/görevli için tam profil istatistiklerini hesaplar.
     * [maclar] içinde eşleşme yoksa ve [yedekOzet] verilmişse özet alanları yedekten doldurulur.
     */
    fun profilHesapla(
        maclar: Collection<ArsivMaci>,
        hakemAdi: String,
        kullaniciAdi: String? = null,
        yedekOzet: HakemOzeti? = null,
    ): HakemProfili {
        val hedefAnahtar = AdKarsilastirma.anahtar(hakemAdi)
        val etkinler = maclar.filter { it.etkin }

        var gorunenAd = hakemAdi.trim().ifBlank { hedefAnahtar }
        var adBulundu = false
        var p1 = 0
        var p2 = 0
        var p3 = 0
        var masaSayisi = 0
        var hakemMacSayisi = 0
        var kullaniciIleBirlikte = 0

        val ligSayac = mutableMapOf<String, Int>()
        val salonSayac = mutableMapOf<String, Int>()
        val partnerSayac = mutableMapOf<String, Int>()
        val partnerGorunen = mutableMapOf<String, String>()
        val aylikBirikim = sortedMapOf<String, Triple<Int, Int, Int>>() // (toplam, hakem, masa)
        val macKayitlari = mutableListOf<HakemMacKaydi>()

        val kullaniciKendisiMi = !kullaniciAdi.isNullOrBlank() &&
            AdKarsilastirma.ayniKisi(kullaniciAdi, hakemAdi)

        for (m in etkinler) {
            val poz = m.hakemler.indexOfFirst { h ->
                h.isNotBlank() && (AdKarsilastirma.tamEsit(hakemAdi, h) || AdKarsilastirma.anahtar(h) == hedefAnahtar)
            }.let { if (it >= 0) it + 1 else null }
            val masaIndex = m.masa.indexOfFirst { t ->
                t.isNotBlank() && (AdKarsilastirma.tamEsit(hakemAdi, t) || AdKarsilastirma.anahtar(t) == hedefAnahtar)
            }
            val masada = masaIndex >= 0
            if (poz == null && !masada) continue

            if (!adBulundu) {
                val gercekYazim = if (poz != null) m.hakemler[poz - 1] else m.masa[masaIndex]
                if (gercekYazim.isNotBlank()) {
                    gorunenAd = gercekYazim.trim()
                    adBulundu = true
                }
            }

            val roller = mutableListOf<String>()
            if (poz != null) {
                hakemMacSayisi++
                roller += "$poz. Hakem"
                when (poz) {
                    1 -> p1++
                    2 -> p2++
                    3 -> p3++
                }
            }
            if (masada) {
                masaSayisi++
                roller += "Masa"
            }

            if (!kullaniciAdi.isNullOrBlank() && !kullaniciKendisiMi && m.gorevliMi(kullaniciAdi)) {
                kullaniciIleBirlikte++
            }

            val lig = m.league.ifBlank { m.matchType }
            if (lig.isNotBlank()) {
                ligSayac[lig] = (ligSayac[lig] ?: 0) + 1
            }
            if (m.hall.isNotBlank()) {
                salonSayac[m.hall] = (salonSayac[m.hall] ?: 0) + 1
            }

            val ayKey = ayAnahtariCikar(m.date)
            if (ayKey != null) {
                val onceki = aylikBirikim[ayKey] ?: Triple(0, 0, 0)
                aylikBirikim[ayKey] = Triple(
                    onceki.first + 1,
                    onceki.second + if (poz != null) 1 else 0,
                    onceki.third + if (masada && poz == null) 1 else 0,
                )
            }

            // Partnerler: hakemse diğer hakemler; yalnız masadaysa diğer masa görevlileri
            val macPartnerleri = mutableListOf<String>()
            if (poz != null) {
                for (h in m.hakemListesi) {
                    val hk = AdKarsilastirma.anahtar(h)
                    if (hk != hedefAnahtar && !AdKarsilastirma.tamEsit(hakemAdi, h)) {
                        partnerGorunen.putIfAbsent(hk, h)
                        partnerSayac[hk] = (partnerSayac[hk] ?: 0) + 1
                        macPartnerleri += h
                    }
                }
            } else if (masada) {
                for (t in m.masa) {
                    val temiz = t.trim()
                    if (temiz.isEmpty()) continue
                    val tk = AdKarsilastirma.anahtar(temiz)
                    if (tk != hedefAnahtar && !AdKarsilastirma.tamEsit(hakemAdi, temiz)) {
                        partnerGorunen.putIfAbsent(tk, temiz)
                        partnerSayac[tk] = (partnerSayac[tk] ?: 0) + 1
                        macPartnerleri += temiz
                    }
                }
            }

            macKayitlari += HakemMacKaydi(
                mac = m,
                roller = roller,
                birinciHakemMi = poz == 1,
                yardimciHakemMi = poz == 2 || poz == 3,
                masadaMi = masada,
                partnerler = macPartnerleri,
            )
        }

        if (macKayitlari.isEmpty() && yedekOzet != null) {
            val roller = linkedMapOf<String, Int>()
            if (yedekOzet.birinciHakemSayisi > 0) roller["1. Hakem"] = yedekOzet.birinciHakemSayisi
            if (yedekOzet.ikinciHakemSayisi > 0) roller["2. Hakem"] = yedekOzet.ikinciHakemSayisi
            if (yedekOzet.ucuncuHakemSayisi > 0) roller["3. Hakem"] = yedekOzet.ucuncuHakemSayisi
            return HakemProfili(
                ad = yedekOzet.ad,
                toplamMac = yedekOzet.toplamMac,
                hakemMacSayisi = yedekOzet.toplamMac,
                masaMacSayisi = 0,
                birinciHakemSayisi = yedekOzet.birinciHakemSayisi,
                ikinciHakemSayisi = yedekOzet.ikinciHakemSayisi,
                ucuncuHakemSayisi = yedekOzet.ucuncuHakemSayisi,
                birlikteGorevSayisi = yedekOzet.tumPartnerler.sumOf { it.birlikteMacSayisi },
                benzersizPartnerSayisi = yedekOzet.tumPartnerler.size,
                kullaniciIleBirlikteMacSayisi = 0,
                sonMacTarihi = null,
                ilkMacTarihi = null,
                maclar = emptyList(),
                ligDagilimi = yedekOzet.ligler,
                salonDagilimi = emptyMap(),
                partnerler = yedekOzet.tumPartnerler,
                aylikDagilim = emptyList(),
                rolDagilimi = roller,
            )
        }

        val siraliMaclar = macKayitlari.sortedWith(
            compareByDescending<HakemMacKaydi> { it.mac.date }
                .thenByDescending { it.mac.time }
                .thenBy { it.mac.matchNumber },
        )

        val partnerListesi = partnerSayac.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy { partnerGorunen[it.key] ?: it.key },
            )
            .map { PartnerSayisi(partnerGorunen[it.key] ?: it.key, it.value) }

        val aylikListe = aylikBirikim.entries.map { (ay, sayilar) ->
            AylikMacSayisi(
                ayAnahtari = ay,
                kisaEtiket = ayKisaEtiket(ay),
                macSayisi = sayilar.first,
                hakemSayisi = sayilar.second,
                masaSayisi = sayilar.third,
            )
        }

        val rolHaritasi = linkedMapOf<String, Int>()
        if (p1 > 0) rolHaritasi["1. Hakem"] = p1
        if (p2 > 0) rolHaritasi["2. Hakem"] = p2
        if (p3 > 0) rolHaritasi["3. Hakem"] = p3
        if (masaSayisi > 0) rolHaritasi["Masa"] = masaSayisi

        val tarihler = siraliMaclar.mapNotNull { it.mac.date.takeIf(String::isNotBlank) }

        return HakemProfili(
            ad = gorunenAd,
            toplamMac = siraliMaclar.size,
            hakemMacSayisi = hakemMacSayisi,
            masaMacSayisi = masaSayisi,
            birinciHakemSayisi = p1,
            ikinciHakemSayisi = p2,
            ucuncuHakemSayisi = p3,
            birlikteGorevSayisi = partnerListesi.sumOf { it.birlikteMacSayisi },
            benzersizPartnerSayisi = partnerListesi.size,
            kullaniciIleBirlikteMacSayisi = kullaniciIleBirlikte,
            sonMacTarihi = tarihler.firstOrNull(),
            ilkMacTarihi = tarihler.lastOrNull(),
            maclar = siraliMaclar,
            ligDagilimi = ligSayac.entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .associate { it.key to it.value },
            salonDagilimi = salonSayac.entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .associate { it.key to it.value },
            partnerler = partnerListesi,
            aylikDagilim = aylikListe,
            rolDagilimi = rolHaritasi,
        )
    }

    /** Adın Türkçe büyük baş harfini döndürür ("İsmail" → "İ", "Çağlar" → "Ç"). */
    fun basHarfCikar(ad: String): String {
        val temiz = AdKarsilastirma.anahtar(ad)
        val ilk = temiz.firstOrNull() ?: return ""
        return ilk.toString()
    }

    /** Adın 2 harfli baş harf rozetini üretir ("ÖRNEK HAKEM" → "ÖH"). */
    fun basHarflerRozeti(ad: String): String {
        val kelimeler = ad.trim().split(' ').filter { it.isNotBlank() }
        if (kelimeler.isEmpty()) return "HK"
        val ham = if (kelimeler.size >= 2) {
            "${kelimeler.first().take(1)}${kelimeler.last().take(1)}"
        } else {
            kelimeler.first().take(2)
        }
        return ham.uppercase(TR_LOCALE)
    }

    /** "YYYY-MM-DD" → "DD.MM.YYYY" biçimine çevirir; geçersizse ham metni döndürür. */
    fun tarihGosterim(isoTarih: String?): String {
        if (isoTarih.isNullOrBlank()) return "—"
        val parcalar = isoTarih.trim().split('-')
        return if (parcalar.size == 3 && parcalar[0].length == 4) {
            "${parcalar[2]}.${parcalar[1]}.${parcalar[0]}"
        } else {
            isoTarih
        }
    }

    private fun ayAnahtariCikar(isoTarih: String): String? {
        val temiz = isoTarih.trim()
        if (temiz.length < 7 || temiz[4] != '-') return null
        val yil = temiz.substring(0, 4).toIntOrNull() ?: return null
        val ay = temiz.substring(5, 7).toIntOrNull() ?: return null
        if (yil < 2000 || ay !in 1..12) return null
        return temiz.substring(0, 7)
    }

    internal fun ayKisaEtiket(ayAnahtari: String): String {
        if (ayAnahtari.length != 7 || ayAnahtari[4] != '-') return ayAnahtari
        val ay = ayAnahtari.substring(5, 7).toIntOrNull() ?: return ayAnahtari
        val kisaAy = AY_ADLARI_KISA.getOrNull(ay - 1) ?: return ayAnahtari
        val yilKisa = ayAnahtari.substring(2, 4)
        return "$kisaAy $yilKisa"
    }
}
