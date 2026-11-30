package com.flugel.duduk.domain

import com.flugel.duduk.data.model.ArsivMaci
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth

class TakvimHesaplayiciTest {

    private fun ornekMac(
        anahtar: String = "M1",
        tarih: String = "2026-11-24",
        saat: String = "19:00",
        hakemler: List<String> = listOf("AHMET GÖKALP GÖKSU", "HAKEM 001"),
        masa: List<String> = emptyList(),
        kaldirildi: String? = null,
        yerineGelen: String? = null,
    ): ArsivMaci = ArsivMaci(
        anahtar = "$anahtar|$tarih|$saat",
        matchNumber = anahtar,
        matchType = "BÖLGE",
        date = tarih,
        time = saat,
        hall = "MEB SPOR SALONU",
        league = "U 16 ERKEK A",
        teamA = "ÇANKAYA ÜNİVERSİTESİ SK",
        teamB = "ANKARA DSİ SK",
        hakemler = hakemler,
        masa = masa,
        kaldirildi = kaldirildi,
        yerineGelen = yerineGelen,
    )

    @Test
    fun `ay basi Pazartesi degilken 6x7 izgara onceki ve sonraki ay gunlerini dogru isaretler`() {
        // 1 Kasım 2026 Pazar günüdür → Pazartesi başlangıçlı ızgarada 6 önceki ay (Ekim) günü gerekir.
        val kasim2026 = YearMonth.of(2026, 11)
        val bugun = LocalDate.of(2026, 11, 24)
        val izgara = TakvimHesaplayici.ayIzgarasi(
            yilAy = kasim2026,
            kullaniciMaclari = emptyList(),
            bugun = bugun,
        )

        assertEquals("Kasım 2026", izgara.baslik)
        assertEquals(42, izgara.gunler.size)
        assertEquals(6, izgara.satirlar.size)
        assertTrue(izgara.satirlar.all { it.size == 7 })

        // İlk hücre 26 Ekim 2026 Pazartesi olmalı
        val ilkGun = izgara.gunler.first()
        assertEquals(LocalDate.of(2026, 10, 26), ilkGun.tarih)
        assertEquals(DayOfWeek.MONDAY, ilkGun.tarih.dayOfWeek)
        assertTrue(ilkGun.oncekiAyMi)
        assertFalse(ilkGun.ayIciMi)
        assertFalse(ilkGun.sonrakiAyMi)

        // 1 Kasım 2026 Pazar ayın ilk günü (indeks 6)
        val ayIlk = izgara.gunler[6]
        assertEquals(LocalDate.of(2026, 11, 1), ayIlk.tarih)
        assertTrue(ayIlk.ayIciMi)
        assertFalse(ayIlk.oncekiAyMi)
        assertFalse(ayIlk.sonrakiAyMi)

        // Bugün işareti
        val bugunHucresi = izgara.gunler.first { it.tarih == bugun }
        assertTrue(bugunHucresi.bugunMu)
        assertEquals(1, izgara.gunler.count { it.bugunMu })

        // 30 Kasım 2026 ayın son günü (indeks 35), sonrası Aralık
        assertEquals(LocalDate.of(2026, 11, 30), izgara.gunler[35].tarih)
        assertTrue(izgara.gunler[35].ayIciMi)

        val aralikIlk = izgara.gunler[36]
        assertEquals(LocalDate.of(2026, 12, 1), aralikIlk.tarih)
        assertTrue(aralikIlk.sonrakiAyMi)
        assertFalse(aralikIlk.ayIciMi)

        val sonGun = izgara.gunler.last()
        assertEquals(LocalDate.of(2026, 12, 6), sonGun.tarih)
        assertEquals(DayOfWeek.SUNDAY, sonGun.tarih.dayOfWeek)
        assertTrue(sonGun.sonrakiAyMi)

        assertEquals(30, izgara.gunler.count { it.ayIciMi })
        assertEquals(6, izgara.gunler.count { it.oncekiAyMi })
        assertEquals(6, izgara.gunler.count { it.sonrakiAyMi })
    }

    @Test
    fun `29 Subat 2028 artik yil izgarasi dogru hesaplanir`() {
        // 1 Şubat 2028 Salı, 29 Şubat 2028 Salı (artık yıl)
        val subat2028 = YearMonth.of(2028, 2)
        val artikGun = LocalDate.of(2028, 2, 29)
        val artikMac = ornekMac(anahtar = "ARTIK", tarih = "2028-02-29", saat = "18:30")

        val izgara = TakvimHesaplayici.ayIzgarasi(
            yilAy = subat2028,
            tumMaclar = listOf(artikMac),
            kullaniciAdi = "AHMET GÖKALP GÖKSU",
            bugun = artikGun,
        )

        assertEquals("Şubat 2028", izgara.baslik)
        assertEquals(42, izgara.gunler.size)
        assertEquals(LocalDate.of(2028, 1, 31), izgara.gunler.first().tarih)
        assertTrue(izgara.gunler.first().oncekiAyMi)

        assertEquals(29, izgara.gunler.count { it.ayIciMi })
        val artikHucre = izgara.gunler.first { it.tarih == artikGun }
        assertTrue(artikHucre.ayIciMi)
        assertTrue(artikHucre.bugunMu)
        assertEquals(1, artikHucre.macSayisi)
        assertEquals("ARTIK", artikHucre.maclar.single().matchNumber)
        assertEquals(1, izgara.ayMacSayisi)

        // 1 Mart 2028 sonraki ay olarak işaretlenmeli
        val martBir = izgara.gunler[30]
        assertEquals(LocalDate.of(2028, 3, 1), martBir.tarih)
        assertTrue(martBir.sonrakiAyMi)
        assertFalse(martBir.ayIciMi)
    }

