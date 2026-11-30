package com.flugel.duduk.domain

import java.time.YearMonth
import kotlin.math.roundToInt

/**
 * Ben (kişisel profil) ekranı için aylık grafik veri noktası.
 * Tüm tutarlar yalnız ücreti tanımlı maçlardan toplanır; tanımsızlar sıfır sayılmaz.
 */
data class AylikGrafikNoktasi(
    val donem: String,
    val kisaEtiket: String,
    val uzunEtiket: String,
    val hakemMaci: Int,
    val masaMaci: Int,
    val toplamMac: Int,
    val tanimliMac: Int,
    val tanimsizMac: Int,
    val kesinToplamTl: Int,
)

/** Hakem/masa görev rolü dağılım satırı. */
data class RolDagilimKalemi(
    val etiket: String,
    val sayi: Int,
    val yuzde: Int,
    val oran: Float,
)

/** Aylık maç veya kazanç hedefi ilerleme özeti. */
data class HedefIlerlemesi(
    val mevcut: Int,
    val hedef: Int,
    val oran: Float,
    val gercekYuzde: Int,
    val tamamlandi: Boolean,
)

/** Sezonluk kazancın hakem ve masa rollerine göre dökümü. */
data class SezonKazancDagilimi(
    val hakemMacSayisi: Int,
    val hakemTanimliSayisi: Int,
    val hakemToplamTl: Int,
    val masaMacSayisi: Int,
    val masaTanimliSayisi: Int,
    val masaToplamTl: Int,
    val ortalamaTanimliUcretTl: Int?,
    val enYuksekMacUcretiTl: Int?,
)

/** Ben ekranının tüm türetilmiş özetleri. */
data class BenEkranOzeti(
    val buAyDonemi: String,
    val buAyEtiketi: String,
    val toplamGorev: Int,
    val buAyMacSayisi: Int,
    val buAyHakemMaci: Int,
    val buAyMasaMaci: Int,
    val buAyKazancTl: Int?,
    val buAyTanimliMacSayisi: Int,
    val buAyTanimsizMacSayisi: Int,
    val ortalamaUcretTl: Int?,
    val enYuksekMacUcretiTl: Int?,
    val enCokLig: Pair<String, Int>?,
    val enCokSalon: Pair<String, Int>?,
    val enCokPartner: PartnerSayisi?,
    val enYogunAy: AylikGrafikNoktasi?,
    val aylikGrafik: List<AylikGrafikNoktasi>,
    val rolDagilimi: List<RolDagilimKalemi>,
    val sezonKazancDagilimi: SezonKazancDagilimi?,
    val aylikMacHedefi: HedefIlerlemesi?,
    val aylikKazancHedefi: HedefIlerlemesi?,
)

/**
 * [KisiselIstatistik] ve [KazancRaporu] verilerinden Ben ekranı özetlerini,
 * aylık grafik serilerini, rol dağılımını ve isteğe bağlı hedef ilerlemelerini hesaplar.
 */
object BenOzetleri {
    private val AY_DESENI = Regex("""\d{4}-\d{2}""")

