package com.flugel.duduk.domain

import com.flugel.duduk.data.model.ArsivMaci
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Takvim ızgarasında veya hafta şeridinde tek bir günü temsil eder.
 */
data class TakvimGunu(
    val tarih: LocalDate,
    val iso: String,
    val ayIciMi: Boolean,
    val oncekiAyMi: Boolean,
    val sonrakiAyMi: Boolean,
    val bugunMu: Boolean,
    val maclar: List<ArsivMaci>,
    val macSayisi: Int = maclar.size,
)

/**
 * Pazartesi başlangıçlı 6x7 ay takvimi ızgarası ve ay özeti.
 */
data class TakvimAyIzgarasi(
    val yilAy: YearMonth,
    val baslik: String,
    val gunler: List<TakvimGunu>,
    val satirlar: List<List<TakvimGunu>>,
    val ayMaclari: List<ArsivMaci>,
    val ayMacSayisi: Int,
    val ayGorevGunSayisi: Int,
)

/**
 * Pazartesi başlangıçlı 7 günlük hafta görünümü.
 */
data class TakvimHafta(
    val baslangic: LocalDate,
    val bitis: LocalDate,
    val baslik: String,
    val gunler: List<TakvimGunu>,
    val haftaMaclari: List<ArsivMaci>,
    val haftaMacSayisi: Int,
)

/**
 * Saf Kotlin takvim hesaplayıcısı:
 * - Verilen ay ([YearMonth]) için Pazartesi başlangıçlı 6x7 (42 hücreli) gün ızgarası üretir.
 * - Verilen tarih için Pazartesi başlangıçlı 7 günlük hafta görünümü üretir.
 * - Kullanıcının etkin maçlarını (`date` = ISO `"yyyy-MM-dd"`) günlere yerleştirir ve ay/hafta özetini hesaplar.
 * - Tüm tarih varsayılanları `Europe/Istanbul` saat dilimini kullanır.
 */
object TakvimHesaplayici {
    val TR_SAAT_DILIMI: ZoneId = ZoneId.of("Europe/Istanbul")

    const val IZGARA_SATIR_SAYISI: Int = 6
    const val IZGARA_SUTUN_SAYISI: Int = 7
    const val IZGARA_TOPLAM_HUCRE: Int = IZGARA_SATIR_SAYISI * IZGARA_SUTUN_SAYISI

