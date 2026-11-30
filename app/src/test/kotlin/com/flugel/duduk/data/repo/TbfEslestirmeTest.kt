package com.flugel.duduk.data.repo

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.model.LigDurumu
import com.flugel.duduk.data.model.TbfMac
import com.flugel.duduk.data.net.AssignrAyristirici
import com.flugel.duduk.data.net.DudukJson
import com.flugel.duduk.data.net.TbfAyristirici
import com.flugel.duduk.data.store.ArsivDeposu
import com.flugel.duduk.data.store.Birlestirici
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate

class TbfEslestirmeTest {
    @get:Rule
    val klasor = TemporaryFolder()

    @Serializable
    private data class ReferansEslesme(
        val matchNumber: String,
        val date: String,
        val time: String,
        val hall: String,
        val league: String,
        val groupName: String,
        val teamA: String,
        val teamB: String,
        val tbfMatchId: Double,
        val tbfMatchCode: String,
        val tbfActivityId: Long,
        val tbfWeek: String,
        val tbfDate: String,
        val tbfHall: String,
        val tbfHome: String,
        val tbfAway: String,
        val score: String,
        val statusId: Double,
        val teamSim: Double,
        val slotEqual: Boolean,
        val tbfGroup: String? = null,
    )

    private val katalog by lazy {
        GomuluKatalog.hamMetinlerden(
            seasonTeamsJson = Ornekler.oku("ankarabasket/payload-season-teams.json"),
            clubsJson = Ornekler.oku("ankarabasket/payload-clubs.json"),
            venuesJson = Ornekler.oku("assignr/venues.json"),
            tbfCatalogJson = Ornekler.oku("tbf/filters-results-ankara-2026-2027.json"),
        )
    }

    @Test
    fun `yazim farklari normalizasyonla eslesir`() {
        assertTrue(Normalizasyon.takimBenzerligi("ANKARA MAGIC HANDS SK", "ANKARA MAGIC HANDS") >= 0.99)
        assertTrue(Normalizasyon.takimBenzerligi("GENÇ MAGIC HANDS SK (A)", "GENÇ MAGİC HANDS (A)") >= 0.99)
        assertTrue(Normalizasyon.takimBenzerligi("OGM ORMAN SK (B)", "OGM ORMANSPOR (B)") >= 0.99)
        assertTrue(Normalizasyon.takimBenzerligi("GB ACADEMY SK (B)", "GLOBAL BASKETBALL ACADEMY SPOR (B)") >= 0.99)
        assertEquals(0.0, Normalizasyon.takimBenzerligi("ANKARA DSİ (A)", "ANKARA DSİ (B)"), 0.001)
        assertEquals(
            Normalizasyon.salonAnahtari("MEB SPOR SALONU"),
            Normalizasyon.salonAnahtari("MEB Beşevler Spor Salonu"),
        )
        assertEquals(
            Normalizasyon.salonAnahtari("ANKARA SPOR SALONU KÜÇÜK"),
            Normalizasyon.salonAnahtari("Ankara Spor Salonu (Küçük)"),
        )
    }

