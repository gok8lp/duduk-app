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
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EnIyiMaclarTest {

    private fun ornekMac(
        no: String,
        tarih: String,
        saat: String = "19:00",
        tur: String = "BÖLGE",
        lig: String = "BÜYÜK ERKEK A",
        grup: String? = "A",
        hafta: String = "5. Hafta",
        ev: String = "TAKIM 1",
        dep: String = "TAKIM 2",
        skor: Skor? = null,
        kaldirildi: String? = null,
    ) = ArsivMaci(
        anahtar = "$no|$tarih|$saat",
        matchNumber = no,
        matchType = tur,
        date = tarih,
        time = saat,
        league = lig,
        grup = grup,
        week = hafta,
        teamA = ev,
        teamB = dep,
        skor = skor,
        kaldirildi = kaldirildi,
    )

    @Test
    fun `1 - bugun ve +7 gun penceresindeki skorsuz etkin maclari secer`() {
        val bugun = LocalDate.of(2026, 11, 10)
        val maclar = listOf(
            ornekMac("DUN", "2026-11-09"),
            ornekMac("BUGUN", "2026-11-10"),
            ornekMac("YEDINCI-GUN", "2026-11-17"),
            ornekMac("SEKIZINCI-GUN", "2026-11-18"),
            ornekMac("BITMIS", "2026-11-11", skor = Skor(70, 65, false, "tbf")),
            ornekMac("KALDIRILMIS", "2026-11-12", kaldirildi = "2026-11-10T10:00:00Z"),
        )

        val sonuc = EnIyiMaclar.sec(
            maclar = maclar,
            puanDurumlari = emptyMap(),
            bugun = bugun,
        )

        val secilenNolar = sonuc.map { it.mac.matchNumber }.toSet()
        assertEquals(setOf("BUGUN", "YEDINCI-GUN"), secilenNolar)
        assertEquals(listOf(1, 2), sonuc.map { it.sira })
    }

    @Test
    fun `2 - yildiz ve yuzdelige gore siralama ust lig zirveyi C kumesinin onune koyar`() {
        val bugun = LocalDate.of(2026, 11, 10)
        val buyukPuan = TbfPuanGrubu(
            grup = "ANKARA BÜYÜK ERKEKLER A LİGİ",
            standings = listOf(
                TbfPuanSatiri(1.0, 0.0, "ANKARA DSİ", "A", 5, 1, 5, 5, 0, 410, 320, 10),
                TbfPuanSatiri(2.0, 0.0, "TÜRK TELEKOM", "A", 5, 2, 5, 4, 1, 395, 330, 9),
                TbfPuanSatiri(3.0, 0.0, "ODTÜ", "A", 5, 3, 5, 2, 3, 340, 360, 7),
                TbfPuanSatiri(4.0, 0.0, "HACETTEPE", "A", 5, 4, 5, 0, 5, 290, 410, 5),
            ),
        )
        val zirveBuyuk = ornekMac(
            no = "BUYUK-ZIRVE",
            tarih = "2026-11-12",
            lig = "BÜYÜK ERKEK A",
            hafta = "Play-Off Final",
            ev = "ANKARA DSİ",
            dep = "TÜRK TELEKOM",
        )
        val u16B = ornekMac(
            no = "U16-B",
            tarih = "2026-11-12",
            lig = "U 16 ERKEK B",
            ev = "TAKIM X",
            dep = "TAKIM Y",
        )
        val u14C = ornekMac(
            no = "U14-C",
            tarih = "2026-11-11",
            lig = "U 14 ERKEK C",
            ev = "TAKIM M",
            dep = "TAKIM N",
        )

        val sonuc = EnIyiMaclar.sec(
            maclar = listOf(u14C, u16B, zirveBuyuk),
            puanGruplari = listOf(buyukPuan),
            bugun = bugun,
            enCok = 2,
        )

        assertEquals(2, sonuc.size)
        assertEquals("BUYUK-ZIRVE", sonuc[0].mac.matchNumber)
        assertEquals(1, sonuc[0].sira)
        assertTrue(sonuc[0].yildiz.yildiz >= 4)
        assertTrue(sonuc[0].ozetNeden.isNotBlank())
        assertTrue(sonuc[0].oneCikanGerekceler.isNotEmpty())
        assertFalse(sonuc.any { it.mac.matchNumber == "U14-C" })
    }

    @Test
    fun `3 - enAzYildiz filtresi ve gercek ornek verilerle calisma`() {
        val hakem = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val masa = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks-masa.json"))
        val u14Puan = TbfAyristirici.puanDurumu(Ornekler.oku("tbf/standings-22328.json"))
        val u18Puan = TbfAyristirici.puanDurumu(Ornekler.oku("tbf/standings-22332.json"))
        val arsiv = Birlestirici("AHMET GÖKALP GÖKSU").assignr(Arsiv(), hakem, masa).arsiv.maclar.values

        val bugun = LocalDate.of(2026, 11, 7)
        val enIyiler = EnIyiMaclar.sec(
            maclar = arsiv,
            puanGruplari = u14Puan + u18Puan,
            arsiv = arsiv,
            bugun = bugun,
            enCok = 10,
            enAzYildiz = 3,
        )

        assertTrue("En az 1 maç 3★+ olmalı", enIyiler.isNotEmpty())
        assertTrue("En çok 10 maç dönmeli", enIyiler.size <= 10)
        assertTrue("Tüm seçilenler >= 3★ olmalı", enIyiler.all { it.yildiz.yildiz >= 3 })

        // Sıralama azalan yıldız ve yüzdelik sırasına uymalı
        for (i in 0 until enIyiler.lastIndex) {
            val a = enIyiler[i].yildiz
            val b = enIyiler[i + 1].yildiz
            assertTrue(
                "Sıra bozuldu: ${a.yildiz}/${a.yuzdelik} < ${b.yildiz}/${b.yuzdelik}",
                a.yildiz > b.yildiz || (a.yildiz == b.yildiz && a.yuzdelik >= b.yuzdelik),
            )
        }
    }
}
