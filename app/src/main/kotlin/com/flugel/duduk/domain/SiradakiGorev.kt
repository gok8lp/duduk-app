package com.flugel.duduk.domain

import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Maçlarım sekmesinin üstündeki "Sıradaki görev" kahraman kartı için saf domain modeli.
 */
data class SiradakiGorev(
    val mac: ArsivMaci,
    val macZamani: LocalDateTime,
    val tarihEtiketi: String,
    val geriSayimMetni: String,
    val kalanGun: Int,
    val gununToplamGorevSayisi: Int,
    val ayniGunkuDigerMaclar: List<ArsivMaci>,
    val rolEtiketi: String,
    val suruyorMu: Boolean,
)

/**
 * Kullanıcının etkin ve aktif/gelecek maçları arasından en yakın sıradaki görevi seçer,
 * aynı günkü diğer görevleri ve Europe/Istanbul saat diliminde tarih/geri sayım metinlerini üretir.
 */
object SiradakiGorevHesaplayici {
    val TR_SAAT_DILIMI: ZoneId = HatirlatmaHesaplayici.TR_SAAT_DILIMI
    const val SURUYOR_PENCERE_SAAT: Long = 2L

    private val TR_AYLAR = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık",
    )

    /**
     * [hakemAdi] için etkin, skoru henüz girilmemiş ve [simdi]'ye göre gelecekte olan
     * (veya başlangıç saatinden itibaren en fazla [SURUYOR_PENCERE_SAAT] saat geçmiş) en yakın maçı seçer.
     */
    fun sec(
        maclar: Collection<ArsivMaci>,
        hakemAdi: String,
        simdi: LocalDateTime = LocalDateTime.now(TR_SAAT_DILIMI),
    ): SiradakiGorev? {
        if (hakemAdi.isBlank()) return null

        val benimEtkinMaclar = maclar.filter { it.etkin && it.gorevliMi(hakemAdi) }
        if (benimEtkinMaclar.isEmpty()) return null

        val zamanliMaclar = benimEtkinMaclar.mapNotNull { mac ->
            HatirlatmaHesaplayici.macZamani(mac)?.let { zaman -> mac to zaman }
        }

        val siradaki = zamanliMaclar
            .filter { (mac, zaman) ->
                mac.skor == null && !simdi.isAfter(zaman.plusHours(SURUYOR_PENCERE_SAAT))
            }
            .minWithOrNull(
                compareBy<Pair<ArsivMaci, LocalDateTime>> { it.second }
                    .thenBy { it.first.matchNumber }
                    .thenBy { it.first.anahtar },
            ) ?: return null

        val (secilenMac, macZamani) = siradaki
        val geriSayim = geriSayimMetni(macZamani = macZamani, simdi = simdi) ?: return null

        val macTarihi = macZamani.toLocalDate()
        val bugun = simdi.toLocalDate()
        val gunIso = macTarihi.toString()

        val gununTumGorevleri = benimEtkinMaclar
            .filter { it.date.trim().take(10) == gunIso }
            .sortedWith(
                compareBy<ArsivMaci> { HatirlatmaHesaplayici.macZamani(it) ?: LocalDateTime.MAX }
                    .thenBy { it.time }
                    .thenBy { it.matchNumber }
                    .thenBy { it.anahtar },
            )

        val digerMaclar = gununTumGorevleri.filter { it.anahtar != secilenMac.anahtar }
        val kalanGun = ChronoUnit.DAYS.between(bugun, macTarihi).toInt().coerceAtLeast(0)
        val rol = secilenMac.hakemPozisyonu(hakemAdi)?.let { "$it. Hakem" } ?: "Masa"

        return SiradakiGorev(
            mac = secilenMac,
            macZamani = macZamani,
            tarihEtiketi = tarihEtiketi(macTarihi = macTarihi, bugun = bugun),
            geriSayimMetni = geriSayim,
            kalanGun = kalanGun,
            gununToplamGorevSayisi = gununTumGorevleri.size,
            ayniGunkuDigerMaclar = digerMaclar,
            rolEtiketi = rol,
            suruyorMu = !simdi.isBefore(macZamani),
        )
    }

    /** Maç tarihine göre kısa Türkçe etiket üretir ("Bugün", "Yarın", "Cumartesi", "12 Aralık"). */
    fun tarihEtiketi(
        macTarihi: LocalDate,
        bugun: LocalDate = LocalDate.now(TR_SAAT_DILIMI),
    ): String {
        val gunFarki = ChronoUnit.DAYS.between(bugun, macTarihi).toInt()
        return when (gunFarki) {
            0 -> "Bugün"
            1 -> "Yarın"
            -1 -> "Dün"
            in 2..6 -> turkceGunAdi(macTarihi.dayOfWeek)
            else -> "${macTarihi.dayOfMonth} ${TR_AYLAR[(macTarihi.monthValue - 1).coerceIn(0, 11)]}"
        }
    }

    /**
     * [simdi]'ye göre geri sayım metnini üretir:
     * - Maç öncesi: "1 gün 3 sa", "2 sa 15 dk", "45 dk"
     * - Maç başlangıç dakikası: "Başladı"
     * - Başlangıçtan 2 saat sonrasına kadar: "Sürüyor"
     * - 2 saatten sonra: null
     */
    fun geriSayimMetni(
        macZamani: LocalDateTime,
        simdi: LocalDateTime = LocalDateTime.now(TR_SAAT_DILIMI),
    ): String? {
        if (simdi.isBefore(macZamani)) {
            val toplamDakika = Duration.between(simdi, macZamani).toMinutes()
            if (toplamDakika == 0L) return "1 dk"

            val gun = toplamDakika / (24 * 60)
            val saat = (toplamDakika % (24 * 60)) / 60
            val dakika = toplamDakika % 60
            return when {
                gun > 0L && saat > 0L -> "$gun gün $saat sa"
                gun > 0L -> "$gun gün"
                saat > 0L && dakika > 0L -> "$saat sa $dakika dk"
                saat > 0L -> "$saat sa"
                else -> "$dakika dk"
            }
        }

        if (simdi.isAfter(macZamani.plusHours(SURUYOR_PENCERE_SAAT))) {
            return null
        }

        val gecenDakika = Duration.between(macZamani, simdi).toMinutes()
        return if (gecenDakika == 0L) "Başladı" else "Sürüyor"
    }

    private fun turkceGunAdi(gun: DayOfWeek): String = when (gun) {
        DayOfWeek.MONDAY -> "Pazartesi"
        DayOfWeek.TUESDAY -> "Salı"
        DayOfWeek.WEDNESDAY -> "Çarşamba"
        DayOfWeek.THURSDAY -> "Perşembe"
        DayOfWeek.FRIDAY -> "Cuma"
        DayOfWeek.SATURDAY -> "Cumartesi"
        DayOfWeek.SUNDAY -> "Pazar"
    }
}