    @Test
    fun `hafta gorunumu Pazartesi baslangicli 7 gun ve maclari dogru uretir`() {
        val referans = LocalDate.of(2026, 11, 26) // Perşembe
        val bugun = LocalDate.of(2026, 11, 24) // Salı
        val m1 = ornekMac(anahtar = "H1", tarih = "2026-11-23", saat = "18:00") // Pzt
        val m2 = ornekMac(anahtar = "H2", tarih = "2026-11-29", saat = "14:00") // Paz
        val disari = ornekMac(anahtar = "DIS", tarih = "2026-11-30", saat = "19:00") // Sonraki Pzt

        val hafta = TakvimHesaplayici.hafta(
            referansTarih = referans,
            tumMaclar = listOf(m1, m2, disari),
            kullaniciAdi = "AHMET GÖKALP GÖKSU",
            bugun = bugun,
        )

        assertEquals(LocalDate.of(2026, 11, 23), hafta.baslangic)
        assertEquals(LocalDate.of(2026, 11, 29), hafta.bitis)
        assertEquals("23 – 29 Kasım 2026", hafta.baslik)
        assertEquals(7, hafta.gunler.size)
        assertEquals(DayOfWeek.MONDAY, hafta.gunler.first().tarih.dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, hafta.gunler.last().tarih.dayOfWeek)
        assertEquals(2, hafta.haftaMacSayisi)
        assertEquals(1, hafta.gunler.first().macSayisi)
        assertEquals(1, hafta.gunler.last().macSayisi)
        assertTrue(hafta.gunler[1].bugunMu)
    }

    @Test
    fun `gun ve ay mac sayilari yalnizca kullanicinin etkin maclarini sayar ve tasan gunleri ay ozetine katmaz`() {
        val kullanici = "AHMET GÖKALP GÖKSU"
        val m1 = ornekMac(anahtar = "M1", tarih = "2026-11-15", saat = "20:00")
        val m2 = ornekMac(anahtar = "M2", tarih = "2026-11-15", saat = "14:00")
        val masaMacim = ornekMac(
            anahtar = "M3",
            tarih = "2026-11-20",
            saat = "18:00",
            hakemler = listOf("HAKEM 015", "HAKEM 003"),
            masa = listOf(kullanici),
        )
        val baskasininMaci = ornekMac(
            anahtar = "BASKA",
            tarih = "2026-11-15",
            saat = "16:00",
            hakemler = listOf("HAKEM 015", "HAKEM 003"),
        )
        val kaldirilanMac = ornekMac(
            anahtar = "KALDIR",
            tarih = "2026-11-16",
            saat = "18:00",
            kaldirildi = "2026-11-14",
        )
        val ertelenenMac = ornekMac(
            anahtar = "ERTELE",
            tarih = "2026-11-17",
            saat = "18:00",
            yerineGelen = "YENI|2026-11-21|18:00",
        )
        // Kasım 2026 ızgarasında 30 Ekim (önceki ay) ve 2 Aralık (sonraki ay) görünür, ama Kasım özetine girmemelidir.
        val ekimTasan = ornekMac(anahtar = "EKIM", tarih = "2026-10-30", saat = "19:00")
        val aralikTasan = ornekMac(anahtar = "ARALIK", tarih = "2026-12-02", saat = "19:00")

        val tumu = listOf(m1, m2, masaMacim, baskasininMaci, kaldirilanMac, ertelenenMac, ekimTasan, aralikTasan)
        val izgara = TakvimHesaplayici.ayIzgarasi(
            yilAy = YearMonth.of(2026, 11),
            tumMaclar = tumu,
            kullaniciAdi = kullanici,
            bugun = LocalDate.of(2026, 11, 15),
        )

        // Kasım özeti: M1, M2, M3 = 3 maç, 2 farklı görev günü (15 ve 20 Kasım)
        assertEquals(3, izgara.ayMacSayisi)
        assertEquals(2, izgara.ayGorevGunSayisi)

        val onBesKasim = izgara.gunler.first { it.iso == "2026-11-15" }
        assertEquals(2, onBesKasim.macSayisi)
        // Gün içi sıralama saate göre artan: 14:00 (M2) önce, 20:00 (M1) sonra
        assertEquals(listOf("M2", "M1"), onBesKasim.maclar.map { it.matchNumber })

        // Taşan hücreler kendi maçlarını göstermeli ama ay özetine eklenmemeli
        val otuzEkim = izgara.gunler.first { it.iso == "2026-10-30" }
        assertEquals(1, otuzEkim.macSayisi)
        val ikiAralik = izgara.gunler.first { it.iso == "2026-12-02" }
        assertEquals(1, ikiAralik.macSayisi)

        // Kaldırılan ve ertelenen maçların günleri boş olmalı
        assertEquals(0, izgara.gunler.first { it.iso == "2026-11-16" }.macSayisi)
        assertEquals(0, izgara.gunler.first { it.iso == "2026-11-17" }.macSayisi)
    }

    @Test
    fun `Turkce ay ve gun adlari dogru doner`() {
        assertEquals("Ocak", TakvimHesaplayici.ayAdi(Month.JANUARY))
        assertEquals("Şubat", TakvimHesaplayici.ayAdi(Month.FEBRUARY))
        assertEquals("Ağustos", TakvimHesaplayici.ayAdi(Month.AUGUST))
        assertEquals("Kasım", TakvimHesaplayici.ayAdi(Month.NOVEMBER))
        assertEquals("Aralık", TakvimHesaplayici.ayAdi(Month.DECEMBER))

        assertEquals(listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"), TakvimHesaplayici.GUN_KISA_ADLARI)
        assertEquals("24 Kasım 2026 Salı", TakvimHesaplayici.tarihBasligi(LocalDate.of(2026, 11, 24)))
    }
}
