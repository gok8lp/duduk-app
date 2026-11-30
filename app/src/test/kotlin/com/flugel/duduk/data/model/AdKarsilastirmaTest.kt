package com.flugel.duduk.data.model

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.net.AssignrAyristirici
import com.flugel.duduk.data.store.Birlestirici
import com.flugel.duduk.domain.IstatistikHesaplayici
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class AdKarsilastirmaTest {
    private val ben = "AHMET GÖKALP GÖKSU"

    @After
    fun varsayilanaDon() {
        AdKarsilastirma.takmaAdlariAyarla(AdKarsilastirma.VARSAYILAN_TAKMA_ADLAR)
    }

    @Test
    fun `turkce karakter buyuk kucuk harf ve bosluk farki eslesir`() {
        assertTrue(AdKarsilastirma.ayniKisi(ben, "ahmet gökalp göksu"))
        assertTrue(AdKarsilastirma.ayniKisi(ben, "AHMET GOKALP GOKSU"))
        assertTrue(AdKarsilastirma.ayniKisi(ben, "  AHMET   GÖKALP GÖKSU "))
        assertTrue(AdKarsilastirma.ayniKisi("ahmet gokalp goksu", "AHMET GÖKALP GÖKSU"))
        assertTrue(AdKarsilastirma.ayniKisi(ben, "AHMET GÖKALP GÖKSÜ"))
        assertEquals("AHMET GOKALP GOKSU", AdKarsilastirma.katla("Ahmet Gökalp Göksu"))
        assertEquals("ISIK IGDIR", AdKarsilastirma.katla("ışık ığdır"))
    }

    @Test
    fun `soyad yanlis girilmis AKSU kaydi alternatif liste olmadan da eslesir`() {
        assertTrue(AdKarsilastirma.ayniKisi(ben, "AHMET GÖKALP AKSU", alternatifler = emptyList()))
        assertTrue(AdKarsilastirma.ayniKisi(ben, "Ahmet Gökalp Aksu", alternatifler = emptyList()))
    }

    @Test
    fun `kucuk yazim hatalari eslesir`() {
        assertTrue(AdKarsilastirma.ayniKisi(ben, "AHMED GÖKALP GÖKSU", emptyList()))
        assertTrue(AdKarsilastirma.ayniKisi(ben, "AHMET GÖKALP GÖKSUU", emptyList()))
        assertTrue(AdKarsilastirma.ayniKisi(ben, "AHMET GÖKAP GÖKSU", emptyList()))
    }

    @Test
    fun `farkli kisiler eslesmez`() {
        val yok = emptyList<String>()
        assertFalse(AdKarsilastirma.ayniKisi(ben, "MEHMET GÖKALP GÖKSU", yok))
        assertFalse(AdKarsilastirma.ayniKisi(ben, "AHMET GÖKHAN GÖKSU", yok))
        assertFalse(AdKarsilastirma.ayniKisi(ben, "AHMET GÖKALP AKSOY", yok))
        assertFalse(AdKarsilastirma.ayniKisi(ben, "AHMET GÖKALP YILMAZ", yok))
        assertFalse(AdKarsilastirma.ayniKisi(ben, "AHMET GÖKSU", yok))
        assertFalse(AdKarsilastirma.ayniKisi(ben, "AHMET GÖKALP", yok))
        assertFalse(AdKarsilastirma.ayniKisi(ben, "AHMET GÖKALP GÖKSU KAYA", yok))
        assertFalse(AdKarsilastirma.ayniKisi(ben, "", yok))
        assertFalse(AdKarsilastirma.ayniKisi("", ben, yok))
        // 2 kelimeli adlarda soyad kuralı yok, yalnız 1 harf farkı tolere edilir
        assertFalse(AdKarsilastirma.ayniKisi("ÖRNEK HAKEM ÜÇ", "EMRE ÖZKAN", yok))
        assertFalse(AdKarsilastirma.ayniKisi("ALİ ŞEN", "ALİ ŞAN", yok))
    }

    @Test
    fun `ornek verideki hicbir baska hakem kullaniciyla eslesmez`() {
        val hakem = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val masa = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks-masa.json"))
        val adlar = (hakem + masa).flatMap {
            listOfNotNull(
                it.referee1, it.referee2, it.referee3,
                it.tableOfficial1, it.tableOfficial2, it.tableOfficial3, it.tableOfficial4,
            )
        }.filter { it.isNotBlank() }.toSet()
        val eslesenler = adlar.filter { AdKarsilastirma.ayniKisi(ben, it) }
        assertEquals(setOf(ben), eslesenler.map { AdKarsilastirma.anahtar(it) }.toSet())
    }

    @Test
    fun `ayarlanan alternatif yazim eslesir ve kaldirilinca eslesmez`() {
        val baskaAd = "GÖKALP GÖKSU"
        assertFalse(AdKarsilastirma.ayniKisi(ben, baskaAd))
        AdKarsilastirma.takmaAdlariAyarla(listOf("  gökalp göksu ", ""))
        assertTrue(AdKarsilastirma.ayniKisi(ben, baskaAd))
        assertTrue(AdKarsilastirma.ayniKisi(ben, "GOKALP GOKSU"))
        AdKarsilastirma.takmaAdlariAyarla(emptyList())
        assertFalse(AdKarsilastirma.ayniKisi(ben, baskaAd))
    }

    private fun mac(hakemler: List<String>, masa: List<String> = emptyList()) = ArsivMaci(
        anahtar = "ANK-1|2026-11-13|18:00",
        matchNumber = "ANK-1",
        date = "2026-11-13",
        time = "18:00",
        hakemler = hakemler,
        masa = masa,
    )

    @Test
    fun `AKSU yazilmis mac gorevli sayilir ve pozisyonu dogru bulunur`() {
        val m = mac(listOf("BAŞ HAKEM", "AHMET GÖKALP AKSU", ""))
        assertTrue(m.gorevliMi(ben))
        assertEquals(2, m.hakemPozisyonu(ben))
        assertTrue(mac(emptyList(), masa = listOf("ahmet gökalp aksu")).masadaMi(ben))
        assertFalse(mac(listOf("BAŞ HAKEM", "İKİNCİ HAKEM")).gorevliMi(ben))
    }

    @Test
    fun `birebir yazim toleransli eslesmeden once tercih edilir`() {
        val m = mac(listOf("AHMET GÖKALP AKSU", "AHMET GÖKALP GÖKSU", ""))
        assertEquals(2, m.hakemPozisyonu(ben))
    }

    @Test
    fun `AKSU yazilmis atama birlestiricide kullanicinin yeni atamasi olarak bildirilir`() {
        val ilk = AssignrAtama(
            week = "7-13 Kasım 2026", matchType = "BÖLGE", date = "2026-11-10", time = "18:00",
            matchNumber = "ANK-0", referee1 = "BAŞKA HAKEM",
        )
        val t0 = Instant.parse("2026-11-11T10:00:00Z")
        val birlestirici = Birlestirici(ben)
        val arsiv = birlestirici.assignr(Arsiv(), listOf(ilk), null, t0).arsiv

        val aksu = AssignrAtama(
            week = "7-13 Kasım 2026", matchType = "BÖLGE", date = "2026-11-13", time = "19:30",
            hall = "TAHA AKGÜL SPOR SALONU", league = "U 16 ERKEK A", matchNumber = "ANK-U16E-A-2026-999",
            teamA = "EV", teamB = "DEP", referee1 = "BAŞ HAKEM", referee2 = "AHMET GÖKALP AKSU",
        )
        val sonuc = birlestirici.assignr(arsiv, listOf(ilk, aksu), null, t0.plusSeconds(3600))
        val yeni = sonuc.degisiklikler.filter { it.tur == DegisiklikTuru.YENI_ATAMA }
        assertEquals(1, yeni.size)
        assertTrue(sonuc.arsiv.maclar.values.single { it.matchNumber == "ANK-U16E-A-2026-999" }.gorevliMi(ben))
    }

    @Test
    fun `AKSU kaydi kisisel istatistige girer ve kullanici kendi partneri sayilmaz`() {
        val maclar = listOf(
            mac(listOf("BAŞ HAKEM", "AHMET GÖKALP AKSU", "")),
            mac(listOf(ben, "BAŞ HAKEM", "")).copy(anahtar = "ANK-2|2026-11-14|18:00", matchNumber = "ANK-2", date = "2026-11-14"),
        )
        val ist = IstatistikHesaplayici.kisiselIstatistik(maclar, ben)
        assertEquals(2, ist.toplamHakemMaci)
        assertEquals(1, ist.birinciHakemMaci)
        assertEquals(1, ist.ikinciHakemMaci)
        assertEquals(listOf("BAŞ HAKEM"), ist.enSikPartnerler.map { it.hakemAdi })
        assertEquals(2, ist.enSikPartnerler.single().birlikteMacSayisi)
    }

    @Test
    fun `levenshtein uzakligi ve erken cikis`() {
        assertEquals(2, AdKarsilastirma.levenshtein("GOKSU", "AKSU"))
        assertEquals(0, AdKarsilastirma.levenshtein("AKSU", "AKSU"))
        assertEquals(3, AdKarsilastirma.levenshtein("GOKSU", "YILMAZ", 2))
    }

    // v0.4.1: regex'siz + önbellekli katla/anahtar, eski (regex'li) uygulamayla birebir aynı çıktı vermeli.
    private val eskiTr = java.util.Locale.forLanguageTag("tr-TR")
    private val eskiBosluk = Regex("""\s+""")
    private fun eskiAnahtar(ad: String) = ad.trim().uppercase(eskiTr).replace(eskiBosluk, " ")
    private fun eskiKatla(ad: String): String {
        val b = StringBuilder(ad.length)
        for (c in eskiAnahtar(ad)) {
            val k = when (c) {
                'Ç' -> 'C'
                'Ğ' -> 'G'
                'İ', 'I', 'Î', 'Ì', 'Í' -> 'I'
                'Ö', 'Ô', 'Ò', 'Ó' -> 'O'
                'Ş' -> 'S'
                'Ü', 'Û', 'Ù', 'Ú' -> 'U'
                'Â', 'À', 'Á', 'Ä' -> 'A'
                'Ê', 'È', 'É', 'Ë' -> 'E'
                else -> if (c in 'A'..'Z' || c in '0'..'9') c else ' '
            }
            b.append(k)
        }
        return b.toString().trim().replace(eskiBosluk, " ")
    }

    @Test
    fun `hizli katla ve anahtar eski regexli uygulamayla ayni`() {
        val ornekler = listOf(
            "", " ", "\t\n", "AHMET GÖKALP GÖKSU", "  ahmet\t gökalp\n\ngöksu  ", "ışık ığdır", "İİ ii Iı",
            "O'NEİL-SMİTH JR.", "Çağrı Şükrü Öztürk", "a\u000Bb\u000Cc\rd", "x\u00A0y", "mehmet  ali\u2003veli",
            "ŞÜKRÜ  ", "  1. HAKEM: ALİ", "ZEYNEP Ü. ÇELİK", "André Müller", "straße", "i\u0307stanbul", "..--..",
        )
        val rastgele = java.util.Random(42)
        val harfler = "abcçdefgğhıijklmnoöprsştuüvyzABCÇDEFGĞHIİJKLMNOÖPRSŞTUÜVYZ0123456789 .'-\t\nâêîôû"
        val tumu = ornekler + List(2000) { String(CharArray(rastgele.nextInt(25)) { harfler[rastgele.nextInt(harfler.length)] }) }
        for (ad in tumu) {
            assertEquals("anahtar [$ad]", eskiAnahtar(ad), AdKarsilastirma.anahtar(ad))
            assertEquals("katla [$ad]", eskiKatla(ad), AdKarsilastirma.katla(ad))
            // Önbellekten ikinci okuma da aynı.
            assertEquals("katla2 [$ad]", eskiKatla(ad), AdKarsilastirma.katla(ad))
        }
    }

    @Test
    fun `onbellek siniri asilinca dogru sonuc vermeye devam eder`() {
        repeat(10_000) { i ->
            val ad = "hakem $i göksu"
            assertEquals(eskiKatla(ad), AdKarsilastirma.katla(ad))
        }
        assertEquals("AHMET GOKALP GOKSU", AdKarsilastirma.katla("Ahmet Gökalp Göksu"))
    }
}
