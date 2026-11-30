package com.flugel.duduk.domain

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.data.net.AssignrAyristirici
import com.flugel.duduk.data.store.Birlestirici
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HakemProfiliTest {

    private val kullanici = "AHMET GÖKALP GÖKSU"

    private fun ornekArsivMaclari(): List<ArsivMaci> = listOf(
        ArsivMaci(
            anahtar = "M1|2026-10-10|18:00",
            matchNumber = "M1",
            matchType = "BÖLGE",
            date = "2026-10-10",
            time = "18:00",
            hall = "MEB SPOR SALONU",
            league = "U 16 ERKEK A",
            grup = "A",
            teamA = "TAKIM A",
            teamB = "TAKIM B",
            hakemler = listOf("ALPER ÖRNEKÇİ", kullanici, ""),
            masa = listOf("HAKEM 098", "HAKEM 089"),
            skor = Skor(70, 65, false, "tbf"),
        ),
        ArsivMaci(
            anahtar = "M2|2026-11-05|19:30",
            matchNumber = "M2",
            matchType = "BÖLGE",
            date = "2026-11-05",
            time = "19:30",
            hall = "ALTINDAĞ SPOR SALONU",
            league = "BÜYÜK ERKEK A",
            grup = "A",
            teamA = "TAKIM C",
            teamB = "TAKIM D",
            hakemler = listOf("ALPER ÖRNEKÇİ", "HAKEM 016", ""),
        ),
        ArsivMaci(
            anahtar = "M3|2026-11-12|20:00",
            matchNumber = "M3",
            matchType = "AGL",
            date = "2026-11-12",
            time = "20:00",
            hall = "MEB SPOR SALONU",
            league = "U12 ELİT",
            teamA = "TAKIM E",
            teamB = "TAKIM F",
            hakemler = listOf("ÇINAR DENEMEOĞLU", "ALPER ÖRNEKÇİ", "ŞEVVAL DENEME"),
            masa = listOf("İLKE TESTOĞLU"),
        ),
        // Kaldırılan maç profile ve listeye dahil edilmemeli
        ArsivMaci(
            anahtar = "M4|2026-11-15|15:00",
            matchNumber = "M4",
            matchType = "BÖLGE",
            date = "2026-11-15",
            time = "15:00",
            hall = "MEB SPOR SALONU",
            league = "U 14 ERKEK B",
            hakemler = listOf("ALPER ÖRNEKÇİ", kullanici, ""),
            kaldirildi = "2026-11-14T10:00:00Z",
        ),
    )

    @Test
    fun `profilHesapla hakem maclarini rolleri ligleri partnerleri ve aylik dagilimi dogru hesaplar`() {
        val profil = HakemProfiliHesaplayici.profilHesapla(
            maclar = ornekArsivMaclari(),
            hakemAdi = "alper örnekçi",
            kullaniciAdi = kullanici,
        )

        assertEquals("ALPER ÖRNEKÇİ", profil.ad)
        assertEquals(3, profil.toplamMac)
        assertEquals(3, profil.hakemMacSayisi)
        assertEquals(0, profil.masaMacSayisi)
        assertEquals(2, profil.birinciHakemSayisi)
        assertEquals(1, profil.ikinciHakemSayisi)
        assertEquals(0, profil.ucuncuHakemSayisi)
        assertEquals(1, profil.kullaniciIleBirlikteMacSayisi)
        assertEquals("2026-11-12", profil.sonMacTarihi)
        assertEquals("2026-10-10", profil.ilkMacTarihi)

        // Maçlar en yeni tarihten en eskiye sıralı
        assertEquals(listOf("M3", "M2", "M1"), profil.maclar.map { it.mac.matchNumber })
        assertTrue(profil.maclar.first().yardimciHakemMi)
        assertFalse(profil.maclar.first().birinciHakemMi)

        // Lig ve salon dağılımı
        assertEquals(3, profil.ligDagilimi.size)
        assertEquals(2, profil.salonDagilimi["MEB SPOR SALONU"])
        assertEquals(1, profil.salonDagilimi["ALTINDAĞ SPOR SALONU"])

        // Partnerler (4 farklı partner, her biri 1 maç -> toplam 4 birliktelik)
        assertEquals(4, profil.benzersizPartnerSayisi)
        assertEquals(4, profil.birlikteGorevSayisi)

        // Aylık dağılım kronolojik (2026-10 -> 1, 2026-11 -> 2)
        assertEquals(2, profil.aylikDagilim.size)
        assertEquals("2026-10", profil.aylikDagilim[0].ayAnahtari)
        assertEquals(1, profil.aylikDagilim[0].macSayisi)
        assertEquals("2026-11", profil.aylikDagilim[1].ayAnahtari)
        assertEquals(2, profil.aylikDagilim[1].macSayisi)
    }

    @Test
    fun `masa gorevlisi profili ve rol filtreleri dogru hesaplanir`() {
        val ogeler = HakemProfiliHesaplayici.listeOlustur(ornekArsivMaclari())
        val roller = HakemProfiliHesaplayici.mevcutRoller(ogeler)
        assertEquals(
            listOf(HakemRolFiltresi.TUMU, HakemRolFiltresi.BASHAKEM, HakemRolFiltresi.YARDIMCI, HakemRolFiltresi.MASA),
            roller,
        )

        val seldaProfil = HakemProfiliHesaplayici.profilHesapla(ornekArsivMaclari(), "HAKEM 098")
        assertEquals(1, seldaProfil.toplamMac)
        assertEquals(0, seldaProfil.hakemMacSayisi)
        assertEquals(1, seldaProfil.masaMacSayisi)
        assertEquals(listOf(PartnerSayisi("HAKEM 089", 1)), seldaProfil.partnerler)

        val masaFiltreli = HakemProfiliHesaplayici.listeFiltreleVeSirala(
            ogeler = ogeler,
            rolFiltresi = HakemRolFiltresi.MASA,
        )
        assertEquals(setOf("HAKEM 098", "HAKEM 089", "İLKE TESTOĞLU"), masaFiltreli.map { it.ad }.toSet())
    }

    @Test
    fun `turkce karakter katlamali arama harf seridi ve siralama secenekleri dogru calisir`() {
        val ogeler = HakemProfiliHesaplayici.listeOlustur(ornekArsivMaclari())

        // Türkçe karakter katlama: "cinar", "sevval"
        val cinar = HakemProfiliHesaplayici.listeFiltreleVeSirala(ogeler, arama = "cinar")
        assertEquals(listOf("ÇINAR DENEMEOĞLU"), cinar.map { it.ad })

        val sevval = HakemProfiliHesaplayici.listeFiltreleVeSirala(ogeler, arama = "sevval")
        assertEquals(listOf("ŞEVVAL DENEME"), sevval.map { it.ad })

        // Harf filtresi: Ç ve İ ayrımı
        val cHarfi = HakemProfiliHesaplayici.listeFiltreleVeSirala(ogeler, harfFiltresi = "Ç")
        assertEquals(listOf("ÇINAR DENEMEOĞLU"), cHarfi.map { it.ad })

        val iNoktali = HakemProfiliHesaplayici.listeFiltreleVeSirala(ogeler, harfFiltresi = "İ")
        assertEquals(listOf("İLKE TESTOĞLU"), iNoktali.map { it.ad })

        // Sıralama: Ad (A–Z)
        val adSirali = HakemProfiliHesaplayici.listeFiltreleVeSirala(ogeler, siralama = HakemSiralama.AD)
        assertEquals("AHMET GÖKALP GÖKSU", adSirali.first().ad)

        // Sıralama: Son Maç (en yeni 2026-11-12)
        val sonMacSirali = HakemProfiliHesaplayici.listeFiltreleVeSirala(ogeler, siralama = HakemSiralama.SON_MAC)
        assertEquals("2026-11-12", sonMacSirali.first().sonMacTarihi)

        // Lig filtresi
        val elitLig = HakemProfiliHesaplayici.listeFiltreleVeSirala(ogeler, ligFiltresi = "U12 ELİT")
        assertEquals(4, elitLig.size)
    }

    @Test
    fun `ornek assignr hakem ve masa verisinden liste ve profil hatasiz hesaplanir`() {
        val hakem = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val masa = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks-masa.json"))
        val arsiv = Birlestirici(kullanici).assignr(Arsiv(), hakem, masa).arsiv

        val ogeler = HakemProfiliHesaplayici.listeOlustur(arsiv.maclar.values)
        assertTrue(ogeler.size > 60)

        val ben = ogeler.firstOrNull { it.ad == kullanici }
        assertNotNull(ben)
        assertEquals(2, ben!!.toplamMac)
        assertEquals("2026-11-13", ben.sonMacTarihi)

        val benProfil = HakemProfiliHesaplayici.profilHesapla(arsiv.maclar.values, kullanici, kullanici)
        assertEquals(2, benProfil.toplamMac)
        assertEquals(2, benProfil.ikinciHakemSayisi)
        assertEquals(0, benProfil.kullaniciIleBirlikteMacSayisi)
        assertEquals(1, benProfil.aylikDagilim.size)
        assertEquals("2026-11", benProfil.aylikDagilim.single().ayAnahtari)
        assertTrue(benProfil.partnerler.isNotEmpty())
    }

    @Test
    fun `yedek HakemOzeti ile liste ve profil geriye uyumlu calisir`() {
        val ozet = HakemOzeti(
            ad = "ÖRNEK HAKEM",
            toplamMac = 5,
            birinciHakemSayisi = 3,
            ikinciHakemSayisi = 2,
            ucuncuHakemSayisi = 0,
            ligler = mapOf("U 14 ERKEK A" to 3, "U 16 ERKEK B" to 2),
            enSikPartner = PartnerSayisi("PARTNER BİR", 4),
            tumPartnerler = listOf(PartnerSayisi("PARTNER BİR", 4)),
        )

        val ogeler = HakemProfiliHesaplayici.listeOlustur(emptyList(), listOf(ozet))
        assertEquals(1, ogeler.size)
        assertNull(ogeler.single().sonMacTarihi)
        assertEquals(listOf(HakemRolFiltresi.TUMU, HakemRolFiltresi.BASHAKEM, HakemRolFiltresi.YARDIMCI), HakemProfiliHesaplayici.mevcutRoller(ogeler))

        val profil = HakemProfiliHesaplayici.profilHesapla(emptyList(), "ÖRNEK HAKEM", yedekOzet = ozet)
        assertEquals(5, profil.toplamMac)
        assertEquals(4, profil.birlikteGorevSayisi)
        assertTrue(profil.maclar.isEmpty())
    }

    @Test
    fun `tarih ve ay etiket bicimlendirmesi dogru calisir`() {
        assertEquals("13.11.2026", HakemProfiliHesaplayici.tarihGosterim("2026-11-13"))
        assertEquals("—", HakemProfiliHesaplayici.tarihGosterim(null))
        assertEquals("Kas 26", HakemProfiliHesaplayici.ayKisaEtiket("2026-11"))
        assertEquals("Oca 27", HakemProfiliHesaplayici.ayKisaEtiket("2027-01"))
    }
}
