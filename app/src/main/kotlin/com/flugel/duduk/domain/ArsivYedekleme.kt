package com.flugel.duduk.domain

import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.DegisiklikTuru
import com.flugel.duduk.data.net.DudukJson
import com.flugel.duduk.data.store.SunucuArsivAktarici
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Ayarlar › Arşiv ve yedekleme (v0.4.0): JSON dışa/içe aktarma. Saf Kotlin; testi ArsivYedeklemeTest. */
object ArsivYedekleme {
    data class IceAktarmaSonucu(val arsiv: Arsiv, val yeniMacSayisi: Int, val toplamMac: Int)

    fun dosyaAdi(tarih: LocalDate): String = "duduk-arsiv-$tarih.json"

    fun disaAktar(arsiv: Arsiv): String = DudukJson.encodeToString(Arsiv.serializer(), arsiv)

    /**
     * Yedek dosyasını yerel arşive ekler: dosyadaki maçlar eklenir, aynı anahtarlı yerel kayıtlar korunur
     * (yerel değişiklik/iptal geçmişi kaybolmaz). Bozuk ya da Düdük arşivi olmayan dosyada hata döner.
     */
    fun iceAktar(yerel: Arsiv, metin: String): Result<IceAktarmaSonucu> = runCatching {
        require(metin.isNotBlank()) { "Dosya boş" }
        val gelen = DudukJson.decodeFromString(Arsiv.serializer(), metin)
        require(gelen.maclar.isNotEmpty() || gelen.haftalar.isNotEmpty()) { "Dosyada Düdük maç arşivi bulunamadı" }
        val birlesik = SunucuArsivAktarici.birlestir(yerel, gelen)
        IceAktarmaSonucu(
            arsiv = birlesik,
            yeniMacSayisi = (birlesik.maclar.keys - yerel.maclar.keys).size,
            toplamMac = birlesik.maclar.size,
        )
    }
}

/** Ayarlardaki bildirim türü anahtarlarını değişiklik türlerine eşler (v0.4.0'a kadar yalnız kaydediliyordu). */
object BildirimTuruSuzgeci {
    fun izinli(tur: DegisiklikTuru, gorev: Boolean, degisiklik: Boolean, sonuc: Boolean): Boolean = when (tur) {
        DegisiklikTuru.YENI_HAFTA, DegisiklikTuru.YENI_ATAMA -> gorev
        DegisiklikTuru.ATAMA_DEGISTI, DegisiklikTuru.ATAMA_KALDIRILDI -> degisiklik
        DegisiklikTuru.SKOR_GIRILDI -> sonuc
    }
}

/** "2026-11-24T00:32:33.85Z" → "24 Kas 03:32" (Europe/Istanbul); ayrıştırılamazsa metnin kendisi. */
object ZamanBicimi {
    private val BICIM = DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.forLanguageTag("tr-TR"))
    private val TR = ZoneId.of("Europe/Istanbul")
    fun kisa(isoAn: String): String =
        runCatching { Instant.parse(isoAn.trim()).atZone(TR).format(BICIM) }.getOrDefault(isoAn)
}
