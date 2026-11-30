package com.flugel.duduk.notify

import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.data.store.KullaniciAyarlari
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

class HatirlatmaTest {
    private val kullanici = "AHMET GÖKALP GÖKSU"

    private val mac = ArsivMaci(
        anahtar = "ANK-U14E-B-2026-113|2026-11-13|18:30",
        matchNumber = "ANK-U14E-B-2026-113",
        matchType = "BÖLGE",
        date = "2026-11-13",
        time = "18:30",
        hall = "MEB SPOR SALONU",
        league = "U 14 ERKEK B",
        teamA = "A SK",
        teamB = "B SK",
        hakemler = listOf("BAŞ HAKEM", kullanici, ""),
    )

    @Test
    fun `mactan 1 gun sabah ve 2 saat once hatirlatmalar dogru tetiklenir ve tekrarlanmaz`() {
        // Maçtan 24 saat önce: 12 Kasım 18:30
        val yirmiDortSaatOnce = LocalDateTime.of(2026, 11, 12, 18, 30)
        val h1 = HatirlatmaHesaplayici.zamaniGelenler(listOf(mac), kullanici, yirmiDortSaatOnce, emptySet())
        assertEquals(1, h1.size)
        assertEquals(HatirlatmaTuru.BIR_GUN_ONCE, h1.first().tur)

        // Gönderilenler kümesine eklendiğinde bir daha tetiklenmez
        val gonderilenler1 = setOf(h1.first().anahtar)
        assertTrue(HatirlatmaHesaplayici.zamaniGelenler(listOf(mac), kullanici, yirmiDortSaatOnce, gonderilenler1).isEmpty())

        // Maç günü sabah 08:30 (varsayılan)
        val sabah = LocalDateTime.of(2026, 11, 13, 8, 30)
        val hSabah = HatirlatmaHesaplayici.zamaniGelenler(listOf(mac), kullanici, sabah, gonderilenler1)
        assertEquals(1, hSabah.size)
        assertEquals(HatirlatmaTuru.MAC_GUNU_SABAH, hSabah.first().tur)
        assertEquals(600L, hSabah.first().kalanDakika)

        // Gönderilenler kümesine eklendikten sonra sabah hatırlatması tekrarlanmaz
        val gonderilenler2 = gonderilenler1 + hSabah.first().anahtar
        assertTrue(HatirlatmaHesaplayici.zamaniGelenler(listOf(mac), kullanici, sabah.plusMinutes(30), gonderilenler2).isEmpty())

        // Maçtan 1 saat 50 dakika önce: 13 Kasım 16:40
        val ikiSaatOnce = LocalDateTime.of(2026, 11, 13, 16, 40)
        val h2 = HatirlatmaHesaplayici.zamaniGelenler(listOf(mac), kullanici, ikiSaatOnce, gonderilenler2)
        assertEquals(1, h2.size)
        assertEquals(HatirlatmaTuru.IKI_SAAT_ONCE, h2.first().tur)

        // 2 saat önce hatırlatması da tekrarlanmaz
        val gonderilenler3 = gonderilenler2 + h2.first().anahtar
        assertTrue(HatirlatmaHesaplayici.zamaniGelenler(listOf(mac), kullanici, ikiSaatOnce.plusMinutes(10), gonderilenler3).isEmpty())
    }

    @Test
    fun `gelecek mac icin 1 gun sabah ve 2 saat gecikmeleri sirali hesaplanir`() {
        val simdi = LocalDateTime.of(2026, 11, 11, 18, 30) // Maça 48 saat (2880 dk) var
        val planlar = HatirlatmaHesaplayici.planlanacakGecikmelerDk(listOf(mac), kullanici, simdi, emptySet())
        assertEquals(3, planlar.size)
        assertEquals(HatirlatmaTuru.BIR_GUN_ONCE, planlar[0].second)
        assertEquals(1440L, planlar[0].third)
        assertEquals(HatirlatmaTuru.MAC_GUNU_SABAH, planlar[1].second)
        assertEquals(2280L, planlar[1].third)
        assertEquals(HatirlatmaTuru.IKI_SAAT_ONCE, planlar[2].second)
        assertEquals(2760L, planlar[2].third)
    }

