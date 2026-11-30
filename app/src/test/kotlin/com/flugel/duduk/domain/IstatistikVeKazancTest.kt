package com.flugel.duduk.domain

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.data.net.AssignrAyristirici
import com.flugel.duduk.data.store.Birlestirici
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IstatistikVeKazancTest {
    private val kullanici = "AHMET GÖKALP GÖKSU"

    @Test
    fun `ornek veriden tum hakemler ve kisisel istatistik dogru hesaplanir`() {
        val hakem = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val masa = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks-masa.json"))
        val arsiv = Birlestirici(kullanici).assignr(Arsiv(), hakem, masa).arsiv

        val tumHakemler = IstatistikHesaplayici.tumHakemler(arsiv.maclar.values)
        assertTrue(tumHakemler.size > 50)
        val ben = tumHakemler.firstOrNull { it.ad == kullanici }
        assertNotNull(ben)
        assertEquals(2, ben!!.toplamMac)
        assertEquals(0, ben.birinciHakemSayisi)
        assertEquals(2, ben.ikinciHakemSayisi)
        assertNotNull(ben.enSikPartner)

        // Kişisel istatistik: maçlardan birine skor ekleyip takım sonuçlarının da hesaplandığını doğrula
        val m1Anahtar = arsiv.maclar.values.first { it.matchNumber == "ANK-U14E-B-2026-113" }.anahtar
        val skorluArsiv = Birlestirici(kullanici).tbfSkoru(
            arsiv, m1Anahtar, 999999L, 22328L, Skor(64, 58, false, "tbf"),
        ).arsiv

        val kisisel = IstatistikHesaplayici.kisiselIstatistik(skorluArsiv.maclar.values, kullanici)
        assertEquals(2, kisisel.toplamHakemMaci)
        assertEquals(0, kisisel.birinciHakemMaci)
        assertEquals(2, kisisel.ikinciHakemMaci)
        assertEquals(mapOf("U 14 ERKEK B" to 1, "U 18 ERKEK B" to 1), kisisel.ligDagilimi)
        assertEquals(mapOf("2026-11" to 2), kisisel.ayDagilimi)
        assertTrue(kisisel.enSikPartnerler.isNotEmpty())
        assertEquals(4, kisisel.takimSonuclari.size)
        val kazanan = kisisel.takimSonuclari.first { it.galibiyet == 1 }
        assertEquals(64, kazanan.atilanSayi)
        assertEquals(58, kazanan.yenenSayi)
        assertEquals(6, kazanan.averaj)
    }

    @Test
    fun `BOLGE ucreti bos baslar ve tanimsiz sayilir sifir sayilmaz kullanici duzenleyebilir`() {
        val tablo = UcretTablosu()
        val bolgeMaci = ArsivMaci(
            anahtar = "ANK-U14E-B-2026-113|2026-11-13|18:30",
            matchNumber = "ANK-U14E-B-2026-113",
            matchType = "BÖLGE",
            date = "2026-11-13",
            time = "18:30",
            league = "U 14 ERKEK B",
            hakemler = listOf("BAŞ HAKEM", kullanici, ""),
        )
        val aglMaci = ArsivMaci(
            anahtar = "AGL-1|2026-11-14|11:00",
            matchNumber = "AGL-1",
            matchType = "AGL",
            date = "2026-11-14",
            time = "11:00",
            league = "U12 ELİT",
            hakemler = listOf(kullanici, "YARDIMCI", ""),
        )
        val ablErkek = ArsivMaci(
            anahtar = "ABL-1|2026-10-20|20:00",
            matchNumber = "ABL-1",
            matchType = "ABL",
            date = "2026-10-20",
            time = "20:00",
            league = "ABL",
            hakemler = listOf(kullanici, "YARDIMCI", ""),
        )
        val aglMasa = ArsivMaci(
            anahtar = "AGL-2|2026-10-21|12:00",
            matchNumber = "AGL-2",
            matchType = "AGL",
            date = "2026-10-21",
            time = "12:00",
            league = "U11 PREMİUM",
            masa = listOf(kullanici),
        )

        val rapor = KazancHesaplayici.hesapla(listOf(bolgeMaci, aglMaci, ablErkek, aglMasa), kullanici, tablo)
        // BÖLGE maçı tanımsız olmalı (null), kesinlikle 0 olmamalı!
        val bolgeKaydi = rapor.macKayitlari.first { it.mac.matchNumber == "ANK-U14E-B-2026-113" }
        assertTrue(bolgeKaydi.ucretTanimsiz)
        assertNull(bolgeKaydi.tutarTl)

        // AGL hakem 1.700, ABL erkek hakem 3.250, AGL masa 850 -> toplam 5.800 TL (3 tanımlı, 1 tanımsız)
        assertEquals(4, rapor.sezonOzeti.toplamMacSayisi)
        assertEquals(3, rapor.sezonOzeti.tanimliMacSayisi)
        assertEquals(1, rapor.sezonOzeti.tanimsizMacSayisi)
        assertEquals(1700 + 3250 + 850, rapor.sezonOzeti.kesinToplamTl)

        // Kullanıcı BÖLGE altyapı ücretini bordrosundan 1.200 TL olarak girdiğinde tanımsız kalmaz ve toplama eklenir
        val duzenlenmisTablo = tablo.kalemGuncelle("BOLGE_ALTYAPI_HAKEM", 1200)
        val yeniRapor = KazancHesaplayici.hesapla(listOf(bolgeMaci, aglMaci, ablErkek, aglMasa), kullanici, duzenlenmisTablo)
        assertEquals(0, yeniRapor.sezonOzeti.tanimsizMacSayisi)
        assertEquals(5800 + 1200, yeniRapor.sezonOzeti.kesinToplamTl)
    }
}
