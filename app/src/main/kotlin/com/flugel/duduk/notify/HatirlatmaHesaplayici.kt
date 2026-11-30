package com.flugel.duduk.notify

import com.flugel.duduk.data.model.ArsivMaci
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

enum class HatirlatmaTuru(val kod: String, val baslik: String) {
    BIR_GUN_ONCE("1GUN", "Yarın maçınız var"),
    MAC_GUNU_SABAH("SABAH", "Bugün maçınız var"),
    IKI_SAAT_ONCE("2SAAT", "Maçınıza 2 saat kaldı"),
}

data class HatirlatmaAdayi(
    val anahtar: String,
    val mac: ArsivMaci,
    val tur: HatirlatmaTuru,
    val kalanDakika: Long,
)

/**
 * Pil dostu tek-iş WorkManager planlaması için zamanlanmış hatırlatma kaydı.
 */
data class PlanliHatirlatma(
    val anahtar: String,
    val mac: ArsivMaci,
    val tur: HatirlatmaTuru,
    val gecikmeDakika: Long,
    val hedefZaman: LocalDateTime,
)

/**
 * Gelecek maçlar için 1 gün önce, maç günü sabah (varsayılan 08:30) ve 2 saat önce hatırlatmalarını hesaplar.
 *
 * Kurallar:
 * - Saat dilimi: [TR_SAAT_DILIMI] (`Europe/Istanbul`, kalıcı UTC+03:00, yaz/kış saati geçişi yok).
 * - Aynı maç ve hatırlatma türü için yinelenen bildirim gönderilmez ([hatirlatmaAnahtari]).
 * - Geçmiş zamanlı, skoru girilmiş, kaldırılmış veya yerine yeni kayıt gelmiş maçlar atlanır.
 * - Gece 23:00–07:00 arası sessiz saattir; [HatirlatmaTuru.MAC_GUNU_SABAH] hariç diğer hatırlatmalar
 *   sessiz saatte gönderilmez ve planlamada pencere hâlâ geçerliyse 07:00'ye kaydırılır.
 * - Saat bilgisi olmayan maçlarda yalnız [HatirlatmaTuru.MAC_GUNU_SABAH] çalışır.
 */
object HatirlatmaHesaplayici {
    val TR_SAAT_DILIMI: ZoneId = ZoneId.of("Europe/Istanbul")

    val VARSAYILAN_SABAH_SAATI: LocalTime = LocalTime.of(8, 30)
    val SESSIZ_BASLANGIC: LocalTime = LocalTime.of(23, 0)
    val SESSIZ_BITIS: LocalTime = LocalTime.of(7, 0)

    /** Doze / geç uyanma toleransı için sabah hatırlatması penceresi (dakika). */
    const val SABAH_PENCERE_DK: Long = 180L
    const val IKI_SAAT_ONCE_DK: Long = 120L
    const val IKI_SAAT_EN_AZ_KALAN_DK: Long = 5L
    const val BIR_GUN_ONCE_DK: Long = 24L * 60L

    fun macTarihi(mac: ArsivMaci): LocalDate? = runCatching {
        LocalDate.parse(mac.date.trim())
    }.getOrNull()

    fun macZamani(mac: ArsivMaci): LocalDateTime? = runCatching {
        val t = macTarihi(mac) ?: return null
        val saatMetni = mac.time.trim()
        if (saatMetni.isEmpty()) return null
        val parca = saatMetni.split(':')
        if (parca.size < 2) return null
        val s = LocalTime.of(parca[0].toInt(), parca[1].toInt())
        LocalDateTime.of(t, s)
    }.getOrNull()

    fun hatirlatmaAnahtari(macAnahtari: String, tur: HatirlatmaTuru): String =
        "$macAnahtari|${tur.kod}"

    /** Gece 23:00 (dahil) – 07:00 (hariç) arası sessiz saat penceresidir. */
    fun sessizSaatMi(saat: LocalTime): Boolean =
        !saat.isBefore(SESSIZ_BASLANGIC) || saat.isBefore(SESSIZ_BITIS)

    /** Zaman sessiz saate düşüyorsa bir sonraki 07:00'ye kaydırır; değilse aynen döndürür. */
    fun sessizSaatSonrasi(zaman: LocalDateTime): LocalDateTime {
        val saat = zaman.toLocalTime()
        return when {
            !saat.isBefore(SESSIZ_BASLANGIC) -> LocalDateTime.of(zaman.toLocalDate().plusDays(1), SESSIZ_BITIS)
            saat.isBefore(SESSIZ_BITIS) -> LocalDateTime.of(zaman.toLocalDate(), SESSIZ_BITIS)
            else -> zaman
        }
    }

