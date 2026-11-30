package com.flugel.duduk.data.store

import com.flugel.duduk.data.model.MacRaporu
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MacNotuDeposuTest {

    @get:Rule
    val geciciKlasor = TemporaryFolder()

    @Test
    fun dosyaYokkenOkuVeYukleBosHaritaDoner() = runTest {
        val dosya = File(geciciKlasor.root, "mac-notlari.json")
        val depo = MacNotuDeposu(dosya)

        assertTrue(depo.oku().isEmpty())
        assertTrue(depo.yukle().isEmpty())
        assertTrue(depo.notlarFlow.value.isEmpty())
    }

    @Test
    fun notKaydetOkuVeZamanDamgasiniKorur() = runTest {
        var saatMs = 1_700_000_000_000L
        val dosya = File(geciciKlasor.root, "mac-notlari.json")
        val depo = MacNotuDeposu(dosya, saat = { saatMs })

        depo.notKaydet("M-1", "İlk yarı tempoluydu.")
        saatMs += 5_000L
        depo.notKaydet("M-1", "İlk yarı tempoluydu. İkinci yarı sertleşti.")

        val yeniDepo = MacNotuDeposu(dosya)
        val okunan = yeniDepo.yukle()
        val kayit = okunan["M-1"]
        assertNotNull(kayit)
        assertEquals("İlk yarı tempoluydu. İkinci yarı sertleşti.", kayit?.not?.metin)
        assertEquals(1_700_000_000_000L, kayit?.not?.olusturmaMs)
        assertEquals(1_700_000_005_000L, kayit?.not?.guncellemeMs)
        assertEquals(okunan, depo.notlarFlow.value)
    }

    @Test
    fun raporKaydetTumAlanlariSaklarVeNormalizeEder() = runTest {
        val dosya = File(geciciKlasor.root, "mac-notlari.json")
        val depo = MacNotuDeposu(dosya, saat = { 123456L })

        val rapor = MacRaporu(
            macAnahtari = "M-2",
            puan = 9,
            zorluk = 4,
            teknikFaul = -2,
            sportmenlikDisi = 1,
            diskalifiye = 1,
            oyunKurallariNotlari = "24 saniye ihlali",
            iletisimNotu = "Masa uyumlu",
            gelisimHedefi = "Trail açısı",
            tamamlandi = true,
        )
        depo.raporKaydet(rapor)

        val kayit = MacNotuDeposu(dosya).oku()["M-2"]
        assertNotNull(kayit?.rapor)
        assertEquals(0, kayit?.rapor?.puan)
        assertEquals(4, kayit?.rapor?.zorluk)
        assertEquals(0, kayit?.rapor?.teknikFaul)
        assertEquals(1, kayit?.rapor?.sportmenlikDisi)
        assertEquals(1, kayit?.rapor?.diskalifiye)
        assertEquals("24 saniye ihlali", kayit?.rapor?.oyunKurallariNotlari)
        assertEquals("Masa uyumlu", kayit?.rapor?.iletisimNotu)
        assertEquals("Trail açısı", kayit?.rapor?.gelisimHedefi)
        assertTrue(kayit?.rapor?.tamamlandi == true)
        assertEquals(123456L, kayit?.rapor?.guncellemeMs)
    }

    @Test
    fun atomikYazimGeciciDosyaBirakmaz() = runTest {
        val klasor = geciciKlasor.newFolder("veri")
        val depo = MacNotuDeposu(klasor)

        depo.notKaydet("M-3", "Zemin kontrol edildi.")

        val dosyalar = klasor.listFiles()?.map { it.name }.orEmpty()
        assertEquals(listOf(MacNotuDeposu.DOSYA_ADI), dosyalar)
    }

    @Test
    fun bozukDosyadaBosDonerVeUzerineYazilabilir() = runTest {
        val dosya = File(geciciKlasor.root, "mac-notlari.json")
        dosya.writeText("{bozuk json: [1, 2", Charsets.UTF_8)

        val depo = MacNotuDeposu(dosya)
        val okunan = depo.yukle()
        assertTrue(okunan.isEmpty())
        assertTrue(depo.notlarFlow.value.isEmpty())

        depo.notKaydet("M-4", "Kurtarılmış not")
        assertEquals("Kurtarılmış not", MacNotuDeposu(dosya).oku()["M-4"]?.not?.metin)
    }

    @Test
    fun silKaydiKaldirirVeDigerKayitlariKorur() = runTest {
        val dosya = File(geciciKlasor.root, "mac-notlari.json")
        val depo = MacNotuDeposu(dosya)

        depo.notKaydet("M-1", "Birinci maç")
        depo.notKaydet("M-2", "İkinci maç")

        assertTrue(depo.sil("M-1"))
        assertFalse(depo.sil("M-999"))

        val kalan = MacNotuDeposu(dosya).oku()
        assertNull(kalan["M-1"])
        assertEquals("İkinci maç", kalan["M-2"]?.not?.metin)
    }

    @Test
    fun notSilVeRaporSilKismiTemizlikYapar() = runTest {
        val dosya = File(geciciKlasor.root, "mac-notlari.json")
        val depo = MacNotuDeposu(dosya)

        depo.notKaydet("M-5", "Maç öncesi not")
        depo.raporKaydet(MacRaporu(macAnahtari = "M-5", puan = 5, zorluk = 3, tamamlandi = true))

        assertTrue(depo.notSil("M-5"))
        val raporKalan = depo.oku()["M-5"]
        assertNull(raporKalan?.not)
        assertNotNull(raporKalan?.rapor)

        assertTrue(depo.raporSil("M-5"))
        assertNull(depo.oku()["M-5"])
    }

    @Test
    fun bosNotKaydetmeBosKaydiTemizler() = runTest {
        val dosya = File(geciciKlasor.root, "mac-notlari.json")
        val depo = MacNotuDeposu(dosya)

        depo.notKaydet("M-6", "Geçici not")
        depo.notKaydet("M-6", "   ")

        assertTrue(depo.oku().isEmpty())
    }
}
