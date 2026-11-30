package com.flugel.duduk.domain

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.data.model.TbfPuanGrubu
import com.flugel.duduk.data.model.TbfPuanSatiri
import com.flugel.duduk.data.net.AssignrAyristirici
import com.flugel.duduk.data.net.TbfAyristirici
import com.flugel.duduk.data.store.Birlestirici
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TakimAnaliziTest {

    private val kullanici = "AHMET GÖKALP GÖKSU"

    private fun mac(
        anahtar: String,
        date: String,
        time: String = "18:00",
        teamA: String = "ÇAYYOLU AKADEMİ SK (A)",
        teamB: String = "HACETTEPE BASKETBOL SK (A)",
        evSkor: Int? = null,
        depSkor: Int? = null,
        hukmen: Boolean = false,
        league: String = "U 14 ERKEK B",
        grup: String? = "F",
        hakemler: List<String> = listOf("BAŞ HAKEM", "YARDIMCI HAKEM", ""),
        masa: List<String> = emptyList(),
        tbfFaaliyetId: Long? = 22328L,
    ) = ArsivMaci(
        anahtar = anahtar,
        matchNumber = anahtar.substringBefore('|'),
        matchType = "BÖLGE",
        date = date,
        time = time,
        hall = "MEB SPOR SALONU",
        league = league,
        grup = grup,
        teamA = teamA,
        teamB = teamB,
        hakemler = hakemler,
        masa = masa,
        skor = if (evSkor != null && depSkor != null) Skor(evSkor, depSkor, hukmen, "tbf") else null,
        tbfFaaliyetId = tbfFaaliyetId,
    )

    @Test
    fun `turkce katlama ve A-B sonek korumasi dogru calisir`() {
        assertTrue(TakimAnaliziHesaplayici.ayniTakimMi("GENÇ MAGIC HANDS SK (A)", "GENÇ MAGİC HANDS (A)"))
        assertTrue(TakimAnaliziHesaplayici.ayniTakimMi("ÇAYYOLU AKADEMİ SK (A)", "CAYYOLU AKADEMI (A)"))
        assertTrue(TakimAnaliziHesaplayici.ayniTakimMi("OGM ORMAN SK (B)", "OGM ORMANSPOR (B)"))
        assertFalse(TakimAnaliziHesaplayici.ayniTakimMi("ANKARA DSİ SK (A)", "ANKARA DSİ SK (B)"))
        assertFalse(TakimAnaliziHesaplayici.ayniTakimMi("ANKARA DSİ SK", "ANKARA DSİ SK (B)"))
        assertFalse(TakimAnaliziHesaplayici.ayniTakimMi("ANKARA BASKETBOL SK", "BAŞKENT BASKETBOL"))
    }

    @Test
    fun `form ev deplasman ortalama averaj ve hakemli maclar dogru hesaplanir`() {
        val arsiv = listOf(
            // 1. maç (evde galibiyet +12)
            mac("M1", "2026-10-10", teamA = "ÇAYYOLU AKADEMİ SK (A)", teamB = "ŞEKER SPOR", evSkor = 62, depSkor = 50),
            // 2. maç (deplasmanda galibiyet +20, kullanıcı 2. hakem)
            mac(
                "M2",
                "2026-10-17",
                teamA = "TÜRK TELEKOM ANKARA",
                teamB = "ÇAYYOLU AKADEMİ (A)",
                evSkor = 45,
                depSkor = 65,
                hakemler = listOf("ALİ VELİ", "AHMET GÖKALP AKSU", ""),
            ),
            // 3. maç (evde mağlubiyet -5)
            mac("M3", "2026-10-24", teamA = "ÇAYYOLU AKADEMİ SK (A)", teamB = "HACETTEPE BASKETBOL (A)", evSkor = 55, depSkor = 60),
            // 4. maç (deplasmanda galibiyet +10)
            mac("M4", "2026-10-31", teamA = "NEW STARS SK", teamB = "ÇAYYOLU AKADEMİ SK (A)", evSkor = 40, depSkor = 50),
            // 5. maç (evde galibiyet +15, kullanıcı masa)
            mac(
                "M5",
                "2026-11-07",
                teamA = "ÇAYYOLU AKADEMİ SK (A)",
                teamB = "BAŞKENT İZ (B)",
                evSkor = 70,
                depSkor = 55,
                masa = listOf(kullanici),
            ),
            // 6. maç (deplasmanda mağlubiyet -4)
            mac("M6", "2026-11-14", teamA = "HACETTEPE BASKETBOL (A)", teamB = "ÇAYYOLU AKADEMİ SK (A)", evSkor = 64, depSkor = 60),
            // 7. maç (gelecek fikstür maçı, skor yok, kullanıcı 1. hakem)
            mac(
                "M7",
                "2026-11-28",
                teamA = "ÇAYYOLU AKADEMİ SK (A)",
                teamB = "ŞEKER SPOR",
                hakemler = listOf(kullanici, "PARTNER", ""),
            ),
            // Kaldırılmış kayıt analize girmemeli
            mac("M_IPTAL", "2026-11-01", teamA = "ÇAYYOLU AKADEMİ SK (A)", teamB = "ŞEKER SPOR", evSkor = 100, depSkor = 10)
                .copy(kaldirildi = "2026-11-02T10:00:00Z"),
        )

        val tbfGruplari = TbfAyristirici.puanDurumu(Ornekler.oku("tbf/standings-22328.json"))
        val analiz = TakimAnaliziHesaplayici.hesapla(
            takimAdi = "ÇAYYOLU AKADEMİ SK (A)",
            maclar = arsiv,
            puanDurumlari = mapOf(22328L to tbfGruplari),
            kullaniciAdi = kullanici,
            bugunIso = "2026-11-22",
        )

        // Başlık ve TBF puan durumu eşleşmesi (standings-22328 F grubunda 1. sırada)
        assertNotNull(analiz.puanBilgisi)
        assertEquals(1, analiz.puanBilgisi!!.sira)
        assertEquals(8, analiz.puanBilgisi!!.puan)
        assertEquals("B Kümesi", analiz.kume)

        // Son 5 form (M2..M6 kronolojik)
        assertEquals(5, analiz.form.size)
        assertEquals(
            listOf(
                MacSonucuTuru.GALIBIYET,
                MacSonucuTuru.MAGLUBIYET,
                MacSonucuTuru.GALIBIYET,
                MacSonucuTuru.GALIBIYET,
                MacSonucuTuru.MAGLUBIYET,
            ),
            analiz.form.map { it.sonuc },
        )

        // Ev / Deplasman ayrımı (3 ev, 3 deplasman oynanmış)
        assertEquals(3, analiz.evIstatistik.oynananMac)
        assertEquals(2, analiz.evIstatistik.galibiyet)
        assertEquals(1, analiz.evIstatistik.maglubiyet)
        assertEquals(62 + 55 + 70, analiz.evIstatistik.atilanToplam)
        assertEquals(50 + 60 + 55, analiz.evIstatistik.yenenToplam)

        assertEquals(3, analiz.deplasmanIstatistik.oynananMac)
        assertEquals(2, analiz.deplasmanIstatistik.galibiyet)
        assertEquals(1, analiz.deplasmanIstatistik.maglubiyet)
        assertEquals(65 + 50 + 60, analiz.deplasmanIstatistik.atilanToplam)
        assertEquals(45 + 40 + 64, analiz.deplasmanIstatistik.yenenToplam)

        // Genel ortalama atılan/yenilen
        assertEquals(6, analiz.genelIstatistik.oynananMac)
        assertEquals((187 + 175) / 6.0, analiz.genelIstatistik.ortalamaAtilan, 0.01)
        assertEquals((165 + 149) / 6.0, analiz.genelIstatistik.ortalamaYenen, 0.01)
        assertEquals(70, analiz.enYuksekAtilan)
        assertEquals(50, analiz.enDusukAtilan)
        assertEquals(64, analiz.enYuksekYenen)

        // Averaj grafiği (M1:+12, M2:+20, M3:-5, M4:+10, M5:+15, M6:-4 -> kümülatif 48)
        assertEquals(listOf(12, 20, -5, 10, 15, -4), analiz.averajGecmisi.map { it.sayiFarki })
        assertEquals(48, analiz.averajGecmisi.last().kumulatifAveraj)

        // Rakiplere karşı sonuçlar (Hacettepe ile 2 oynanmış, Şeker Spor ile 1 oynanmış + 1 gelecek)
        val hacettepe = analiz.rakipSonuclari.first { it.rakipAdi.contains("HACETTEPE") }
        assertEquals(2, hacettepe.oynananMac)
        assertEquals(0, hacettepe.galibiyet)
        assertEquals(2, hacettepe.maglubiyet)
        assertEquals(-9, hacettepe.averaj)

        val seker = analiz.rakipSonuclari.first { it.rakipAdi.contains("ŞEKER") }
        assertEquals(2, seker.toplamMac)
        assertEquals(1, seker.oynananMac)
        assertEquals(1, seker.galibiyet)

        // Kullanıcının hakemlik/masa yaptığı maçlar: M7 (1. HAKEM), M5 (MASA), M2 (2. HAKEM - AKSU toleransı)
        assertEquals(listOf("M7", "M5", "M2"), analiz.hakemliMaclar.map { it.mac.anahtar })
        assertEquals("1. HAKEM", analiz.hakemliMaclar[0].kullaniciRolEtiketi)
        assertEquals("MASA", analiz.hakemliMaclar[1].kullaniciRolEtiketi)
        assertEquals("2. HAKEM", analiz.hakemliMaclar[2].kullaniciRolEtiketi)

        // Çoklu hafta geçmişi verilmediğinde boş liste döner (sahte veri üretilmez)
        assertTrue(analiz.puanSirasiGecmisi.isEmpty())
    }

    @Test
    fun `coklu hafta puan durumu verisi saglandiginda puan sirasi gecmisi hesaplanir`() {
        val h1 = TbfPuanGrubu(
            grup = "U 14 ERKEK B LİGİ F GRUBU",
            standings = listOf(
                TbfPuanSatiri(takimAdi = "BAŞKENT İZ (B)", hafta = 1, sira = 1, o = 1, g = 1, m = 0, a = 60, y = 40, puan = 2),
                TbfPuanSatiri(takimAdi = "ÇAYYOLU AKADEMİ (A)", hafta = 1, sira = 3, o = 1, g = 0, m = 1, a = 40, y = 50, puan = 1),
            ),
        )
        val h2 = TbfPuanGrubu(
            grup = "U 14 ERKEK B LİGİ F GRUBU",
            standings = listOf(
                TbfPuanSatiri(takimAdi = "ÇAYYOLU AKADEMİ (A)", hafta = 2, sira = 2, o = 2, g = 1, m = 1, a = 110, y = 90, puan = 3),
                TbfPuanSatiri(takimAdi = "BAŞKENT İZ (B)", hafta = 2, sira = 1, o = 2, g = 2, m = 0, a = 120, y = 80, puan = 4),
            ),
        )
        val h3 = TbfPuanGrubu(
            grup = "U 14 ERKEK B LİGİ F GRUBU",
            standings = listOf(
                TbfPuanSatiri(takimAdi = "ÇAYYOLU AKADEMİ (A)", hafta = 3, sira = 1, o = 3, g = 2, m = 1, a = 190, y = 130, puan = 5),
                TbfPuanSatiri(takimAdi = "BAŞKENT İZ (B)", hafta = 3, sira = 2, o = 3, g = 2, m = 1, a = 170, y = 140, puan = 5),
            ),
        )

        val analiz = TakimAnaliziHesaplayici.hesapla(
            takimAdi = "ÇAYYOLU AKADEMİ SK (A)",
            maclar = emptyList(),
            puanDurumlari = mapOf(22328L to listOf(h3)),
            haftalikPuanDurumlari = mapOf(1 to listOf(h1), 2 to listOf(h2), 3 to listOf(h3)),
        )

        assertEquals(3, analiz.puanSirasiGecmisi.size)
        assertEquals(listOf(3, 2, 1), analiz.puanSirasiGecmisi.map { it.sira })
        assertEquals(listOf(1, 2, 3), analiz.puanSirasiGecmisi.map { it.hafta })
    }

    @Test
    fun `veri yoksa bos durum guvenle doner`() {
        val analiz = TakimAnaliziHesaplayici.hesapla(
            takimAdi = "OLMAYAN TAKIM SK",
            maclar = emptyList(),
            puanDurumlari = emptyMap(),
            kullaniciAdi = kullanici,
        )

        assertEquals("OLMAYAN TAKIM SK", analiz.takimAdi)
        assertNull(analiz.puanBilgisi)
        assertTrue(analiz.form.isEmpty())
        assertTrue(analiz.averajGecmisi.isEmpty())
        assertTrue(analiz.rakipSonuclari.isEmpty())
        assertTrue(analiz.puanSirasiGecmisi.isEmpty())
        assertTrue(analiz.tumMaclar.isEmpty())
        assertTrue(analiz.hakemliMaclar.isEmpty())
        assertEquals(0, analiz.genelIstatistik.oynananMac)
    }

    @Test
    fun `ornek assignr ve tbf verileriyle takim analizi calisir`() {
        val atamalar = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val arsiv = Birlestirici(kullanici).assignr(Arsiv(), atamalar, null).arsiv
        val tbfGruplari = TbfAyristirici.puanDurumu(Ornekler.oku("tbf/standings-22328.json"))

        val analiz = TakimAnaliziHesaplayici.hesapla(
            takimAdi = "ANKARA DSİ SK (A)",
            maclar = arsiv.maclar.values,
            puanDurumlari = mapOf(22328L to tbfGruplari),
            kullaniciAdi = kullanici,
            ligFiltresi = "U 14 ERKEK A",
            bugunIso = "2026-11-10",
        )

        assertNotNull(analiz.puanBilgisi)
        assertTrue(analiz.tumMaclar.isNotEmpty())
        assertTrue(analiz.tumMaclar.all { it.mac.league == "U 14 ERKEK A" })
    }
}
