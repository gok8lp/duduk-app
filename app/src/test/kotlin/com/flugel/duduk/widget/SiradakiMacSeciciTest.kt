package com.flugel.duduk.widget

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.net.AssignrAyristirici
import com.flugel.duduk.data.store.Birlestirici
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class SiradakiMacSeciciTest {
    private val kullanici = "AHMET GÖKALP GÖKSU"

    @Test
    fun `siradaki mac en erken saatli gelecek mac olarak secilir`() {
        val hakem = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val arsiv = Birlestirici(kullanici).assignr(Arsiv(), hakem, null).arsiv

        // 11 Kasım 2026'da kullanıcının 13 Kasım'da iki maçı var; saati daha erken olan ilk sırada seçilmeli
        val (secilen, gelecekMi) = SiradakiMacSecici.sec(
            arsiv.maclar.values,
            kullanici,
            LocalDateTime.of(2026, 11, 11, 12, 0),
        )
        assertNotNull(secilen)
        assertTrue(gelecekMi)
        assertEquals("2026-11-13", secilen!!.date)

        // Tarih 20 Kasım olduğunda gelecek maç kalmaz, en son maç döner
        val (sonMac, gelecek2) = SiradakiMacSecici.sec(
            arsiv.maclar.values,
            kullanici,
            LocalDateTime.of(2026, 11, 20, 12, 0),
        )
        assertNotNull(sonMac)
        assertFalse(gelecek2)
    }
    @Test
    fun `ayni gun baslayan mac siradaki maci engellemez`() {
        val hakem = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val maclar = Birlestirici(kullanici).assignr(Arsiv(), hakem, null).arsiv.maclar.values
        val benim = maclar.filter { it.gorevliMi(kullanici) && it.date == "2026-11-13" }
            .sortedBy { it.time }
        assertTrue(benim.size >= 2)
        val ilkZaman = com.flugel.duduk.notify.HatirlatmaHesaplayici.macZamani(benim.first())!!
        val (siradaki, gelecek) = SiradakiMacSecici.sec(benim, kullanici, ilkZaman.plusMinutes(1))
        assertTrue(gelecek)
        assertEquals(benim[1].anahtar, siradaki!!.anahtar)
        val (son, sonGelecek) = SiradakiMacSecici.sec(benim, kullanici, ilkZaman.plusDays(1))
        assertFalse(sonGelecek)
        assertEquals(benim.last().anahtar, son!!.anahtar)
    }
}
