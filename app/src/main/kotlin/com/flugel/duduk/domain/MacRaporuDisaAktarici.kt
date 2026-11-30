package com.flugel.duduk.domain

import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.MacNotlari
import com.flugel.duduk.data.model.MacNotu
import com.flugel.duduk.data.model.MacRaporu
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

enum class DisaAktarmaBicimi(
    val uzanti: String,
    val etiket: String,
    val mimeTuru: String,
) {
    MARKDOWN("md", "Markdown", "text/markdown"),
    DUZ_METIN("txt", "Düz Metin", "text/plain"),
}

/**
 * Tek maç veya tarih aralığındaki maçların görev notu ve maç sonu raporlarını
 * düz metin veya Markdown biçiminde dışa aktarır (saf Kotlin, Android bağımsız).
 */
object MacRaporuDisaAktarici {

    private val TARIH_BICIMI: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val ZAMAN_BICIMI: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    /** Varsayılan dosya adı üretir: örn. `duduk-rapor-2026-11-24.md`. */
    fun dosyaAdi(
        tarih: LocalDate = LocalDate.now(HatirlatmaHesaplayici.TR_SAAT_DILIMI),
        bicim: DisaAktarmaBicimi = DisaAktarmaBicimi.MARKDOWN,
    ): String = "duduk-rapor-${tarih.format(TARIH_BICIMI)}.${bicim.uzanti}"

    /** Tarih aralığı için dosya adı üretir; başlangıç ve bitiş aynıysa tek tarih biçimini korur. */
    fun aralikDosyaAdi(
        baslangic: LocalDate,
        bitis: LocalDate,
        bicim: DisaAktarmaBicimi = DisaAktarmaBicimi.MARKDOWN,
    ): String {
        val (ilk, son) = siraliAralik(baslangic, bitis)
        return if (ilk == son) {
            dosyaAdi(ilk, bicim)
        } else {
            "duduk-rapor-${ilk.format(TARIH_BICIMI)}_${son.format(TARIH_BICIMI)}.${bicim.uzanti}"
        }
    }

    /**
     * Maçın oynanıp oynanmadığını belirler.
     * Skor girilmişse veya başlangıç zamanı geçmişse `true`, henüz oynanmamışsa `false` döner.
     */
    fun macOynandiMi(
        mac: ArsivMaci,
        simdi: LocalDateTime = LocalDateTime.now(HatirlatmaHesaplayici.TR_SAAT_DILIMI),
    ): Boolean {
        if (mac.skor != null) return true
        val macZamani = HatirlatmaHesaplayici.macZamani(mac)
        if (macZamani != null) return !simdi.isBefore(macZamani)
        val tarih = runCatching { LocalDate.parse(mac.date.trim()) }.getOrNull() ?: return false
        return tarih.isBefore(simdi.toLocalDate())
    }

    fun tekMac(
        mac: ArsivMaci,
        notlar: MacNotlari?,
        bicim: DisaAktarmaBicimi = DisaAktarmaBicimi.MARKDOWN,
        kullaniciAdi: String = "",
    ): String = when (bicim) {
        DisaAktarmaBicimi.MARKDOWN -> tekMacMarkdown(mac, notlar, kullaniciAdi)
        DisaAktarmaBicimi.DUZ_METIN -> tekMacDuzMetin(mac, notlar, kullaniciAdi)
    }

    fun tekMacMarkdown(
        mac: ArsivMaci,
        notlar: MacNotlari?,
        kullaniciAdi: String = "",
    ): String = buildString {
        appendLine("# ${macBasligi(mac)}")
        appendLine()
        macBolumuMarkdown(this, mac, notlar, kullaniciAdi, altBaslikDuzeyi = 2)
    }.trimEnd()

    fun tekMacDuzMetin(
        mac: ArsivMaci,
        notlar: MacNotlari?,
        kullaniciAdi: String = "",
    ): String = buildString {
        appendLine(macBasligi(mac))
        appendLine("=".repeat(40))
        appendLine()
        macBolumuDuzMetin(this, mac, notlar, kullaniciAdi)
    }.trimEnd()

    fun tarihAraligi(
        maclar: Collection<ArsivMaci>,
        notlarHaritasi: Map<String, MacNotlari>,
        baslangic: LocalDate,
        bitis: LocalDate,
        bicim: DisaAktarmaBicimi = DisaAktarmaBicimi.MARKDOWN,
        kullaniciAdi: String = "",
        sadeceNotVeyaRaporuOlanlar: Boolean = true,
    ): String = when (bicim) {
        DisaAktarmaBicimi.MARKDOWN -> tarihAraligiMarkdown(
            maclar, notlarHaritasi, baslangic, bitis, kullaniciAdi, sadeceNotVeyaRaporuOlanlar,
        )
        DisaAktarmaBicimi.DUZ_METIN -> tarihAraligiDuzMetin(
            maclar, notlarHaritasi, baslangic, bitis, kullaniciAdi, sadeceNotVeyaRaporuOlanlar,
        )
    }

