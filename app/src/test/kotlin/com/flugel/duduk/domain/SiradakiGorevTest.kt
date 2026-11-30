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
import java.time.LocalDate
import java.time.LocalDateTime

class SiradakiGorevTest {

    private val kullanici = "AHMET GÖKALP GÖKSU"

    private fun mac(
        kod: String = "M1",
        tarih: String = "2026-11-24",
        saat: String = "18:00",
        salon: String = "MEB SPOR SALONU",
        lig: String = "U 16 ERKEK A",
        teamA: String = "ÇANKAYA ÜNİVERSİTESİ SK",
        teamB: String = "ANKARA DSİ SK",
        hakemler: List<String> = listOf(kullanici, "HAKEM 001"),
        masa: List<String> = emptyList(),
        skor: Skor? = null,
        kaldirildi: String? = null,
        yerineGelen: String? = null,
    ): ArsivMaci = ArsivMaci(
        anahtar = "$kod|$tarih|$saat",
        matchNumber = kod,
        matchType = "BÖLGE",
        date = tarih,
        time = saat,
        hall = salon,
        league = lig,
        teamA = teamA,
        teamB = teamB,
        hakemler = hakemler,
        masa = masa,
        skor = skor,
        kaldirildi = kaldirildi,
        yerineGelen = yerineGelen,
    )

    @Test
    fun `bugun yarin hafta ici gun adi ve tarih etiketleri dogru uretilir`() {
        val bugun = LocalDate.of(2026, 11, 24) // Salı

        assertEquals("Bugün", SiradakiGorevHesaplayici.tarihEtiketi(LocalDate.of(2026, 11, 24), bugun))
        assertEquals("Yarın", SiradakiGorevHesaplayici.tarihEtiketi(LocalDate.of(2026, 11, 25), bugun))
        assertEquals("Perşembe", SiradakiGorevHesaplayici.tarihEtiketi(LocalDate.of(2026, 11, 26), bugun))
        assertEquals("Cuma", SiradakiGorevHesaplayici.tarihEtiketi(LocalDate.of(2026, 11, 27), bugun))
        assertEquals("Cumartesi", SiradakiGorevHesaplayici.tarihEtiketi(LocalDate.of(2026, 11, 28), bugun))
        assertEquals("Pazar", SiradakiGorevHesaplayici.tarihEtiketi(LocalDate.of(2026, 11, 29), bugun))
        assertEquals("Pazartesi", SiradakiGorevHesaplayici.tarihEtiketi(LocalDate.of(2026, 11, 30), bugun))
        assertEquals("12 Aralık", SiradakiGorevHesaplayici.tarihEtiketi(LocalDate.of(2026, 12, 12), bugun))
    }

    @Test
    fun `geri sayim bicimi saat dakika ve gun olarak dogru hesaplanir`() {
        val macZamani = LocalDateTime.of(2026, 11, 24, 18, 0)

        assertEquals(
            "2 sa 15 dk",
            SiradakiGorevHesaplayici.geriSayimMetni(macZamani, LocalDateTime.of(2026, 11, 24, 15, 45)),
        )
        assertEquals(
            "2 sa",
            SiradakiGorevHesaplayici.geriSayimMetni(macZamani, LocalDateTime.of(2026, 11, 24, 16, 0)),
        )
        assertEquals(
            "45 dk",
            SiradakiGorevHesaplayici.geriSayimMetni(macZamani, LocalDateTime.of(2026, 11, 24, 17, 15)),
        )
        assertEquals(
            "1 dk",
            SiradakiGorevHesaplayici.geriSayimMetni(macZamani, LocalDateTime.of(2026, 11, 24, 17, 59, 30)),
        )
        assertEquals(
            "1 gün 3 sa",
            SiradakiGorevHesaplayici.geriSayimMetni(macZamani, LocalDateTime.of(2026, 11, 23, 15, 0)),
        )
        assertEquals(
            "2 gün",
            SiradakiGorevHesaplayici.geriSayimMetni(macZamani, LocalDateTime.of(2026, 11, 22, 18, 0)),
        )
    }