    @Test
    fun `sabah hatirlatma saati ayarlanabilir ve pencere disinda tetiklenmez`() {
        val ozelSaat = LocalTime.of(9, 15)
        // 09:14 -> henüz zamanı gelmedi
        assertTrue(
            HatirlatmaHesaplayici.zamaniGelenler(
                maclar = listOf(mac),
                hakemAdi = kullanici,
                simdi = LocalDateTime.of(2026, 11, 13, 9, 14),
                gonderilenler = emptySet(),
                sabahSaati = ozelSaat,
            ).isEmpty(),
        )
        // 09:15 -> tetiklenir
        val tamZaman = HatirlatmaHesaplayici.zamaniGelenler(
            maclar = listOf(mac),
            hakemAdi = kullanici,
            simdi = LocalDateTime.of(2026, 11, 13, 9, 15),
            gonderilenler = emptySet(),
            sabahSaati = ozelSaat,
        )
        assertEquals(1, tamZaman.size)
        assertEquals(HatirlatmaTuru.MAC_GUNU_SABAH, tamZaman.single().tur)
        assertEquals(555L, tamZaman.single().kalanDakika)

        // 12:15 (tam +180 dk pencere sonu) -> Doze toleransı içinde hâlâ tetiklenir
        assertEquals(
            1,
            HatirlatmaHesaplayici.zamaniGelenler(
                maclar = listOf(mac),
                hakemAdi = kullanici,
                simdi = LocalDateTime.of(2026, 11, 13, 12, 15),
                gonderilenler = emptySet(),
                sabahSaati = ozelSaat,
            ).size,
        )

        // 12:16 (pencere dışı) -> tetiklenmez
        assertTrue(
            HatirlatmaHesaplayici.zamaniGelenler(
                maclar = listOf(mac),
                hakemAdi = kullanici,
                simdi = LocalDateTime.of(2026, 11, 13, 12, 16),
                gonderilenler = emptySet(),
                sabahSaati = ozelSaat,
            ).isEmpty(),
        )

        // Sabah kapalıysa ne gönderilir ne planlanır
        assertTrue(
            HatirlatmaHesaplayici.zamaniGelenler(
                maclar = listOf(mac),
                hakemAdi = kullanici,
                simdi = LocalDateTime.of(2026, 11, 13, 9, 15),
                gonderilenler = emptySet(),
                sabahAcik = false,
                sabahSaati = ozelSaat,
            ).isEmpty(),
        )
    }

    @Test
    fun `hatirlatmalar esik zamanindan once gonderilmez`() {
        val zaman = HatirlatmaHesaplayici.macZamani(mac)!!
        assertTrue(
            HatirlatmaHesaplayici.zamaniGelenler(
                listOf(mac), kullanici, zaman.minusHours(25), emptySet(),
            ).isEmpty(),
        )
        val gunAnahtari = HatirlatmaHesaplayici.hatirlatmaAnahtari(mac.anahtar, HatirlatmaTuru.BIR_GUN_ONCE)
        assertTrue(
            HatirlatmaHesaplayici.zamaniGelenler(
                listOf(mac), kullanici, zaman.minusMinutes(121), setOf(gunAnahtari),
            ).isEmpty(),
        )
        assertEquals(
            HatirlatmaTuru.IKI_SAAT_ONCE,
            HatirlatmaHesaplayici.zamaniGelenler(
                listOf(mac), kullanici, zaman.minusHours(2), setOf(gunAnahtari),
            ).single().tur,
        )
        // Maça 4 dk kala artık 2 saat önce hatırlatması gönderilmez
        assertTrue(
            HatirlatmaHesaplayici.zamaniGelenler(
                listOf(mac), kullanici, zaman.minusMinutes(4), setOf(gunAnahtari),
            ).isEmpty(),
        )
    }