    fun tarihAraligiMarkdown(
        maclar: Collection<ArsivMaci>,
        notlarHaritasi: Map<String, MacNotlari>,
        baslangic: LocalDate,
        bitis: LocalDate,
        kullaniciAdi: String = "",
        sadeceNotVeyaRaporuOlanlar: Boolean = true,
    ): String {
        val (ilk, son) = siraliAralik(baslangic, bitis)
        val secilenler = aralikMaclari(maclar, notlarHaritasi, ilk, son, sadeceNotVeyaRaporuOlanlar)
        val tamamlananRapor = secilenler.count { notlarHaritasi[it.anahtar]?.rapor?.tamamlandi == true }
        val toplamTeknik = secilenler.sumOf { notlarHaritasi[it.anahtar]?.rapor?.teknikFaul ?: 0 }
        val toplamSportmenlik = secilenler.sumOf { notlarHaritasi[it.anahtar]?.rapor?.sportmenlikDisi ?: 0 }
        val toplamDiskalifiye = secilenler.sumOf { notlarHaritasi[it.anahtar]?.rapor?.diskalifiye ?: 0 }

        return buildString {
            appendLine("# Düdük Maç Notları ve Raporları")
            appendLine()
            appendLine("- **Tarih Aralığı:** ${ilk.format(TARIH_BICIMI)} – ${son.format(TARIH_BICIMI)}")
            if (kullaniciAdi.isNotBlank()) {
                appendLine("- **Hakem:** $kullaniciAdi")
            }
            appendLine("- **Maç Sayısı:** ${secilenler.size}")
            appendLine("- **Tamamlanan Rapor:** $tamamlananRapor")
            appendLine("- **Toplam Disiplin (TF / SDF / Disk.):** $toplamTeknik / $toplamSportmenlik / $toplamDiskalifiye")

            if (secilenler.isEmpty()) {
                appendLine()
                appendLine("_Bu tarih aralığında kayıtlı maç notu veya raporu bulunamadı._")
            } else {
                secilenler.forEach { mac ->
                    appendLine()
                    appendLine("---")
                    appendLine()
                    appendLine("## ${macBasligi(mac)}")
                    appendLine()
                    macBolumuMarkdown(this, mac, notlarHaritasi[mac.anahtar], kullaniciAdi, altBaslikDuzeyi = 3)
                }
            }
        }.trimEnd()
    }

    fun tarihAraligiDuzMetin(
        maclar: Collection<ArsivMaci>,
        notlarHaritasi: Map<String, MacNotlari>,
        baslangic: LocalDate,
        bitis: LocalDate,
        kullaniciAdi: String = "",
        sadeceNotVeyaRaporuOlanlar: Boolean = true,
    ): String {
        val (ilk, son) = siraliAralik(baslangic, bitis)
        val secilenler = aralikMaclari(maclar, notlarHaritasi, ilk, son, sadeceNotVeyaRaporuOlanlar)
        val tamamlananRapor = secilenler.count { notlarHaritasi[it.anahtar]?.rapor?.tamamlandi == true }
        val toplamTeknik = secilenler.sumOf { notlarHaritasi[it.anahtar]?.rapor?.teknikFaul ?: 0 }
        val toplamSportmenlik = secilenler.sumOf { notlarHaritasi[it.anahtar]?.rapor?.sportmenlikDisi ?: 0 }
        val toplamDiskalifiye = secilenler.sumOf { notlarHaritasi[it.anahtar]?.rapor?.diskalifiye ?: 0 }

        return buildString {
            appendLine("DÜDÜK MAÇ NOTLARI VE RAPORLARI")
            appendLine("========================================")
            appendLine("Tarih Aralığı: ${ilk.format(TARIH_BICIMI)} - ${son.format(TARIH_BICIMI)}")
            if (kullaniciAdi.isNotBlank()) {
                appendLine("Hakem: $kullaniciAdi")
            }
            appendLine("Maç Sayısı: ${secilenler.size}")
            appendLine("Tamamlanan Rapor: $tamamlananRapor")
            appendLine("Toplam Disiplin (TF / SDF / Disk.): $toplamTeknik / $toplamSportmenlik / $toplamDiskalifiye")

            if (secilenler.isEmpty()) {
                appendLine()
                appendLine("Bu tarih aralığında kayıtlı maç notu veya raporu bulunamadı.")
            } else {
                secilenler.forEach { mac ->
                    appendLine()
                    appendLine("----------------------------------------")
                    appendLine(macBasligi(mac))
                    appendLine()
                    macBolumuDuzMetin(this, mac, notlarHaritasi[mac.anahtar], kullaniciAdi)
                }
            }
        }.trimEnd()
    }

