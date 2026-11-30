package com.flugel.duduk.domain

import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.ArsivMaci

data class PartnerSayisi(
    val hakemAdi: String,
    val birlikteMacSayisi: Int,
)

data class HakemOzeti(
    val ad: String,
    val toplamMac: Int,
    val birinciHakemSayisi: Int,
    val ikinciHakemSayisi: Int,
    val ucuncuHakemSayisi: Int,
    val ligler: Map<String, Int>,
    val enSikPartner: PartnerSayisi?,
    val tumPartnerler: List<PartnerSayisi>,
)

data class TakimSonucOzeti(
    val takimAdi: String,
    val macSayisi: Int,
    val galibiyet: Int,
    val maglubiyet: Int,
    val atilanSayi: Int,
    val yenenSayi: Int,
) {
    val averaj: Int get() = atilanSayi - yenenSayi
}

data class KisiselIstatistik(
    val hakemAdi: String,
    val toplamHakemMaci: Int,
    val toplamMasaMaci: Int,
    val birinciHakemMaci: Int,
    val ikinciHakemMaci: Int,
    val ucuncuHakemMaci: Int,
    /** Lig adı → maç sayısı (çoktan aza sıralı). */
    val ligDagilimi: Map<String, Int>,
    /** "YYYY-MM" → maç sayısı (kronolojik sıralı). */
    val ayDagilimi: Map<String, Int>,
    /** Salon adı → maç sayısı (çoktan aza sıralı). */
    val salonDagilimi: Map<String, Int>,
    val enSikPartnerler: List<PartnerSayisi>,
    /** Düdük çalınan maçlardaki takımların sonuçları (en çok maç yapılan başta). */
    val takimSonuclari: List<TakimSonucOzeti>,
)

object IstatistikHesaplayici {