    @Test
    fun `gece 23_00 ile 07_00 sessiz saattir ve sabah hatirlatmasi haric ertelenir`() {
        assertFalse(HatirlatmaHesaplayici.sessizSaatMi(LocalTime.of(22, 59)))
        assertTrue(HatirlatmaHesaplayici.sessizSaatMi(LocalTime.of(23, 0)))
        assertTrue(HatirlatmaHesaplayici.sessizSaatMi(LocalTime.of(0, 0)))
        assertTrue(HatirlatmaHesaplayici.sessizSaatMi(LocalTime.of(6, 59)))
        assertFalse(HatirlatmaHesaplayici.sessizSaatMi(LocalTime.of(7, 0)))

        // 08:30 maçı için 2 saat öncesi 06:30 sessiz saattedir: 06:30 ve 06:59'da gönderilmez, 07:00'de gönderilir
        val erkenMac = mac.copy(
            anahtar = "ANK-ERKEN|2026-11-13|08:30",
            time = "08:30",
        )
        assertTrue(
            HatirlatmaHesaplayici.zamaniGelenler(
                listOf(erkenMac), kullanici, LocalDateTime.of(2026, 11, 13, 6, 30), emptySet(),
            ).isEmpty(),
        )
        assertTrue(
            HatirlatmaHesaplayici.zamaniGelenler(
                listOf(erkenMac), kullanici, LocalDateTime.of(2026, 11, 13, 6, 59), emptySet(),
            ).isEmpty(),
        )
        val yedide = HatirlatmaHesaplayici.zamaniGelenler(
            listOf(erkenMac), kullanici, LocalDateTime.of(2026, 11, 13, 7, 0), emptySet(),
        )
        assertEquals(1, yedide.size)
        assertEquals(HatirlatmaTuru.IKI_SAAT_ONCE, yedide.single().tur)
        assertEquals(90L, yedide.single().kalanDakika)

        // Planlamada 06:30 hedefi 07:00'ye kaydırılır (20:00 -> 07:00 = 660 dk)
        val plan = HatirlatmaHesaplayici.planliHatirlatmalar(
            maclar = listOf(erkenMac),
            hakemAdi = kullanici,
            simdi = LocalDateTime.of(2026, 11, 12, 20, 0),
            gonderilenler = emptySet(),
            birGunAcik = false,
        )
        assertEquals(1, plan.size)
        assertEquals(HatirlatmaTuru.IKI_SAAT_ONCE, plan.single().tur)
        assertEquals(LocalDateTime.of(2026, 11, 13, 7, 0), plan.single().hedefZaman)
        assertEquals(660L, plan.single().gecikmeDakika)

        // 23:00'te sessiz saat başlar: 00:30 maçı 22:59'da tetiklenir, 23:00'te tetiklenmez
        val geceMac = mac.copy(
            anahtar = "ANK-GECE|2026-11-14|00:30",
            date = "2026-11-14",
            time = "00:30",
        )
        assertEquals(
            HatirlatmaTuru.IKI_SAAT_ONCE,
            HatirlatmaHesaplayici.zamaniGelenler(
                listOf(geceMac), kullanici, LocalDateTime.of(2026, 11, 13, 22, 59), emptySet(),
            ).single().tur,
        )
        assertTrue(
            HatirlatmaHesaplayici.zamaniGelenler(
                listOf(geceMac), kullanici, LocalDateTime.of(2026, 11, 13, 23, 0), emptySet(),
            ).isEmpty(),
        )

        // Sabah hatırlatması sessiz saatten muaftır (ör. kullanıcı 06:30 seçtiyse 06:30'da çalışır ve planlanır)
        val erkenSabah = LocalTime.of(6, 30)
        val sabahSonuc = HatirlatmaHesaplayici.zamaniGelenler(
            maclar = listOf(mac),
            hakemAdi = kullanici,
            simdi = LocalDateTime.of(2026, 11, 13, 6, 30),
            gonderilenler = emptySet(),
            sabahSaati = erkenSabah,
        )
        assertEquals(1, sabahSonuc.size)
        assertEquals(HatirlatmaTuru.MAC_GUNU_SABAH, sabahSonuc.single().tur)

        val sabahPlan = HatirlatmaHesaplayici.planliHatirlatmalar(
            maclar = listOf(mac),
            hakemAdi = kullanici,
            simdi = LocalDateTime.of(2026, 11, 13, 5, 0),
            gonderilenler = emptySet(),
            birGunAcik = false,
            ikiSaatAcik = false,
            sabahSaati = erkenSabah,
        )
        assertEquals(1, sabahPlan.size)
        assertEquals(LocalDateTime.of(2026, 11, 13, 6, 30), sabahPlan.single().hedefZaman)
        assertEquals(90L, sabahPlan.single().gecikmeDakika)
    }

