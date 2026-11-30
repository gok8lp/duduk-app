package com.flugel.duduk.domain

import com.flugel.duduk.data.model.ArsivMaci
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class HakemProfilTest {
    private val ad = "HAKEM BİR"
    private fun mac(k: String, tarih: String, saat: String = "12:00") = ArsivMaci(
        anahtar = k, matchNumber = k, date = tarih, time = saat, league = "U14", hakemler = listOf(ad),
    )
    @Test fun `gelecek atamalar gecmis grafiklerine katilmaz`() {
        val gecmis = mac("1", "2026-10-01")
        val gelecek = mac("2", "2026-12-01")
        val p = HakemProfilHesaplayici.hesapla(listOf(gecmis, gelecek), ad, LocalDateTime.of(2026,11,12,10,0))
        assertEquals(listOf(gecmis), p.gecmis)
        assertEquals(listOf(gelecek), p.gelecek)
        assertEquals(mapOf("2026-10" to 1), p.aylik)
        assertEquals(mapOf("1. Hakem" to 1), p.roller)
    }
    @Test fun `iptal ve baska hakemin atamalari dislanir`() {
        val m = mac("1", "2026-10-01")
        val p = HakemProfilHesaplayici.hesapla(listOf(m.copy(kaldirildi="iptal"), m.copy(hakemler=listOf("BAŞKASI"))), ad, LocalDateTime.of(2026,11,12,10,0))
        assertTrue(p.gecmis.isEmpty()); assertTrue(p.ligler.isEmpty())
    }
    @Test fun `ayni gun gecmis saat ve skor dikkate alinir`() {
        val m = mac("1", "2026-11-12", "09:00")
        val p = HakemProfilHesaplayici.hesapla(listOf(m, mac("2","2026-11-12","11:00")), ad, LocalDateTime.of(2026,11,12,10,0))
        assertEquals("1", p.gecmis.single().anahtar)
        assertEquals("2", p.gelecek.single().anahtar)
    }
}