    /** Bildirim gövdesini saat/salon/lig eksikliğine dayanıklı biçimde oluşturur. */
    fun hatirlatmaIcerigi(aday: HatirlatmaAdayi): String {
        val m = aday.mac
        val zamanParca = buildString {
            append(m.date.trim())
            val saat = m.time.trim()
            if (saat.isNotEmpty()) {
                append(' ')
                append(saat)
            }
        }
        val takimlar = listOf(m.teamA.trim(), m.teamB.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" – ")
        val salonVeLig = buildString {
            val salon = m.hall.trim()
            val lig = m.league.trim()
            if (salon.isNotEmpty()) append(salon)
            if (lig.isNotEmpty()) {
                if (isNotEmpty()) append(' ')
                append('(')
                append(lig)
                append(')')
            }
        }
        return listOf(zamanParca, takimlar, salonVeLig)
            .filter { it.isNotEmpty() }
            .joinToString(" · ")
    }

    private fun trSure(baslangic: LocalDateTime, bitis: LocalDateTime): Duration =
        Duration.between(baslangic.atZone(TR_SAAT_DILIMI), bitis.atZone(TR_SAAT_DILIMI))

    private fun gecikmeDakika(simdi: LocalDateTime, hedef: LocalDateTime): Long? {
        val sure = trSure(simdi, hedef)
        val saniye = sure.seconds
        val nano = sure.nano
        if (saniye < 0L || (saniye == 0L && nano <= 0)) return null
        val tamSaniye = if (nano > 0) saniye + 1L else saniye
        return (tamSaniye + 59L) / 60L
    }

    /**
     * Şu anki zamana göre gönderilmesi gereken (henüz gönderilmemiş) hatırlatmaları döndürür:
     * - Maç günü sabah: maç günü [sabahSaati] ile +[SABAH_PENCERE_DK] dk arası (sessiz saatten muaf; saatsiz maçlarda da çalışır)
     * - 2 saat önce: maça 5 dakika ile 120 dakika arası kaldıysa (sessiz saat dışında, saat bilgisi zorunlu)
     * - 1 gün önce: maçtan önceki gün ve maça 2 saat ile 24 saat arası kaldıysa (sessiz saat dışında, saat bilgisi zorunlu)
     */
    fun zamaniGelenler(
        maclar: Collection<ArsivMaci>,
        hakemAdi: String,
        simdi: LocalDateTime,
        gonderilenler: Set<String>,
        birGunAcik: Boolean = true,
        ikiSaatAcik: Boolean = true,
        sabahAcik: Boolean = true,
        sabahSaati: LocalTime = VARSAYILAN_SABAH_SAATI,
    ): List<HatirlatmaAdayi> {
        val sonuc = mutableListOf<HatirlatmaAdayi>()
        val gorulenAnahtarlar = HashSet<String>()
        val sessiz = sessizSaatMi(simdi.toLocalTime())

        for (m in maclar) {
            if (!m.etkin || m.skor != null || !m.gorevliMi(hakemAdi)) continue
            val tarih = macTarihi(m) ?: continue
            val mz = macZamani(m)

            // 1) Maç günü sabah hatırlatması (sessiz saat kuralından muaf; saatsiz maçlarda da çalışır)
            if (sabahAcik && simdi.toLocalDate() == tarih) {
                val sabahHedef = LocalDateTime.of(tarih, sabahSaati)
                val sabahGecen = trSure(sabahHedef, simdi)
                val sabahPenceresinde = !sabahGecen.isNegative &&
                    sabahGecen <= Duration.ofMinutes(SABAH_PENCERE_DK)
                val macUygun = if (mz == null) {
                    true
                } else {
                    val kalanMac = trSure(simdi, mz)
                    if (ikiSaatAcik) {
                        kalanMac > Duration.ofMinutes(IKI_SAAT_ONCE_DK)
                    } else {
                        kalanMac.toMinutes() > 0L
                    }
                }
                if (sabahPenceresinde && macUygun) {
                    val k = hatirlatmaAnahtari(m.anahtar, HatirlatmaTuru.MAC_GUNU_SABAH)
                    if (k !in gonderilenler && gorulenAnahtarlar.add(k)) {
                        val kalanDk = if (mz != null) trSure(simdi, mz).toMinutes().coerceAtLeast(0L) else 0L
                        sonuc += HatirlatmaAdayi(k, m, HatirlatmaTuru.MAC_GUNU_SABAH, kalanDk)
                    }
                }
            }

            // 2) Saat bilgisi yoksa veya gece sessiz saatindeysek yalnız sabah hatırlatması geçerlidir
            if (mz == null || sessiz) continue

            val kalan = trSure(simdi, mz)
            val dk = kalan.toMinutes()
            if (dk <= 0L) continue

            if (ikiSaatAcik && dk >= IKI_SAAT_EN_AZ_KALAN_DK && kalan <= Duration.ofMinutes(IKI_SAAT_ONCE_DK)) {
                val k = hatirlatmaAnahtari(m.anahtar, HatirlatmaTuru.IKI_SAAT_ONCE)
                if (k !in gonderilenler && gorulenAnahtarlar.add(k)) {
                    sonuc += HatirlatmaAdayi(k, m, HatirlatmaTuru.IKI_SAAT_ONCE, dk)
                }
            } else if (
                birGunAcik &&
                simdi.toLocalDate().isBefore(tarih) &&
                kalan > Duration.ofMinutes(IKI_SAAT_ONCE_DK) &&
                kalan <= Duration.ofMinutes(BIR_GUN_ONCE_DK)
            ) {
                val k = hatirlatmaAnahtari(m.anahtar, HatirlatmaTuru.BIR_GUN_ONCE)
                if (k !in gonderilenler && gorulenAnahtarlar.add(k)) {
                    sonuc += HatirlatmaAdayi(k, m, HatirlatmaTuru.BIR_GUN_ONCE, dk)
                }
            }
        }
        return sonuc
    }

