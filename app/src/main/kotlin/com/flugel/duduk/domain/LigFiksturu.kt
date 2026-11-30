package com.flugel.duduk.domain

import com.flugel.duduk.data.model.TbfFaaliyet
import com.flugel.duduk.data.model.TbfMac
import com.flugel.duduk.data.repo.Normalizasyon
import java.time.LocalDate

/** Bir ligin tek haftası (v0.4.0, "Diğer lig fikstürleri"). */
data class LigFiksturHaftasi(
    /** Ham hafta anahtarı (TBF `week`); boşsa "?" */
    val anahtar: String,
    /** Ekranda gösterilen kısa etiket: "3. Hafta" ya da ham metin. */
    val etiket: String,
    val maclar: List<TbfMac>,
    val ilkTarih: LocalDate?,
    val sonTarih: LocalDate?,
) {
    val oynananSayisi: Int get() = maclar.count { it.oynandi }
}

/**
 * TBF kataloğundaki herhangi bir ligin fikstürünü haftalara böler, varsayılan haftayı seçer ve lig listesini
 * Türkçe duyarsız arar. Saf Kotlin (Android bağımlılığı yok) — JVM testleri: LigFiksturuTest.
 */
object LigFiksturuHesaplayici {
    private val HAFTA_NO = Regex("""\d+""")

    /** "3", "3. Hafta", "Hafta 3" → 3; sayı yoksa null. */
    fun haftaNumarasi(hafta: String): Int? = HAFTA_NO.find(hafta)?.value?.toIntOrNull()

    fun haftaEtiketi(hafta: String): String {
        val temiz = hafta.trim()
        if (temiz.isEmpty()) return "Hafta ?"
        val no = haftaNumarasi(temiz)
        return if (no != null && temiz.length <= 3) "$no. Hafta" else temiz
    }

    /** Maçları haftalara böler; haftalar numaraya (yoksa ilk tarihe) göre, maçlar tarih/saat/takıma göre sıralı. */
    fun haftalaraBol(maclar: Collection<TbfMac>): List<LigFiksturHaftasi> =
        maclar
            .distinctBy { it.kimlik }
            .groupBy { it.week.trim() }
            .map { (hafta, liste) ->
                val sirali = liste.sortedWith(
                    compareBy<TbfMac>({ it.tarih ?: LocalDate.MAX }, { it.saat ?: "99:99" }, { it.homeTeam.name }),
                )
                val tarihler = sirali.mapNotNull { it.tarih }
                LigFiksturHaftasi(
                    anahtar = hafta.ifEmpty { "?" },
                    etiket = haftaEtiketi(hafta),
                    maclar = sirali,
                    ilkTarih = tarihler.minOrNull(),
                    sonTarih = tarihler.maxOrNull(),
                )
            }
            .sortedWith(
                compareBy<LigFiksturHaftasi>(
                    { haftaNumarasi(it.anahtar) ?: Int.MAX_VALUE },
                    { it.ilkTarih ?: LocalDate.MAX },
                    { it.anahtar },
                ),
            )

    /**
     * Açılışta gösterilecek hafta: bugünü kapsayan ya da bugünden sonraki ilk hafta; hepsi geçmişteyse son hafta.
     * Tarihsiz (henüz programlanmamış) haftalar, tarihli bir gelecek hafta yoksa seçilir.
     */
    fun varsayilanHaftaIndeksi(haftalar: List<LigFiksturHaftasi>, bugun: LocalDate): Int {
        if (haftalar.isEmpty()) return 0
        val gelecek = haftalar.indexOfFirst { h -> (h.sonTarih ?: h.ilkTarih)?.let { !it.isBefore(bugun) } == true }
        if (gelecek >= 0) return gelecek
        val tarihsiz = haftalar.indexOfFirst { it.ilkTarih == null && it.maclar.none { m -> m.oynandi } }
        return if (tarihsiz >= 0) tarihsiz else haftalar.lastIndex
    }

    /** Skor ("78 - 65"), hükmen işareti ya da saat/"Saat yok". */
    fun skorVeyaSaat(mac: TbfMac): String {
        val ev = mac.homeTeam.skor
        val dep = mac.awayTeam.skor
        return when {
            mac.oynandi && ev != null && dep != null -> "$ev - $dep" + if (mac.hukmen) " (H)" else ""
            mac.saat != null -> mac.saat!!
            else -> "—"
        }
    }

    /** Ekranda gösterilen lig adı: "Faaliyet adı · yaş · cinsiyet · il" (boşlar atlanır). */
    fun ligAltBasligi(f: TbfFaaliyet): String =
        listOf(f.yasGrubu, f.cinsiyet, f.il).map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(" · ")

    /**
     * Lig listesi: sorgu (Türkçe katlamalı, tüm kelimeler geçmeli) ile süzer; favoriler önce, sonra ada göre.
     * Aynı faaliyet kimliği bir kez döner.
     */
    fun ligleriSuz(
        faaliyetler: Collection<TbfFaaliyet>,
        sorgu: String,
        favoriIdler: Set<Long> = emptySet(),
    ): List<TbfFaaliyet> {
        val kelimeler = Normalizasyon.fold(sorgu).split(' ', ',').map { it.trim() }.filter { it.isNotEmpty() }
        return faaliyetler
            .distinctBy { it.kimlik }
            .filter { it.faaliyetAdi.isNotBlank() }
            .filter { f ->
                if (kelimeler.isEmpty()) true
                else {
                    val metin = Normalizasyon.fold("${f.faaliyetAdi} ${f.yasGrubu} ${f.cinsiyet} ${f.il}")
                    kelimeler.all { it in metin }
                }
            }
            .sortedWith(compareBy<TbfFaaliyet>({ it.kimlik !in favoriIdler }, { Normalizasyon.fold(it.faaliyetAdi) }))
    }
}
