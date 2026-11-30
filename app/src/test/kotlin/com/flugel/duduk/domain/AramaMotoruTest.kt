package com.flugel.duduk.domain

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.LigDurumu
import com.flugel.duduk.data.model.LigKaydi
import com.flugel.duduk.data.model.Salon
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.data.model.TbfFaaliyet
import com.flugel.duduk.data.net.AssignrAyristirici
import com.flugel.duduk.data.net.TbfAyristirici
import com.flugel.duduk.data.store.Birlestirici
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AramaMotoruTest {

    private fun ornekMac(
        no: String,
        teamA: String,
        teamB: String,
        league: String = "U 14 ERKEK B",
        matchType: String = "BÖLGE",
        hall: String = "TAHA AKGÜL SPOR SALONU",
        date: String = "2026-11-15",
        time: String = "18:30",
        hakemler: List<String> = listOf("ALİ ŞEN", "AHMET GÖKALP GÖKSU", ""),
        skor: Skor? = null,
    ) = ArsivMaci(
        anahtar = "$no|$date|$time",
        matchNumber = no,
        matchType = matchType,
        date = date,
        time = time,
        hall = hall,
        league = league,
        teamA = teamA,
        teamB = teamB,
        hakemler = hakemler,
        skor = skor,
    )

    @Test
    fun `turkce karakter katlama cankaya CANKAYA ve i I eslesmesi calisir`() {
        val veri = AramaVerisi(
            maclar = listOf(
                ornekMac(
                    no = "ANK-1",
                    teamA = "ÇANKAYA ÜNİVERSİTESİ",
                    teamB = "IŞIKSPOR",
                    hall = "İZMİR SALONU",
                    hakemler = listOf("ÖMER ÇELİK", "IŞIL ŞAHİN", ""),
                ),
            ),
        )

        val cankayaKucuk = AramaMotoru.ara("çankaya", veri, AramaSekmesi.TAKIM)
        val cankayaBuyuk = AramaMotoru.ara("CANKAYA", veri, AramaSekmesi.TAKIM)
        assertEquals(1, cankayaKucuk.size)
        assertEquals(cankayaKucuk.map { it.baslik }, cankayaBuyuk.map { it.baslik })
        assertEquals("ÇANKAYA ÜNİVERSİTESİ", cankayaKucuk.first().baslik)

        // ı / i / İ / I katlama doğrulaması
        val isikKucukI = AramaMotoru.ara("isik", veri, AramaSekmesi.TAKIM)
        val isikNoktasizI = AramaMotoru.ara("ışık", veri, AramaSekmesi.TAKIM)
        val isikBuyukI = AramaMotoru.ara("ISIK", veri, AramaSekmesi.TAKIM)
        assertEquals(1, isikKucukI.size)
        assertEquals("IŞIKSPOR", isikKucukI.first().baslik)
        assertEquals(isikKucukI.first().baslik, isikNoktasizI.first().baslik)
        assertEquals(isikKucukI.first().baslik, isikBuyukI.first().baslik)

        // Hakem aramasında IŞIL / isil / İŞİL eşleşmesi
        val isilSonuc = AramaMotoru.ara("isil", veri, AramaSekmesi.HAKEM)
        assertEquals(listOf("IŞIL ŞAHİN"), isilSonuc.map { it.baslik })
    }

    @Test
    fun `puanlama siralamasi tam eslesme buyuktur onek buyuktur icerir`() {
        val veri = AramaVerisi(
            maclar = listOf(
                ornekMac("M1", "BÜYÜKÇANKAYA", "ANKARA"),
                ornekMac("M2", "ÇANKAYA ÜNİVERSİTESİ", "ANKARA"),
                ornekMac("M3", "ÇANKAYA", "ANKARA"),
                ornekMac("M4", "GÖLBAŞI ÇANKAYASPOR", "ANKARA"),
                ornekMac("M5", "TED ANKARA", "ORMANSPOR", hall = "ÇANKAYA SALONU"),
            ),
        )

        val takimlar = AramaMotoru.ara("CANKAYA", veri, AramaSekmesi.TAKIM)
        assertEquals(
            listOf(
                "ÇANKAYA",              // Tam eşleşme
                "ÇANKAYA ÜNİVERSİTESİ", // Önek
                "GÖLBAŞI ÇANKAYASPOR",  // Kelime öneki
                "BÜYÜKÇANKAYA",         // Kelime içi (contains)
            ),
            takimlar.map { it.baslik },
        )
        assertTrue(takimlar[0].puan > takimlar[1].puan)
        assertTrue(takimlar[1].puan > takimlar[2].puan)
        assertTrue(takimlar[2].puan > takimlar[3].puan)
    }

    @Test
    fun `tek sorgu tum turlerde arama yapar ve tur basina siniri uygular`() {
        val takimlar = (1..15).map { i ->
            ornekMac("M-$i", "ANKARA TAKIM $i", "RAKİP $i")
        }
        val veri = AramaVerisi(
            maclar = takimlar,
            salonlar = listOf(Salon(name = "ANKARA SPOR SALONU", aliases = listOf("ANKARA SS"))),
            faaliyetler = listOf(
                TbfFaaliyet(faaliyetId = 22328.0, sezonAdi = "2026-2027", faaliyetAdi = "Ankara U14 Erkekler", yasGrubu = "U14", cinsiyet = "Erkek"),
            ),
            dinamikLigler = listOf(
                LigKaydi(matchType = "AGL", league = "ANKARA GELİŞİM LİGİ", durum = LigDurumu.TANINMAYAN),
            ),
        )

        val tumSonuclar = AramaMotoru.ara("ankara", veri, AramaSekmesi.TUMU, turBasinaSinir = 4)
        val gruplar = tumSonuclar.groupBy { it.tur }
        assertEquals(4, gruplar[AramaSonucTuru.TAKIM]?.size)
        assertEquals(4, gruplar[AramaSonucTuru.MAC]?.size)
        assertTrue(gruplar[AramaSonucTuru.SALON]?.isNotEmpty() == true)
        assertTrue(gruplar[AramaSonucTuru.LIG]?.isNotEmpty() == true)

        // Sekme filtresi yalnız ilgili türü döner
        val yalnizSalon = AramaMotoru.ara("ankara", veri, AramaSekmesi.SALON, turBasinaSinir = 10)
        assertTrue(yalnizSalon.isNotEmpty())
        assertTrue(yalnizSalon.all { it.tur == AramaSonucTuru.SALON })
    }

    @Test
    fun `salon takma adi ve U14 U 14 lig farki eslesir`() {
        val veri = AramaVerisi(
            salonlar = listOf(
                Salon(
                    name = "M.SAİT ZARİFOĞLU SPOR SALONU",
                    aliases = listOf("M.SAİT ZARİFOĞLU SS"),
                    lat = 39.91,
                    lng = 32.80,
                ),
            ),
            faaliyetler = listOf(
                TbfFaaliyet(faaliyetId = 22328.0, sezonAdi = "2026-2027", faaliyetAdi = "Ankara U14 Erkekler", yasGrubu = "U14", cinsiyet = "Erkek"),
            ),
            maclar = listOf(
                ornekMac("M-U14", "TED", "DSİ", league = "U 14 ERKEK B"),
            ),
        )

        val salonSonuc = AramaMotoru.ara("zarifoglu ss", veri, AramaSekmesi.SALON)
        assertEquals(listOf("M.SAİT ZARİFOĞLU SPOR SALONU"), salonSonuc.map { it.baslik })

        val ligSonuc = AramaMotoru.ara("u14", veri, AramaSekmesi.LIG)
        assertTrue(ligSonuc.any { it.baslik == "Ankara U14 Erkekler" })
        assertTrue(ligSonuc.any { it.baslik == "U 14 ERKEK B" })
    }

    @Test
    fun `eslesenAraliklar turkce karakterlerde dogru orijinal indeksleri dondurur`() {
        val araliklar1 = AramaMotoru.eslesenAraliklar("Çankaya Üniversitesi", "cankaya")
        assertEquals(listOf(0..6), araliklar1)

        val araliklar2 = AramaMotoru.eslesenAraliklar("IŞIK İZMİR SPOR", "isik izmir")
        assertEquals(listOf(0..9), araliklar2)

        val araliklar3 = AramaMotoru.eslesenAraliklar("Ahmet Gökalp Göksu", "ahmet goksu")
        assertEquals(listOf(0..4, 13..17), araliklar3)

        assertTrue(AramaMotoru.eslesenAraliklar("TED Ankara", "").isEmpty())
    }

    @Test
    fun `son aramalar en cok 10 tekrarsiz ve en yeni basta kalir`() {
        var liste = emptyList<String>()
        for (i in 1..12) {
            liste = AramaMotoru.sonAramaEkle(liste, "Arama $i")
        }
        assertEquals(10, liste.size)
        assertEquals("Arama 12", liste.first())
        assertEquals("Arama 3", liste.last())

        // Türkçe katlamada aynı olan sorgu tekrar eklenince başa taşınır ve sayı artmaz
        liste = AramaMotoru.sonAramaEkle(liste, "arama 5")
        assertEquals(10, liste.size)
        assertEquals("arama 5", liste.first())
        assertFalse(liste.drop(1).contains("Arama 5"))

        // Silme ve temizleme
        liste = AramaMotoru.sonAramaSil(liste, "ARAMA 5")
        assertEquals(9, liste.size)
        assertTrue(AramaMotoru.sonAramalariTemizle().isEmpty())
    }

    @Test
    fun `gercek ornek arsiv ve puan durumu verisinde arama calisir`() {
        val hakem = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val masa = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks-masa.json"))
        val salonlar = AssignrAyristirici.salonlar(Ornekler.oku("assignr/venues.json"))
        val puanGruplari = TbfAyristirici.puanDurumu(Ornekler.oku("tbf/standings-22328.json"))
        val arsiv = Birlestirici("AHMET GÖKALP GÖKSU").assignr(Arsiv(), hakem, masa).arsiv
        val tumHakemler = IstatistikHesaplayici.tumHakemler(arsiv.maclar.values)

        val veri = AramaVerisi(
            maclar = arsiv.maclar.values,
            puanDurumlari = mapOf(22328L to puanGruplari),
            hakemler = tumHakemler,
            salonlar = salonlar,
        )

        val hakemSonuc = AramaMotoru.ara("gokalp", veri, AramaSekmesi.HAKEM)
        assertTrue(hakemSonuc.any { it.baslik == "AHMET GÖKALP GÖKSU" })

        val salonSonuc = AramaMotoru.ara("taha akgul", veri, AramaSekmesi.SALON)
        assertTrue(salonSonuc.any { it.baslik.contains("TAHA AKGÜL") })

        val takimSonuc = AramaMotoru.ara("ted", veri, AramaSekmesi.TAKIM)
        assertTrue(takimSonuc.isNotEmpty())
    }
}