    @Test
    fun `mac-eslesme-testi json ile isabet orani ve sifir yanlis eslesme dogrulanir`() {
        val referanslar = DudukJson.decodeFromString(
            ListSerializer(ReferansEslesme.serializer()),
            Ornekler.oku("mac-eslesme-testi.json"),
        )
        assertEquals(188, referanslar.size)

        // docs/samples/tbf altında tam maç listesi olan faaliyetler: 22328 (U14 E) ve 22332 (U18 E).
        // Diğer faaliyetlerin TBF maç kayıtlarını referans dosyasından sentetik TbfMac olarak da kurup
        // tüm 192 BÖLGE maçında (≤ 9 Kasım) algoritmanın Python referansıyla birebir aynı sonucu verdiğini doğruluyoruz.
        val u14Maclar = TbfAyristirici.maclar(Ornekler.oku("tbf/matches-22328-all.json"))
        val u18Maclar = TbfAyristirici.maclar(Ornekler.oku("tbf/matches-22332-all.json"))

        val referansTbfMaclar: Map<Long, List<TbfMac>> = referanslar.groupBy { it.tbfActivityId }.mapValues { (fid, liste) ->
            when (fid) {
                22328L -> u14Maclar
                22332L -> u18Maclar
                else -> liste.map { r ->
                    val skorParca = r.score.split('-')
                    TbfMac(
                        matchId = r.tbfMatchId,
                        activityId = r.tbfActivityId.toDouble(),
                        matchDate = r.tbfDate,
                        matchDateOnly = r.tbfDate.take(10),
                        matchTime = r.tbfDate.substringAfter('T', "").take(5),
                        week = r.tbfWeek,
                        homeTeam = com.flugel.duduk.data.model.TbfTakim(name = r.tbfHome, score = skorParca.getOrElse(0) { "" }, isHome = true),
                        awayTeam = com.flugel.duduk.data.model.TbfTakim(name = r.tbfAway, score = skorParca.getOrElse(1) { "" }, isHome = false),
                        matchStatusId = r.statusId,
                        salonAdi = r.tbfHall,
                        matchCode = r.tbfMatchCode,
                    )
                }.distinctBy { it.kimlik }
            }
        }

        val cozucu = LigCozucu(katalog.faaliyetler)
        val atamalar = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val oynanmisBolge = atamalar.filter { it.matchType == "BÖLGE" && it.date <= "2026-11-09" }
        assertEquals(192, oynanmisBolge.size)

        val refDizin = referanslar.associateBy { "${it.matchNumber}|${it.date}|${it.time}" }
        var eslesen = 0
        var yanlisEslesme = 0

        for (a in oynanmisBolge) {
            val faaliyet = cozucu.faaliyet(a.matchType, a.league)
            assertNotNull("Faaliyet çözülmeli: ${a.league}", faaliyet)
            val adaylar = referansTbfMaclar[faaliyet!!.kimlik].orEmpty()
            val sonuc = TbfEslestirici.eslestir(
                tarih = LocalDate.parse(a.date),
                saat = a.time,
                salon = a.hall,
                evSahibi = a.teamA,
                deplasman = a.teamB,
                adaylar = adaylar,
            )
            val beklenen = refDizin["${a.matchNumber}|${a.date}|${a.time}"]
            if (sonuc != null) {
                eslesen++
                if (beklenen == null || sonuc.mac.kimlik != beklenen.tbfMatchId.toLong()) {
                    yanlisEslesme++
                }
            }
        }

        assertEquals("Yanlış eşleşme 0 olmalı", 0, yanlisEslesme)
        assertEquals("192 maçın 188'i eşleşmeli (%97,9)", 188, eslesen)
        val oran = eslesen.toDouble() / oynanmisBolge.size
        assertTrue("İsabet oranı >= %97,9 olmalı: $oran", oran >= 0.979)
    }

    @Test
    fun `dinamik lig kaydedici eslesen ve taninmayan ligleri ayirir ve salon bulucu calisir`() {
        val atamalar = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val b = Birlestirici("AHMET GÖKALP GÖKSU").assignr(com.flugel.duduk.data.model.Arsiv(), atamalar, null).arsiv
        val cozucu = LigCozucu(katalog.faaliyetler)
        val ligler = DinamikLigKaydedici.guncelle(emptyMap(), b.maclar.values, cozucu, katalog, "2026-11-11T10:00:00Z")

        assertTrue(ligler.values.any { it.league == "U 14 ERKEK B" && it.durum == LigDurumu.ESLESTI && it.tbfFaaliyetId == 22328L })
        // OKUL, AGL, ABL, AA tanınmayan listesinde görünmeli
        assertTrue(ligler.values.any { it.matchType == "AGL" && it.durum == LigDurumu.TANINMAYAN })
        assertTrue(ligler.values.any { it.matchType == "OKUL" && it.durum == LigDurumu.TANINMAYAN })

        val sb = SalonBulucu(katalog.salonlar)
        val ass = sb.bul("ANKARA SPOR SALONU KÜÇÜK")
        assertNotNull(ass)
        assertEquals("ANKARA SPOR SALONU", ass!!.name)

        // Puan grubunda takım sırası ve averajı
        val u14Puan = TbfAyristirici.puanDurumu(Ornekler.oku("tbf/standings-22328.json"))
        val fGrubu = LigCozucu.puanGrubu(u14Puan, "U 14 ERKEK B", "F")
        assertNotNull(fGrubu)
        val takim = LigCozucu.takimSatiri(fGrubu, "ÇAYYOLU AKADEMİ SK (A)")
        assertNotNull(takim)
        assertEquals(1, takim!!.sira)
    }
}
