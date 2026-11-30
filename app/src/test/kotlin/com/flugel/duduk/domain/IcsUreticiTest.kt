package com.flugel.duduk.domain

import com.flugel.duduk.data.model.ArsivMaci
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class IcsUreticiTest {

    private val sabitZaman: Instant = Instant.parse("2026-11-24T10:00:00Z")

    private fun ornekMac(
        anahtar: String = "ANK-1|2026-11-24|19:30",
        matchNumber: String = "ANK-1",
        tarih: String = "2026-11-24",
        saat: String = "19:30",
        salon: String = "MEB SPOR SALONU",
        lig: String = "U 16 ERKEK A",
        grup: String? = "A",
        ev: String = "ÇANKAYA ÜNİVERSİTESİ SK",
        dep: String = "ANKARA DSİ SK",
        hakemler: List<String> = listOf("AHMET GÖKALP GÖKSU", "HAKEM 001"),
        masa: List<String> = emptyList(),
    ): ArsivMaci = ArsivMaci(
        anahtar = anahtar,
        matchNumber = matchNumber,
        matchType = "BÖLGE",
        date = tarih,
        time = saat,
        hall = salon,
        league = lig,
        grup = grup,
        teamA = ev,
        teamB = dep,
        hakemler = hakemler,
        masa = masa,
    )

    private fun satirAc(ics: String): String =
        ics.replace("${IcsUretici.CRLF} ", "")

    @Test
    fun `CRLF ve VTIMEZONE Europe Istanbul +03 sabit olarak uretilir`() {
        val mac = ornekMac()
        val ics = IcsUretici.uret(listOf(mac), "AHMET GÖKALP GÖKSU", sabitZaman)

        // Tüm satır sonları CRLF olmalı, çıplak LF veya CR olmamalı
        assertTrue(ics.endsWith(IcsUretici.CRLF))
        val crlfTemiz = ics.replace(IcsUretici.CRLF, "")
        assertFalse(crlfTemiz.contains('\n'))
        assertFalse(crlfTemiz.contains('\r'))

        val acik = satirAc(ics)
        assertTrue(acik.contains("BEGIN:VCALENDAR"))
        assertTrue(acik.contains("VERSION:2.0"))
        assertTrue(acik.contains("BEGIN:VTIMEZONE"))
        assertTrue(acik.contains("TZID:Europe/Istanbul"))
        assertTrue(acik.contains("TZOFFSETFROM:+0300"))
        assertTrue(acik.contains("TZOFFSETTO:+0300"))
        assertTrue(acik.contains("TZNAME:+03"))
        assertTrue(acik.contains("END:VTIMEZONE"))
        assertTrue(acik.contains("DTSTART;TZID=Europe/Istanbul:20261124T193000"))
        assertTrue(acik.contains("DTEND;TZID=Europe/Istanbul:20261124T213000"))
        assertTrue(acik.contains("SUMMARY:ÇANKAYA ÜNİVERSİTESİ SK - ANKARA DSİ SK"))
        assertTrue(acik.contains("LOCATION:MEB SPOR SALONU"))
        assertTrue(acik.contains("Rol: 1. Hakem"))
        assertTrue(acik.contains("Lig: U 16 ERKEK A · Grup A"))
        assertTrue(acik.contains("END:VCALENDAR"))
    }

    @Test
    fun `virgul noktali virgul ters egik cizgi ve satir sonu RFC 5545 kacisi uygulanir`() {
        val mac = ornekMac(
            ev = "A, B; Takım\\1",
            dep = "C\\D, Spor",
            salon = "Salon 1; Kat 2, Ankara\\TR",
            lig = "Özel; Lig, A\\B",
            grup = null,
        )
        val ics = IcsUretici.uret(listOf(mac), "AHMET GÖKALP GÖKSU", sabitZaman)
        val acik = satirAc(ics)

        assertTrue(acik.contains("SUMMARY:A\\, B\\; Takım\\\\1 - C\\\\D\\, Spor"))
        assertTrue(acik.contains("LOCATION:Salon 1\\; Kat 2\\, Ankara\\\\TR"))
        assertTrue(acik.contains("DESCRIPTION:Lig: Özel\\; Lig\\, A\\\\B\\nRol: 1. Hakem"))
        assertEquals("a\\\\b\\;c\\,d\\ne", IcsUretici.metinKacis("a\\b;c,d\ne"))
    }

    @Test
    fun `satir katlama 75 UTF-8 oktet sinirini asmaz ve cok baytli Turkce karakterleri bolmez`() {
        val uzunTakim = "ÇANKAYA ŞEHİT ÖĞRETMEN İBRAHİM GÜMÜŞÇÜOĞLU ÜNİVERSİTESİ GENÇLİK VE SPOR KULÜBÜ"
        val uzunSalon = "TÜRKİYE BASKETBOL FEDERASYONU ANKARA BÖLGESİ ÇOK AMAÇLI BÜYÜK SPOR SALONU"
        val mac = ornekMac(
            ev = uzunTakim,
            dep = "ÖZEL ŞEHİR KOLEJİ SPOR KULÜBÜ DERNEĞİ",
            salon = uzunSalon,
        )

        val ics = IcsUretici.uret(listOf(mac), "AHMET GÖKALP GÖKSU", sabitZaman)
        val fizikselSatirlar = ics.split(IcsUretici.CRLF).dropLast(1)

        assertTrue(fizikselSatirlar.isNotEmpty())
        for (satir in fizikselSatirlar) {
            val oktet = satir.toByteArray(Charsets.UTF_8).size
            assertTrue("Satır 75 okteti aşıyor ($oktet): $satir", oktet <= 75)
        }

        // Katlama sonrası devam satırı boşluk ile başlamalı ve açıldığında tam metni korumalı
        assertTrue(ics.contains("${IcsUretici.CRLF} "))
        val acik = satirAc(ics)
        assertTrue(acik.contains("SUMMARY:$uzunTakim - ÖZEL ŞEHİR KOLEJİ SPOR KULÜBÜ DERNEĞİ"))
        assertTrue(acik.contains("LOCATION:$uzunSalon"))
    }

    @Test
    fun `saati olmayan mac tum gun etkinligi olarak uretilir ve gece gecen mac +2 saat dogru hesaplanir`() {
        val saatsiz = ornekMac(
            anahtar = "TUMGUN|2026-11-24|",
            tarih = "2026-11-24",
            saat = "",
        )
        val geceMaci = ornekMac(
            anahtar = "GECE|2026-11-24|23:00",
            tarih = "2026-11-24",
            saat = "23:00",
        )

        val ics = satirAc(IcsUretici.uret(listOf(saatsiz, geceMaci), "", sabitZaman))

        assertTrue(ics.contains("DTSTART;VALUE=DATE:20261124"))
        assertTrue(ics.contains("DTEND;VALUE=DATE:20261125"))
        assertTrue(ics.contains("DTSTART;TZID=Europe/Istanbul:20261124T230000"))
        assertTrue(ics.contains("DTEND;TZID=Europe/Istanbul:20261125T010000"))
    }

    @Test
    fun `UID her mac icin macAnahtari@duduk biciminde benzersizdir ve tekrarlar tekillestirilir`() {
        val m1 = ornekMac(anahtar = "ANK-10|2026-11-24|18:00", matchNumber = "ANK-10", saat = "18:00")
        val m1Tekrar = ornekMac(anahtar = "ANK-10|2026-11-24|18:00", matchNumber = "ANK-10", saat = "18:00")
        val m2 = ornekMac(anahtar = "ANK-11|2026-11-25|19:30", matchNumber = "ANK-11", tarih = "2026-11-25", saat = "19:30")

        val ics = satirAc(IcsUretici.uret(listOf(m1, m1Tekrar, m2), "AHMET GÖKALP GÖKSU", sabitZaman))
        val uidSatirlari = ics.split(IcsUretici.CRLF).filter { it.startsWith("UID:") }

        assertEquals(2, uidSatirlari.size)
        assertEquals(2, uidSatirlari.toSet().size)
        assertEquals(
            listOf(
                "UID:ANK-10|2026-11-24|18:00@duduk",
                "UID:ANK-11|2026-11-25|19:30@duduk",
            ),
            uidSatirlari,
        )
    }
}
