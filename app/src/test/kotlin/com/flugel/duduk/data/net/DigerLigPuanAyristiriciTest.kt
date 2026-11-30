package com.flugel.duduk.data.net

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.DigerLigPuanGrubu
import com.flugel.duduk.data.model.DigerLigPuanSatiri
import com.flugel.duduk.data.model.DigerLigYardimcisi
import com.flugel.duduk.data.model.LigDurumu
import com.flugel.duduk.data.model.LigKaydi
import com.flugel.duduk.data.repo.DinamikLigKaydedici
import com.flugel.duduk.data.repo.GomuluKatalog
import com.flugel.duduk.data.repo.LigCozucu
import com.flugel.duduk.data.store.Birlestirici
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TBF dışı ligler veri modeli ve örnek veri kapsamı doğrulaması.
 * Not: docs/samples altında TBF dışı puan durumu HTML örneği bulunmadığı için
 * ayrıştırıcı sınıfı oluşturulmamıştır; bu test mevcut örneklerin kapsamını ve
 * UI/model yardımcılarını doğrular.
 */
class DigerLigPuanAyristiriciTest {

    @Test
    fun `DigerLigPuanSatiri varsayilan averaji atilan eksi yenen olarak hesaplar`() {
        val satir = DigerLigPuanSatiri(
            sira = 1,
            takimAdi = "ÖRNEK TAKIM",
            oynanan = 4,
            galibiyet = 3,
            maglubiyet = 1,
            atilan = 240,
            yenen = 195,
            puan = 7,
        )
        assertEquals(45, satir.averaj)
    }

    @Test
    fun `tbfDisiLigleriSuz yalniz TBF disi ligleri tekrarsiz ve sirali dondurur`() {
        val giris = listOf(
            LigKaydi("BÖLGE", "U 14 ERKEK B", "F", tbfFaaliyetId = 22328L, durum = LigDurumu.ESLESTI),
            LigKaydi("OKUL", "GENÇ ERKEKLER A", null, durum = LigDurumu.TANINMAYAN),
            LigKaydi("OKUL", "GENÇ ERKEKLER A", null, durum = LigDurumu.TANINMAYAN),
            LigKaydi("AGL", "U11 PREMİUM", null, durum = LigDurumu.TANINMAYAN),
            LigKaydi("BÖLGE", "U 21 ERKEK", "A", tbfFaaliyetId = null, durum = LigDurumu.KATALOGDA),
        )

        val sonuc = DigerLigYardimcisi.tbfDisiLigleriSuz(giris)
        assertEquals(3, sonuc.size)
        assertEquals(listOf("AGL", "BÖLGE", "OKUL"), sonuc.map { it.matchType })
        assertTrue(sonuc.none { it.durum == LigDurumu.ESLESTI })
    }

    @Test
    fun `ligGruplariniSuz ve kaynakGosterimMetni dogru calisir`() {
        val gruplar = listOf(
            DigerLigPuanGrubu("Lig A", "Grup 1", "Kaynak A", "https://a.example"),
            DigerLigPuanGrubu("Lig B", null, "Kaynak B", "https://b.example"),
        )
        assertEquals(2, DigerLigYardimcisi.ligGruplariniSuz(gruplar, null).size)
        assertEquals(1, DigerLigYardimcisi.ligGruplariniSuz(gruplar, "lig a").size)
        assertEquals(
            "Kaynak: Kaynak A · https://a.example",
            DigerLigYardimcisi.kaynakGosterimMetni("Kaynak A", "https://a.example"),
        )
        assertEquals(
            "Kaynak: Kaynak B",
            DigerLigYardimcisi.kaynakGosterimMetni("Kaynak B", "  "),
        )
    }

    @Test
    fun `assignr ornegindeki OKUL AGL ABL AA ligleri TBF disi olarak ayrilir ve ankarabasket puan HTML yalniz TBF verisidir`() {
        val katalog = GomuluKatalog.hamMetinlerden(
            seasonTeamsJson = Ornekler.oku("ankarabasket/payload-season-teams.json"),
            clubsJson = Ornekler.oku("ankarabasket/payload-clubs.json"),
            venuesJson = Ornekler.oku("assignr/venues.json"),
            tbfCatalogJson = Ornekler.oku("tbf/filters-results-ankara-2026-2027.json"),
        )
        val atamalar = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val arsiv = Birlestirici("TEST").assignr(Arsiv(), atamalar, null).arsiv
        val ligler = DinamikLigKaydedici.guncelle(
            mevcut = emptyMap(),
            maclar = arsiv.maclar.values,
            cozucu = LigCozucu(katalog.faaliyetler),
            katalog = katalog,
            zaman = "2026-11-11T10:00:00Z",
        )

        val tbfDisi = DigerLigYardimcisi.tbfDisiLigleriSuz(ligler.values)
        val turler = tbfDisi.map { it.matchType }.toSet()
        assertTrue(turler.containsAll(setOf("AGL", "OKUL", "ABL", "AA")))
        assertFalse(turler.contains("BÖLGE"))

        // Mevcut ankarabasket puan durumu HTML örneği TBF faaliyet 22328'in aynasıdır (TBF dışı değil).
        val abPuanHtml = Ornekler.oku("ankarabasket/puan-durumlari-lig22328-sevB.html")
        assertTrue(abPuanHtml.contains("Türkiye Basketbol Federasyonu"))
        assertTrue(abPuanHtml.contains("TBF verisi"))
    }
}