    @Test
    fun `basladi ve 2 saate kadar suruyor durumlari dogru hesaplanir`() {
        val simdiBasladi = LocalDateTime.of(2026, 11, 24, 18, 0)
        val simdiSuruyor = LocalDateTime.of(2026, 11, 24, 19, 15)
        val simdiSinir = LocalDateTime.of(2026, 11, 24, 20, 0)
        val simdiBitti = LocalDateTime.of(2026, 11, 24, 20, 1)

        val tekMac = listOf(mac(kod = "M1", tarih = "2026-11-24", saat = "18:00"))

        val basladi = SiradakiGorevHesaplayici.sec(tekMac, kullanici, simdiBasladi)
        assertNotNull(basladi)
        assertEquals("Başladı", basladi!!.geriSayimMetni)
        assertTrue(basladi.suruyorMu)
        assertEquals("Bugün", basladi.tarihEtiketi)

        val suruyor = SiradakiGorevHesaplayici.sec(tekMac, kullanici, simdiSuruyor)
        assertNotNull(suruyor)
        assertEquals("Sürüyor", suruyor!!.geriSayimMetni)
        assertTrue(suruyor.suruyorMu)

        val sinir = SiradakiGorevHesaplayici.sec(tekMac, kullanici, simdiSinir)
        assertNotNull(sinir)
        assertEquals("Sürüyor", sinir!!.geriSayimMetni)

        val bitti = SiradakiGorevHesaplayici.sec(tekMac, kullanici, simdiBitti)
        assertNull(bitti)
    }

    @Test
    fun `iptal edilen yerine gecen ve skorlu maclar atlanir`() {
        val simdi = LocalDateTime.of(2026, 11, 24, 12, 0)
        val kaldirilan = mac(kod = "IPTAL", tarih = "2026-11-24", saat = "14:00", kaldirildi = "2026-11-23")
        val ertelenen = mac(kod = "ERT", tarih = "2026-11-24", saat = "15:00", yerineGelen = "GECERLI|2026-11-25|19:00")
        val skorlu = mac(
            kod = "SKOR",
            tarih = "2026-11-24",
            saat = "16:00",
            skor = Skor(ev = 70, deplasman = 64, kaynak = "tbf"),
        )
        val gecerli = mac(kod = "GECERLI", tarih = "2026-11-25", saat = "19:00")

        val secilen = SiradakiGorevHesaplayici.sec(
            maclar = listOf(kaldirilan, ertelenen, skorlu, gecerli),
            hakemAdi = kullanici,
            simdi = simdi,
        )

        assertNotNull(secilen)
        assertEquals("GECERLI", secilen!!.mac.matchNumber)
        assertEquals("Yarın", secilen.tarihEtiketi)
        assertEquals(1, secilen.kalanGun)
        assertFalse(secilen.suruyorMu)
    }

    @Test
    fun `baskasinin maci atlanir kullanicinin hakem veya masa gorevi secilir`() {
        val simdi = LocalDateTime.of(2026, 11, 24, 12, 0)
        val baskasinin = mac(
            kod = "BASKA",
            tarih = "2026-11-24",
            saat = "14:00",
            hakemler = listOf("HAKEM 003", "HAKEM 004"),
        )
        val masaMacim = mac(
            kod = "MASA",
            tarih = "2026-11-26",
            saat = "18:30",
            hakemler = listOf("HAKEM 003", "HAKEM 004"),
            masa = listOf(kullanici),
        )
        val sonrakiHakem = mac(
            kod = "HAKEM",
            tarih = "2026-11-28",
            saat = "20:00",
            hakemler = listOf("HAKEM 001", kullanici),
        )

        val secilen = SiradakiGorevHesaplayici.sec(
            maclar = listOf(baskasinin, masaMacim, sonrakiHakem),
            hakemAdi = kullanici,
            simdi = simdi,
        )

        assertNotNull(secilen)
        assertEquals("MASA", secilen!!.mac.matchNumber)
        assertEquals("Masa", secilen.rolEtiketi)
        assertEquals("Perşembe", secilen.tarihEtiketi)
        assertEquals(2, secilen.kalanGun)

        val hakemSecilen = SiradakiGorevHesaplayici.sec(
            maclar = listOf(baskasinin, sonrakiHakem),
            hakemAdi = kullanici,
            simdi = simdi,
        )
        assertNotNull(hakemSecilen)
        assertEquals("2. Hakem", hakemSecilen!!.rolEtiketi)
        assertEquals("Cumartesi", hakemSecilen.tarihEtiketi)

        assertNull(SiradakiGorevHesaplayici.sec(listOf(sonrakiHakem), "", simdi))
    }

