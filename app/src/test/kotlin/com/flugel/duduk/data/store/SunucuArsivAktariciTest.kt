package com.flugel.duduk.data.store

import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.ArsivMaci
import org.junit.Assert.*
import org.junit.Test

class SunucuArsivAktariciTest {
    @Test fun `gecmis kayit eklenirken yerel iptal ve guncel salon korunur`() {
        val eski = ArsivMaci("eski", "1", date = "2026-09-01")
        val mevcut = ArsivMaci("mevcut", "2", date = "2026-11-13", hall = "YENİ SALON", kaldirildi = "iptal")
        val yerel = Arsiv(maclar = mapOf(mevcut.anahtar to mevcut))
        val uzak = Arsiv(maclar = mapOf(eski.anahtar to eski, mevcut.anahtar to mevcut.copy(hall="ESKİ SALON", kaldirildi=null)))
        val sonuc = SunucuArsivAktarici.birlestir(yerel, uzak)
        assertEquals(2, sonuc.maclar.size)
        assertEquals(eski, sonuc.maclar["eski"])
        assertEquals(mevcut, sonuc.maclar["mevcut"])
        assertFalse(sonuc.maclar["mevcut"]!!.etkin)
    }
}