    private val KISA_AYLAR = listOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara",
    )

    private val UZUN_AYLAR = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık",
    )

    fun varsayilanBuAy(): String = YearMonth.now().toString()

    fun hesapla(
        istatistik: KisiselIstatistik,
        kazancRaporu: KazancRaporu?,
        buAy: String = varsayilanBuAy(),
        hedefAylikMac: Int? = null,
        hedefAylikKazancTl: Int? = null,
    ): BenEkranOzeti {
        val gecerliBuAy = buAy.takeIf { gecerliDonemMi(it) } ?: varsayilanBuAy()
        val aylikGrafik = aylikGrafikSerisi(istatistik, kazancRaporu)

        val buAyNoktasi = aylikGrafik.firstOrNull { it.donem == gecerliBuAy }
        val buAyMacSayisi = buAyNoktasi?.toplamMac ?: 0
        val buAyHakemMaci = buAyNoktasi?.hakemMaci ?: 0
        val buAyMasaMaci = buAyNoktasi?.masaMaci ?: 0
        val buAyKazancTl = if (kazancRaporu != null) (buAyNoktasi?.kesinToplamTl ?: 0) else null
        val buAyTanimliMacSayisi = buAyNoktasi?.tanimliMac ?: 0
        val buAyTanimsizMacSayisi = buAyNoktasi?.tanimsizMac ?: 0

        val sezonKazancDagilimi = kazancRaporu?.let { sezonKazancDagilimiHesapla(it) }
        val ortalamaUcretTl = sezonKazancDagilimi?.ortalamaTanimliUcretTl
        val enYuksekMacUcretiTl = sezonKazancDagilimi?.enYuksekMacUcretiTl

        val enCokLig = istatistik.ligDagilimi.entries.firstOrNull()?.let { it.key to it.value }
        val enCokSalon = istatistik.salonDagilimi.entries.firstOrNull()?.let { it.key to it.value }
        val enCokPartner = istatistik.enSikPartnerler.firstOrNull()
        val enYogunAy = aylikGrafik.maxWithOrNull(
            compareBy<AylikGrafikNoktasi> { it.toplamMac }.thenBy { it.donem },
        )

        val rolDagilimi = rolDagilimiHesapla(istatistik)
        val toplamGorev = istatistik.toplamHakemMaci + istatistik.toplamMasaMaci

        val macHedefi = hedefHesapla(mevcut = buAyMacSayisi, hedef = hedefAylikMac)
        val kazancHedefi = if (buAyKazancTl != null) {
            hedefHesapla(mevcut = buAyKazancTl, hedef = hedefAylikKazancTl)
        } else {
            hedefHesapla(mevcut = 0, hedef = hedefAylikKazancTl)
        }

        return BenEkranOzeti(
            buAyDonemi = gecerliBuAy,
            buAyEtiketi = donemUzunEtiketi(gecerliBuAy),
            toplamGorev = toplamGorev,
            buAyMacSayisi = buAyMacSayisi,
            buAyHakemMaci = buAyHakemMaci,
            buAyMasaMaci = buAyMasaMaci,
            buAyKazancTl = buAyKazancTl,
            buAyTanimliMacSayisi = buAyTanimliMacSayisi,
            buAyTanimsizMacSayisi = buAyTanimsizMacSayisi,
            ortalamaUcretTl = ortalamaUcretTl,
            enYuksekMacUcretiTl = enYuksekMacUcretiTl,
            enCokLig = enCokLig,
            enCokSalon = enCokSalon,
            enCokPartner = enCokPartner,
            enYogunAy = enYogunAy,
            aylikGrafik = aylikGrafik,
            rolDagilimi = rolDagilimi,
            sezonKazancDagilimi = sezonKazancDagilimi,
            aylikMacHedefi = macHedefi,
            aylikKazancHedefi = kazancHedefi,
        )
    }

    /** Kronolojik "YYYY-MM" aylık maç + kazanç serisi üretir. */
    fun aylikGrafikSerisi(
        istatistik: KisiselIstatistik,
        kazancRaporu: KazancRaporu?,
    ): List<AylikGrafikNoktasi> {
        val kazancAylik = kazancRaporu?.aylikOzetler
            ?.filter { gecerliDonemMi(it.donem) }
            ?.associateBy { it.donem }
            .orEmpty()

        val kayitlarByAy = kazancRaporu?.macKayitlari
            ?.groupBy { it.mac.date.take(7) }
            ?.filterKeys { gecerliDonemMi(it) }
            .orEmpty()

        val tumDonemler = buildSet {
            istatistik.ayDagilimi.keys.filterTo(this) { gecerliDonemMi(it) }
            addAll(kazancAylik.keys)
            addAll(kayitlarByAy.keys)
        }.sorted()

        if (tumDonemler.isEmpty()) return emptyList()

        val farkliYillar = tumDonemler.map { it.substring(0, 4) }.toSet().size > 1

        return tumDonemler.map { donem ->
            val kazancOzet = kazancAylik[donem]
            val ayKayitlari = kayitlarByAy[donem].orEmpty()

            val hakemFromIstatistik = istatistik.ayDagilimi[donem]
            val hakemFromKayit = if (ayKayitlari.isNotEmpty()) {
                ayKayitlari.count { it.rol == GorevRolu.HAKEM }
            } else {
                null
            }
            val hakemMaci = hakemFromIstatistik ?: hakemFromKayit ?: 0

            val masaFromKayit = if (ayKayitlari.isNotEmpty()) {
                ayKayitlari.count { it.rol == GorevRolu.MASA }
            } else {
                null
            }
            val toplamKazancMac = kazancOzet?.toplamMacSayisi ?: ayKayitlari.size
            val masaMaci = masaFromKayit ?: (toplamKazancMac - hakemMaci).coerceAtLeast(0)
            val toplamMac = maxOf(hakemMaci + masaMaci, toplamKazancMac)

            val tanimliMac = kazancOzet?.tanimliMacSayisi ?: ayKayitlari.count { !it.ucretTanimsiz }
            val tanimsizMac = kazancOzet?.tanimsizMacSayisi ?: ayKayitlari.count { it.ucretTanimsiz }
            val kesinToplamTl = kazancOzet?.kesinToplamTl ?: ayKayitlari.sumOf { it.tutarTl ?: 0 }

            AylikGrafikNoktasi(
                donem = donem,
                kisaEtiket = donemKisaEtiketi(donem, yilGoster = farkliYillar),
                uzunEtiket = donemUzunEtiketi(donem),
                hakemMaci = hakemMaci,
                masaMaci = masaMaci,
                toplamMac = toplamMac,
                tanimliMac = tanimliMac,
                tanimsizMac = tanimsizMac,
                kesinToplamTl = kesinToplamTl,
            )
        }
    }

    /** 1./2./3. Hakem ve Masa Görevlisi oranlarını hesaplar. */
    fun rolDagilimiHesapla(istatistik: KisiselIstatistik): List<RolDagilimKalemi> {
        val toplam = istatistik.toplamHakemMaci + istatistik.toplamMasaMaci
        val ham = listOf(
            "1. Hakem" to istatistik.birinciHakemMaci,
            "2. Hakem" to istatistik.ikinciHakemMaci,
            "3. Hakem" to istatistik.ucuncuHakemMaci,
            "Masa Görevlisi" to istatistik.toplamMasaMaci,
        )
        return ham.map { (etiket, sayi) ->
            val oran = if (toplam > 0) (sayi.toFloat() / toplam.toFloat()).coerceIn(0f, 1f) else 0f
            val yuzde = if (toplam > 0) ((sayi * 100f) / toplam.toFloat()).roundToInt() else 0
            RolDagilimKalemi(
                etiket = etiket,
                sayi = sayi,
                yuzde = yuzde,
                oran = oran,
            )
        }
    }

    /** Hedef değeri pozitifse ilerleme, null veya <= 0 ise null döndürür. */
    fun hedefHesapla(mevcut: Int, hedef: Int?): HedefIlerlemesi? {
        if (hedef == null || hedef <= 0) return null
        val guvenliMevcut = mevcut.coerceAtLeast(0)
        val oran = (guvenliMevcut.toFloat() / hedef.toFloat()).coerceIn(0f, 1f)
        val gercekYuzde = ((guvenliMevcut * 100f) / hedef.toFloat()).roundToInt()
        return HedefIlerlemesi(
            mevcut = guvenliMevcut,
            hedef = hedef,
            oran = oran,
            gercekYuzde = gercekYuzde,
            tamamlandi = guvenliMevcut >= hedef,
        )
    }

    /** Tam sayıyı nokta binlik ayıracı ile biçimler (ör. 5800 -> "5.800"). */
    fun tlBicimle(tutar: Int): String {
        val negatif = tutar < 0
        val rakamlar = kotlin.math.abs(tutar.toLong()).toString()
        val sonuc = buildString {
            for (i in rakamlar.indices) {
                if (i > 0 && (rakamlar.length - i) % 3 == 0) append('.')
                append(rakamlar[i])
            }
        }
        return if (negatif) "-$sonuc" else sonuc
    }

    /** Grafik çubuğu üstü için kompakt tutar etiketi (ör. 5800 -> "5,8B", 850 -> "850"). */
    fun kisaTlBicimle(tutar: Int): String {
        if (tutar < 1000) return tutar.toString()
        val bin = tutar / 1000.0
        val yuvarlanmis = (bin * 10.0).roundToInt() / 10.0
        val tam = yuvarlanmis.toInt()
        return if (yuvarlanmis == tam.toDouble()) {
            "${tam}B"
        } else {
            val ondalik = ((yuvarlanmis - tam) * 10.0).roundToInt()
            "$tam,${ondalik}B"
        }
    }

    fun donemKisaEtiketi(donem: String, yilGoster: Boolean = false): String {
        val ayIndeksi = ayIndeksi(donem) ?: return donem
        val kisa = KISA_AYLAR[ayIndeksi]
        return if (yilGoster) "$kisa '${donem.substring(2, 4)}" else kisa
    }

    fun donemUzunEtiketi(donem: String): String {
        val ayIndeksi = ayIndeksi(donem) ?: return donem
        return "${UZUN_AYLAR[ayIndeksi]} ${donem.substring(0, 4)}"
    }

    private fun sezonKazancDagilimiHesapla(rapor: KazancRaporu): SezonKazancDagilimi {
        val sz = rapor.sezonOzeti
        val hakemler = rapor.macKayitlari.filter { it.rol == GorevRolu.HAKEM }
        val masalar = rapor.macKayitlari.filter { it.rol == GorevRolu.MASA }

        val ortalama = if (sz.tanimliMacSayisi > 0) {
            (sz.kesinToplamTl.toDouble() / sz.tanimliMacSayisi.toDouble()).roundToInt()
        } else {
            null
        }
        val enYuksek = rapor.macKayitlari.mapNotNull { it.tutarTl }.maxOrNull()

        return SezonKazancDagilimi(
            hakemMacSayisi = hakemler.size,
            hakemTanimliSayisi = hakemler.count { !it.ucretTanimsiz },
            hakemToplamTl = hakemler.sumOf { it.tutarTl ?: 0 },
            masaMacSayisi = masalar.size,
            masaTanimliSayisi = masalar.count { !it.ucretTanimsiz },
            masaToplamTl = masalar.sumOf { it.tutarTl ?: 0 },
            ortalamaTanimliUcretTl = ortalama,
            enYuksekMacUcretiTl = enYuksek,
        )
    }

    private fun gecerliDonemMi(donem: String): Boolean =
        AY_DESENI.matches(donem) && ayIndeksi(donem) != null

    private fun ayIndeksi(donem: String): Int? {
        if (!AY_DESENI.matches(donem)) return null
        val ay = donem.substring(5, 7).toIntOrNull() ?: return null
        return if (ay in 1..12) ay - 1 else null
    }
}