    @Test
    fun `saat bilgisi olmayan macta yalniz sabah hatirlatmasi calisir ve govde temiz olur`() {
        val saatsizMac = mac.copy(
            anahtar = "ANK-SAATSIZ|2026-11-13|",
            time = "",
        )
        assertNotNull(HatirlatmaHesaplayici.macTarihi(saatsizMac))
        assertNull(HatirlatmaHesaplayici.macZamani(saatsizMac))

        // Bir gün önce planlandığında yalnız sabah hatırlatması planlanır (20:00 -> 08:30 = 750 dk)
        val planlar = HatirlatmaHesaplayici.planlanacakGecikmelerDk(
            listOf(saatsizMac), kullanici, LocalDateTime.of(2026, 11, 12, 20, 0), emptySet(),
        )
        assertEquals(1, planlar.size)
        assertEquals(HatirlatmaTuru.MAC_GUNU_SABAH, planlar.single().second)
        assertEquals(750L, planlar.single().third)

        // Bir gün önce tetiklenmez
        assertTrue(
            HatirlatmaHesaplayici.zamaniGelenler(
                listOf(saatsizMac), kullanici, LocalDateTime.of(2026, 11, 12, 20, 0), emptySet(),
            ).isEmpty(),
        )

        // Maç günü 08:30'da yalnız sabah hatırlatması tetiklenir
        val gelenler = HatirlatmaHesaplayici.zamaniGelenler(
            listOf(saatsizMac), kullanici, LocalDateTime.of(2026, 11, 13, 8, 30), emptySet(),
        )
        assertEquals(1, gelenler.size)
        assertEquals(HatirlatmaTuru.MAC_GUNU_SABAH, gelenler.single().tur)
        assertEquals(0L, gelenler.single().kalanDakika)
        assertEquals(
            "2026-11-13 · A SK – B SK · MEB SPOR SALONU (U 14 ERKEK B)",
            HatirlatmaHesaplayici.hatirlatmaIcerigi(gelenler.single()),
        )

        // Geçmiş tarihli saatsiz maç atlanır
        assertTrue(
            HatirlatmaHesaplayici.zamaniGelenler(
                listOf(saatsizMac), kullanici, LocalDateTime.of(2026, 11, 14, 8, 30), emptySet(),
            ).isEmpty(),
        )
        assertTrue(
            HatirlatmaHesaplayici.planlanacakGecikmelerDk(
                listOf(saatsizMac), kullanici, LocalDateTime.of(2026, 11, 14, 8, 30), emptySet(),
            ).isEmpty(),
        )
    }

    @Test
    fun `ayni mac yinelenen listede gelse bile tek bildirim uretilir`() {
        val yinelenenListe = listOf(mac, mac.copy())
        val sabah = LocalDateTime.of(2026, 11, 13, 8, 30)
        assertEquals(1, HatirlatmaHesaplayici.zamaniGelenler(yinelenenListe, kullanici, sabah, emptySet()).size)

        val simdi = LocalDateTime.of(2026, 11, 11, 18, 30)
        assertEquals(3, HatirlatmaHesaplayici.planlanacakGecikmelerDk(yinelenenListe, kullanici, simdi, emptySet()).size)
    }

