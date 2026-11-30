package com.flugel.duduk.domain

import com.flugel.duduk.Ornekler
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.data.net.AssignrAyristirici
import com.flugel.duduk.data.store.Birlestirici
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class FiksturSuzgecTest {

    private fun ornekMac(
        anahtar: String = "M1",
        tarih: String = "2026-11-10",
        saat: String = "18:00",
        matchType: String = "BÖLGE",
        league: String = "U 14 ERKEK C",
        grup: String? = "A",
        hall: String = "MEB SPOR SALONU",
        teamA: String = "ÇANKAYA ÜNİVERSİTESİ SK",
        teamB: String = "ANKARA DSİ SK",
        hakemler: List<String> = listOf("AHMET GÖKALP GÖKSU", "HAKEM 001"),
        skor: Skor? = null,
        kaldirildi: String? = null,
        yerineGelen: String? = null,
    ): ArsivMaci = ArsivMaci(
        anahtar = "$anahtar|$tarih|$saat",
        matchNumber = anahtar,
        matchType = matchType,
        date = tarih,
        time = saat,
        hall = hall,
        league = league,
        grup = grup,
        teamA = teamA,
        teamB = teamB,
        hakemler = hakemler,
        skor = skor,
        kaldirildi = kaldirildi,
        yerineGelen = yerineGelen,
    )

    @Test
    fun `1 - macDurumu saate ve skora gore CANLI, BITTI ve GELECEK hesaplar`() {
        val simdi = LocalDateTime.of(2026, 11, 10, 18, 45)

        val gelecek = ornekMac(anahtar = "G1", tarih = "2026-11-10", saat = "19:30")
        assertEquals(MacDurumu.GELECEK, FiksturSuzgec.macDurumu(gelecek, simdi))

        val tamBasladi = ornekMac(anahtar = "C0", tarih = "2026-11-10", saat = "18:45")
        assertEquals(MacDurumu.CANLI, FiksturSuzgec.macDurumu(tamBasladi, simdi))

        val canliDevam = ornekMac(anahtar = "C1", tarih = "2026-11-10", saat = "18:00") // +45 dk
        assertEquals(MacDurumu.CANLI, FiksturSuzgec.macDurumu(canliDevam, simdi))

        val canliSinir = ornekMac(anahtar = "C2", tarih = "2026-11-10", saat = "17:00") // +105 dk
        assertEquals(MacDurumu.CANLI, FiksturSuzgec.macDurumu(canliSinir, simdi))

        val suresiGecti = ornekMac(anahtar = "B1", tarih = "2026-11-10", saat = "16:59") // +106 dk
        assertEquals(MacDurumu.BITTI, FiksturSuzgec.macDurumu(suresiGecti, simdi))

        val skorluGelecek = ornekMac(
            anahtar = "B2",
            tarih = "2026-11-11",
            saat = "20:00",
            skor = Skor(ev = 72, deplasman = 68, kaynak = "tbf"),
        )
        assertEquals(MacDurumu.BITTI, FiksturSuzgec.macDurumu(skorluGelecek, simdi))

        val saatsizGecmis = ornekMac(anahtar = "B3", tarih = "2026-11-09", saat = "")
        assertEquals(MacDurumu.BITTI, FiksturSuzgec.macDurumu(saatsizGecmis, simdi))

        val saatsizBugun = ornekMac(anahtar = "G2", tarih = "2026-11-10", saat = "")
        assertEquals(MacDurumu.GELECEK, FiksturSuzgec.macDurumu(saatsizBugun, simdi))
    }

    @Test
    fun `2 - kume ve yas etiketleri farkli lig bicimlerinden dogru cikarilir`() {
        val u14c = ornekMac(league = "U 14 ERKEK C")
        assertEquals("C Kümesi", FiksturSuzgec.kumeEtiketi(u14c))
        assertEquals("U14", FiksturSuzgec.yasEtiketi(u14c))

        val buyukA = ornekMac(league = "BÜYÜK ERKEK A")
        assertEquals("A Kümesi", FiksturSuzgec.kumeEtiketi(buyukA))
        assertEquals("Büyükler", FiksturSuzgec.yasEtiketi(buyukA))

        val aglElit = ornekMac(matchType = "AGL", league = "U12 ELİT")
        assertEquals("Elit", FiksturSuzgec.kumeEtiketi(aglElit))
        assertEquals("U12", FiksturSuzgec.yasEtiketi(aglElit))

        val aglPremium = ornekMac(matchType = "AGL", league = "U10 PREMİUM")
        assertEquals("Premium", FiksturSuzgec.kumeEtiketi(aglPremium))
        assertEquals("U10", FiksturSuzgec.yasEtiketi(aglPremium))

        val okulGenc = ornekMac(matchType = "OKUL", league = "GENÇ ERKEKLER A")
        assertEquals("A Kümesi", FiksturSuzgec.kumeEtiketi(okulGenc))
        assertEquals("Gençler", FiksturSuzgec.yasEtiketi(okulGenc))

        val okulYildiz = ornekMac(matchType = "OKUL", league = "YILDIZ ERKEKLER")
        assertNull(FiksturSuzgec.kumeEtiketi(okulYildiz))
        assertEquals("Yıldızlar", FiksturSuzgec.yasEtiketi(okulYildiz))

        val aa = ornekMac(matchType = "AA", league = "AA")
        assertNull(FiksturSuzgec.kumeEtiketi(aa))
        assertEquals("Büyükler", FiksturSuzgec.yasEtiketi(aa))
    }

    @Test
    fun `3 - coklu secim suzgecleri ve Turkce karakter katlamali takim aramasi calisir`() {
        val m1 = ornekMac(
            anahtar = "M1",
            tarih = "2026-11-10",
            league = "U 14 ERKEK C",
            hall = "MEB SPOR SALONU",
            teamA = "ÇANKAYA ÜNİVERSİTESİ SK",
            teamB = "ANKARA DSİ SK",
        )
        val m2 = ornekMac(
            anahtar = "M2",
            tarih = "2026-11-10",
            league = "U 16 ERKEK B",
            hall = "ALTINDAĞ SPOR SALONU",
            teamA = "ŞEHİT CENGİZ POLAT SK",
            teamB = "TED ANKARA KOLEJLİLER SK",
        )
        val m3 = ornekMac(
            anahtar = "M3",
            tarih = "2026-11-10",
            league = "U 14 ERKEK A",
            hall = "MEB SPOR SALONU",
            teamA = "ERYAMAN BASKETBOL SK",
            teamB = "BOTAŞ SK",
        )
        val kaldirilan = ornekMac(
            anahtar = "M4",
            tarih = "2026-11-10",
            league = "U 14 ERKEK C",
            hall = "MEB SPOR SALONU",
            kaldirildi = "2026-11-09",
        )
        val liste = listOf(m1, m2, m3, kaldirilan)
        val bugun = LocalDate.of(2026, 11, 10)

        // Aynı boyut içinde çoklu seçim (Veya): A Kümesi + C Kümesi
        val kumeCoklu = FiksturSuzgec.suz(
            liste,
            FiksturSuzgecKriteri(kumeler = setOf("A Kümesi", "C Kümesi")),
            bugun,
        )
        assertEquals(listOf("M1", "M3"), kumeCoklu.map { it.matchNumber })

        // Farklı boyutlar arasında (Ve): U14 + C Kümesi + MEB SPOR SALONU
        val birlesik = FiksturSuzgec.suz(
            liste,
            FiksturSuzgecKriteri(
                yaslar = setOf("U14"),
                kumeler = setOf("C Kümesi"),
                salonlar = setOf("MEB SPOR SALONU"),
            ),
            bugun,
        )
        assertEquals(listOf("M1"), birlesik.map { it.matchNumber })

        // Türkçe karakter katlamalı takım araması ("sehit" -> "ŞEHİT", "cankaya" -> "ÇANKAYA")
        val sehitArama = FiksturSuzgec.suz(
            liste,
            FiksturSuzgecKriteri(takimArama = "sehit"),
            bugun,
        )
        assertEquals(listOf("M2"), sehitArama.map { it.matchNumber })

        val cankayaArama = FiksturSuzgec.suz(
            liste,
            FiksturSuzgecKriteri(takimArama = "cankaya universitesi"),
            bugun,
        )
        assertEquals(listOf("M1"), cankayaArama.map { it.matchNumber })
    }

    @Test
    fun `4 - hizli zaman gecisleri Bugun, Bu hafta, Tumu ve seciliGun dogru suzer`() {
        val bugun = LocalDate.of(2026, 11, 10)
        val dun = ornekMac(anahtar = "DUN", tarih = "2026-11-09", saat = "18:00")
        val bugunMac = ornekMac(anahtar = "BUGUN", tarih = "2026-11-10", saat = "18:00")
        val yarin = ornekMac(anahtar = "YARIN", tarih = "2026-11-11", saat = "18:00")
        val altiGunSonra = ornekMac(anahtar = "HAFTA_SON", tarih = "2026-11-16", saat = "18:00")
        val yediGunSonra = ornekMac(anahtar = "HAFTA_DISI", tarih = "2026-11-17", saat = "18:00")
        val maclar = listOf(dun, bugunMac, yarin, altiGunSonra, yediGunSonra)

        val bugunSonuc = FiksturSuzgec.suz(
            maclar,
            FiksturSuzgecKriteri(aralik = FiksturZamanAraligi.BUGUN),
            bugun,
        )
        assertEquals(listOf("BUGUN"), bugunSonuc.map { it.matchNumber })

        val buHaftaSonuc = FiksturSuzgec.suz(
            maclar,
            FiksturSuzgecKriteri(aralik = FiksturZamanAraligi.BU_HAFTA),
            bugun,
        )
        assertEquals(listOf("BUGUN", "YARIN", "HAFTA_SON"), buHaftaSonuc.map { it.matchNumber })

        val tumuSonuc = FiksturSuzgec.suz(
            maclar,
            FiksturSuzgecKriteri(aralik = FiksturZamanAraligi.TUMU),
            bugun,
        )
        assertEquals(listOf("BUGUN", "YARIN", "HAFTA_SON", "HAFTA_DISI", "DUN"), tumuSonuc.map { it.matchNumber })

        val tekGun = FiksturSuzgec.suz(
            maclar,
            FiksturSuzgecKriteri(aralik = FiksturZamanAraligi.BU_HAFTA, seciliGun = "2026-11-09"),
            bugun,
        )
        assertEquals(listOf("DUN"), tekGun.map { it.matchNumber })
    }

    @Test
    fun `5 - gunSeridiOlustur 7 gunluk serit, Bugun etiketi, gorev isareti ve pencere kaydirma uretir`() {
        val bugun = LocalDate.of(2026, 11, 10) // Salı
        val m1 = ornekMac(
            anahtar = "M1",
            tarih = "2026-11-10",
            hakemler = listOf("AHMET GÖKALP GÖKSU", "HAKEM 001"),
        )
        val m2 = ornekMac(
            anahtar = "M2",
            tarih = "2026-11-12",
            hakemler = listOf("HAKEM 003", "HAKEM 004"),
        )
        val m3 = ornekMac(
            anahtar = "M3",
            tarih = "2026-11-12",
            hakemler = listOf("HAKEM 003", "HAKEM 004"),
        )

        val serit = FiksturSuzgec.gunSeridiOlustur(
            nitelikSuzulmusMaclar = listOf(m1, m2, m3),
            kullaniciAdi = "AHMET GÖKALP GÖKSU",
            bugun = bugun,
            seciliGun = "2026-11-10",
        )
        assertEquals(7, serit.size)
        assertEquals("2026-11-10", serit.first().iso)
        assertEquals("Bugün", serit.first().gunAdi)
        assertEquals("10", serit.first().gunNumarasi)
        assertTrue(serit.first().bugunMu)
        assertEquals(1, serit.first().macSayisi)
        assertTrue(serit.first().gorevVarMi)

        val persembe = serit[2]
        assertEquals("2026-11-12", persembe.iso)
        assertEquals("Per", persembe.gunAdi)
        assertEquals(2, persembe.macSayisi)
        assertFalse(persembe.gorevVarMi)

        // Pencere dışı gün seçildiğinde şerit o günü ortalar
        val kaymisSerit = FiksturSuzgec.gunSeridiOlustur(
            nitelikSuzulmusMaclar = listOf(m1, m2, m3),
            kullaniciAdi = "AHMET GÖKALP GÖKSU",
            bugun = bugun,
            seciliGun = "2026-11-25",
        )
        assertTrue(kaymisSerit.any { it.iso == "2026-11-25" })
        assertEquals("2026-11-25", kaymisSerit[3].iso)
    }

    @Test
    fun `6 - gunlereGoreGrupla gun icinde saate gore ve gunleri dogru siralar`() {
        val bugun = LocalDate.of(2026, 11, 10)
        val maclar = listOf(
            ornekMac(anahtar = "A", tarih = "2026-11-11", saat = "20:00"),
            ornekMac(anahtar = "B", tarih = "2026-11-11", saat = "14:00"),
            ornekMac(anahtar = "C", tarih = "2026-11-10", saat = "19:00"),
            ornekMac(anahtar = "D", tarih = "2026-11-08", saat = "12:00"),
            ornekMac(anahtar = "E", tarih = "2026-11-09", saat = "10:00"),
        )
        val gruplar = FiksturSuzgec.gunlereGoreGrupla(maclar, bugun)
        assertEquals(
            listOf("2026-11-10", "2026-11-11", "2026-11-09", "2026-11-08"),
            gruplar.map { it.gunIso },
        )
        assertEquals(listOf("B", "A"), gruplar[1].maclar.map { it.matchNumber })
    }

    @Test
    fun `7 - gercek assignr ornek verisi ile secenekler ve coklu suzgec dogrulanir`() {
        val atamalar = AssignrAyristirici.atamalar(Ornekler.oku("assignr/recent-weeks.json"))
        val maclar = Birlestirici("AHMET GÖKALP GÖKSU").assignr(Arsiv(), atamalar, null).arsiv.maclar.values
        val secenekler = FiksturSuzgec.secenekleriOlustur(maclar)

        assertTrue(secenekler.ligler.isNotEmpty())
        assertTrue(secenekler.kumeler.containsAll(listOf("A Kümesi", "B Kümesi", "C Kümesi")))
        assertTrue(secenekler.yaslar.containsAll(listOf("U14", "U16", "U18", "Büyükler")))
        assertTrue(secenekler.salonlar.contains("MEB SPOR SALONU"))
        assertTrue(secenekler.takimlar.isNotEmpty())

        val suzulmus = FiksturSuzgec.suz(
            maclar = maclar,
            kriter = FiksturSuzgecKriteri(
                yaslar = setOf("U14"),
                kumeler = setOf("C Kümesi"),
                salonlar = setOf("MEB SPOR SALONU"),
            ),
            bugun = LocalDate.of(2026, 11, 7),
        )
        assertTrue(suzulmus.isNotEmpty())
        assertTrue(suzulmus.all {
            FiksturSuzgec.yasEtiketi(it) == "U14" &&
                FiksturSuzgec.kumeEtiketi(it) == "C Kümesi" &&
                it.hall == "MEB SPOR SALONU"
        })
    }
}