    /**
     * Gelecek maçlar için planlanacak hatırlatmaları (en yakından en uzağa sıralı) hesaplar.
     */
    fun planliHatirlatmalar(
        maclar: Collection<ArsivMaci>,
        hakemAdi: String,
        simdi: LocalDateTime,
        gonderilenler: Set<String>,
        birGunAcik: Boolean = true,
        ikiSaatAcik: Boolean = true,
        sabahAcik: Boolean = true,
        sabahSaati: LocalTime = VARSAYILAN_SABAH_SAATI,
    ): List<PlanliHatirlatma> {
        val liste = mutableListOf<PlanliHatirlatma>()
        val gorulenAnahtarlar = HashSet<String>()
        val simdiSessiz = sessizSaatMi(simdi.toLocalTime())

        for (m in maclar) {
            if (!m.etkin || m.skor != null || !m.gorevliMi(hakemAdi)) continue
            val tarih = macTarihi(m) ?: continue
            val mz = macZamani(m)

            // 1) Maç günü sabah hatırlatması (sessiz saatten muaf; saatsiz maçlarda da planlanır)
            if (sabahAcik) {
                val sabahHedef = LocalDateTime.of(tarih, sabahSaati)
                val gecikme = gecikmeDakika(simdi, sabahHedef)
                val macUygun = if (mz == null) {
                    true
                } else if (ikiSaatAcik) {
                    trSure(sabahHedef, mz) > Duration.ofMinutes(IKI_SAAT_ONCE_DK)
                } else {
                    sabahHedef.isBefore(mz)
                }
                val k = hatirlatmaAnahtari(m.anahtar, HatirlatmaTuru.MAC_GUNU_SABAH)
                if (gecikme != null && macUygun && k !in gonderilenler && gorulenAnahtarlar.add(k)) {
                    liste += PlanliHatirlatma(k, m, HatirlatmaTuru.MAC_GUNU_SABAH, gecikme, sabahHedef)
                }
            }

            // Saat bilgisi olmayan veya geçmiş maçlarda 1 gün / 2 saat planlanmaz
            if (mz == null || !mz.isAfter(simdi)) continue

            // 2) 1 gün önce hatırlatması (sessiz saate düşerse 07:00'ye kaydırılır; maç gününden önceyse planlanır)
            if (birGunAcik) {
                val k1 = hatirlatmaAnahtari(m.anahtar, HatirlatmaTuru.BIR_GUN_ONCE)
                if (k1 !in gonderilenler) {
                    val nominal = mz.minusMinutes(BIR_GUN_ONCE_DK)
                    var hedef = sessizSaatSonrasi(nominal)
                    if (!hedef.isAfter(simdi) && simdiSessiz) {
                        hedef = sessizSaatSonrasi(simdi)
                    }
                    val gecikme = gecikmeDakika(simdi, hedef)
                    val hedefKalan = trSure(hedef, mz)
                    if (
                        gecikme != null &&
                        hedef.toLocalDate().isBefore(tarih) &&
                        hedefKalan > Duration.ofMinutes(IKI_SAAT_ONCE_DK) &&
                        hedefKalan <= Duration.ofMinutes(BIR_GUN_ONCE_DK) &&
                        gorulenAnahtarlar.add(k1)
                    ) {
                        liste += PlanliHatirlatma(k1, m, HatirlatmaTuru.BIR_GUN_ONCE, gecikme, hedef)
                    }
                }
            }

            // 3) 2 saat önce hatırlatması (sessiz saate düşerse 07:00'ye kaydırılır; 5..120 dk penceresindeyse planlanır)
            if (ikiSaatAcik) {
                val k2 = hatirlatmaAnahtari(m.anahtar, HatirlatmaTuru.IKI_SAAT_ONCE)
                if (k2 !in gonderilenler) {
                    val nominal = mz.minusMinutes(IKI_SAAT_ONCE_DK)
                    var hedef = sessizSaatSonrasi(nominal)
                    if (!hedef.isAfter(simdi) && simdiSessiz) {
                        hedef = sessizSaatSonrasi(simdi)
                    }
                    val gecikme = gecikmeDakika(simdi, hedef)
                    val hedefKalan = trSure(hedef, mz)
                    val hedefKalanDk = hedefKalan.toMinutes()
                    if (
                        gecikme != null &&
                        hedefKalanDk >= IKI_SAAT_EN_AZ_KALAN_DK &&
                        hedefKalan <= Duration.ofMinutes(IKI_SAAT_ONCE_DK) &&
                        gorulenAnahtarlar.add(k2)
                    ) {
                        liste += PlanliHatirlatma(k2, m, HatirlatmaTuru.IKI_SAAT_ONCE, gecikme, hedef)
                    }
                }
            }
        }

        return liste.sortedWith(
            compareBy<PlanliHatirlatma> { it.gecikmeDakika }
                .thenBy { it.hedefZaman }
                .thenBy { it.tur.ordinal }
                .thenBy { it.anahtar },
        )
    }