    private fun macBolumuMarkdown(
        sb: StringBuilder,
        mac: ArsivMaci,
        notlar: MacNotlari?,
        kullaniciAdi: String,
        altBaslikDuzeyi: Int,
    ) {
        val baslikOnEki = "#".repeat(altBaslikDuzeyi)
        sb.appendLine("$baslikOnEki Maç Bilgisi")
        sb.appendLine("- **Tarih / Saat:** ${tarihSaatMetni(mac)}")
        val lig = ligMetni(mac)
        if (lig.isNotBlank()) sb.appendLine("- **Lig / Tür:** $lig")
        if (mac.hall.isNotBlank()) sb.appendLine("- **Salon:** ${mac.hall}")
        if (mac.matchNumber.isNotBlank()) sb.appendLine("- **Maç No:** ${mac.matchNumber}")
        if (mac.skor != null) {
            val hukmenEk = if (mac.skor.hukmen) " (Hükmen)" else ""
            sb.appendLine("- **Skor:** ${mac.skor.ev} - ${mac.skor.deplasman}$hukmenEk")
        }
        val rol = kullaniciRolu(mac, kullaniciAdi)
        if (rol != null) sb.appendLine("- **Görevim:** $rol")
        if (mac.hakemListesi.isNotEmpty()) {
            sb.appendLine("- **Hakemler:** ${mac.hakemListesi.joinToString(", ")}")
        }
        val masaListesi = mac.masa.filter { it.isNotBlank() }
        if (masaListesi.isNotEmpty()) {
            sb.appendLine("- **Masa Görevlileri:** ${masaListesi.joinToString(", ")}")
        }

        val not = notlar?.not?.takeIf { !it.bosMu }
        val rapor = notlar?.rapor?.takeIf { !it.bosMu }

        if (not != null) {
            sb.appendLine()
            sb.appendLine("$baslikOnEki Görev Notu")
            sb.appendLine(not.metin.trim())
            if (not.guncellemeMs > 0L) {
                sb.appendLine()
                sb.appendLine("_Son güncelleme: ${zamanBicimle(not.guncellemeMs)}_")
            }
        }

        if (rapor != null) {
            sb.appendLine()
            sb.appendLine("$baslikOnEki Maç Sonu Raporu")
            sb.appendLine("- **Durum:** ${if (rapor.tamamlandi) "Tamamlandı" else "Taslak"}")
            sb.appendLine("- **Kendi Performansım:** ${dereceMetni(rapor.puan)}")
            sb.appendLine("- **Maç Zorluğu:** ${dereceMetni(rapor.zorluk)}")
            sb.appendLine("- **Teknik Faul:** ${rapor.teknikFaul}")
            sb.appendLine("- **Sportmenlik Dışı Faul:** ${rapor.sportmenlikDisi}")
            sb.appendLine("- **Diskalifiye:** ${rapor.diskalifiye}")
            if (rapor.oyunKurallariNotlari.isNotBlank()) {
                sb.appendLine("- **Oyun Kuralları Notları:** ${rapor.oyunKurallariNotlari.trim()}")
            }
            if (rapor.iletisimNotu.isNotBlank()) {
                sb.appendLine("- **İletişim Notu:** ${rapor.iletisimNotu.trim()}")
            }
            if (rapor.gelisimHedefi.isNotBlank()) {
                sb.appendLine("- **Gelişim Hedefi:** ${rapor.gelisimHedefi.trim()}")
            }
        }

        if (not == null && rapor == null) {
            sb.appendLine()
            sb.appendLine("_Bu maç için kayıtlı not veya rapor yok._")
        }
    }