    val AY_ADLARI: List<String> = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık",
    )

    val AY_KISA_ADLARI: List<String> = listOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara",
    )

    val GUN_KISA_ADLARI: List<String> = listOf(
        "Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz",
    )

    val GUN_ADLARI: List<String> = listOf(
        "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar",
    )

    fun ayAdi(ay: Month): String = AY_ADLARI[ay.value - 1]

    fun ayKisaAdi(ay: Month): String = AY_KISA_ADLARI[ay.value - 1]

    fun ayBasligi(yilAy: YearMonth): String = "${ayAdi(yilAy.month)} ${yilAy.year}"

    fun gunKisaAdi(gun: DayOfWeek): String = GUN_KISA_ADLARI[gun.value - 1]

    fun gunAdi(gun: DayOfWeek): String = GUN_ADLARI[gun.value - 1]

    fun tarihBasligi(tarih: LocalDate): String =
        "${tarih.dayOfMonth} ${ayAdi(tarih.month)} ${tarih.year} ${gunAdi(tarih.dayOfWeek)}"

    fun tarihKisa(tarih: LocalDate): String =
        "${tarih.dayOfMonth} ${ayKisaAdi(tarih.month)}"

    /** ISO `"yyyy-MM-dd"` tarih metnini ayrıştırır; geçersizse null döner. */
    fun tarihAyristir(tarihMetni: String): LocalDate? = runCatching {
        val temiz = tarihMetni.trim()
        if (temiz.length < 10) return null
        LocalDate.parse(temiz.take(10))
    }.getOrNull()

    /**
     * Arşivdeki maçlar arasından yalnızca kullanıcının görevli olduğu etkin maçları süzer,
     * anahtara göre tekilleştirir ve tarih/saat artan sırada döndürür.
     */
    fun kullaniciMaclari(
        maclar: Collection<ArsivMaci>,
        kullaniciAdi: String,
    ): List<ArsivMaci> {
        if (kullaniciAdi.isBlank()) return emptyList()
        return maclar.asSequence()
            .filter { it.etkin && it.gorevliMi(kullaniciAdi) }
            .distinctBy { it.anahtar }
            .sortedWith(macKarsilastirici)
            .toList()
    }

    /**
     * Verilen [yilAy] için Pazartesi başlangıçlı 6x7 takvim ızgarasını oluşturur.
     * [kullaniciMaclari] içinde etkin olmayan maçlar varsa elenir; ay içi ve taşan günler işaretlenir.
     */
    fun ayIzgarasi(
        yilAy: YearMonth,
        kullaniciMaclari: Collection<ArsivMaci>,
        bugun: LocalDate = LocalDate.now(TR_SAAT_DILIMI),
    ): TakvimAyIzgarasi {
        val ayIlkGun = yilAy.atDay(1)
        val aySonGun = yilAy.atEndOfMonth()
        val oncekiAyGunSayisi = ayIlkGun.dayOfWeek.value - 1
        val izgaraBaslangic = ayIlkGun.minusDays(oncekiAyGunSayisi.toLong())

        val gunGruplari = gunlereGoreGrupla(kullaniciMaclari)

        val gunler = (0 until IZGARA_TOPLAM_HUCRE).map { indeks ->
            val tarih = izgaraBaslangic.plusDays(indeks.toLong())
            val iso = tarih.toString()
            val gunMaclari = gunGruplari[tarih].orEmpty()
            TakvimGunu(
                tarih = tarih,
                iso = iso,
                ayIciMi = !tarih.isBefore(ayIlkGun) && !tarih.isAfter(aySonGun),
                oncekiAyMi = tarih.isBefore(ayIlkGun),
                sonrakiAyMi = tarih.isAfter(aySonGun),
                bugunMu = tarih == bugun,
                maclar = gunMaclari,
                macSayisi = gunMaclari.size,
            )
        }

        val ayIciGunler = gunler.filter { it.ayIciMi }
        val ayMaclari = ayIciGunler.flatMap { it.maclar }
        val ayGorevGunSayisi = ayIciGunler.count { it.macSayisi > 0 }

        return TakvimAyIzgarasi(
            yilAy = yilAy,
            baslik = ayBasligi(yilAy),
            gunler = gunler,
            satirlar = gunler.chunked(IZGARA_SUTUN_SAYISI),
            ayMaclari = ayMaclari,
            ayMacSayisi = ayMaclari.size,
            ayGorevGunSayisi = ayGorevGunSayisi,
        )
    }

    /**
     * Tüm arşiv maçlarından önce [kullaniciAdi]'na ait olanları süzerek [ayIzgarasi] üretir.
     */
    fun ayIzgarasi(
        yilAy: YearMonth,
        tumMaclar: Collection<ArsivMaci>,
        kullaniciAdi: String,
        bugun: LocalDate = LocalDate.now(TR_SAAT_DILIMI),
    ): TakvimAyIzgarasi = ayIzgarasi(
        yilAy = yilAy,
        kullaniciMaclari = kullaniciMaclari(tumMaclar, kullaniciAdi),
        bugun = bugun,
    )

    /**
     * Verilen [referansTarih] gününün içinde bulunduğu Pazartesi–Pazar haftasını (7 gün) üretir.
     */
    fun hafta(
        referansTarih: LocalDate,
        kullaniciMaclari: Collection<ArsivMaci>,
        bugun: LocalDate = LocalDate.now(TR_SAAT_DILIMI),
    ): TakvimHafta {
        val baslangic = referansTarih.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val bitis = baslangic.plusDays(6)
        val referansAy = YearMonth.from(referansTarih)
        val gunGruplari = gunlereGoreGrupla(kullaniciMaclari)

        val gunler = (0 until IZGARA_SUTUN_SAYISI).map { indeks ->
            val tarih = baslangic.plusDays(indeks.toLong())
            val gunMaclari = gunGruplari[tarih].orEmpty()
            val gunAy = YearMonth.from(tarih)
            TakvimGunu(
                tarih = tarih,
                iso = tarih.toString(),
                ayIciMi = gunAy == referansAy,
                oncekiAyMi = gunAy.isBefore(referansAy),
                sonrakiAyMi = gunAy.isAfter(referansAy),
                bugunMu = tarih == bugun,
                maclar = gunMaclari,
                macSayisi = gunMaclari.size,
            )
        }

        val haftaMaclari = gunler.flatMap { it.maclar }
        return TakvimHafta(
            baslangic = baslangic,
            bitis = bitis,
            baslik = haftaBasligi(baslangic, bitis),
            gunler = gunler,
            haftaMaclari = haftaMaclari,
            haftaMacSayisi = haftaMaclari.size,
        )
    }

    /**
     * Tüm arşiv maçlarından önce [kullaniciAdi]'na ait olanları süzerek [hafta] görünümü üretir.
     */
    fun hafta(
        referansTarih: LocalDate,
        tumMaclar: Collection<ArsivMaci>,
        kullaniciAdi: String,
        bugun: LocalDate = LocalDate.now(TR_SAAT_DILIMI),
    ): TakvimHafta = hafta(
        referansTarih = referansTarih,
        kullaniciMaclari = kullaniciMaclari(tumMaclar, kullaniciAdi),
        bugun = bugun,
    )

    /** Belirli bir günün sıralı maçlarını döndürür. */
    fun gunMaclari(tarih: LocalDate, maclar: Collection<ArsivMaci>): List<ArsivMaci> =
        maclar.asSequence()
            .filter { it.etkin && tarihAyristir(it.date) == tarih }
            .distinctBy { it.anahtar }
            .sortedWith(macKarsilastirici)
            .toList()

    private fun haftaBasligi(baslangic: LocalDate, bitis: LocalDate): String = when {
        baslangic.year != bitis.year ->
            "${baslangic.dayOfMonth} ${ayKisaAdi(baslangic.month)} ${baslangic.year} – ${bitis.dayOfMonth} ${ayKisaAdi(bitis.month)} ${bitis.year}"
        baslangic.month != bitis.month ->
            "${baslangic.dayOfMonth} ${ayKisaAdi(baslangic.month)} – ${bitis.dayOfMonth} ${ayKisaAdi(bitis.month)} ${bitis.year}"
        else ->
            "${baslangic.dayOfMonth} – ${bitis.dayOfMonth} ${ayAdi(bitis.month)} ${bitis.year}"
    }

    private fun gunlereGoreGrupla(maclar: Collection<ArsivMaci>): Map<LocalDate, List<ArsivMaci>> {
        if (maclar.isEmpty()) return emptyMap()
        return maclar.asSequence()
            .filter { it.etkin }
            .distinctBy { it.anahtar }
            .mapNotNull { mac -> tarihAyristir(mac.date)?.let { it to mac } }
            .groupBy(keySelector = { it.first }, valueTransform = { it.second })
            .mapValues { (_, liste) -> liste.sortedWith(macKarsilastirici) }
    }

    private val macKarsilastirici: Comparator<ArsivMaci> =
        compareBy<ArsivMaci> { it.date.trim() }
            .thenBy { it.time.isBlank() }
            .thenBy { it.time.trim() }
            .thenBy { it.matchNumber }
            .thenBy { it.anahtar }
}