    /** Gelecek maçlar için planlanacak hatırlatma gecikmelerini (dakika, en yakından en uzağa) hesaplar. */
    fun planlanacakGecikmelerDk(
        maclar: Collection<ArsivMaci>,
        hakemAdi: String,
        simdi: LocalDateTime,
        gonderilenler: Set<String>,
        birGunAcik: Boolean = true,
        ikiSaatAcik: Boolean = true,
        sabahAcik: Boolean = true,
        sabahSaati: LocalTime = VARSAYILAN_SABAH_SAATI,
    ): List<Triple<ArsivMaci, HatirlatmaTuru, Long>> =
        planliHatirlatmalar(
            maclar = maclar,
            hakemAdi = hakemAdi,
            simdi = simdi,
            gonderilenler = gonderilenler,
            birGunAcik = birGunAcik,
            ikiSaatAcik = ikiSaatAcik,
            sabahAcik = sabahAcik,
            sabahSaati = sabahSaati,
        ).map { Triple(it.mac, it.tur, it.gecikmeDakika) }

    /**
     * Pil dostu planlama için yalnız sıradaki en yakın tek hatırlatmayı döndürür.
     * Gelecek hatırlatma yoksa `null` döner.
     */
    fun siradakiEnYakinHatirlatma(
        maclar: Collection<ArsivMaci>,
        hakemAdi: String,
        simdi: LocalDateTime,
        gonderilenler: Set<String>,
        birGunAcik: Boolean = true,
        ikiSaatAcik: Boolean = true,
        sabahAcik: Boolean = true,
        sabahSaati: LocalTime = VARSAYILAN_SABAH_SAATI,
    ): PlanliHatirlatma? =
        planliHatirlatmalar(
            maclar = maclar,
            hakemAdi = hakemAdi,
            simdi = simdi,
            gonderilenler = gonderilenler,
            birGunAcik = birGunAcik,
            ikiSaatAcik = ikiSaatAcik,
            sabahAcik = sabahAcik,
            sabahSaati = sabahSaati,
        ).firstOrNull()
}
