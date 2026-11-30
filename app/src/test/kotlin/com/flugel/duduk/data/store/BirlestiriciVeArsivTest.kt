package com.flugel.duduk.data.store

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.AssignrAtama
import com.flugel.duduk.data.model.DegisiklikTuru
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.data.net.AnkarabasketAyristirici
import com.flugel.duduk.data.net.AssignrAyristirici
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Instant

class BirlestiriciVeArsivTest {
    @get:Rule
    val klasor = TemporaryFolder()

    private val kullanici = "AHMET GÖKALP GÖKSU"
    private val birlestirici = Birlestirici(kullanici)

    @Test
    fun `ilk kurulumda tum kayitlar arsive girer ama bildirim uretilmez`() {
        val hakem = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val masa = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks-masa.json"))
        val sonuc = birlestirici.assignr(Arsiv(), hakem, masa, Instant.parse("2026-11-11T10:00:00Z"))

        assertTrue("İlk kurulumda bildirim olmamalı", sonuc.degisiklikler.isEmpty())
        // 301 hakem + 18 yalnız masa = 319 benzersiz anahtar
        assertEquals(319, sonuc.arsiv.maclar.size)
        // Ertelenen maç ANK-U16E-C-2026-153 iki kez var; eski tarihli olan yerineGelen ile işaretlenmeli
        val cift = sonuc.arsiv.maclar.values.filter { it.matchNumber == "ANK-U16E-C-2026-153" }
        assertEquals(2, cift.size)
        val eski = cift.first { it.date == "2026-11-07" }
        val yeni = cift.first { it.date == "2026-11-08" }
        assertEquals(yeni.anahtar, eski.yerineGelen)
        assertFalse(eski.etkin)
        assertTrue(yeni.etkin)
    }

    @Test
    fun `eski haftalar silinmez yeni hafta yeni atama degisiklik ve kaldirilma tespit edilir`() {
        val t0 = Instant.parse("2026-11-11T10:00:00Z")
        val mEskiHafta = AssignrAtama(
            week = "24-30 Ekim 2026",
            matchType = "BÖLGE",
            date = "2026-10-25",
            time = "14:00",
            hall = "MEB SPOR SALONU",
            league = "U 14 ERKEK A",
            groupName = "A",
            matchNumber = "ANK-U14E-A-2026-001",
            teamA = "TAKIM A",
            teamB = "TAKIM B",
            referee1 = kullanici,
            referee2 = "HAKEM İKİ",
        )
        val mMevcut1 = AssignrAtama(
            week = "7-13 Kasım 2026",
            matchType = "BÖLGE",
            date = "2026-11-13",
            time = "18:30",
            hall = "MEB SPOR SALONU",
            league = "U 14 ERKEK B",
            groupName = "F",
            matchNumber = "ANK-U14E-B-2026-113",
            teamA = "EV A",
            teamB = "DEP B",
            referee1 = "BAŞ HAKEM",
            referee2 = kullanici,
        )
        val mKaldirilacak = AssignrAtama(
            week = "7-13 Kasım 2026",
            matchType = "BÖLGE",
            date = "2026-11-12",
            time = "19:00",
            hall = "ALTINDAĞ SPOR SALONU",
            league = "U 16 ERKEK A",
            groupName = "A",
            matchNumber = "ANK-U16E-A-2026-050",
            teamA = "X SK",
            teamB = "Y SK",
            referee1 = kullanici,
        )

        val ilk = birlestirici.assignr(Arsiv(), listOf(mEskiHafta, mMevcut1, mKaldirilacak), null, t0).arsiv
        assertEquals(3, ilk.maclar.size)

        // İkinci çekimde:
        // - 24-30 Ekim pencereden düştü ama SİLİNMEMELİ ve etkin kalmalı
        // - mMevcut1 saati 18:30 -> 20:00 değişti (anahtar değişir, aynı matchNumber olduğu için ATAMA_DEGISTI olmalı)
        // - mKaldirilacak (12 Kasım, pencere içinde) listeden çıktı -> ATAMA_KALDIRILDI
        // - Yeni hafta "14-20 Kasım 2026" ve yeni maç eklendi -> YENI_HAFTA + YENI_ATAMA
        val mDegismis = mMevcut1.copy(time = "20:00", hall = "TAHA AKGÜL SPOR SALONU")
        val mYeni = AssignrAtama(
            week = "14-20 Kasım 2026",
            matchType = "BÖLGE",
            date = "2026-11-15",
            time = "15:00",
            hall = "ANKARA SPOR SALONU KÜÇÜK",
            league = "BÜYÜK ERKEK A",
            groupName = "A",
            matchNumber = "ANK-ABEL-A-2026-099",
            teamA = "YENİ EV",
            teamB = "YENİ DEP",
            referee1 = kullanici,
        )
        val t1 = Instant.parse("2026-11-11T14:00:00Z")
        val ikinci = birlestirici.assignr(ilk, listOf(mDegismis, mYeni), null, t1)

        // Eski hafta (2026-10-25) yeni pencerenin (2026-11-13..2026-11-15) dışında olduğu için silinmedi ve kaldırıldı sayılmadı
        val eskiKayit = ikinci.arsiv.maclar[mEskiHafta.anahtar]
        assertNotNull(eskiKayit)
        assertTrue("Pencere dışına çıkan geçmiş hafta etkin kalmalı", eskiKayit!!.etkin)

        val turler = ikinci.degisiklikler.map { it.tur }.toSet()
        assertTrue(DegisiklikTuru.YENI_HAFTA in turler)
        assertTrue(DegisiklikTuru.YENI_ATAMA in turler)
        assertTrue(DegisiklikTuru.ATAMA_DEGISTI in turler)
        assertTrue(DegisiklikTuru.ATAMA_KALDIRILDI in turler)
    }

