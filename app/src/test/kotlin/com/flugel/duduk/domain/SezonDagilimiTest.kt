package com.flugel.duduk.domain

import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.ArsivMaci
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class SezonDagilimiTest {
    private val kullanici = "AHMET GÖKALP GÖKSU"

    @After
    fun takmaAdlariSifirla() {
        AdKarsilastirma.takmaAdlariAyarla(AdKarsilastirma.VARSAYILAN_TAKMA_ADLAR)
    }

    private fun ornekMac(
        no: String,
        tarih: String,
        saat: String = "18:00",
        salon: String = "ANKARA ARENA",
        lig: String = "U 14 ERKEK B",
        hakemler: List<String> = emptyList(),
        masa: List<String> = emptyList(),
        kaldirildi: String? = null,
        yerineGelen: String? = null,
    ) = ArsivMaci(
        anahtar = "$no|$tarih|$saat",
        matchNumber = no,
        matchType = "BÖLGE",
        date = tarih,
        time = saat,
        hall = salon,
        league = lig,
        hakemler = hakemler,
        masa = masa,
        kaldirildi = kaldirildi,
        yerineGelen = yerineGelen,
    )

    @Test
    fun `dagilim toplamlari toplam mac sayisina esit olur ve sezon aylari eylul haziran sirali gelir`() {
        val maclar = listOf(
            ornekMac(
                no = "M1",
                tarih = "2026-09-14", // Pazartesi
                salon = "ANKARA ARENA",
                lig = "U 14 ERKEK B",
                hakemler = listOf(kullanici, "ÖRNEK HAKEM ÜÇ", ""),
            ),
            ornekMac(
                no = "M2",
                tarih = "2026-10-17", // Cumartesi
                salon = "MİLLİ PİYANGO",
                lig = "U 16 ERKEK A",
                hakemler = listOf("ÖRNEK HAKEM BİR", kullanici, ""),
            ),
            ornekMac(
                no = "M3",
                tarih = "2026-11-22", // Pazar
                salon = "ANKARA ARENA",
                lig = "U 14 ERKEK B",
                hakemler = listOf("ÖRNEK HAKEM DÖRT", "ÖRNEK HAKEM ÜÇ", kullanici),
            ),
            ornekMac(
                no = "M4",
                tarih = "2027-03-10", // Çarşamba
                salon = "TAHA AKGÜL",
                lig = "BÜYÜK ERKEK",
                masa = listOf(kullanici),
            ),
            // Kaldırılmış ve ertelenmiş maçlar hariç tutulmalı
            ornekMac(
                no = "M5",
                tarih = "2026-11-10",
                hakemler = listOf(kullanici, "ÖRNEK HAKEM BİR", ""),
                kaldirildi = "2026-11-09T10:00:00Z",
            ),
            ornekMac(
                no = "M6",
                tarih = "2026-11-11",
                hakemler = listOf(kullanici, "ÖRNEK HAKEM BİR", ""),
                yerineGelen = "M6-YENI",
            ),
            // Kullanıcının görevli olmadığı maç hariç tutulmalı
            ornekMac(
                no = "M7",
                tarih = "2026-11-12",
                hakemler = listOf("ÖRNEK HAKEM ÜÇ", "ÖRNEK HAKEM BİR", ""),
            ),
        )

        val sonuc = SezonDagilimiHesaplayici.hesapla(
            maclar = maclar,
            hakemAdi = kullanici,
            sezon = "2026-2027",
        )

        assertEquals(4, sonuc.toplamMac)
        assertEquals(3, sonuc.hakemMacSayisi)
        assertEquals(1, sonuc.masaMacSayisi)

        // Tüm dağılımların toplamları toplamMac'a eşit olmalı
        assertEquals(sonuc.toplamMac, sonuc.ligDagilimi.sumOf { it.sayi })
        assertEquals(sonuc.toplamMac, sonuc.salonDagilimi.sumOf { it.sayi })
        assertEquals(sonuc.toplamMac, sonuc.rolDagilimi.sumOf { it.sayi })
        assertEquals(sonuc.toplamMac, sonuc.haftaninGunuDagilimi.sumOf { it.sayi })
        assertEquals(sonuc.toplamMac, sonuc.aylikDagilim.sumOf { it.toplamMac })

        // Rol dağılımı: 1'er kez 1., 2., 3. Hakem ve Masa
        assertEquals(1, sonuc.rolDagilimi.first { it.etiket == "1. Hakem" }.sayi)
        assertEquals(1, sonuc.rolDagilimi.first { it.etiket == "2. Hakem" }.sayi)
        assertEquals(1, sonuc.rolDagilimi.first { it.etiket == "3. Hakem" }.sayi)
        assertEquals(1, sonuc.rolDagilimi.first { it.etiket == "Masa Görevlisi" }.sayi)

        // Aylık dağılım Eylül-Haziran arası 10 ay olmalı
        assertEquals(10, sonuc.aylikDagilim.size)
        assertEquals(
            listOf(
                "2026-09", "2026-10", "2026-11", "2026-12", "2027-01",
                "2027-02", "2027-03", "2027-04", "2027-05", "2027-06",
            ),
            sonuc.aylikDagilim.map { it.donem },
        )
        assertEquals("Eyl", sonuc.aylikDagilim.first().kisaEtiket)
        assertEquals("Haz", sonuc.aylikDagilim.last().kisaEtiket)
        assertEquals(1, sonuc.aylikDagilim.first { it.donem == "2027-03" }.masaMaci)
        assertEquals(0, sonuc.aylikDagilim.first { it.donem == "2027-03" }.hakemMaci)

        // Haftanın günü Pazartesi..Pazar sıralı 7 gün olmalı
        assertEquals(7, sonuc.haftaninGunuDagilimi.size)
        assertEquals(DayOfWeek.MONDAY, sonuc.haftaninGunuDagilimi.first().gun)
        assertEquals(DayOfWeek.SUNDAY, sonuc.haftaninGunuDagilimi.last().gun)
        assertEquals(1, sonuc.haftaninGunuDagilimi.first { it.gun == DayOfWeek.MONDAY }.sayi)
        assertEquals(1, sonuc.haftaninGunuDagilimi.first { it.gun == DayOfWeek.WEDNESDAY }.masaMaci)
    }

    @Test
    fun `sekizden fazla salonda ilk sekiz disindakiler Diger olarak gruplanir`() {
        // 10 farklı salon: Salon-1'den Salon-10'a azalan maç sayısıyla
        val maclar = buildList {
            for (salonNo in 1..10) {
                val adet = 11 - salonNo // Salon-1: 10 maç, ..., Salon-8: 3 maç, Salon-9: 2 maç, Salon-10: 1 maç
                repeat(adet) { tekrar ->
                    add(
                        ornekMac(
                            no = "S$salonNo-$tekrar",
                            tarih = "2026-11-${(tekrar + 1).toString().padStart(2, '0')}",
                            salon = "SALON $salonNo",
                            hakemler = listOf(kullanici, "PARTNER A", ""),
                        ),
                    )
                }
            }
        }

        val sonuc = SezonDagilimiHesaplayici.hesapla(
            maclar = maclar,
            hakemAdi = kullanici,
            sezon = "2026-2027",
        )

        assertEquals(10, sonuc.farkliSalonSayisi)
        assertEquals(9, sonuc.salonDagilimi.size)
        val ilkSekiz = sonuc.salonDagilimi.take(8)
        assertTrue(ilkSekiz.none { it.digerMi })
        assertEquals("SALON 1", ilkSekiz.first().etiket)
        assertEquals(10, ilkSekiz.first().sayi)

        val diger = sonuc.salonDagilimi.last()
        assertEquals(SezonDagilimiHesaplayici.DIGER_ETIKETI, diger.etiket)
        assertTrue(diger.digerMi)
        assertEquals(3, diger.sayi) // Salon-9 (2) + Salon-10 (1)
        assertEquals(sonuc.toplamMac, sonuc.salonDagilimi.sumOf { it.sayi })
    }

    @Test
    fun `sekiz veya daha az salonda Diger grubu olusturulmaz`() {
        val maclar = (1..8).map { idx ->
            ornekMac(
                no = "A$idx",
                tarih = "2026-10-1$idx",
                salon = "SALON $idx",
                hakemler = listOf(kullanici, "PARTNER A", ""),
            )
        }

        val sonuc = SezonDagilimiHesaplayici.hesapla(maclar, kullanici, sezon = "2026-2027")
        assertEquals(8, sonuc.salonDagilimi.size)
        assertFalse(sonuc.salonDagilimi.any { it.digerMi })
    }

    @Test
    fun `sezon siniri ve ozel tarih araligi disindaki maclar dislanir`() {
        val maclar = listOf(
            ornekMac(no = "ONCEKI", tarih = "2026-08-31", hakemler = listOf(kullanici, "P1", "")),
            ornekMac(no = "ILK_GUN", tarih = "2026-09-01", hakemler = listOf(kullanici, "P1", "")),
            ornekMac(no = "ORTA", tarih = "2027-01-15", hakemler = listOf(kullanici, "P1", "")),
            ornekMac(no = "SON_GUN", tarih = "2027-06-30", hakemler = listOf(kullanici, "P1", "")),
            ornekMac(no = "SONRAKI", tarih = "2027-07-01", hakemler = listOf(kullanici, "P1", "")),
            ornekMac(no = "GECERSIZ", tarih = "bilinmiyor", hakemler = listOf(kullanici, "P1", "")),
        )

        val sezonSonucu = SezonDagilimiHesaplayici.hesapla(
            maclar = maclar,
            hakemAdi = kullanici,
            sezon = "2026-2027",
        )
        assertEquals(3, sezonSonucu.toplamMac)
        assertEquals(LocalDate.of(2026, 9, 1), sezonSonucu.baslangicTarihi)
        assertEquals(LocalDate.of(2027, 6, 30), sezonSonucu.bitisTarihi)

        // Özel tarih aralığı testi
        val aralikSonucu = SezonDagilimiHesaplayici.hesapla(
            maclar = maclar,
            hakemAdi = kullanici,
            baslangicTarihi = LocalDate.of(2026, 9, 1),
            bitisTarihi = LocalDate.of(2027, 1, 31),
        )
        assertEquals(2, aralikSonucu.toplamMac)
    }

    @Test
    fun `birlikte gorev sayimi adlari normalize eder ve kullanicinin kendisini saymaz`() {
        val maclar = listOf(
            ornekMac(
                no = "P1",
                tarih = "2026-10-05",
                hakemler = listOf(kullanici, "Örnek Hakem Üç", "ÖRNEK HAKEM BİR"),
            ),
            ornekMac(
                no = "P2",
                tarih = "2026-11-10",
                // Kullanıcının hatalı soyadı + partnerin ASCII/küçük harf yazımı + tekrarlı giriş
                hakemler = listOf("AHMET GÖKALP AKSU", "ORNEK HAKEM UC", "örnek hakem üç"),
            ),
            ornekMac(
                no = "P3",
                tarih = "2026-11-20",
                hakemler = listOf("ahmet gökalp göksu", "ÖRNEK HAKEM ÜÇ", ""),
            ),
            // Masa görevinde hakem listesinde olanlar hakem partneri sayılmaz
            ornekMac(
                no = "P4",
                tarih = "2026-11-22",
                hakemler = listOf("BİRİNCİ HAKEM", "İKİNCİ HAKEM", ""),
                masa = listOf(kullanici),
            ),
        )

        val sonuc = SezonDagilimiHesaplayici.hesapla(
            maclar = maclar,
            hakemAdi = kullanici,
            sezon = "2026-2027",
        )

        assertEquals(4, sonuc.toplamMac)
        assertEquals(3, sonuc.hakemMacSayisi)
        assertEquals(1, sonuc.masaMacSayisi)

        // Kullanıcı (ve AKSU / küçük harf varyasyonları) kesinlikle listede olmamalı
        assertFalse(
            sonuc.birlikteHakemler.any { AdKarsilastirma.ayniKisi(kullanici, it.hakemAdi) },
        )

        // Emre Özer tek kayıt olarak 3 maç + en son 2026-11-20 tarihiyle gelmeli
        assertEquals(2, sonuc.birlikteHakemler.size)
        val emre = sonuc.birlikteHakemler[0]
        assertEquals("ÖRNEK HAKEM ÜÇ", emre.hakemAdi)
        assertEquals(3, emre.birlikteMacSayisi)
        assertEquals("2026-11-20", emre.sonBirlikteMacTarihi)

        val selim = sonuc.birlikteHakemler[1]
        assertEquals("ÖRNEK HAKEM BİR", selim.hakemAdi)
        assertEquals(1, selim.birlikteMacSayisi)
        assertEquals("2026-10-05", selim.sonBirlikteMacTarihi)
    }

    @Test
    fun `bos hakem adi veya bos mac listesinde sifir ve bos degerler doner`() {
        val sonuc = SezonDagilimiHesaplayici.hesapla(
            maclar = emptyList(),
            hakemAdi = "",
            sezon = "2026-2027",
        )

        assertEquals(0, sonuc.toplamMac)
        assertTrue(sonuc.ligDagilimi.isEmpty())
        assertTrue(sonuc.salonDagilimi.isEmpty())
        assertTrue(sonuc.birlikteHakemler.isEmpty())
        assertEquals(10, sonuc.aylikDagilim.size)
        assertTrue(sonuc.aylikDagilim.all { it.toplamMac == 0 })
        assertNull(sonuc.enYogunAy)
        assertNull(sonuc.enYogunGun)
    }

    @Test
    fun `mevcut sezonlar yenisinden eskiye dogru cikartilir`() {
        val maclar = listOf(
            ornekMac(no = "1", tarih = "2025-10-01", hakemler = listOf(kullanici, "A")),
            ornekMac(no = "2", tarih = "2026-02-15", hakemler = listOf(kullanici, "A")),
            ornekMac(no = "3", tarih = "2026-11-12", hakemler = listOf(kullanici, "A")),
            ornekMac(no = "4", tarih = "2027-09-05", hakemler = listOf("BAŞKASI", "A")),
        )

        val sezonlar = SezonDagilimiHesaplayici.mevcutSezonlariBul(maclar, kullanici)
        assertEquals(listOf("2026-2027", "2025-2026"), sezonlar)
    }
}
