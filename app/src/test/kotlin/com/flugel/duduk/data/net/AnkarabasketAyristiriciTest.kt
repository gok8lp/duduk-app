package com.flugel.duduk.data.net

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.model.AbGun
import kotlinx.serialization.builtins.ListSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnkarabasketAyristiriciTest {
    private val gunler = AnkarabasketAyristirici.gunler(Ornekler.oku("ankarabasket/anasayfa.html"))

    @Test
    fun `HTML'den cikan days referans ciktiyla ayni`() {
        val referans = DudukJson.decodeFromString(
            ListSerializer(AbGun.serializer()),
            Ornekler.oku("ankarabasket/anasayfa-days.json"),
        )
        assertEquals(referans, gunler)
    }

    @Test
    fun `pencere bugun-2 ile bugun+4 arasi 7 gun`() {
        assertEquals(7, gunler.size)
        assertEquals("2026-11-09", gunler.first().dateKey)
        assertEquals("2026-11-15", gunler.last().dateKey)
        assertTrue(gunler.single { it.isToday }.dateKey == "2026-11-11")
    }

    @Test
    fun `9-13 Kasim mac sayilari assignr BOLGE ile ayni`() {
        val sayilar = gunler.take(5).map { it.matches.size }
        assertEquals(listOf(13, 13, 12, 13, 8), sayilar)
    }

    @Test
    fun `10 Kasim maclarinin hepsinde skor var, gelecek maclarda yok`() {
        val dun = gunler.first { it.dateKey == "2026-11-10" }
        assertTrue(dun.matches.all { it.score != null })
        val ilk = gunler.first().matches.first()
        assertEquals("ANK-U18E-A-2026-036", ilk.code)
        assertEquals(69, ilk.score!!.home)
        assertEquals(77, ilk.score!!.away)
        assertFalse(ilk.forfeit)
        assertNotNull(ilk.homeLogo)
        val yarin = gunler.first { it.dateKey == "2026-11-15" }
        assertTrue(yarin.matches.all { it.score == null })
    }

    @Test
    fun `kapanis bulucu metin icindeki koseli parantezleri atlar`() {
        val s = """x"days":[{"a":"[\"]"},[1,2]],"son":1"""
        val bas = s.indexOf('[')
        assertEquals(s.indexOf("],\"son\""), AnkarabasketAyristirici.eslesenKapanis(s, bas))
    }

    @Test(expected = AyristirmaHatasi::class)
    fun `days yoksa hata firlatir`() {
        AnkarabasketAyristirici.gunler("""<script>self.__next_f.push([1,"{\"baska\":1}"])</script>""")
    }
}