    @Test
    fun `pil dostu siradakiEnYakinHatirlatma her adimda tek en yakin isi secer`() {
        val ikinciMac = mac.copy(
            anahtar = "ANK-U16E|2026-11-14|14:00",
            date = "2026-11-14",
            time = "14:00",
        )
        val maclar = listOf(mac, ikinciMac)

        // 13 Kasım 08:30: ilk maçın 1 gün + sabahı gitmiş.
        // Sıradakiler: ikinciMac 1GUN (13 Kasım 14:00 = 330 dk) < ilkMac 2SAAT (13 Kasım 16:30 = 480 dk)
        val baslangicGonderilen = setOf(
            HatirlatmaHesaplayici.hatirlatmaAnahtari(mac.anahtar, HatirlatmaTuru.BIR_GUN_ONCE),
            HatirlatmaHesaplayici.hatirlatmaAnahtari(mac.anahtar, HatirlatmaTuru.MAC_GUNU_SABAH),
        )
        val ilkPlan = HatirlatmaHesaplayici.siradakiEnYakinHatirlatma(
            maclar, kullanici, LocalDateTime.of(2026, 11, 13, 8, 30), baslangicGonderilen,
        )
        assertNotNull(ilkPlan)
        assertEquals(ikinciMac.anahtar, ilkPlan!!.mac.anahtar)
        assertEquals(HatirlatmaTuru.BIR_GUN_ONCE, ilkPlan.tur)
        assertEquals(330L, ilkPlan.gecikmeDakika)

        // 14:00'te ikinciMac 1GUN gönderildikten sonra sıradaki tek iş: ilkMac 2SAAT (150 dk)
        val sonrakiPlan = HatirlatmaHesaplayici.siradakiEnYakinHatirlatma(
            maclar,
            kullanici,
            LocalDateTime.of(2026, 11, 13, 14, 0),
            baslangicGonderilen + ilkPlan.anahtar,
        )
        assertNotNull(sonrakiPlan)
        assertEquals(mac.anahtar, sonrakiPlan!!.mac.anahtar)
        assertEquals(HatirlatmaTuru.IKI_SAAT_ONCE, sonrakiPlan.tur)
        assertEquals(150L, sonrakiPlan.gecikmeDakika)

        // Tüm gelecek hatırlatmalar gönderildiyse null döner (iş iptal edilir)
        val tumAnahtarlar = HatirlatmaTuru.entries.flatMap { tur ->
            maclar.map { HatirlatmaHesaplayici.hatirlatmaAnahtari(it.anahtar, tur) }
        }.toSet()
        assertNull(
            HatirlatmaHesaplayici.siradakiEnYakinHatirlatma(
                maclar, kullanici, LocalDateTime.of(2026, 11, 13, 14, 0), tumAnahtarlar,
            ),
        )
    }

    @Test
    fun `sabah macta iki saat once aciksa gereksiz sabah tekrari yapilmaz kapaliysa yapilir`() {
        val sabahMac = mac.copy(
            anahtar = "ANK-1000|2026-11-13|10:00",
            time = "10:00",
        )
        // 08:30'da maça 90 dk var: 2 saat önce açıksa 08:00'de zaten bildirilmiştir, 08:30'da sabah tekrarı olmaz
        val ikiSaatAcikken = HatirlatmaHesaplayici.zamaniGelenler(
            maclar = listOf(sabahMac),
            hakemAdi = kullanici,
            simdi = LocalDateTime.of(2026, 11, 13, 8, 30),
            gonderilenler = setOf(HatirlatmaHesaplayici.hatirlatmaAnahtari(sabahMac.anahtar, HatirlatmaTuru.IKI_SAAT_ONCE)),
            ikiSaatAcik = true,
            sabahAcik = true,
        )
        assertTrue(ikiSaatAcikken.isEmpty())

        // 2 saat önce kapalıysa 08:30'da sabah hatırlatması çalışır
        val ikiSaatKapaliyken = HatirlatmaHesaplayici.zamaniGelenler(
            maclar = listOf(sabahMac),
            hakemAdi = kullanici,
            simdi = LocalDateTime.of(2026, 11, 13, 8, 30),
            gonderilenler = emptySet(),
            ikiSaatAcik = false,
            sabahAcik = true,
        )
        assertEquals(1, ikiSaatKapaliyken.size)
        assertEquals(HatirlatmaTuru.MAC_GUNU_SABAH, ikiSaatKapaliyken.single().tur)
    }

