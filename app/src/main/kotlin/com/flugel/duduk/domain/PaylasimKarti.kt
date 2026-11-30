package com.flugel.duduk.domain

import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.TbfPuanSatiri
import java.time.LocalDate
import java.util.Locale

/**
 * 4:5 (1080×1350) paylaşım kartı ve metin paylaşımı için değişmez UI/domain modeli.
 * Android çerçevesinden bağımsızdır; JVM birim testlerinde doğrudan doğrulanabilir.
 */
data class PaylasimKarti(
    val macAnahtari: String,
    val baslik: String,
    val durumEtiketi: String? = null,
    val evTakim: String,
    val deplasmanTakim: String,
    val evLogoUrl: String? = null,
    val deplasmanLogoUrl: String? = null,
    val evSiraBilgisi: String? = null,
    val deplasmanSiraBilgisi: String? = null,
    val evSkor: Int? = null,
    val deplasmanSkor: Int? = null,
    val hukmen: Boolean = false,
    val saat: String,
    val salon: String,
    val lig: String,
    val tarihMetni: String,
    val rol: String? = null,
    val altMetin: String,
    val paylasimMetni: String,
    val dosyaAdi: String,
) {
    val skorVarMi: Boolean
        get() = evSkor != null && deplasmanSkor != null

    val ortaDegerMetni: String
        get() = if (evSkor != null && deplasmanSkor != null) {
            "$evSkor - $deplasmanSkor"
        } else {
            saat.ifBlank { "--:--" }
        }
}

/**
 * [ArsivMaci] kaydından paylaşım kartı modelini, Türkçe tarih biçimini,
 * paylaşım metnini ve güvenli PNG dosya adını üretir.
 */
object PaylasimKartiOlusturucu {
    const val VARSAYILAN_ALT_METIN = "#Düdük #AnkaraBasketbol"
    private const val DOSYA_ONEKI = "duduk-mac-"
    private const val DOSYA_SONEKI = ".png"
    private const val ANAHTAR_AZAMI_UZUNLUK = 80

    private val TURKCE_AYLAR = listOf(
        "Ocak",
        "Şubat",
        "Mart",
        "Nisan",
        "Mayıs",
        "Haziran",
        "Temmuz",
        "Ağustos",
        "Eylül",
        "Ekim",
        "Kasım",
        "Aralık",
    )

    private val TURKCE_GUNLER = listOf(
        "Pazartesi",
        "Salı",
        "Çarşamba",
        "Perşembe",
        "Cuma",
        "Cumartesi",
        "Pazar",
    )

    fun olustur(
        mac: ArsivMaci,
        kullaniciAdi: String = "",
        evSirasi: TbfPuanSatiri? = null,
        depSirasi: TbfPuanSatiri? = null,
        evLogoUrl: String? = null,
        depLogoUrl: String? = null,
        altMetin: String = VARSAYILAN_ALT_METIN,
    ): PaylasimKarti {
        val rol = kullaniciRolu(mac, kullaniciAdi)
        val skor = mac.skor
        val baslik = when {
            skor != null -> "MAÇ SONUCU"
            rol != null -> "GÖREV ATAMASI"
            else -> "MAÇ PROGRAMI"
        }
        val durumEtiketi = when {
            skor?.hukmen == true -> "HÜKMEN"
            skor != null -> "FİNAL"
            else -> null
        }

        val evTakim = mac.teamA.trim().ifBlank { "Ev Sahibi" }
        val deplasmanTakim = mac.teamB.trim().ifBlank { "Deplasman" }
        val lig = ligEtiketi(mac)
        val saat = mac.time.trim()
        val salon = mac.hall.trim()
        val tarihMetni = turkceTarih(mac.date)
        val temizAltMetin = altMetin.trim().ifBlank { VARSAYILAN_ALT_METIN }

        val paylasimMetni = paylasimMetniOlustur(
            evTakim = evTakim,
            deplasmanTakim = deplasmanTakim,
            evSkor = skor?.ev,
            deplasmanSkor = skor?.deplasman,
            hukmen = skor?.hukmen == true,
            saat = saat,
            tarihMetni = tarihMetni,
            salon = salon,
            lig = lig,
            rol = rol,
            altMetin = temizAltMetin,
        )

        return PaylasimKarti(
            macAnahtari = mac.anahtar,
            baslik = baslik,
            durumEtiketi = durumEtiketi,
            evTakim = evTakim,
            deplasmanTakim = deplasmanTakim,
            evLogoUrl = evLogoUrl?.trim()?.takeIf { it.isNotBlank() }
                ?: evSirasi?.teamLogo?.trim()?.takeIf { it.isNotBlank() },
            deplasmanLogoUrl = depLogoUrl?.trim()?.takeIf { it.isNotBlank() }
                ?: depSirasi?.teamLogo?.trim()?.takeIf { it.isNotBlank() },
            evSiraBilgisi = puanOzeti(evSirasi),
            deplasmanSiraBilgisi = puanOzeti(depSirasi),
            evSkor = skor?.ev,
            deplasmanSkor = skor?.deplasman,
            hukmen = skor?.hukmen == true,
            saat = saat,
            salon = salon,
            lig = lig,
            tarihMetni = tarihMetni,
            rol = rol,
            altMetin = temizAltMetin,
            paylasimMetni = paylasimMetni,
            dosyaAdi = guvenliDosyaAdi(mac.anahtar.ifBlank { mac.matchNumber }),
        )
    }

