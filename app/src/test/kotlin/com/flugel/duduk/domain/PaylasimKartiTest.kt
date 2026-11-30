package com.flugel.duduk.domain

import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.data.model.TbfPuanSatiri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaylasimKartiTest {

    private fun ornekMac(
        anahtar: String = "ANK-ABEL-2026-099|2026-11-23|19:30",
        tarih: String = "2026-11-23",
        saat: String = "19:30",
        salon: String = "MEB SPOR SALONU",
        lig: String = "U 14 ERKEK C",
        grup: String? = "A",
        matchType: String = "BÖLGE",
        teamA: String = "ÇANKAYA ÜNİVERSİTESİ SK",
        teamB: String = "ANKARA DSİ SK",
        hakemler: List<String> = listOf("AHMET GÖKALP GÖKSU", "HAKEM 001", "HAKEM 003"),
        masa: List<String> = listOf("MERVE YILMAZ"),
        skor: Skor? = null,
    ): ArsivMaci = ArsivMaci(
        anahtar = anahtar,
        matchNumber = "099",
        matchType = matchType,
        date = tarih,
        time = saat,
        hall = salon,
        league = lig,
        grup = grup,
        teamA = teamA,
        teamB = teamB,
        hakemler = hakemler,
        masa = masa,
        skor = skor,
    )

    @Test
    fun `1 - turkceTarih ISO tarihini Turkce gun ve ay adlariyla bicimler`() {
        assertEquals("23 Kasım Pazartesi", PaylasimKartiOlusturucu.turkceTarih("2026-11-23"))
        assertEquals("24 Kasım Salı", PaylasimKartiOlusturucu.turkceTarih("2026-11-24"))
        assertEquals("1 Ocak Perşembe", PaylasimKartiOlusturucu.turkceTarih("2026-01-01"))
        assertEquals("30 Ağustos Pazar", PaylasimKartiOlusturucu.turkceTarih("2026-08-30"))
        assertEquals("7 Şubat Cumartesi", PaylasimKartiOlusturucu.turkceTarih("2026-02-07"))
        assertEquals("25 Kasım Çarşamba", PaylasimKartiOlusturucu.turkceTarih(" 2026-11-25T18:00:00 "))
        assertEquals("", PaylasimKartiOlusturucu.turkceTarih("   "))
        assertEquals("belirsiz", PaylasimKartiOlusturucu.turkceTarih("belirsiz"))
    }

    @Test
    fun `2 - skorlu mac karti skor, baslik, durum ve paylasim metni uretir`() {
        val mac = ornekMac(
            skor = Skor(ev = 78, deplasman = 72, hukmen = false, kaynak = "tbf"),
        )
        val evPuan = TbfPuanSatiri(sira = 2, takimAdi = "ÇANKAYA ÜNİVERSİTESİ SK", o = 7, g = 6, m = 1, puan = 13, teamLogo = "https://ornek/ev.png")
        val depPuan = TbfPuanSatiri(sira = 4, takimAdi = "ANKARA DSİ SK", o = 7, g = 5, m = 2, puan = 12)

        val kart = PaylasimKartiOlusturucu.olustur(
            mac = mac,
            kullaniciAdi = "AHMET GÖKALP GÖKSU",
            evSirasi = evPuan,
            depSirasi = depPuan,
            depLogoUrl = "https://ornek/dep.png",
        )

        assertTrue(kart.skorVarMi)
        assertEquals("MAÇ SONUCU", kart.baslik)
        assertEquals("FİNAL", kart.durumEtiketi)
        assertEquals("78 - 72", kart.ortaDegerMetni)
        assertEquals("23 Kasım Pazartesi", kart.tarihMetni)
        assertEquals("U 14 ERKEK C · Grup A", kart.lig)
        assertEquals("1. Hakem", kart.rol)
        assertEquals("https://ornek/ev.png", kart.evLogoUrl)
        assertEquals("https://ornek/dep.png", kart.deplasmanLogoUrl)
        assertEquals("#2 · 6G-1M", kart.evSiraBilgisi)
        assertEquals("#4 · 5G-2M", kart.deplasmanSiraBilgisi)

        assertTrue(kart.paylasimMetni.contains("ÇANKAYA ÜNİVERSİTESİ SK 78 - 72 ANKARA DSİ SK"))
        assertTrue(kart.paylasimMetni.contains("23 Kasım Pazartesi · 19:30"))
        assertTrue(kart.paylasimMetni.contains("MEB SPOR SALONU"))
        assertTrue(kart.paylasimMetni.contains("Görevim: 1. Hakem"))
        assertTrue(kart.paylasimMetni.contains("#Düdük"))
    }

    @Test
    fun `3 - hukmen skorlu mac hukmen etiketi ve metni ekler`() {
        val mac = ornekMac(
            skor = Skor(ev = 20, deplasman = 0, hukmen = true, kaynak = "tbf"),
        )
        val kart = PaylasimKartiOlusturucu.olustur(mac = mac, kullaniciAdi = "")

        assertTrue(kart.hukmen)
        assertEquals("HÜKMEN", kart.durumEtiketi)
        assertEquals("20 - 0", kart.ortaDegerMetni)
        assertNull(kart.rol)
        assertTrue(kart.paylasimMetni.contains("20 - 0 ANKARA DSİ SK (Hükmen)"))
    }

    @Test
    fun `4 - skorsuz mac saat gosterir ve rol yoksa gorev satiri eklemez`() {
        val mac = ornekMac(
            saat = "18:45",
            salon = "",
            lig = "",
            grup = null,
            matchType = "AGL",
            skor = null,
        )
        val kartAtamali = PaylasimKartiOlusturucu.olustur(mac = mac, kullaniciAdi = "MERVE YILMAZ")
        assertFalse(kartAtamali.skorVarMi)
        assertEquals("GÖREV ATAMASI", kartAtamali.baslik)
        assertNull(kartAtamali.durumEtiketi)
        assertEquals("18:45", kartAtamali.ortaDegerMetni)
        assertEquals("Masa Görevlisi", kartAtamali.rol)
        assertEquals("AGL", kartAtamali.lig)
        assertTrue(kartAtamali.paylasimMetni.contains("ÇANKAYA ÜNİVERSİTESİ SK vs ANKARA DSİ SK"))
        assertTrue(kartAtamali.paylasimMetni.contains("Görevim: Masa Görevlisi"))
        assertFalse(kartAtamali.paylasimMetni.contains("📍"))

        val kartGorevsiz = PaylasimKartiOlusturucu.olustur(mac = mac, kullaniciAdi = "BAŞKA HAKEM")
        assertEquals("MAÇ PROGRAMI", kartGorevsiz.baslik)
        assertNull(kartGorevsiz.rol)
        assertFalse(kartGorevsiz.paylasimMetni.contains("Görevim:"))
    }

    @Test
    fun `5 - guvenliDosyaAdi duduk-mac onekli yalniz guvenli karakterli png adi uretir`() {
        val standart = PaylasimKartiOlusturucu.guvenliDosyaAdi("ANK-ABEL-A-2026-099|2026-11-24|19:30")
        assertEquals("duduk-mac-ank-abel-a-2026-099-2026-11-24-19-30.png", standart)

        val turkceVeTehlikeli = PaylasimKartiOlusturucu.guvenliDosyaAdi("../../Çankaya Şube/İğde:Ünlü*2026?")
        assertTrue(turkceVeTehlikeli.startsWith("duduk-mac-"))
        assertTrue(turkceVeTehlikeli.endsWith(".png"))
        assertFalse(turkceVeTehlikeli.contains("/"))
        assertFalse(turkceVeTehlikeli.contains("\\"))
        assertFalse(turkceVeTehlikeli.contains(".."))
        assertFalse(turkceVeTehlikeli.contains(":"))
        assertFalse(turkceVeTehlikeli.contains("|"))
        assertTrue(turkceVeTehlikeli.contains("cankaya"))
        assertTrue(turkceVeTehlikeli.contains("sube"))
        assertTrue(Regex("^duduk-mac-[a-z0-9-]+\\.png$").matches(turkceVeTehlikeli))

        val bos = PaylasimKartiOlusturucu.guvenliDosyaAdi("///...:::")
        assertEquals("duduk-mac-mac.png", bos)

        val cokUzun = PaylasimKartiOlusturucu.guvenliDosyaAdi("a".repeat(200))
        assertTrue(cokUzun.length <= "duduk-mac-.png".length + 80)
        assertTrue(Regex("^duduk-mac-[a-z0-9-]+\\.png$").matches(cokUzun))
    }
}
