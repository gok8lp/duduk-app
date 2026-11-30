package com.flugel.duduk.domain

import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.ArsivMaci
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

/**
 * Tekil dağılım dilimi/çubuğu (lig, salon, rol vb.).
 */
data class DagilimDilimi(
    val etiket: String,
    val sayi: Int,
    val oran: Float,
    val yuzde: Int,
    val digerMi: Boolean = false,
)

/**
 * Haftanın günü bazlı görev dağılımı (Pazartesi–Pazar).
 */
data class GunDagilimKalemi(
    val gun: DayOfWeek,
    val kisaEtiket: String,
    val tamEtiket: String,
    val sayi: Int,
    val hakemMaci: Int,
    val masaMaci: Int,
    val oran: Float,
    val yuzde: Int,
)

/**
 * Sezon içi aylık görev yoğunluğu (Eylül–Haziran kronolojik sıra).
 */
data class SezonAylikSayi(
    val donem: String,
    val kisaEtiket: String,
    val uzunEtiket: String,
    val toplamMac: Int,
    val hakemMaci: Int,
    val masaMaci: Int,
)

/**
 * Kullanıcının birlikte en çok görev yaptığı hakem özeti.
 */
data class BirlikteHakemOzeti(
    val anahtar: String,
    val hakemAdi: String,
    val birlikteMacSayisi: Int,
    val sonBirlikteMacTarihi: String?,
)

/**
 * Verilen sezon veya tarih aralığı için kullanıcının genişletilmiş sezon istatistiği.
 */
data class SezonDagilimi(
    val hakemAdi: String,
    val sezonEtiketi: String,
    val baslangicTarihi: LocalDate?,
    val bitisTarihi: LocalDate?,
    val toplamMac: Int,
    val hakemMacSayisi: Int,
    val masaMacSayisi: Int,
    val farkliLigSayisi: Int,
    val farkliSalonSayisi: Int,
    val farkliPartnerSayisi: Int,
    val ligDagilimi: List<DagilimDilimi>,
    val salonDagilimi: List<DagilimDilimi>,
    val rolDagilimi: List<DagilimDilimi>,
    val haftaninGunuDagilimi: List<GunDagilimKalemi>,
    val aylikDagilim: List<SezonAylikSayi>,
    val birlikteHakemler: List<BirlikteHakemOzeti>,
    val enYogunGun: GunDagilimKalemi?,
    val enYogunAy: SezonAylikSayi?,
)

/**
 * Sezonluk genişletilmiş dağılım istatistiklerini hesaplayan saf Kotlin hesaplayıcı.
 * Android bağımlılığı içermez; JVM birim testlerinde doğrudan çalışır.
 */
object SezonDagilimiHesaplayici {

    const val SALON_UST_SINIRI = 8
    const val DIGER_ETIKETI = "Diğer"
    const val BELIRTILMEMIS_ETIKETI = "Belirtilmemiş"

    private val SEZON_IKI_YIL = Regex("""^\s*(\d{4})\s*[-/]\s*(\d{4})\s*$""")
    private val SEZON_TEK_YIL = Regex("""^\s*(\d{4})\s*$""")

