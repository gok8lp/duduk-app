package com.flugel.duduk.domain

import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.TbfPuanGrubu
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import java.time.LocalDate

/**
 * "Ankara'nın En İyi Maçları" listesi öğesi.
 *
 * @property mac Yaklaşan maç kaydı.
 * @property yildiz [MacYildizHesaplayici.hesaplaTumu] ile hesaplanmış yıldız ve yüzdelik sonucu.
 * @property sira Liste içindeki 1 tabanlı sıra numarası.
 * @property ozetNeden Gerekçelerden türetilmiş tek satırlık kısa özet.
 * @property oneCikanGerekceler Kart/satır üzerinde çip olarak gösterilecek kısa gerekçeler.
 */
data class EnIyiMacOgesi(
    val mac: ArsivMaci,
    val yildiz: MacYildizi,
    val sira: Int,
    val ozetNeden: String,
    val oneCikanGerekceler: List<String>,
)

/**
 * Bu hafta / yaklaşan (bugünden +7 gün) Ankara maçları içinden [MacYildizHesaplayici] v2 sonuçlarına
 * göre en yüksek yıldızlı ve en üst yüzdelikli ilk N maçı nedenleriyle seçer.
 */
object EnIyiMaclar {
    const val VARSAYILAN_GUN_PENCERESI = 7L
    const val VARSAYILAN_UST_SINIR = 15

    /**
     * Önbellekteki `faaliyetId -> List<TbfPuanGrubu>` haritasıyla yaklaşan en iyi maçları seçer.
     */
    @JvmOverloads
    fun sec(
        maclar: Collection<ArsivMaci>,
        puanDurumlari: Map<Long, List<TbfPuanGrubu>> = emptyMap(),
        arsiv: Collection<ArsivMaci> = maclar,
        bugun: LocalDate = LocalDate.now(HatirlatmaHesaplayici.TR_SAAT_DILIMI),
        gunSayisi: Long = VARSAYILAN_GUN_PENCERESI,
        enCok: Int = VARSAYILAN_UST_SINIR,
        enAzYildiz: Int = 0,
    ): List<EnIyiMacOgesi> {
        val adaylar = yaklasanMaclar(maclar, bugun, gunSayisi)
        if (adaylar.isEmpty() || enCok <= 0) return emptyList()

        val tumHavuz = (arsiv + adaylar).distinctBy { it.anahtar }
        val yildizHaritasi = MacYildizHesaplayici.hesaplaTumu(
            maclar = tumHavuz,
            puanDurumlari = puanDurumlari,
            arsiv = arsiv,
        )
        return siralaVePaketeCevir(adaylar, yildizHaritasi, enCok, enAzYildiz)
    }

    /**
     * Düz `List<TbfPuanGrubu>` listesiyle yaklaşan en iyi maçları seçer.
     */
    @JvmOverloads
    fun sec(
        maclar: Collection<ArsivMaci>,
        puanGruplari: List<TbfPuanGrubu>,
        arsiv: Collection<ArsivMaci> = maclar,
        bugun: LocalDate = LocalDate.now(HatirlatmaHesaplayici.TR_SAAT_DILIMI),
        gunSayisi: Long = VARSAYILAN_GUN_PENCERESI,
        enCok: Int = VARSAYILAN_UST_SINIR,
        enAzYildiz: Int = 0,
    ): List<EnIyiMacOgesi> {
        val adaylar = yaklasanMaclar(maclar, bugun, gunSayisi)
        if (adaylar.isEmpty() || enCok <= 0) return emptyList()

        val tumHavuz = (arsiv + adaylar).distinctBy { it.anahtar }
        val yildizHaritasi = MacYildizHesaplayici.hesaplaTumu(
            maclar = tumHavuz,
            puanGruplari = puanGruplari,
            arsiv = arsiv,
        )
        return siralaVePaketeCevir(adaylar, yildizHaritasi, enCok, enAzYildiz)
    }

    private fun yaklasanMaclar(
        maclar: Collection<ArsivMaci>,
        bugun: LocalDate,
        gunSayisi: Long,
    ): List<ArsivMaci> {
        val sonGun = bugun.plusDays(gunSayisi.coerceAtLeast(0L))
        return maclar
            .asSequence()
            .filter { it.etkin && it.skor == null }
            .filter { mac ->
                val tarih = runCatching { LocalDate.parse(mac.date.trim()) }.getOrNull() ?: return@filter false
                !tarih.isBefore(bugun) && !tarih.isAfter(sonGun)
            }
            .distinctBy { it.anahtar }
            .toList()
    }

    private fun siralaVePaketeCevir(
        adaylar: List<ArsivMaci>,
        yildizHaritasi: Map<String, MacYildizi>,
        enCok: Int,
        enAzYildiz: Int,
    ): List<EnIyiMacOgesi> {
        val esik = enAzYildiz.coerceIn(MacYildizi.MIN_YILDIZ, MacYildizi.MAX_YILDIZ)
        return adaylar
            .mapNotNull { mac ->
                val y = yildizHaritasi[mac.anahtar] ?: return@mapNotNull null
                if (y.yildiz < esik) return@mapNotNull null
                mac to y
            }
            .sortedWith(
                compareByDescending<Pair<ArsivMaci, MacYildizi>> { it.second.yildiz }
                    .thenByDescending { it.second.yuzdelik }
                    .thenByDescending { it.second.puan }
                    .thenBy { it.first.date }
                    .thenBy { it.first.time }
                    .thenBy { it.first.anahtar },
            )
            .take(enCok)
            .mapIndexed { indeks, (mac, yildiz) ->
                val cipler = yildiz.gerekceler
                    .filterNot { it.startsWith("C kümesi tavanı") }
                    .ifEmpty { yildiz.gerekceler }
                    .take(3)
                EnIyiMacOgesi(
                    mac = mac,
                    yildiz = yildiz,
                    sira = indeks + 1,
                    ozetNeden = cipler.joinToString(" · "),
                    oneCikanGerekceler = cipler,
                )
            }
    }
}
