package com.flugel.duduk.domain

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.net.AssignrAyristirici
import com.flugel.duduk.data.store.Birlestirici
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BenOzetleriTest {
    private val kullanici = "AHMET GÖKALP GÖKSU"

    @Test
    fun `bos istatistik ve null kazanc raporunda sifir ve bos durumlar uretilir`() {
        val bos = KisiselIstatistik(
            hakemAdi = kullanici,
            toplamHakemMaci = 0,
            toplamMasaMaci = 0,
            birinciHakemMaci = 0,
            ikinciHakemMaci = 0,
            ucuncuHakemMaci = 0,
            ligDagilimi = emptyMap(),
            ayDagilimi = emptyMap(),
            salonDagilimi = emptyMap(),
            enSikPartnerler = emptyList(),
            takimSonuclari = emptyList(),
        )

        val ozet = BenOzetleri.hesapla(bos, kazancRaporu = null, buAy = "2026-11")
        assertEquals(0, ozet.toplamGorev)
        assertEquals(0, ozet.buAyMacSayisi)
        assertNull(ozet.buAyKazancTl)
        assertNull(ozet.ortalamaUcretTl)
        assertNull(ozet.enCokLig)
        assertNull(ozet.enCokSalon)
        assertNull(ozet.enCokPartner)
        assertNull(ozet.enYogunAy)
        assertTrue(ozet.aylikGrafik.isEmpty())
        assertNull(ozet.aylikMacHedefi)
        assertNull(ozet.aylikKazancHedefi)
        assertEquals(4, ozet.rolDagilimi.size)
        assertTrue(ozet.rolDagilimi.all { it.sayi == 0 && it.yuzde == 0 })
    }

    @Test
    fun `tanimsiz ucretler ortalama hesaba sifir olarak dahil edilmez`() {
        val tablo = UcretTablosu()
        val maclar = listOf(
            ArsivMaci(
                anahtar = "BOLGE-1|2026-11-05|18:00",
                matchNumber = "BOLGE-1",
                matchType = "BÖLGE",
                date = "2026-11-05",
                time = "18:00",
                hall = "ARENA",
                league = "U 14 ERKEK B",
                hakemler = listOf(kullanici, "PARTNER A", ""),
            ),
            ArsivMaci(
                anahtar = "AGL-1|2026-11-12|11:00",
                matchNumber = "AGL-1",
                matchType = "AGL",
                date = "2026-11-12",
                time = "11:00",
                hall = "ARENA",
                league = "U12 ELİT",
                hakemler = listOf("PARTNER B", kullanici, ""),
            ),
            ArsivMaci(
                anahtar = "ABL-1|2026-10-20|20:00",
                matchNumber = "ABL-1",
                matchType = "ABL",
                date = "2026-10-20",
                time = "20:00",
                hall = "MİLLİ PİYANGO",
                league = "ABL",
                hakemler = listOf(kullanici, "PARTNER A", ""),
            ),
            ArsivMaci(
                anahtar = "AGL-MASA|2026-11-15|14:00",
                matchNumber = "AGL-MASA",
                matchType = "AGL",
                date = "2026-11-15",
                time = "14:00",
                hall = "ARENA",
                league = "U11",
                masa = listOf(kullanici),
            ),
        )

        val istatistik = IstatistikHesaplayici.kisiselIstatistik(maclar, kullanici)
        val rapor = KazancHesaplayici.hesapla(maclar, kullanici, tablo)
        val ozet = BenOzetleri.hesapla(istatistik, rapor, buAy = "2026-11")

        assertEquals(4, ozet.toplamGorev)
        assertEquals(3, ozet.buAyMacSayisi)
        assertEquals(2, ozet.buAyHakemMaci)
        assertEquals(1, ozet.buAyMasaMaci)
        // Kasım'da: BOLGE-1 tanımsız, AGL-1 = 1700 TL, AGL-MASA = 850 TL => 2550 TL
        assertEquals(2550, ozet.buAyKazancTl)
        assertEquals(2, ozet.buAyTanimliMacSayisi)
        assertEquals(1, ozet.buAyTanimsizMacSayisi)

        // Sezon: AGL-1 (1700) + ABL-1 (3250) + AGL-MASA (850) = 5800 / 3 tanımlı = 1933 TL (BOLGE tanımsız hariç!)
        assertEquals(1933, ozet.ortalamaUcretTl)
        assertEquals(3250, ozet.enYuksekMacUcretiTl)

        // En çok salon & partner
        assertEquals("ARENA" to 2, ozet.enCokSalon)
        assertEquals("PARTNER A", ozet.enCokPartner?.hakemAdi)
        assertEquals(2, ozet.enCokPartner?.birlikteMacSayisi)

        // Kronolojik grafik sırası: 2026-10 önce, 2026-11 sonra
        assertEquals(listOf("2026-10", "2026-11"), ozet.aylikGrafik.map { it.donem })
        assertEquals(3250, ozet.aylikGrafik[0].kesinToplamTl)
        assertEquals(2550, ozet.aylikGrafik[1].kesinToplamTl)
        assertEquals("2026-11", ozet.enYogunAy?.donem)

        // Rol dağılımı toplam %100
        assertEquals(4, ozet.rolDagilimi.size)
        assertEquals(2, ozet.rolDagilimi[0].sayi) // 1. Hakem
        assertEquals(1, ozet.rolDagilimi[1].sayi) // 2. Hakem
        assertEquals(0, ozet.rolDagilimi[2].sayi) // 3. Hakem
        assertEquals(1, ozet.rolDagilimi[3].sayi) // Masa Görevlisi

        // Sezon rol bazlı kazanç dağılımı
        val dagilim = ozet.sezonKazancDagilimi
        assertNotNull(dagilim)
        assertEquals(3, dagilim!!.hakemMacSayisi)
        assertEquals(2, dagilim.hakemTanimliSayisi)
        assertEquals(4950, dagilim.hakemToplamTl)
        assertEquals(1, dagilim.masaMacSayisi)
        assertEquals(1, dagilim.masaTanimliSayisi)
        assertEquals(850, dagilim.masaToplamTl)
    }

    @Test
    fun `hedefler null veya sifirsa gizlenir pozitifse ilerleme hesaplanir`() {
        val istatistik = KisiselIstatistik(
            hakemAdi = kullanici,
            toplamHakemMaci = 6,
            toplamMasaMaci = 2,
            birinciHakemMaci = 3,
            ikinciHakemMaci = 3,
            ucuncuHakemMaci = 0,
            ligDagilimi = mapOf("U16" to 6),
            ayDagilimi = mapOf("2026-11" to 6),
            salonDagilimi = mapOf("ARENA" to 6),
            enSikPartnerler = emptyList(),
            takimSonuclari = emptyList(),
        )
        val rapor = KazancRaporu(
            macKayitlari = emptyList(),
            aylikOzetler = listOf(
                DonemKazancOzeti("2026-11", toplamMacSayisi = 8, tanimliMacSayisi = 8, tanimsizMacSayisi = 0, kesinToplamTl = 12000),
            ),
            sezonOzeti = DonemKazancOzeti("Sezon Toplamı", toplamMacSayisi = 8, tanimliMacSayisi = 8, tanimsizMacSayisi = 0, kesinToplamTl = 12000),
        )

        val gizli = BenOzetleri.hesapla(istatistik, rapor, buAy = "2026-11", hedefAylikMac = null, hedefAylikKazancTl = 0)
        assertNull(gizli.aylikMacHedefi)
        assertNull(gizli.aylikKazancHedefi)

        val acik = BenOzetleri.hesapla(istatistik, rapor, buAy = "2026-11", hedefAylikMac = 10, hedefAylikKazancTl = 10000)
        val macHedefi = acik.aylikMacHedefi!!
        assertEquals(8, macHedefi.mevcut)
        assertEquals(10, macHedefi.hedef)
        assertEquals(80, macHedefi.gercekYuzde)
        assertFalse(macHedefi.tamamlandi)

        val kazancHedefi = acik.aylikKazancHedefi!!
        assertEquals(1f, kazancHedefi.oran)
        assertEquals(120, kazancHedefi.gercekYuzde)
        assertTrue(kazancHedefi.tamamlandi)
    }

    @Test
    fun `ornek assignr verisinden ben ozeti hatasiz hesaplanir`() {
        val hakem = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val masa = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks-masa.json"))
        val arsiv = Birlestirici(kullanici).assignr(Arsiv(), hakem, masa).arsiv

        val istatistik = IstatistikHesaplayici.kisiselIstatistik(arsiv.maclar.values, kullanici)
        val rapor = KazancHesaplayici.hesapla(arsiv.maclar.values, kullanici, UcretTablosu())
        val ozet = BenOzetleri.hesapla(istatistik, rapor, buAy = "2026-11")

        assertEquals(2, ozet.toplamGorev)
        assertEquals(2, ozet.buAyMacSayisi)
        assertEquals("Kasım 2026", ozet.buAyEtiketi)
        assertEquals(listOf("2026-11"), ozet.aylikGrafik.map { it.donem })
        assertNotNull(ozet.enCokLig)
        assertNotNull(ozet.enCokPartner)
    }

    @Test
    fun `tl ve kisa tl bicimlemesi turkce ayirac ile dogru calisir`() {
        assertEquals("0", BenOzetleri.tlBicimle(0))
        assertEquals("850", BenOzetleri.tlBicimle(850))
        assertEquals("5.800", BenOzetleri.tlBicimle(5800))
        assertEquals("125.400", BenOzetleri.tlBicimle(125400))

        assertEquals("850", BenOzetleri.kisaTlBicimle(850))
        assertEquals("3B", BenOzetleri.kisaTlBicimle(3000))
        assertEquals("5,8B", BenOzetleri.kisaTlBicimle(5800))
    }

    @Test
    fun `farkli yillarda donem kisa etiketi yil eki gosterir`() {
        val ist = KisiselIstatistik(
            hakemAdi = kullanici,
            toplamHakemMaci = 2,
            toplamMasaMaci = 0,
            birinciHakemMaci = 1,
            ikinciHakemMaci = 1,
            ucuncuHakemMaci = 0,
            ligDagilimi = emptyMap(),
            ayDagilimi = mapOf("2026-12" to 1, "2027-01" to 1, "Bilinmeyen" to 1),
            salonDagilimi = emptyMap(),
            enSikPartnerler = emptyList(),
            takimSonuclari = emptyList(),
        )
        val seri = BenOzetleri.aylikGrafikSerisi(ist, kazancRaporu = null)
        assertEquals(2, seri.size)
        assertEquals("Ara '26", seri[0].kisaEtiket)
        assertEquals("Oca '27", seri[1].kisaEtiket)
    }
}
