package com.flugel.duduk.data.net

import com.flugel.duduk.Ornekler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TbfAyristiriciTest {
    private val maclar = TbfAyristirici.maclar(Ornekler.oku("tbf/matches-22328-all.json"))

    @Test
    fun `U14 erkek sezonu 488 mac`() {
        assertEquals(488, maclar.size)
        assertTrue(maclar.all { it.faaliyetId == 22328L })
    }

    @Test
    fun `hafta metni tasiyan oynanmamis maclarin tarihi null`() {
        val son = maclar.last()
        assertEquals("7. Hafta", son.matchDate)
        assertNull(son.tarih)
        assertNull(son.saat)
        assertFalse(son.oynandi)
        assertEquals(19, son.durum)
        val tarihsiz = maclar.count { it.tarih == null }
        assertTrue("tarihsiz maç olmalı", tarihsiz > 0)
    }

    @Test
    fun `oynanmis macta tarih saat ve skor okunur`() {
        val m = maclar.first { it.kimlik == 352872L } // eşleşme testindeki ilk satır
        assertEquals(LocalDate.of(2026, 11, 7), m.tarih)
        assertEquals("09:30", m.saat)
        assertEquals(19, m.homeTeam.skor)
        assertEquals(73, m.awayTeam.skor)
        assertTrue(m.oynandi)
    }

    @Test
    fun `kimlik alanlari 22328, 22328_0 ve metin olarak gelse de okunur`() {
        val govde = """{"data":[
            {"matchId":1,"activityId":22328,"homeTeam":{"id":"269615.0","name":"A","score":52,"isHome":true},
             "awayTeam":{"id":269616.0,"name":"B","score":"","isHome":false},"matchStatusId":"1.0",
             "matchDate":"2026-09-26T09:30:00","matchDateOnly":"2026-09-26","matchTime":"09:30"},
            {"matchId":"2.0","activityId":"22328.0","homeTeam":{"id":1,"name":"C","score":null},
             "awayTeam":{"id":2,"name":"D"},"matchDate":"10. Hafta","matchDateOnly":"10. Hafta","matchTime":"10. Hafta","yeniAlan":true}
        ],"isSuccess":true}"""
        val l = TbfAyristirici.maclar(govde)
        assertEquals(22328L, l[0].faaliyetId)
        assertEquals(22328L, l[1].faaliyetId)
        assertEquals(2L, l[1].kimlik)
        assertEquals(269615L, l[0].homeTeam.kimlik)
        assertEquals(52, l[0].homeTeam.skor)
        assertNull(l[0].awayTeam.skor)
        assertFalse(l[0].oynandi) // tek skor dolu → oynanmış sayılmaz
        assertEquals(1, l[0].durum)
        assertNull(l[1].tarih)
    }

    @Test
    fun `puan durumu 22 grup ve satirlar`() {
        val gruplar = TbfAyristirici.puanDurumu(Ornekler.oku("tbf/standings-22328.json"))
        assertEquals(22, gruplar.size)
        val a = gruplar.first()
        assertEquals("U 14 ERKEK A LİGİ A GRUBU", a.grup)
        val lider = a.standings.first()
        assertEquals(1, lider.sira)
        assertEquals(269615L, lider.takimKimlik)
        assertEquals(240, lider.averaj)
        assertEquals(13, lider.puan)
        assertEquals(9, TbfAyristirici.puanDurumu(Ornekler.oku("tbf/standings-22332.json")).size)
    }

    @Test
    fun `lig katalogu 2026-2027 Ankara`() {
        val l = TbfAyristirici.faaliyetler(Ornekler.oku("tbf/filters-results-ankara-2026-2027.json"))
        assertEquals(20, l.size)
        assertEquals("U14", l.first { it.kimlik == 22328L }.yasGrubu)
        assertTrue(l.any { it.faaliyetAdi.contains("Ön Eleme") })
    }

    @Test
    fun `U18 erkek maclari da okunur`() {
        val l = TbfAyristirici.maclar(Ornekler.oku("tbf/matches-22332-all.json"))
        assertEquals(267, l.size)
    }

    @Test(expected = AyristirmaHatasi::class)
    fun `basarisiz zarf hata firlatir`() {
        TbfAyristirici.maclar("""{"data":null,"isSuccess":false,"message":"Hata"}""")
    }
}