    @Test
    fun `europe istanbul saat diliminde dst gecisi yoktur ve mart ekim tarihlerinde sabit plus3 kullanilir`() {
        assertEquals(ZoneId.of("Europe/Istanbul"), HatirlatmaHesaplayici.TR_SAAT_DILIMI)

        val mart = LocalDateTime.of(2026, 3, 29, 8, 30).atZone(HatirlatmaHesaplayici.TR_SAAT_DILIMI)
        val ekim = LocalDateTime.of(2026, 10, 25, 8, 30).atZone(HatirlatmaHesaplayici.TR_SAAT_DILIMI)
        assertEquals(ZoneOffset.ofHours(3), mart.offset)
        assertEquals(ZoneOffset.ofHours(3), ekim.offset)
        assertFalse(HatirlatmaHesaplayici.TR_SAAT_DILIMI.rules.isDaylightSavings(mart.toInstant()))
        assertFalse(HatirlatmaHesaplayici.TR_SAAT_DILIMI.rules.isDaylightSavings(ekim.toInstant()))

        // Avrupa yaz saati geçiş günü (29 Mart 2026): saat kayması olmadan tam 1440 / 2280 / 2760 dk
        val martMac = mac.copy(anahtar = "ANK-MART|2026-03-29|18:30", date = "2026-03-29", time = "18:30")
        val martPlan = HatirlatmaHesaplayici.planlanacakGecikmelerDk(
            listOf(martMac), kullanici, LocalDateTime.of(2026, 3, 27, 18, 30), emptySet(),
        )
        assertEquals(listOf(1440L, 2280L, 2760L), martPlan.map { it.third })

        // Avrupa kış saati geçiş günü (25 Ekim 2026): saat kayması olmadan tam 1440 / 2280 / 2760 dk
        val ekimMac = mac.copy(anahtar = "ANK-EKIM|2026-10-25|18:30", date = "2026-10-25", time = "18:30")
        val ekimPlan = HatirlatmaHesaplayici.planlanacakGecikmelerDk(
            listOf(ekimMac), kullanici, LocalDateTime.of(2026, 10, 23, 18, 30), emptySet(),
        )
        assertEquals(listOf(1440L, 2280L, 2760L), ekimPlan.map { it.third })
    }

    @Test
    fun `skorlu kaldirilmis veya gecmis mac icin hatirlatma gonderilmez ve planlanmaz`() {
        val biten = mac.copy(skor = Skor(80, 70, kaynak = "tbf"))
        val kaldirilan = mac.copy(anahtar = "ANK-KALDIRILDI|2026-11-13|18:30", kaldirildi = "2026-11-10T10:00:00Z")
        val simdi = HatirlatmaHesaplayici.macZamani(mac)!!.minusHours(24)

        assertTrue(HatirlatmaHesaplayici.zamaniGelenler(listOf(biten, kaldirilan), kullanici, simdi, emptySet()).isEmpty())
        assertTrue(HatirlatmaHesaplayici.planlanacakGecikmelerDk(listOf(biten, kaldirilan), kullanici, simdi.minusDays(1), emptySet()).isEmpty())

        // Geçmiş maç atlanır
        val gecmisSimdi = LocalDateTime.of(2026, 11, 13, 19, 0)
        assertTrue(HatirlatmaHesaplayici.zamaniGelenler(listOf(mac), kullanici, gecmisSimdi, emptySet()).isEmpty())
        assertTrue(HatirlatmaHesaplayici.planlanacakGecikmelerDk(listOf(mac), kullanici, gecmisSimdi, emptySet()).isEmpty())
    }

    @Test
    fun `kullanici ayarlari sabah hatirlatma varsayilanlari ve sinir dogrulamasi`() {
        val varsayilan = KullaniciAyarlari()
        assertTrue(varsayilan.hatirlatmaMacGunuSabah)
        assertTrue(varsayilan.hatirlatma2SaatOnce)
        assertEquals(LocalTime.of(8, 30), varsayilan.sabahHatirlatmaSaati())
        assertEquals("08:30", varsayilan.sabahHatirlatmaMetni())

        val gecersiz = KullaniciAyarlari(hatirlatmaSabahSaat = 25, hatirlatmaSabahDakika = -5)
        assertEquals(LocalTime.of(8, 30), gecersiz.sabahHatirlatmaSaati())
        assertEquals("08:30", gecersiz.sabahHatirlatmaMetni())

        val ozel = KullaniciAyarlari(hatirlatmaSabahSaat = 7, hatirlatmaSabahDakika = 5)
        assertEquals(LocalTime.of(7, 5), ozel.sabahHatirlatmaSaati())
        assertEquals("07:05", ozel.sabahHatirlatmaMetni())
    }
}
