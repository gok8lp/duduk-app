package com.flugel.duduk.data.net

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.model.GrupAdi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AssignrAyristiriciTest {
    private val hakem = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
    private val masa = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks-masa.json"))

    @Test
    fun `hakem ucu 301 kayit okunur`() {
        assertEquals(301, hakem.size)
        val ilk = hakem.first()
        assertEquals("ANK-U14E-C-2026-197", ilk.matchNumber)
        assertEquals(listOf("HAKEM 001", "HAKEM 002"), ilk.hakemler) // referee3 = "" atlanır
        assertTrue(ilk.masaGorevlileri.isEmpty())
    }

    @Test
    fun `masa ucu 311 kayit ve masa gorevlileri dolu`() {
        assertEquals(311, masa.size)
        val ilk = masa.first()
        assertEquals(listOf("HAKEM 073", "HAKEM 074", "HAKEM 075"), ilk.masaGorevlileri)
        assertTrue(ilk.hakemler.isEmpty())
    }

    @Test
    fun `referee3 null olan kayit da okunur`() {
        val agl = hakem.first { it.matchNumber == "AGL-20261107-1500-328b" }
        assertNull(agl.referee3)
        assertEquals(2, agl.hakemler.size)
    }

    @Test
    fun `ertelenen mac iki kez gelir ama anahtarlar farkli`() {
        val cift = hakem.filter { it.matchNumber == "ANK-U16E-C-2026-153" }
        assertEquals(2, cift.size)
        assertEquals(2, cift.map { it.anahtar }.toSet().size)
        // Bütün yanıtta matchNumber+date+time benzersiz olmalı
        assertEquals(hakem.size, hakem.map { it.anahtar }.toSet().size)
    }

    @Test
    fun `kullanicinin iki maci 2 hakem olarak bulunur`() {
        val benim = hakem.filter { "AHMET GÖKALP GÖKSU" in it.hakemler }
        assertEquals(setOf("ANK-U14E-B-2026-113", "ANK-U18E-B-2026-088"), benim.map { it.matchNumber }.toSet())
        assertTrue(benim.all { it.hakemPozisyonlari[2] == "AHMET GÖKALP GÖKSU" && it.date == "2026-11-13" })
    }

    @Test
    fun `grup adi normallestirilir`() {
        assertEquals("F", GrupAdi.normalle("F"))
        assertEquals("D", GrupAdi.normalle("Grup D"))
        assertEquals("A", GrupAdi.normalle("  grup   a "))
        assertNull(GrupAdi.normalle("-"))
        assertNull(GrupAdi.normalle(""))
        assertNull(GrupAdi.normalle(null))
        assertNull(GrupAdi.normalle("AA", "AA"))
        val gruplar = hakem.mapNotNull { it.grup }.toSet()
        assertTrue(gruplar.none { it.startsWith("GRUP") || it == "-" })
        assertTrue(gruplar.containsAll(setOf("A", "B", "C", "D", "L")))
    }

    @Test
    fun `salonlar ve takma adlar okunur`() {
        val salonlar = AssignrAyristirici.salonlar(Ornekler.oku("assignr/venues.json"))
        assertEquals(13, salonlar.size)
        val ass = salonlar.first { it.name == "ANKARA SPOR SALONU" }
        assertTrue("ANKARA SPOR SALONU KÜÇÜK" in ass.aliases)
        assertTrue(salonlar.all { it.lat != null && it.lng != null })
    }

    @Test(expected = AyristirmaHatasi::class)
    fun `bozuk govde AyristirmaHatasi firlatir`() {
        AssignrAyristirici.atamalar("<html>bakım</html>")
    }
}