    @Test
    fun `ayni gun coklu gorevlerde en yakin mac ve gunun diger gorevleri dogru hesaplanir`() {
        val simdi = LocalDateTime.of(2026, 11, 28, 11, 45)
        val mac1 = mac(kod = "M1", tarih = "2026-11-28", saat = "14:00")
        val mac2 = mac(kod = "M2", tarih = "2026-11-28", saat = "16:30")
        val mac3 = mac(kod = "M3", tarih = "2026-11-28", saat = "19:00")
        val iptalAyniGun = mac(kod = "IPTAL", tarih = "2026-11-28", saat = "13:00", kaldirildi = "2026-11-27")
        val baskasiAyniGun = mac(
            kod = "BASKA",
            tarih = "2026-11-28",
            saat = "15:00",
            hakemler = listOf("HAKEM 003"),
        )
        val ertesiGun = mac(kod = "ERTESI", tarih = "2026-11-29", saat = "10:00")

        val secilen = SiradakiGorevHesaplayici.sec(
            maclar = listOf(mac3, iptalAyniGun, baskasiAyniGun, ertesiGun, mac1, mac2),
            hakemAdi = kullanici,
            simdi = simdi,
        )

        assertNotNull(secilen)
        assertEquals("M1", secilen!!.mac.matchNumber)
        assertEquals("Bugün", secilen.tarihEtiketi)
        assertEquals("2 sa 15 dk", secilen.geriSayimMetni)
        assertEquals(3, secilen.gununToplamGorevSayisi)
        assertEquals(listOf("M2", "M3"), secilen.ayniGunkuDigerMaclar.map { it.matchNumber })

        // İlk maç başladıktan sonra 2 saatlik pencerede "Sürüyor" olarak seçili kalır
        val surerken = SiradakiGorevHesaplayici.sec(
            maclar = listOf(mac3, mac1, mac2),
            hakemAdi = kullanici,
            simdi = LocalDateTime.of(2026, 11, 28, 14, 30),
        )
        assertNotNull(surerken)
        assertEquals("M1", surerken!!.mac.matchNumber)
        assertEquals("Sürüyor", surerken.geriSayimMetni)
        assertEquals(listOf("M2", "M3"), surerken.ayniGunkuDigerMaclar.map { it.matchNumber })
    }

    @Test
    fun `gercek assignr ornek verisi ile siradaki gorev secilir`() {
        val hakem = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val arsiv = Birlestirici(kullanici).assignr(Arsiv(), hakem, null).arsiv

        val gorev = SiradakiGorevHesaplayici.sec(
            maclar = arsiv.maclar.values,
            hakemAdi = kullanici,
            simdi = LocalDateTime.of(2026, 11, 11, 12, 0),
        )

        assertNotNull(gorev)
        assertEquals("2026-11-13", gorev!!.mac.date)
        assertEquals("Cuma", gorev.tarihEtiketi)
        assertEquals(2, gorev.kalanGun)
        assertTrue(gorev.gununToplamGorevSayisi >= 2)
        assertEquals(gorev.gununToplamGorevSayisi - 1, gorev.ayniGunkuDigerMaclar.size)
    }
}
