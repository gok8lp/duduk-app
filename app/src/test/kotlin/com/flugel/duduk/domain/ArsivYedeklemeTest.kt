package com.flugel.duduk.domain

import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.DegisiklikTuru
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ArsivYedeklemeTest {
    @Test
    fun `bos arsiv disa aktarilip ice aktarilamaz ama gecerli json okunur`() {
        val metin = ArsivYedekleme.disaAktar(Arsiv())
        assertTrue(ArsivYedekleme.iceAktar(Arsiv(), metin).isFailure)
        assertTrue(ArsivYedekleme.iceAktar(Arsiv(), "bozuk {").isFailure)
        assertTrue(ArsivYedekleme.iceAktar(Arsiv(), "").isFailure)
    }

    private fun mac(anahtar: String, teamA: String) = com.flugel.duduk.data.model.ArsivMaci(
        anahtar = anahtar, matchNumber = anahtar, matchType = "AGL", date = "2026-11-24", time = "17:30",
        hall = "GİMSA PARK AVM", league = "U10", grup = null, teamA = teamA, teamB = "B",
        hakemler = listOf("A", "B", ""), masa = emptyList(), skor = null,
    )

    @Test
    fun `ice aktarma yeni maclari ekler yerel kaydi korur`() {
        val yerel = Arsiv(maclar = mapOf("1" to mac("1", "YEREL")))
        val yedek = Arsiv(maclar = mapOf("1" to mac("1", "ESKI"), "2" to mac("2", "YENI")))
        val sonuc = ArsivYedekleme.iceAktar(yerel, ArsivYedekleme.disaAktar(yedek)).getOrThrow()
        assertEquals(1, sonuc.yeniMacSayisi)
        assertEquals(2, sonuc.toplamMac)
        assertEquals("YEREL", sonuc.arsiv.maclar.getValue("1").teamA)
    }

    @Test
    fun `dosya adi tarihli`() {
        assertEquals("duduk-arsiv-2026-11-24.json", ArsivYedekleme.dosyaAdi(LocalDate.parse("2026-11-24")))
    }

    @Test
    fun `bildirim turu suzgeci ayarlara uyar`() {
        assertTrue(BildirimTuruSuzgeci.izinli(DegisiklikTuru.YENI_ATAMA, gorev = true, degisiklik = false, sonuc = false))
        assertFalse(BildirimTuruSuzgeci.izinli(DegisiklikTuru.YENI_HAFTA, gorev = false, degisiklik = true, sonuc = true))
        assertTrue(BildirimTuruSuzgeci.izinli(DegisiklikTuru.ATAMA_KALDIRILDI, gorev = false, degisiklik = true, sonuc = false))
        assertFalse(BildirimTuruSuzgeci.izinli(DegisiklikTuru.SKOR_GIRILDI, gorev = true, degisiklik = true, sonuc = false))
    }

    @Test
    fun `zaman bicimi istanbul saatine cevirir`() {
        assertEquals("24 Kas 03:32", ZamanBicimi.kisa("2026-11-24T00:32:33.854813Z"))
        assertEquals("dün", ZamanBicimi.kisa("dün"))
    }
}
