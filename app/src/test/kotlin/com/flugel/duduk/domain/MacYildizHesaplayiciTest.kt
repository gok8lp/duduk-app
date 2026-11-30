package com.flugel.duduk.domain

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.data.model.TbfPuanGrubu
import com.flugel.duduk.data.model.TbfPuanSatiri
import com.flugel.duduk.data.net.AssignrAyristirici
import com.flugel.duduk.data.net.TbfAyristirici
import com.flugel.duduk.data.store.Birlestirici
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MacYildizHesaplayiciTest {

    private fun ornekPuanGrubu(
        grupAdi: String,
        takimlar: List<Triple<String, Int, Int>>, // (takimAdi, galibiyet, maglubiyet)
        atilanBaz: Int = 72,
        yenilenBaz: Int = 66,
    ): TbfPuanGrubu = TbfPuanGrubu(
        grup = grupAdi,
        standings = takimlar.mapIndexed { idx, (ad, g, m) ->
            val o = g + m
            val a = o * (atilanBaz - idx * 2)
            val y = o * (yenilenBaz + idx * 2)
            TbfPuanSatiri(
                takimIslemId = (idx + 1).toDouble(),
                takimAdi = ad,
                grup = grupAdi,
                sira = idx + 1,
                o = o,
                g = g,
                m = m,
                a = a,
                y = y,
                puan = g * 2 + m,
            )
        },
    )

    @Test
    fun `1 - ust lig zirve ve final maclari 4 veya 5 yildiz alir`() {
        val puanGrubu = ornekPuanGrubu(
            grupAdi = "ANKARA BÜYÜK ERKEKLER A LİGİ",
            takimlar = listOf(
                Triple("ANKARA DSİ", 8, 1),
                Triple("TÜRK TELEKOM", 7, 2),
                Triple("TED ANKARA KOLEJLİLER", 7, 2),
                Triple("OGM ORMANSPOR", 6, 3),
                Triple("ÇANKAYA ÜNİVERSİTESİ", 5, 4),
                Triple("BAŞKENT TESLA", 4, 5),
                Triple("ODTÜ", 3, 6),
                Triple("HACETTEPE", 2, 7),
            ),
        )
        val zirveMaci = ArsivMaci(
            anahtar = "ANK-ABEL-A-2026-098|2026-11-22|20:00",
            matchNumber = "ANK-ABEL-A-2026-098",
            matchType = "BÖLGE",
            date = "2026-11-22",
            time = "20:00",
            league = "BÜYÜK ERKEK A",
            grup = "A",
            teamA = "ANKARA DSİ",
            teamB = "TÜRK TELEKOM",
        )
        val finalMaci = zirveMaci.copy(
            anahtar = "ANK-ABEL-A-2026-099|2026-11-23|20:00",
            matchNumber = "ANK-ABEL-A-2026-099",
            week = "Play-Off Final",
            teamB = "OGM ORMANSPOR",
        )
        val bslMaci = ArsivMaci(
            anahtar = "DEP-BSL-1|2026-11-22|15:30",
            matchNumber = "DEP-BSL-1",
            matchType = "BSL",
            date = "2026-11-22",
            league = "BSL",
            teamA = "TÜRK TELEKOM",
            teamB = "FENERBAHÇE BEKO",
        )

        val zirveSonuc = MacYildizHesaplayici.hesapla(zirveMaci, listOf(puanGrubu), emptyList())
        val finalSonuc = MacYildizHesaplayici.hesapla(finalMaci, listOf(puanGrubu), emptyList())
        val bslSonuc = MacYildizHesaplayici.hesapla(bslMaci, emptyList(), emptyList())

        assertTrue("Üst lig zirve >= 4 yıldız olmalı: ${zirveSonuc.yildiz}", zirveSonuc.yildiz >= 4)
        assertTrue("Üst lig final >= 4 yıldız olmalı: ${finalSonuc.yildiz}", finalSonuc.yildiz >= 4)
        assertTrue("BSL >= 4 yıldız olmalı: ${bslSonuc.yildiz}", bslSonuc.yildiz >= 4)
        assertTrue(zirveSonuc.puanDurumuKullanildi)
        assertTrue(finalSonuc.gerekceler.any { it.contains("Play-Off") || it.contains("Final") })
    }

    @Test
    fun `2 - C kumesi tipik maclar 2 yildiz veya altinda kalir`() {
        val u18C = ArsivMaci(
            anahtar = "ANK-U18E-C-01|2026-11-22|12:00",
            matchNumber = "ANK-U18E-C-01",
            matchType = "BÖLGE",
            date = "2026-11-22",
            league = "U 18 ERKEK C",
            grup = "A",
            teamA = "ANKARA GÜNEŞ",
            teamB = "DİBA",
        )
        val u16C = u18C.copy(
            anahtar = "ANK-U16E-C-01|2026-11-22|14:00",
            league = "U 16 ERKEK C",
            teamA = "ATAK BASKETBOL",
            teamB = "ANADOLU BİRLİK",
        )
        val u14C = u18C.copy(
            anahtar = "ANK-U14E-C-01|2026-11-22|16:00",
            league = "U 14 ERKEK C",
            teamA = "GAZİ BASKETBOL",
            teamB = "METEOROLOJİ",
        )
        // Gerçek 1. hafta U18 C grubu puan tablosu (#1 vs #3 ama sadece 1 maç oynanmış → düşük olgunluk)
        val u18Puan = TbfAyristirici.puanDurumu(Ornekler.oku("tbf/standings-22332.json"))

        val sU18CPuansiz = MacYildizHesaplayici.hesapla(u18C, emptyList(), emptyList())
        val sU18CHafta1 = MacYildizHesaplayici.hesapla(u18C, u18Puan, emptyList())
        val sU16C = MacYildizHesaplayici.hesapla(u16C, emptyList(), emptyList())
        val sU14C = MacYildizHesaplayici.hesapla(u14C, emptyList(), emptyList())

        assertTrue("Puansız U18 C ≤ 2★ olmalı (${sU18CPuansiz.yildiz})", sU18CPuansiz.yildiz <= 2)
        assertTrue("1. hafta U18 C ≤ 2★ olmalı (${sU18CHafta1.yildiz})", sU18CHafta1.yildiz <= 2)
        assertTrue("U16 C ≤ 2★ olmalı (${sU16C.yildiz})", sU16C.yildiz <= 2)
        assertTrue("U14 C ≤ 2★ olmalı (${sU14C.yildiz})", sU14C.yildiz <= 2)
    }

    @Test
    fun `3 - C kumesi yalniz cok guclu sinyalle yukselebilir`() {
        val cGrubu = ornekPuanGrubu(
            grupAdi = "U 18 ERKEK C LİGİ A GRUBU",
            takimlar = listOf(
                Triple("TAKIM 1", 6, 0),
                Triple("TAKIM 2", 5, 1),
                Triple("TAKIM 3", 4, 2),
                Triple("TAKIM 4", 3, 3),
                Triple("TAKIM 5", 1, 5),
                Triple("TAKIM 6", 0, 6),
            ),
        )
        val oncekiYakin = ArsivMaci(
            anahtar = "U18C-ONCEKI|2026-10-15|18:00",
            matchNumber = "U18C-ONCEKI",
            matchType = "BÖLGE",
            date = "2026-10-15",
            league = "U 18 ERKEK C",
            grup = "A",
            teamA = "TAKIM 1",
            teamB = "TAKIM 2",
            skor = Skor(ev = 64, deplasman = 62, hukmen = false, kaynak = "tbf"),
        )
        val cZirveFinal = ArsivMaci(
            anahtar = "U18C-FINAL|2026-11-22|19:00",
            matchNumber = "U18C-FINAL",
            matchType = "BÖLGE",
            date = "2026-11-22",
            league = "U 18 ERKEK C",
            grup = "A",
            week = "Play-Off Final",
            teamA = "TAKIM 1",
            teamB = "TAKIM 2",
        )
        val cSiradan = cZirveFinal.copy(
            anahtar = "U18C-SIRADAN|2026-11-22|17:00",
            week = "7. Hafta",
            teamA = "TAKIM 1",
            teamB = "TAKIM 6",
        )

        val gucluSonuc = MacYildizHesaplayici.hesapla(cZirveFinal, listOf(cGrubu), listOf(oncekiYakin))
        val siradanSonuc = MacYildizHesaplayici.hesapla(cSiradan, listOf(cGrubu), emptyList())

        assertTrue("Çok güçlü sinyalli C kümesi finali >= 3★ olmalı (${gucluSonuc.yildiz})", gucluSonuc.yildiz >= 3)
        assertTrue("C kümesi 5★ alamamalı (${gucluSonuc.yildiz})", gucluSonuc.yildiz <= 4)
        assertTrue("Sıradan C kümesi ≤ 2★ olmalı (${siradanSonuc.yildiz})", siradanSonuc.yildiz <= 2)
    }

    @Test
    fun `4 - lig kume yas ve cinsiyet agirlik siralamasi dogru calisir`() {
        fun puan(matchType: String, league: String): Double =
            MacYildizHesaplayici.hesapla(
                ArsivMaci(
                    anahtar = "$matchType|$league",
                    matchNumber = "X",
                    matchType = matchType,
                    date = "2026-11-22",
                    league = league,
                    teamA = "TAKIM X",
                    teamB = "TAKIM Y",
                ),
            ).puan

        val bsl = puan("BSL", "BSL")
        val buyukErkekA = puan("BÖLGE", "BÜYÜK ERKEK A")
        val buyukKadin = puan("BÖLGE", "BÜYÜK KADIN")
        val u18A = puan("BÖLGE", "U 18 ERKEK A")
        val u18B = puan("BÖLGE", "U 18 ERKEK B")
        val u18C = puan("BÖLGE", "U 18 ERKEK C")
        val u16A = puan("BÖLGE", "U 16 ERKEK A")
        val u14A = puan("BÖLGE", "U 14 ERKEK A")
        val u14KizA = puan("BÖLGE", "U 14 KIZ A")
        val u12Agl = puan("AGL", "U12 ELİT")

        assertTrue("BSL > Büyük A", bsl > buyukErkekA)
        assertTrue("Büyük Erkek A >= Büyük Kadın", buyukErkekA >= buyukKadin)
        assertTrue("Büyük A > U18 A", buyukErkekA > u18A)
        assertTrue("U18 A > U18 B > U18 C", u18A > u18B && u18B > u18C)
        assertTrue("U18 A > U16 A > U14 A > U12", u18A > u16A && u16A > u14A && u14A > u12Agl)
        assertTrue("U14 Erkek A > U14 Kız A", u14A > u14KizA)
    }

    @Test
    fun `5 - cekisme sinyalleri sira averaj H2H ve playoff hatti puani artirir`() {
        val u14Gruplar = TbfAyristirici.puanDurumu(Ornekler.oku("tbf/standings-22328.json"))

        // U14 Erkek A Grubu: #1 ERYAMAN BASKETBOL (6G/1M) vs #2 TED ANKARA KOLEJLİLER (A) (6G/0M)
        val zirve = ArsivMaci(
            anahtar = "U14A-ZIRVE|2026-11-15|16:00",
            matchNumber = "U14A-ZIRVE",
            matchType = "BÖLGE",
            date = "2026-11-15",
            league = "U 14 ERKEK A",
            grup = "A",
            teamA = "ERYAMAN BASKETBOL",
            teamB = "TED ANKARA KOLEJLİLER (A)",
        )
        // #1 ERYAMAN vs #9 ÇABA AKADEMİ (A) (0G/6M) — dengesiz maç
        val dengesiz = zirve.copy(
            anahtar = "U14A-DENGESIZ|2026-11-15|18:00",
            teamB = "ÇABA AKADEMİ (A)",
        )
        val oncekiYakin = ArsivMaci(
            anahtar = "U14A-H2H|2026-10-15|16:00",
            matchNumber = "U14A-H2H",
            matchType = "BÖLGE",
            date = "2026-10-15",
            league = "U 14 ERKEK A",
            grup = "A",
            teamA = "TED ANKARA KOLEJLİLER (A)",
            teamB = "ERYAMAN BASKETBOL",
            skor = Skor(ev = 68, deplasman = 65, hukmen = false, kaynak = "tbf"),
        )

        val zirveH2H = MacYildizHesaplayici.hesapla(zirve, u14Gruplar, listOf(oncekiYakin))
        val zirveTek = MacYildizHesaplayici.hesapla(zirve, u14Gruplar, emptyList())
        val dengesizSonuc = MacYildizHesaplayici.hesapla(dengesiz, u14Gruplar, emptyList())

        assertTrue(zirveH2H.sonKarsilasmaKullanildi)
        assertTrue("H2H yakın skor puanı artırmalı", zirveH2H.puan > zirveTek.puan)
        assertTrue("Zirve maçı dengesiz maçtan yüksek puan almalı", zirveTek.puan > dengesizSonuc.puan)
        assertTrue(zirveH2H.yildiz > dengesizSonuc.yildiz)
        assertTrue(zirveH2H.gerekceler.any { it.contains("3 sayı fark") })
    }

    @Test
    fun `6 - veri yoksa orta degere yakin puan ve dusuk guven uretilir`() {
        val belirsizMac = ArsivMaci(
            anahtar = "BELIRSIZ|2026-11-22|14:00",
            matchNumber = "BELIRSIZ",
            matchType = "",
            date = "2026-11-22",
            league = "",
            teamA = "TAKIM 1",
            teamB = "TAKIM 2",
        )
        val u16Mac = belirsizMac.copy(
            anahtar = "U16-BOS|2026-11-22|15:00",
            matchType = "BÖLGE",
            league = "U 16 ERKEK A",
        )

        val sBelirsiz = MacYildizHesaplayici.hesapla(belirsizMac, emptyList(), emptyList())
        val sU16 = MacYildizHesaplayici.hesapla(u16Mac, emptyList(), emptyList())

        assertTrue("Bilinmeyen lig güveni düşük olmalı: ${sBelirsiz.guven}", sBelirsiz.guven <= 0.15)
        assertTrue("Veri yoksa orta değere yakın olmalı: ${sBelirsiz.puan}", sBelirsiz.puan in 25.0..50.0)
        assertTrue("Yalnız lig bilindiğinde güven düşük kalmalı: ${sU16.guven}", sU16.guven <= 0.25)
        assertFalse(sU16.puanDurumuKullanildi)
        assertFalse(sU16.sonKarsilasmaKullanildi)
        assertTrue(sU16.gerekceler.any { it.contains("düşük güven") })
    }

    @Test
    fun `7 - gercek verilerle 5 yildiz orani en fazla yuzde 10 ve C kumesi dusuk kalir`() {
        val hakemAtamalari = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val masaAtamalari = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks-masa.json"))
        val u14Puan = TbfAyristirici.puanDurumu(Ornekler.oku("tbf/standings-22328.json"))
        val u18Puan = TbfAyristirici.puanDurumu(Ornekler.oku("tbf/standings-22332.json"))
        val tumGruplar = u14Puan + u18Puan
        val arsivMaclari = Birlestirici("AHMET GÖKALP GÖKSU")
            .assignr(Arsiv(), hakemAtamalari, masaAtamalari)
            .arsiv.maclar.values

        val sonuclar = MacYildizHesaplayici.hesaplaTumu(arsivMaclari, tumGruplar, arsivMaclari)
        assertEquals(arsivMaclari.size, sonuclar.size)

        val toplam = sonuclar.size
        val dagilim = (0..5).associateWith { y -> sonuclar.values.count { it.yildiz == y } }
        val besYildizOrani = dagilim.getValue(5).toDouble() / toplam.toDouble()

        println("GERCEK_VERI_DAGILIMI toplam=$toplam dagilim=$dagilim besYildizOrani=${"%.4f".format(besYildizOrani)}")

        assertTrue("5★ oranı ≤ %10 olmalı (gerçek=$besYildizOrani)", besYildizOrani <= 0.10)
        assertTrue("Tüm yıldızlar 0..5 olmalı", sonuclar.values.all { it.yildiz in 0..5 })
        assertTrue("Tüm gerekçeler boş olmamalı", sonuclar.values.all { it.gerekceler.isNotEmpty() })

        // Gerçek verideki tüm C kümesi maçları ≤ 2★ olmalı (örneklerde play-off/final yok)
        val cMaclari = arsivMaclari.filter {
            MacYildizHesaplayici.ligProfiliCoz(it.matchType, it.league).cKumesiMi
        }
        assertTrue("Örnek veride C kümesi maçı bulunmalı", cMaclari.isNotEmpty())
        val ucVeUstuCKumesi = cMaclari.filter { sonuclar.getValue(it.anahtar).yildiz >= 3 }
        assertTrue(
            "Örnek veride C kümesi maçları ≤ 2★ olmalı, ama yüksek çıkanlar: ${ucVeUstuCKumesi.map { it.league to sonuclar.getValue(it.anahtar).yildiz }}",
            ucVeUstuCKumesi.isEmpty(),
        )
    }

    @Test
    fun `8 - yildiz kirpma 0-5 sinirlari ve ust ceyrek ile on eleme istisnasi`() {
        assertTrue(MacYildizHesaplayici.ustCeyrekteMi(1, 3))
        assertFalse(MacYildizHesaplayici.ustCeyrekteMi(2, 3))
        assertTrue(MacYildizHesaplayici.ustYaridaMi(1, 3))
        assertFalse(MacYildizHesaplayici.ustYaridaMi(2, 3))

        assertTrue(MacYildizHesaplayici.ustCeyrekteMi(1, 4))
        assertFalse(MacYildizHesaplayici.ustCeyrekteMi(2, 4))
        assertTrue(MacYildizHesaplayici.ustYaridaMi(2, 4))
        assertFalse(MacYildizHesaplayici.ustYaridaMi(3, 4))

        assertTrue(MacYildizHesaplayici.ustCeyrekteMi(2, 10))
        assertFalse(MacYildizHesaplayici.ustCeyrekteMi(3, 10))

        val onElemeMaci = ArsivMaci(
            anahtar = "ON-ELEME|2026-11-22|09:00",
            matchNumber = "ON-ELEME",
            matchType = "BÖLGE",
            date = "2026-11-22",
            league = "U 11 ERKEK",
            week = "Ön Eleme",
            teamA = "A",
            teamB = "B",
        )
        val sonuc = MacYildizHesaplayici.hesapla(onElemeMaci)
        assertTrue(sonuc.yildiz in 0..5)
        assertEquals(null, MacYildizHesaplayici.asamaTespitEt(onElemeMaci))
    }
}
