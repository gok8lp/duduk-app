package com.flugel.duduk.domain

import com.flugel.duduk.data.model.TbfFaaliyet
import com.flugel.duduk.data.model.TbfMac
import com.flugel.duduk.data.model.TbfTakim
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class LigFiksturuTest {
    private fun mac(id: Int, hafta: String, tarih: String, saat: String = "", ev: String = "", dep: String = "", evAd: String = "A$id") =
        TbfMac(
            matchId = id.toDouble(),
            activityId = 1.0,
            matchDate = tarih,
            matchDateOnly = tarih,
            matchTime = saat,
            week = hafta,
            homeTeam = TbfTakim(name = evAd, score = ev),
            awayTeam = TbfTakim(name = "B$id", score = dep),
        )

    @Test
    fun `haftalar numaraya gore siralanir ve maclar tarih saate gore`() {
        val h = LigFiksturuHesaplayici.haftalaraBol(
            listOf(
                mac(1, "10", "2026-12-05", "18:00"),
                mac(2, "2", "2026-10-03", "20:00"),
                mac(3, "2", "2026-10-03", "14:00"),
                mac(4, "1", "2026-09-26", "15:00"),
                mac(4, "1", "2026-09-26", "15:00"), // yinelenen kayıt
            ),
        )
        assertEquals(listOf("1", "2", "10"), h.map { it.anahtar })
        assertEquals(listOf(3L, 2L), h[1].maclar.map { it.kimlik })
        assertEquals(1, h[0].maclar.size)
        assertEquals("10. Hafta", h[2].etiket)
    }

    @Test
    fun `varsayilan hafta bugunu kapsayan ya da sonraki ilk haftadir`() {
        val h = LigFiksturuHesaplayici.haftalaraBol(
            listOf(
                mac(1, "1", "2026-11-01", ev = "70", dep = "60"),
                mac(2, "2", "2026-11-22", ev = "80", dep = "79"),
                mac(3, "3", "2026-11-29", "18:00"),
                mac(4, "4", "2026-12-06", "18:00"),
            ),
        )
        assertEquals(2, LigFiksturuHesaplayici.varsayilanHaftaIndeksi(h, LocalDate.parse("2026-11-24")))
        assertEquals(1, LigFiksturuHesaplayici.varsayilanHaftaIndeksi(h, LocalDate.parse("2026-11-22")))
        assertEquals(3, LigFiksturuHesaplayici.varsayilanHaftaIndeksi(h, LocalDate.parse("2027-03-01")))
        assertEquals(0, LigFiksturuHesaplayici.varsayilanHaftaIndeksi(emptyList(), LocalDate.parse("2026-11-24")))
    }

    @Test
    fun `skor saat ve bos durum metni`() {
        assertEquals("78 - 65", LigFiksturuHesaplayici.skorVeyaSaat(mac(1, "1", "2026-11-01", ev = "78", dep = "65")))
        assertEquals("18:30", LigFiksturuHesaplayici.skorVeyaSaat(mac(2, "1", "2026-12-01", "18:30")))
        assertEquals("—", LigFiksturuHesaplayici.skorVeyaSaat(mac(3, "1", "5. Hafta")))
        assertNull(LigFiksturuHesaplayici.haftaNumarasi("Final"))
        assertEquals("Final", LigFiksturuHesaplayici.haftaEtiketi("Final"))
    }

    @Test
    fun `lig aramasi turkce katlamali ve favoriler once gelir`() {
        val ligler = listOf(
            TbfFaaliyet(faaliyetId = 1.0, faaliyetAdi = "Türkiye Kadınlar Basketbol Ligi", cinsiyet = "Kadın"),
            TbfFaaliyet(faaliyetId = 2.0, faaliyetAdi = "Basketbol Süper Ligi", cinsiyet = "Erkek"),
            TbfFaaliyet(faaliyetId = 3.0, faaliyetAdi = "U16 Erkekler Türkiye Şampiyonası", yasGrubu = "U16", il = "Ankara"),
            TbfFaaliyet(faaliyetId = 3.0, faaliyetAdi = "U16 Erkekler Türkiye Şampiyonası"),
            TbfFaaliyet(faaliyetId = 4.0, faaliyetAdi = ""),
        )
        assertEquals(listOf(1L), LigFiksturuHesaplayici.ligleriSuz(ligler, "kadinlar").map { it.kimlik })
        assertEquals(listOf(3L), LigFiksturuHesaplayici.ligleriSuz(ligler, "u16 ankara").map { it.kimlik })
        assertEquals(listOf(2L, 1L, 3L), LigFiksturuHesaplayici.ligleriSuz(ligler, "", favoriIdler = setOf(2L)).map { it.kimlik })
        assertEquals("U16 · Ankara", LigFiksturuHesaplayici.ligAltBasligi(ligler[2]))
    }
}
