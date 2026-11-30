package com.flugel.duduk.domain

import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.MacNotlari
import com.flugel.duduk.data.model.MacNotu
import com.flugel.duduk.data.model.MacRaporu
import com.flugel.duduk.data.model.Skor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class MacRaporuDisaAktariciTest {

    private val ornekMac = ArsivMaci(
        anahtar = "ANK-101|2026-11-20|18:30",
        matchNumber = "ANK-101",
        matchType = "AGL",
        date = "2026-11-20",
        time = "18:30",
        hall = "Taha Akgül Spor Salonu",
        league = "U 16 Erkek",
        grup = "B",
        teamA = "Çankaya Üniversitesi",
        teamB = "TED Ankara Kolejliler",
        hakemler = listOf("AHMET GÖKALP GÖKSU", "MEHMET DEMİR"),
        masa = listOf("AYŞE KAYA"),
        skor = Skor(ev = 74, deplasman = 68, kaynak = "tbf"),
    )

    private val ornekNotlari = MacNotlari(
        macAnahtari = ornekMac.anahtar,
        not = MacNotu(
            macAnahtari = ornekMac.anahtar,
            metin = "Üçüncü çeyrekte mola sonrası tempo yükseldi.",
            olusturmaMs = 1_700_000_000_000L,
            guncellemeMs = 1_700_000_600_000L,
        ),
        rapor = MacRaporu(
            macAnahtari = ornekMac.anahtar,
            puan = 4,
            zorluk = 5,
            teknikFaul = 2,
            sportmenlikDisi = 1,
            diskalifiye = 0,
            oyunKurallariNotlari = "Steps pozisyonlarında net düdük.",
            iletisimNotu = "Partnerle göz teması tutarlıydı.",
            gelisimHedefi = "Hızlı hücum geçişinde pozisyon hızını artır.",
            tamamlandi = true,
        ),
    )

    @Test
    fun dosyaAdiBicimleriDogruUretilir() {
        val tarih = LocalDate.of(2026, 11, 24)
        assertEquals("duduk-rapor-2026-11-24.md", MacRaporuDisaAktarici.dosyaAdi(tarih))
        assertEquals(
            "duduk-rapor-2026-11-24.txt",
            MacRaporuDisaAktarici.dosyaAdi(tarih, DisaAktarmaBicimi.DUZ_METIN),
        )
        assertEquals(
            "duduk-rapor-2026-11-01_2026-11-24.md",
            MacRaporuDisaAktarici.aralikDosyaAdi(LocalDate.of(2026, 11, 1), tarih),
        )
        assertEquals(
            "duduk-rapor-2026-11-24.md",
            MacRaporuDisaAktarici.aralikDosyaAdi(tarih, tarih),
        )
    }

    @Test
    fun tekMacMarkdownTumMacNotVeRaporAlanlariniIcerir() {
        val cikti = MacRaporuDisaAktarici.tekMacMarkdown(
            mac = ornekMac,
            notlar = ornekNotlari,
            kullaniciAdi = "AHMET GÖKALP GÖKSU",
        )

        assertTrue(cikti.contains("# Çankaya Üniversitesi 74 - 68 TED Ankara Kolejliler"))
        assertTrue(cikti.contains("Taha Akgül Spor Salonu"))
        assertTrue(cikti.contains("1. Hakem"))
        assertTrue(cikti.contains("Üçüncü çeyrekte mola sonrası tempo yükseldi."))
        assertTrue(cikti.contains("4/5"))
        assertTrue(cikti.contains("5/5"))
        assertTrue(cikti.contains("**Teknik Faul:** 2"))
        assertTrue(cikti.contains("**Sportmenlik Dışı Faul:** 1"))
        assertTrue(cikti.contains("**Diskalifiye:** 0"))
        assertTrue(cikti.contains("Steps pozisyonlarında net düdük."))
        assertTrue(cikti.contains("Partnerle göz teması tutarlıydı."))
        assertTrue(cikti.contains("Hızlı hücum geçişinde pozisyon hızını artır."))
        assertTrue(cikti.contains("Tamamlandı"))
    }

    @Test
    fun tekMacDuzMetinMarkdownIsaretleriIcermez() {
        val cikti = MacRaporuDisaAktarici.tekMacDuzMetin(
            mac = ornekMac,
            notlar = ornekNotlari,
            kullaniciAdi = "AHMET GÖKALP GÖKSU",
        )

        assertFalse(cikti.contains("**"))
        assertFalse(cikti.lines().any { it.startsWith("#") })
        assertTrue(cikti.contains("[Görev Notu]"))
        assertTrue(cikti.contains("[Maç Sonu Raporu]"))
        assertTrue(cikti.contains("Kendi Performansım: 4/5"))
        assertTrue(cikti.contains("Maç Zorluğu: 5/5"))
        assertTrue(cikti.contains("Teknik Faul: 2"))
    }

    @Test
    fun notVeRaporYoksaBilgilendiriciCiktiUretir() {
        val cikti = MacRaporuDisaAktarici.tekMac(ornekMac, null, DisaAktarmaBicimi.DUZ_METIN)
        assertTrue(cikti.contains("Çankaya Üniversitesi"))
        assertTrue(cikti.contains("Bu maç için kayıtlı not veya rapor yok."))
    }

    @Test
    fun tarihAraligiFiltrelerSiralarVeOzetler() {
        val mac1 = ornekMac.copy(anahtar = "M1", date = "2026-11-10", time = "14:00", skor = null)
        val mac2 = ornekMac.copy(anahtar = "M2", date = "2026-11-22", time = "19:00")
        val mac3Disarda = ornekMac.copy(anahtar = "M3", date = "2026-12-01", time = "16:00")
        val mac4Notsuz = ornekMac.copy(anahtar = "M4", date = "2026-11-15", time = "12:00")

        val harita = mapOf(
            mac1.anahtar to MacNotlari(
                macAnahtari = mac1.anahtar,
                not = MacNotu(mac1.anahtar, "Erken saat maçı."),
            ),
            mac2.anahtar to ornekNotlari.copy(macAnahtari = mac2.anahtar),
            mac3Disarda.anahtar to ornekNotlari.copy(macAnahtari = mac3Disarda.anahtar),
        )

        val md = MacRaporuDisaAktarici.tarihAraligi(
            maclar = listOf(mac2, mac3Disarda, mac4Notsuz, mac1),
            notlarHaritasi = harita,
            baslangic = LocalDate.of(2026, 11, 1),
            bitis = LocalDate.of(2026, 11, 30),
            bicim = DisaAktarmaBicimi.MARKDOWN,
        )

        assertTrue(md.contains("**Maç Sayısı:** 2"))
        assertTrue(md.contains("**Tamamlanan Rapor:** 1"))
        assertTrue(md.contains("**Toplam Disiplin (TF / SDF / Disk.):** 2 / 1 / 0"))
        assertTrue(md.contains("Erken saat maçı."))
        assertTrue(md.indexOf("2026-11-10") < md.indexOf("2026-11-22"))
        assertFalse(md.contains("2026-12-01"))
    }

    @Test
    fun tarihAraligiBosSaAciklayiciMesajDoner() {
        val cikti = MacRaporuDisaAktarici.tarihAraligiDuzMetin(
            maclar = listOf(ornekMac),
            notlarHaritasi = emptyMap(),
            baslangic = LocalDate.of(2026, 11, 1),
            bitis = LocalDate.of(2026, 11, 30),
        )
        assertTrue(cikti.contains("Maç Sayısı: 0"))
        assertTrue(cikti.contains("Bu tarih aralığında kayıtlı maç notu veya raporu bulunamadı."))
    }

    @Test
    fun macOynandiMiGelecekVeGecmisMaclariAyirtEder() {
        val simdi = LocalDateTime.of(2026, 11, 24, 15, 0)
        val gelecekMac = ornekMac.copy(date = "2026-11-25", time = "18:30", skor = null)
        val ayniGunSonra = ornekMac.copy(date = "2026-11-24", time = "19:00", skor = null)
        val ayniGunOnce = ornekMac.copy(date = "2026-11-24", time = "12:00", skor = null)
        val skorluGelecek = gelecekMac.copy(skor = Skor(60, 55, kaynak = "tbf"))

        assertFalse(MacRaporuDisaAktarici.macOynandiMi(gelecekMac, simdi))
        assertFalse(MacRaporuDisaAktarici.macOynandiMi(ayniGunSonra, simdi))
        assertTrue(MacRaporuDisaAktarici.macOynandiMi(ayniGunOnce, simdi))
        assertTrue(MacRaporuDisaAktarici.macOynandiMi(skorluGelecek, simdi))
    }
}
