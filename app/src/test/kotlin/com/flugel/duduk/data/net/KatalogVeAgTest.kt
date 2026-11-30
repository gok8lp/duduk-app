package com.flugel.duduk.data.net

import com.flugel.duduk.Ornekler
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KatalogVeAgTest {
    @Test
    fun `gomulu katalog okunur`() {
        val takimlar = KatalogAyristirici.sezonTakimlari(Ornekler.oku("ankarabasket/payload-season-teams.json"))
        assertEquals(455, takimlar.size)
        assertTrue(takimlar.any { it.league == "U 14 ERKEK B" && it.group == "F" })
        val kulupler = KatalogAyristirici.kulupler(Ornekler.oku("ankarabasket/payload-clubs.json"))
        assertEquals(127, kulupler.size)
    }

    @Test
    fun `hiz siniri ayni hosta ardisik istekleri bekletir`() {
        var simdi = 0L
        val beklemeler = mutableListOf<Long>()
        val sinir = HostHizSiniri(700, saat = { simdi }, uyu = { beklemeler += it; simdi += it })
        MockWebServer().use { s ->
            repeat(3) { s.enqueue(MockResponse.Builder().body("[]").build()) }
            s.start()
            val istemci = Http.istemci(hizSiniri = sinir)
            repeat(3) { Http.getir(istemci, s.url("/x").toString()); simdi += 100 }
        }
        assertEquals(listOf(600L, 600L), beklemeler)
    }

    @Test
    fun `zincir once sunucuyu dener, olmazsa sonrakine duser`() {
        MockWebServer().use { bozuk ->
            MockWebServer().use { saglam ->
                bozuk.enqueue(MockResponse.Builder().code(503).build())
                saglam.enqueue(MockResponse.Builder().body(Ornekler.oku("assignr/venues.json")).build())
                bozuk.start(); saglam.start()
                val istemci = Http.istemci(hizSiniri = HostHizSiniri(0))
                val zincir = ZincirKaynak(
                    listOf(
                        SunucuKaynagi("Cloudflare", bozuk.url("/").toString(), "anahtar", istemci),
                        SunucuKaynagi("Tailscale", saglam.url("/").toString(), "anahtar", istemci),
                    ),
                )
                assertEquals(13, zincir.salonlar().size)
                assertEquals("Tailscale", zincir.sonKullanilan)
                val istek = saglam.takeRequest()
                assertEquals("/v1/assignr/venues", istek.url.encodedPath)
                assertEquals("Bearer anahtar", istek.headers["Authorization"])
            }
        }
    }

    @Test
    fun `adres girilmemisse zincirde yalniz dogrudan kaynak olur`() {
        val z = ZincirKaynak.kur(null, "", null, Http.istemci())
        assertEquals("Doğrudan kaynaklar", z.ad)
        val z2 = ZincirKaynak.kur("https://a.example", "http://b.example:8080", "k", Http.istemci())
        assertEquals("Cloudflare → Tailscale → Doğrudan kaynaklar", z2.ad)
    }
}