    /**
     * Arşivdeki bütün etkin maçlardan hakem listesini ve her hakemin özetini hesaplar.
     * En çok maça çıkandan en aza (eşitlikte alfabetik) sıralar.
     */
    fun tumHakemler(maclar: Collection<ArsivMaci>): List<HakemOzeti> {
        val etkinler = maclar.filter { it.etkin }
        val gorunenAd = mutableMapOf<String, String>()
        val toplam = mutableMapOf<String, Int>()
        val p1 = mutableMapOf<String, Int>()
        val p2 = mutableMapOf<String, Int>()
        val p3 = mutableMapOf<String, Int>()
        val ligHaritasi = mutableMapOf<String, MutableMap<String, Int>>()
        val partnerHaritasi = mutableMapOf<String, MutableMap<String, Int>>()

        for (m in etkinler) {
            val pozisyonlar = m.hakemler.mapIndexedNotNull { idx, ham ->
                val temiz = ham.trim()
                if (temiz.isEmpty()) null else (idx + 1) to temiz
            }
            val anahtarlar = pozisyonlar.map { (poz, ad) ->
                val k = AdKarsilastirma.anahtar(ad)
                gorunenAd.putIfAbsent(k, ad)
                poz to k
            }
            for ((poz, k) in anahtarlar) {
                toplam[k] = (toplam[k] ?: 0) + 1
                when (poz) {
                    1 -> p1[k] = (p1[k] ?: 0) + 1
                    2 -> p2[k] = (p2[k] ?: 0) + 1
                    3 -> p3[k] = (p3[k] ?: 0) + 1
                }
                val ligAdi = m.league.ifBlank { m.matchType }
                if (ligAdi.isNotBlank()) {
                    val lh = ligHaritasi.getOrPut(k) { mutableMapOf() }
                    lh[ligAdi] = (lh[ligAdi] ?: 0) + 1
                }
                val ph = partnerHaritasi.getOrPut(k) { mutableMapOf() }
                for ((_, digerK) in anahtarlar) {
                    if (digerK != k) {
                        ph[digerK] = (ph[digerK] ?: 0) + 1
                    }
                }
            }
        }

        return toplam.keys.map { k ->
            val ad = gorunenAd[k] ?: k
            val partnerler = partnerHaritasi[k].orEmpty()
                .entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { gorunenAd[it.key] ?: it.key })
                .map { PartnerSayisi(gorunenAd[it.key] ?: it.key, it.value) }
            val liglerSirali = ligHaritasi[k].orEmpty()
                .entries
                .sortedByDescending { it.value }
                .associate { it.key to it.value }
            HakemOzeti(
                ad = ad,
                toplamMac = toplam[k] ?: 0,
                birinciHakemSayisi = p1[k] ?: 0,
                ikinciHakemSayisi = p2[k] ?: 0,
                ucuncuHakemSayisi = p3[k] ?: 0,
                ligler = liglerSirali,
                enSikPartner = partnerler.firstOrNull(),
                tumPartnerler = partnerler,
            )
        }.sortedWith(compareByDescending<HakemOzeti> { it.toplamMac }.thenBy { it.ad })
    }

    /** Kullanıcının kişisel istatistiklerini hesaplar. */
    fun kisiselIstatistik(maclar: Collection<ArsivMaci>, hakemAdi: String): KisiselIstatistik {
        val etkinler = maclar.filter { it.etkin }
        val hakemMaclarim = etkinler.filter { it.hakemPozisyonu(hakemAdi) != null }
        val masaMaclarim = etkinler.filter { it.masadaMi(hakemAdi) }

        var p1 = 0
        var p2 = 0
        var p3 = 0
        val ligSayac = mutableMapOf<String, Int>()
        val aySayac = mutableMapOf<String, Int>()
        val salonSayac = mutableMapOf<String, Int>()
        val partnerSayac = mutableMapOf<String, Int>()
        val partnerGorunen = mutableMapOf<String, String>()

        data class TakimBirikim(
            var gorunenAd: String,
            var mac: Int = 0,
            var g: Int = 0,
            var m: Int = 0,
            var a: Int = 0,
            var y: Int = 0,
        )
        val takimlar = mutableMapOf<String, TakimBirikim>()

        for (mac in hakemMaclarim) {
            when (mac.hakemPozisyonu(hakemAdi)) {
                1 -> p1++
                2 -> p2++
                3 -> p3++
            }
            val lig = mac.league.ifBlank { mac.matchType }
            if (lig.isNotBlank()) ligSayac[lig] = (ligSayac[lig] ?: 0) + 1

            val ay = mac.date.take(7).takeIf { it.length == 7 && it[4] == '-' } ?: "Bilinmeyen"
            aySayac[ay] = (aySayac[ay] ?: 0) + 1

            if (mac.hall.isNotBlank()) {
                salonSayac[mac.hall] = (salonSayac[mac.hall] ?: 0) + 1
            }

            for (h in mac.hakemListesi) {
                val hk = AdKarsilastirma.anahtar(h)
                if (!AdKarsilastirma.ayniKisi(hakemAdi, h)) {
                    partnerGorunen.putIfAbsent(hk, h)
                    partnerSayac[hk] = (partnerSayac[hk] ?: 0) + 1
                }
            }

            // Takım sonuçları: maçta yer alan iki takım, skor varsa galibiyet/mağlubiyet ve sayı
            val skor = mac.skor
            if (mac.teamA.isNotBlank()) {
                val tk = AdKarsilastirma.anahtar(mac.teamA)
                val b = takimlar.getOrPut(tk) { TakimBirikim(mac.teamA) }
                b.mac++
                if (skor != null) {
                    b.a += skor.ev
                    b.y += skor.deplasman
                    if (skor.ev > skor.deplasman) b.g++ else if (skor.deplasman > skor.ev) b.m++
                }
            }
            if (mac.teamB.isNotBlank()) {
                val tk = AdKarsilastirma.anahtar(mac.teamB)
                val b = takimlar.getOrPut(tk) { TakimBirikim(mac.teamB) }
                b.mac++
                if (skor != null) {
                    b.a += skor.deplasman
                    b.y += skor.ev
                    if (skor.deplasman > skor.ev) b.g++ else if (skor.ev > skor.deplasman) b.m++
                }
            }
        }

        val partnerListesi = partnerSayac.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { partnerGorunen[it.key] ?: it.key })
            .map { PartnerSayisi(partnerGorunen[it.key] ?: it.key, it.value) }

        val takimListesi = takimlar.values
            .sortedWith(compareByDescending<TakimBirikim> { it.mac }.thenByDescending { it.g }.thenBy { it.gorunenAd })
            .map {
                TakimSonucOzeti(
                    takimAdi = it.gorunenAd,
                    macSayisi = it.mac,
                    galibiyet = it.g,
                    maglubiyet = it.m,
                    atilanSayi = it.a,
                    yenenSayi = it.y,
                )
            }

        return KisiselIstatistik(
            hakemAdi = hakemAdi,
            toplamHakemMaci = hakemMaclarim.size,
            toplamMasaMaci = masaMaclarim.size,
            birinciHakemMaci = p1,
            ikinciHakemMaci = p2,
            ucuncuHakemMaci = p3,
            ligDagilimi = ligSayac.entries.sortedByDescending { it.value }.associate { it.key to it.value },
            ayDagilimi = aySayac.toSortedMap(),
            salonDagilimi = salonSayac.entries.sortedByDescending { it.value }.associate { it.key to it.value },
            enSikPartnerler = partnerListesi,
            takimSonuclari = takimListesi,
        )
    }
}