    private fun macBolumuDuzMetin(
        sb: StringBuilder,
        mac: ArsivMaci,
        notlar: MacNotlari?,
        kullaniciAdi: String,
    ) {
        sb.appendLine("Tarih / Saat: ${tarihSaatMetni(mac)}")
        val lig = ligMetni(mac)
        if (lig.isNotBlank()) sb.appendLine("Lig / Tür: $lig")
        if (mac.hall.isNotBlank()) sb.appendLine("Salon: ${mac.hall}")
        if (mac.matchNumber.isNotBlank()) sb.appendLine("Maç No: ${mac.matchNumber}")
        if (mac.skor != null) {
            val hukmenEk = if (mac.skor.hukmen) " (Hükmen)" else ""
            sb.appendLine("Skor: ${mac.skor.ev} - ${mac.skor.deplasman}$hukmenEk")
        }
        val rol = kullaniciRolu(mac, kullaniciAdi)
        if (rol != null) sb.appendLine("Görevim: $rol")
        if (mac.hakemListesi.isNotEmpty()) {
            sb.appendLine("Hakemler: ${mac.hakemListesi.joinToString(", ")}")
        }
        val masaListesi = mac.masa.filter { it.isNotBlank() }
        if (masaListesi.isNotEmpty()) {
            sb.appendLine("Masa Görevlileri: ${masaListesi.joinToString(", ")}")
        }

        val not = notlar?.not?.takeIf { !it.bosMu }
        val rapor = notlar?.rapor?.takeIf { !it.bosMu }

        if (not != null) {
            sb.appendLine()
            sb.appendLine("[Görev Notu]")
            sb.appendLine(not.metin.trim())
            if (not.guncellemeMs > 0L) {
                sb.appendLine("Son güncelleme: ${zamanBicimle(not.guncellemeMs)}")
            }
        }

        if (rapor != null) {
            sb.appendLine()
            sb.appendLine("[Maç Sonu Raporu]")
            sb.appendLine("Durum: ${if (rapor.tamamlandi) "Tamamlandı" else "Taslak"}")
            sb.appendLine("Kendi Performansım: ${dereceMetni(rapor.puan)}")
            sb.appendLine("Maç Zorluğu: ${dereceMetni(rapor.zorluk)}")
            sb.appendLine("Teknik Faul: ${rapor.teknikFaul}")
            sb.appendLine("Sportmenlik Dışı Faul: ${rapor.sportmenlikDisi}")
            sb.appendLine("Diskalifiye: ${rapor.diskalifiye}")
            if (rapor.oyunKurallariNotlari.isNotBlank()) {
                sb.appendLine("Oyun Kuralları Notları: ${rapor.oyunKurallariNotlari.trim()}")
            }
            if (rapor.iletisimNotu.isNotBlank()) {
                sb.appendLine("İletişim Notu: ${rapor.iletisimNotu.trim()}")
            }
            if (rapor.gelisimHedefi.isNotBlank()) {
                sb.appendLine("Gelişim Hedefi: ${rapor.gelisimHedefi.trim()}")
            }
        }

        if (not == null && rapor == null) {
            sb.appendLine()
            sb.appendLine("Bu maç için kayıtlı not veya rapor yok.")
        }
    }

    private fun aralikMaclari(
        maclar: Collection<ArsivMaci>,
        notlarHaritasi: Map<String, MacNotlari>,
        ilk: LocalDate,
        son: LocalDate,
        sadeceNotVeyaRaporuOlanlar: Boolean,
    ): List<ArsivMaci> = maclar
        .asSequence()
        .filter { it.etkin }
        .filter { mac ->
            val tarih = runCatching { LocalDate.parse(mac.date.trim()) }.getOrNull() ?: return@filter false
            !tarih.isBefore(ilk) && !tarih.isAfter(son)
        }
        .filter { mac ->
            !sadeceNotVeyaRaporuOlanlar || (notlarHaritasi[mac.anahtar]?.icerikVarMi == true)
        }
        .sortedWith(compareBy<ArsivMaci> { it.date }.thenBy { it.time }.thenBy { it.anahtar })
        .toList()

    private fun siraliAralik(baslangic: LocalDate, bitis: LocalDate): Pair<LocalDate, LocalDate> =
        if (baslangic.isAfter(bitis)) bitis to baslangic else baslangic to bitis

    private fun macBasligi(mac: ArsivMaci): String {
        val skor = mac.skor
        return if (skor != null) {
            "${mac.teamA} ${skor.ev} - ${skor.deplasman} ${mac.teamB}"
        } else {
            "${mac.teamA} - ${mac.teamB}"
        }
    }

    private fun tarihSaatMetni(mac: ArsivMaci): String =
        listOf(mac.date.trim(), mac.time.trim()).filter { it.isNotEmpty() }.joinToString(" ")

    private fun ligMetni(mac: ArsivMaci): String = buildString {
        val temel = mac.league.ifBlank { mac.matchType }
        append(temel)
        if (mac.matchType.isNotBlank() && mac.league.isNotBlank()) {
            append(" (${mac.matchType})")
        }
        if (!mac.grup.isNullOrBlank()) {
            append(" · Grup ${mac.grup}")
        }
    }

    private fun kullaniciRolu(mac: ArsivMaci, kullaniciAdi: String): String? {
        if (kullaniciAdi.isBlank()) return null
        val poz = mac.hakemPozisyonu(kullaniciAdi)
        if (poz != null) return "$poz. Hakem"
        if (mac.masadaMi(kullaniciAdi)) return "Masa Görevlisi"
        return null
    }

    private fun dereceMetni(deger: Int): String =
        if (deger in MacRaporu.MIN_DERECE..MacRaporu.MAX_DERECE) "$deger/5" else "Belirtilmedi"

    private fun zamanBicimle(zamanMs: Long): String {
        val dt = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(zamanMs),
            HatirlatmaHesaplayici.TR_SAAT_DILIMI,
        )
        return dt.format(ZAMAN_BICIMI)
    }
}