    /**
     * ISO-8601 (`yyyy-MM-dd` veya tarih-saat öneki) metni Türkçe `"24 Kasım Pazartesi"` biçimine çevirir.
     * Ayrıştırılamazsa kırpılmış özgün metni döndürür.
     */
    fun turkceTarih(isoTarih: String): String {
        val temiz = isoTarih.trim()
        if (temiz.isEmpty()) return ""
        val tarih = runCatching { LocalDate.parse(temiz.take(10)) }.getOrNull() ?: return temiz
        val ayAdi = TURKCE_AYLAR[tarih.monthValue - 1]
        val gunAdi = TURKCE_GUNLER[tarih.dayOfWeek.value - 1]
        return "${tarih.dayOfMonth} $ayAdi $gunAdi"
    }

    /**
     * `duduk-mac-<anahtar>.png` biçiminde yalnızca `[a-z0-9-]` içeren, yol geçişinden arındırılmış
     * güvenli bir PNG dosya adı üretir.
     */
    fun guvenliDosyaAdi(anahtar: String): String {
        val katli = AdKarsilastirma.katla(anahtar)
            .lowercase(Locale.ROOT)
            .replace(' ', '-')
            .replace(Regex("-+"), "-")
            .trim('-')
            .take(ANAHTAR_AZAMI_UZUNLUK)
            .trimEnd('-')
        val guvenliAnahtar = katli.ifEmpty { "mac" }
        return "$DOSYA_ONEKI$guvenliAnahtar$DOSYA_SONEKI"
    }

    fun paylasimMetniOlustur(
        evTakim: String,
        deplasmanTakim: String,
        evSkor: Int?,
        deplasmanSkor: Int?,
        hukmen: Boolean,
        saat: String,
        tarihMetni: String,
        salon: String,
        lig: String,
        rol: String?,
        altMetin: String = VARSAYILAN_ALT_METIN,
    ): String {
        val satirlar = buildList {
            if (lig.isNotBlank()) {
                add("🏀 $lig")
            }
            if (evSkor != null && deplasmanSkor != null) {
                val hukmenEki = if (hukmen) " (Hükmen)" else ""
                add("$evTakim $evSkor - $deplasmanSkor $deplasmanTakim$hukmenEki")
            } else {
                add("$evTakim vs $deplasmanTakim")
            }

            val tarihSaat = listOf(tarihMetni.trim(), saat.trim())
                .filter { it.isNotEmpty() }
                .joinToString(" · ")
            if (tarihSaat.isNotEmpty()) {
                add("📅 $tarihSaat")
            }
            if (salon.isNotBlank()) {
                add("📍 $salon")
            }
            if (!rol.isNullOrBlank()) {
                add("Görevim: $rol")
            }
        }
        val govde = satirlar.joinToString("\n")
        return if (altMetin.isNotBlank()) "$govde\n\n$altMetin" else govde
    }

    private fun kullaniciRolu(mac: ArsivMaci, kullaniciAdi: String): String? {
        if (kullaniciAdi.isBlank()) return null
        mac.hakemPozisyonu(kullaniciAdi)?.let { pozisyon ->
            return "$pozisyon. Hakem"
        }
        return if (mac.masadaMi(kullaniciAdi)) "Masa Görevlisi" else null
    }

    private fun ligEtiketi(mac: ArsivMaci): String {
        val anaLig = mac.league.trim().ifBlank { mac.matchType.trim() }
        val grup = mac.grup?.trim()?.takeIf { it.isNotEmpty() }
        return when {
            anaLig.isEmpty() && grup == null -> ""
            anaLig.isEmpty() -> grupBilgisi(grup!!)
            grup == null -> anaLig
            else -> "$anaLig · ${grupBilgisi(grup)}"
        }
    }

    private fun grupBilgisi(grup: String): String =
        if (grup.startsWith("Grup", ignoreCase = true)) grup else "Grup $grup"

    private fun puanOzeti(satir: TbfPuanSatiri?): String? {
        if (satir == null) return null
        return "#${satir.sira} · ${satir.g}G-${satir.m}M"
    }
}