    private val KISA_AYLAR = listOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara",
    )

    private val UZUN_AYLAR = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık",
    )

    private val GUN_ETIKETLERI = listOf(
        Triple(DayOfWeek.MONDAY, "Pzt", "Pazartesi"),
        Triple(DayOfWeek.TUESDAY, "Sal", "Salı"),
        Triple(DayOfWeek.WEDNESDAY, "Çar", "Çarşamba"),
        Triple(DayOfWeek.THURSDAY, "Per", "Perşembe"),
        Triple(DayOfWeek.FRIDAY, "Cum", "Cuma"),
        Triple(DayOfWeek.SATURDAY, "Cmt", "Cumartesi"),
        Triple(DayOfWeek.SUNDAY, "Paz", "Pazar"),
    )

    private val TURKCE_OZEL_HARFLER = setOf('Ç', 'Ğ', 'İ', 'Ö', 'Ş', 'Ü', 'ç', 'ğ', 'ı', 'ö', 'ş', 'ü')

    /**
     * `"2026-2027"` biçimindeki sezon metnini `[Eylül 1, Haziran 30]` tarih aralığına çevirir.
     */
    fun sezonTarihAraligi(sezon: String?): Pair<LocalDate, LocalDate>? {
        val temiz = sezon?.trim().orEmpty()
        if (temiz.isEmpty()) return null

        val ikiYil = SEZON_IKI_YIL.matchEntire(temiz)
        if (ikiYil != null) {
            val basYil = ikiYil.groupValues[1].toIntOrNull() ?: return null
            val bitYil = ikiYil.groupValues[2].toIntOrNull() ?: return null
            if (bitYil < basYil) return null
            return LocalDate.of(basYil, 9, 1) to LocalDate.of(bitYil, 6, 30)
        }

        val tekYil = SEZON_TEK_YIL.matchEntire(temiz)
        if (tekYil != null) {
            val basYil = tekYil.groupValues[1].toIntOrNull() ?: return null
            return LocalDate.of(basYil, 9, 1) to LocalDate.of(basYil + 1, 6, 30)
        }

        return null
    }

    /** Bir tarihin ait olduğu basketbol sezonunu döndürür (Eylül–Ağustos döngüsü). */
    fun sezonEtiketi(tarih: LocalDate): String {
        val basYil = if (tarih.monthValue >= 9) tarih.year else tarih.year - 1
        return "$basYil-${basYil + 1}"
    }

    /** Kullanıcının etkin maçlarından mevcut sezon etiketlerini yenisinden eskiye döndürür. */
    fun mevcutSezonlariBul(
        maclar: Collection<ArsivMaci>,
        hakemAdi: String,
    ): List<String> {
        if (hakemAdi.isBlank()) return emptyList()
        return maclar
            .asSequence()
            .filter { it.etkin && it.gorevliMi(hakemAdi) }
            .mapNotNull { tarihAyristir(it.date) }
            .map { sezonEtiketi(it) }
            .distinct()
            .sortedDescending()
            .toList()
    }

    /**
     * Verilen sezon veya tarih aralığında kullanıcının maçlarından tüm sezon dağılımlarını hesaplar.
     *
     * - [sezon] verildiğinde (ör. `"2026-2027"`), tarih aralığı Eylül 1 – Haziran 30 olur.
     * - [baslangicTarihi] veya [bitisTarihi] verilirse ilgili sınırın yerine geçer.
     * - Hem [sezon] hem tarihler null ise kullanıcının tüm etkin maçları kapsanır.
     */
    fun hesapla(
        maclar: Collection<ArsivMaci>,
        hakemAdi: String,
        sezon: String? = null,
        baslangicTarihi: LocalDate? = null,
        bitisTarihi: LocalDate? = null,
    ): SezonDagilimi {
        val sezonAraligi = sezonTarihAraligi(sezon)
        val etkinBaslangic = baslangicTarihi ?: sezonAraligi?.first
        val etkinBitis = bitisTarihi ?: sezonAraligi?.second
        val aralikSinirli = etkinBaslangic != null || etkinBitis != null

        val gosterilenSezon = when {
            !sezon.isNullOrBlank() && baslangicTarihi == null && bitisTarihi == null -> sezon.trim()
            etkinBaslangic != null && etkinBitis != null -> "${tarihKisa(etkinBaslangic)} – ${tarihKisa(etkinBitis)}"
            else -> "Tüm Kayıtlar"
        }

        if (hakemAdi.isBlank()) {
            val bosAylar = aylikSeriOlustur(sezon, etkinBaslangic, etkinBitis, emptyList(), emptyMap(), emptyMap())
            return bosSonuc(hakemAdi, gosterilenSezon, etkinBaslangic, etkinBitis, bosAylar)
        }

        val eslesenMaclar = mutableListOf<Pair<ArsivMaci, LocalDate?>>()
        for (mac in maclar) {
            if (!mac.etkin || !mac.gorevliMi(hakemAdi)) continue
            val tarih = tarihAyristir(mac.date)
            if (aralikSinirli) {
                if (tarih == null) continue
                if (etkinBaslangic != null && tarih.isBefore(etkinBaslangic)) continue
                if (etkinBitis != null && tarih.isAfter(etkinBitis)) continue
            }
            eslesenMaclar += mac to tarih
        }

        val toplamMac = eslesenMaclar.size
        if (toplamMac == 0) {
            val bosAylar = aylikSeriOlustur(sezon, etkinBaslangic, etkinBitis, emptyList(), emptyMap(), emptyMap())
            return bosSonuc(hakemAdi, gosterilenSezon, etkinBaslangic, etkinBitis, bosAylar)
        }

        val ligSayac = mutableMapOf<String, Int>()
        val ligAdlari = mutableMapOf<String, String>()
        val salonSayac = mutableMapOf<String, Int>()
        val salonAdlari = mutableMapOf<String, String>()

        var p1 = 0
        var p2 = 0
        var p3 = 0
        var masaSayisi = 0
        var hakemMacSayisi = 0

        val gunToplam = mutableMapOf<DayOfWeek, Int>()
        val gunHakem = mutableMapOf<DayOfWeek, Int>()
        val gunMasa = mutableMapOf<DayOfWeek, Int>()

        val ayHakem = mutableMapOf<String, Int>()
        val ayMasa = mutableMapOf<String, Int>()
        val tarihler = mutableListOf<LocalDate>()

        val partnerSayac = mutableMapOf<String, Int>()
        val partnerAdlari = mutableMapOf<String, String>()
        val partnerSonTarih = mutableMapOf<String, Pair<LocalDate?, String>>()

        for ((mac, tarih) in eslesenMaclar) {
            val poz = mac.hakemPozisyonu(hakemAdi)
            val hakemMi = poz != null
            if (hakemMi) {
                hakemMacSayisi++
                when (poz) {
                    1 -> p1++
                    2 -> p2++
                    3 -> p3++
                }
            } else {
                masaSayisi++
            }

            // Lig normalizasyonu
            val hamLig = mac.league.trim().ifBlank { mac.matchType.trim() }.ifBlank { BELIRTILMEMIS_ETIKETI }
            val ligKey = AdKarsilastirma.katla(hamLig).ifBlank { hamLig }
            ligAdlari[ligKey] = dahaIyiYazimSec(ligAdlari[ligKey], hamLig)
            ligSayac[ligKey] = (ligSayac[ligKey] ?: 0) + 1

            // Salon normalizasyonu
            val hamSalon = mac.hall.trim().ifBlank { BELIRTILMEMIS_ETIKETI }
            val salonKey = AdKarsilastirma.katla(hamSalon).ifBlank { hamSalon }
            salonAdlari[salonKey] = dahaIyiYazimSec(salonAdlari[salonKey], hamSalon)
            salonSayac[salonKey] = (salonSayac[salonKey] ?: 0) + 1

            if (tarih != null) {
                tarihler += tarih
                val gun = tarih.dayOfWeek
                gunToplam[gun] = (gunToplam[gun] ?: 0) + 1
                if (hakemMi) {
                    gunHakem[gun] = (gunHakem[gun] ?: 0) + 1
                } else {
                    gunMasa[gun] = (gunMasa[gun] ?: 0) + 1
                }

                val ayKey = YearMonth.from(tarih).toString()
                if (hakemMi) {
                    ayHakem[ayKey] = (ayHakem[ayKey] ?: 0) + 1
                } else {
                    ayMasa[ayKey] = (ayMasa[ayKey] ?: 0) + 1
                }
            }

            // Birlikte görev yapılan hakemler: yalnız sahadaki hakem görevlerinde diğer hakemler sayılır;
            // AdKarsilastirma.ayniKisi ile kullanıcı (ve takma/hatalı yazımları) kesinlikle hariç tutulur.
            if (hakemMi) {
                val buMacPartnerleri = HashSet<String>()
                for (hamPartner in mac.hakemListesi) {
                    val temizPartner = hamPartner.trim()
                    if (temizPartner.isEmpty()) continue
                    if (AdKarsilastirma.ayniKisi(hakemAdi, temizPartner)) continue

                    val pKey = AdKarsilastirma.katla(temizPartner)
                    if (pKey.isEmpty() || !buMacPartnerleri.add(pKey)) continue

                    val standartAd = AdKarsilastirma.anahtar(temizPartner)
                    partnerAdlari[pKey] = dahaIyiYazimSec(partnerAdlari[pKey], standartAd)
                    partnerSayac[pKey] = (partnerSayac[pKey] ?: 0) + 1

                    val adayTarihStr = tarih?.toString() ?: mac.date.trim()
                    val adaySira = "$adayTarihStr ${mac.time.trim()}"
                    val mevcut = partnerSonTarih[pKey]
                    if (mevcut == null) {
                        partnerSonTarih[pKey] = tarih to adaySira
                    } else {
                        val dahaYeni = when {
                            tarih != null && mevcut.first != null -> {
                                tarih.isAfter(mevcut.first) || (tarih == mevcut.first && adaySira > mevcut.second)
                            }
                            tarih != null && mevcut.first == null -> true
                            else -> adaySira > mevcut.second
                        }
                        if (dahaYeni) {
                            partnerSonTarih[pKey] = tarih to adaySira
                        }
                    }
                }
            }
        }

        val ligDagilimi = ligSayac.entries
            .map { (k, adet) -> (ligAdlari[k] ?: k) to adet }
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
            .map { (ad, adet) -> dilimOlustur(ad, adet, toplamMac) }

        val tumSalonlar = salonSayac.entries
            .map { (k, adet) -> (salonAdlari[k] ?: k) to adet }
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })

        val salonDagilimi = if (tumSalonlar.size > SALON_UST_SINIRI) {
            val ilkSekiz = tumSalonlar.take(SALON_UST_SINIRI).map { (ad, adet) ->
                dilimOlustur(ad, adet, toplamMac)
            }
            val digerToplam = tumSalonlar.drop(SALON_UST_SINIRI).sumOf { it.second }
            ilkSekiz + dilimOlustur(DIGER_ETIKETI, digerToplam, toplamMac, digerMi = true)
        } else {
            tumSalonlar.map { (ad, adet) -> dilimOlustur(ad, adet, toplamMac) }
        }

        val rolDagilimi = listOf(
            "1. Hakem" to p1,
            "2. Hakem" to p2,
            "3. Hakem" to p3,
            "Masa Görevlisi" to masaSayisi,
        ).map { (ad, adet) -> dilimOlustur(ad, adet, toplamMac) }

        val gunPayda = tarihler.size.coerceAtLeast(1)
        val haftaninGunuDagilimi = GUN_ETIKETLERI.map { (gun, kisa, tam) ->
            val sayi = gunToplam[gun] ?: 0
            GunDagilimKalemi(
                gun = gun,
                kisaEtiket = kisa,
                tamEtiket = tam,
                sayi = sayi,
                hakemMaci = gunHakem[gun] ?: 0,
                masaMaci = gunMasa[gun] ?: 0,
                oran = if (tarihler.isNotEmpty()) (sayi.toFloat() / gunPayda.toFloat()).coerceIn(0f, 1f) else 0f,
                yuzde = if (tarihler.isNotEmpty()) ((sayi * 100f) / gunPayda.toFloat()).roundToInt() else 0,
            )
        }

        val aylikDagilim = aylikSeriOlustur(
            sezon = sezon,
            baslangicTarihi = etkinBaslangic,
            bitisTarihi = etkinBitis,
            tarihler = tarihler,
            ayHakem = ayHakem,
            ayMasa = ayMasa,
        )

        val birlikteHakemler = partnerSayac.entries
            .map { (k, adet) ->
                val sonTarih = partnerSonTarih[k]?.first?.toString()
                BirlikteHakemOzeti(
                    anahtar = k,
                    hakemAdi = partnerAdlari[k] ?: k,
                    birlikteMacSayisi = adet,
                    sonBirlikteMacTarihi = sonTarih,
                )
            }
            .sortedWith(
                compareByDescending<BirlikteHakemOzeti> { it.birlikteMacSayisi }
                    .thenByDescending { it.sonBirlikteMacTarihi.orEmpty() }
                    .thenBy { it.hakemAdi },
            )

        val enYogunGun = haftaninGunuDagilimi.filter { it.sayi > 0 }.maxByOrNull { it.sayi }
        val enYogunAy = aylikDagilim.filter { it.toplamMac > 0 }.maxByOrNull { it.toplamMac }

        return SezonDagilimi(
            hakemAdi = hakemAdi,
            sezonEtiketi = gosterilenSezon,
            baslangicTarihi = etkinBaslangic,
            bitisTarihi = etkinBitis,
            toplamMac = toplamMac,
            hakemMacSayisi = hakemMacSayisi,
            masaMacSayisi = masaSayisi,
            farkliLigSayisi = ligSayac.size,
            farkliSalonSayisi = salonSayac.size,
            farkliPartnerSayisi = birlikteHakemler.size,
            ligDagilimi = ligDagilimi,
            salonDagilimi = salonDagilimi,
            rolDagilimi = rolDagilimi,
            haftaninGunuDagilimi = haftaninGunuDagilimi,
            aylikDagilim = aylikDagilim,
            birlikteHakemler = birlikteHakemler,
            enYogunGun = enYogunGun,
            enYogunAy = enYogunAy,
        )
    }

    /** `"YYYY-MM-DD"` tarihini `"DD.MM.YYYY"` biçimine çevirir. */
    fun tarihGosterim(isoTarih: String?): String {
        if (isoTarih.isNullOrBlank()) return "—"
        val parcalar = isoTarih.trim().split('-')
        return if (parcalar.size == 3 && parcalar[0].length == 4) {
            "${parcalar[2]}.${parcalar[1]}.${parcalar[0]}"
        } else {
            isoTarih
        }
    }

    private fun bosSonuc(
        hakemAdi: String,
        sezonEtiketi: String,
        baslangicTarihi: LocalDate?,
        bitisTarihi: LocalDate?,
        aylikDagilim: List<SezonAylikSayi>,
    ): SezonDagilimi = SezonDagilimi(
        hakemAdi = hakemAdi,
        sezonEtiketi = sezonEtiketi,
        baslangicTarihi = baslangicTarihi,
        bitisTarihi = bitisTarihi,
        toplamMac = 0,
        hakemMacSayisi = 0,
        masaMacSayisi = 0,
        farkliLigSayisi = 0,
        farkliSalonSayisi = 0,
        farkliPartnerSayisi = 0,
        ligDagilimi = emptyList(),
        salonDagilimi = emptyList(),
        rolDagilimi = listOf("1. Hakem", "2. Hakem", "3. Hakem", "Masa Görevlisi").map {
            DagilimDilimi(etiket = it, sayi = 0, oran = 0f, yuzde = 0)
        },
        haftaninGunuDagilimi = GUN_ETIKETLERI.map { (gun, kisa, tam) ->
            GunDagilimKalemi(
                gun = gun,
                kisaEtiket = kisa,
                tamEtiket = tam,
                sayi = 0,
                hakemMaci = 0,
                masaMaci = 0,
                oran = 0f,
                yuzde = 0,
            )
        },
        aylikDagilim = aylikDagilim,
        birlikteHakemler = emptyList(),
        enYogunGun = null,
        enYogunAy = null,
    )

    private fun dilimOlustur(
        etiket: String,
        sayi: Int,
        toplam: Int,
        digerMi: Boolean = false,
    ): DagilimDilimi {
        val oran = if (toplam > 0) (sayi.toFloat() / toplam.toFloat()).coerceIn(0f, 1f) else 0f
        val yuzde = if (toplam > 0) ((sayi * 100f) / toplam.toFloat()).roundToInt() else 0
        return DagilimDilimi(
            etiket = etiket,
            sayi = sayi,
            oran = oran,
            yuzde = yuzde,
            digerMi = digerMi,
        )
    }

    private fun aylikSeriOlustur(
        sezon: String?,
        baslangicTarihi: LocalDate?,
        bitisTarihi: LocalDate?,
        tarihler: List<LocalDate>,
        ayHakem: Map<String, Int>,
        ayMasa: Map<String, Int>,
    ): List<SezonAylikSayi> {
        val sezonAraligi = sezonTarihAraligi(sezon)
        val aylar: List<YearMonth> = when {
            baslangicTarihi != null && bitisTarihi != null && !bitisTarihi.isBefore(baslangicTarihi) -> {
                ayAraligi(YearMonth.from(baslangicTarihi), YearMonth.from(bitisTarihi))
            }
            sezonAraligi != null -> {
                ayAraligi(YearMonth.from(sezonAraligi.first), YearMonth.from(sezonAraligi.second))
            }
            tarihler.isNotEmpty() -> {
                val enYeni = tarihler.max()
                val basYil = if (enYeni.monthValue >= 9) enYeni.year else enYeni.year - 1
                ayAraligi(YearMonth.of(basYil, 9), YearMonth.of(basYil + 1, 6))
            }
            else -> {
                val simdi = YearMonth.now()
                val basYil = if (simdi.monthValue >= 9) simdi.year else simdi.year - 1
                ayAraligi(YearMonth.of(basYil, 9), YearMonth.of(basYil + 1, 6))
            }
        }

        return aylar.map { ym ->
            val donem = ym.toString()
            val h = ayHakem[donem] ?: 0
            val m = ayMasa[donem] ?: 0
            val idx = ym.monthValue - 1
            SezonAylikSayi(
                donem = donem,
                kisaEtiket = KISA_AYLAR[idx],
                uzunEtiket = "${UZUN_AYLAR[idx]} ${ym.year}",
                toplamMac = h + m,
                hakemMaci = h,
                masaMaci = m,
            )
        }
    }

    private fun ayAraligi(bas: YearMonth, bit: YearMonth): List<YearMonth> {
        val sonuc = mutableListOf<YearMonth>()
        var imlec = bas
        var guvenlik = 0
        while (!imlec.isAfter(bit) && guvenlik < 36) {
            sonuc += imlec
            imlec = imlec.plusMonths(1)
            guvenlik++
        }
        return sonuc
    }

    private fun tarihAyristir(isoTarih: String): LocalDate? = runCatching {
        val temiz = isoTarih.trim()
        if (temiz.length < 10) return null
        LocalDate.parse(temiz.substring(0, 10))
    }.getOrNull()

    private fun tarihKisa(tarih: LocalDate): String =
        "${tarih.dayOfMonth.toString().padStart(2, '0')}.${tarih.monthValue.toString().padStart(2, '0')}.${tarih.year}"

    private fun dahaIyiYazimSec(mevcut: String?, aday: String): String {
        if (mevcut == null) return aday
        val mevcutTurkce = mevcut.any { it in TURKCE_OZEL_HARFLER }
        val adayTurkce = aday.any { it in TURKCE_OZEL_HARFLER }
        return if (!mevcutTurkce && adayTurkce) aday else mevcut
    }
}