    @Test
    fun `ankarabasket skorlari baglanir ve kullanici macinda skor bildirimi uretilir`() {
        val hakem = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val masa = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks-masa.json"))
        val gunler = AnkarabasketAyristirici.gunler(Ornekler.oku("ankarabasket/anasayfa.html"))

        // 9 Kasım'daki ANK-U18E-A-2026-036 maçına kullanıcıyı hakem olarak ekleyelim ki skor bildirimi doğrulansın
        val degistirilmis = hakem.map {
            if (it.matchNumber == "ANK-U18E-A-2026-036") it.copy(referee3 = kullanici) else it
        }
        val a1 = birlestirici.assignr(Arsiv(), degistirilmis, masa).arsiv
        val a2 = birlestirici.ankarabasket(a1, gunler)

        val mac = a2.arsiv.maclar.values.first { it.matchNumber == "ANK-U18E-A-2026-036" }
        assertNotNull(mac.skor)
        assertEquals(69, mac.skor!!.ev)
        assertEquals(77, mac.skor!!.deplasman)
        assertTrue(a2.degisiklikler.any { it.tur == DegisiklikTuru.SKOR_GIRILDI && it.anahtar == mac.anahtar })
        // 14-15 Kasım maçları assignr'da yokken ankarabasket'ten fikstüre eklenmiş olmalı
        assertTrue(a2.arsiv.maclar.values.any { it.date == "2026-11-14" })
        assertTrue(a2.arsiv.takimLogolari.isNotEmpty())
    }

    @Test
    fun `ArsivDeposu atomik yazar ve bozuk dosyada yedekten doner`() {
        val d = klasor.newFolder("arsiv")
        val depo = ArsivDeposu(d)
        val ornek = birlestirici.tbfSkoru(
            birlestirici.assignr(
                Arsiv(),
                AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json")).take(5),
                null,
            ).arsiv,
            "ANK-U14E-C-2026-197|2026-11-07|09:30",
            352872L,
            22328L,
            Skor(19, 73, false, "tbf"),
        ).arsiv
        depo.yaz(ornek)
        assertEquals(5, depo.oku().maclar.size)

        // Şimdi ikinci yazım yapıp .bak oluşmasını sağla, ardından ana dosyayı boz
        depo.yaz(ornek.copy(surum = 2))
        java.io.File(d, "arsiv.json").writeText("{bozuk json", Charsets.UTF_8)
        val kurtarilan = depo.oku()
        assertEquals(5, kurtarilan.maclar.size)
        assertNull(kurtarilan.maclar.values.first().kaldirildi)
    }
}
