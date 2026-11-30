package com.flugel.duduk.data.net

import com.flugel.duduk.Ornekler
import com.flugel.duduk.ui.nav.AltEkran
import com.flugel.duduk.ui.screens.altEkranCoz
import com.flugel.duduk.ui.screens.kodla
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HaberAyristiriciTest {
    private val ornekHtml: String by lazy { Ornekler.oku("ankarabasket/anasayfa.html") }
    private val haberler by lazy { HaberAyristirici.ayristir(ornekHtml) }

    @Test
    fun `anasayfa HTML'inden 1 one cikan ve 3 liste haberi cikar`() {
        assertEquals(4, haberler.size)
        assertEquals(1, haberler.count { it.oneCikan })
        assertEquals(3, haberler.count { !it.oneCikan })

        val (oneCikan, liste) = HaberAyristirici.oneCikanVeListe(ornekHtml)
        assertNotNull(oneCikan)
        assertEquals(3, liste.size)
        assertEquals(haberler.first(), oneCikan)
        assertEquals(haberler.drop(1), liste)
    }

    @Test
    fun `one cikan haberin baslik ozet tarih kategori gorsel ve baglantisi dogru`() {
        val manset = haberler.first()
        assertTrue(manset.oneCikan)
        assertEquals("basketbol-aday-hakem-kursu-basvurulari-basladi", manset.id)
        assertEquals("basketbol-aday-hakem-kursu-basvurulari-basladi", manset.slug)
        assertEquals("Duyuru", manset.kategori)
        assertEquals("Basketbol Aday Hakem Kursu Başvuruları Başladı", manset.baslik)
        assertEquals(
            "Ankara Basketbol İl Temsilciliği tarafından düzenlenecek Basketbol Aday Hakem Kursu, " +
                "25-28 Kasım 2026 tarihleri arasında Ankara Spor Salonu'nda yapılacaktır. " +
                "Başvurular 24 Kasım 2026 Salı günü saat 20.00'ye kadar online olarak alınacaktır.",
            manset.ozet,
        )
        assertEquals("06.11.2026 — ANKARA", manset.tarih)
        assertEquals(
            "https://www.ankarabasket.org.tr/api/media/file/aday-hakem-kursu-basvurulari-kapak-900x473.webp",
            manset.gorselUrl,
        )
        assertEquals(
            "https://www.ankarabasket.org.tr/haberler/basketbol-aday-hakem-kursu-basvurulari-basladi",
            manset.baglanti,
        )
    }

    @Test
    fun `liste haberlerinin baslik ozet tarih kategori ve baglantilari dogru`() {
        val liste = haberler.drop(1)
        assertEquals(3, liste.size)

        val birinci = liste[0]
        assertFalse(birinci.oneCikan)
        assertEquals("2026-2027-sezonu-u10-u11-u12-ve-abel-b-ligi-basvurulari-basladi", birinci.id)
        assertEquals("Duyuru", birinci.kategori)
        assertEquals("26 EKİ", birinci.tarih)
        assertEquals("2026-2027 Sezonu U10, U11, U12 ve ABEL B Ligi Başvuruları Başladı", birinci.baslik)
        assertTrue(birinci.ozet.contains("26 Ekim 2026 ile 16 Kasım 2026"))
        assertNull(birinci.gorselUrl)
        assertEquals(
            "https://www.ankarabasket.org.tr/haberler/2026-2027-sezonu-u10-u11-u12-ve-abel-b-ligi-basvurulari-basladi",
            birinci.baglanti,
        )

        val ikinci = liste[1]
        assertFalse(ikinci.oneCikan)
        assertEquals("bassagligi", ikinci.id)
        assertEquals("Vefat ve Başsağlığı", ikinci.kategori)
        assertEquals("02 EKİ", ikinci.tarih)
        assertEquals("Başsağlığı", ikinci.baslik)
        assertTrue(ikinci.ozet.contains("Çetin Besler"))
        assertNull(ikinci.gorselUrl)
        assertEquals("https://www.ankarabasket.org.tr/haberler/bassagligi", ikinci.baglanti)

        val ucuncu = liste[2]
        assertFalse(ucuncu.oneCikan)
        assertEquals("2026-2027-sezonu-il-aday-hakem-masa-gorevlisi-telafi-sinavi-sonuclari", ucuncu.id)
        assertEquals("Duyuru", ucuncu.kategori)
        assertEquals("20 EYL", ucuncu.tarih)
        assertEquals("2026-2027 Sezonu İl/Aday Hakem, Masa Görevlisi Telafi Sınavı Sonuçları", ucuncu.baslik)
        assertTrue(ucuncu.ozet.contains("6 Eylül 2026"))
        assertNull(ucuncu.gorselUrl)
        assertEquals(
            "https://www.ankarabasket.org.tr/haberler/2026-2027-sezonu-il-aday-hakem-masa-gorevlisi-telafi-sinavi-sonuclari",
            ucuncu.baglanti,
        )
    }

    @Test
    fun `tum haberler baglantisi dogru cozumlenir`() {
        assertEquals(
            "https://www.ankarabasket.org.tr/haberler",
            HaberAyristirici.tumHaberlerBaglantisi(ornekHtml),
        )
    }

    @Test
    fun `ozel taban URL ile goreli adresler cozumlenir ve bos bolum bos liste doner`() {
        val bosBolumHtml = """<html><body><section id="haberler"><div class="news"></div></section></body></html>"""
        assertTrue(HaberAyristirici.ayristir(bosBolumHtml).isEmpty())

        val ozelTaban = HaberAyristirici.ayristir(ornekHtml, tabanUrl = "https://ornek.org/")
        assertEquals(
            "https://ornek.org/haberler/basketbol-aday-hakem-kursu-basvurulari-basladi",
            ozelTaban.first().baglanti,
        )
    }

    @Test(expected = AyristirmaHatasi::class)
    fun `haberler bolumu yoksa AyristirmaHatasi firlatir`() {
        HaberAyristirici.ayristir("<html><body><main><p>Veri yok</p></main></body></html>")
    }

    @Test(expected = AyristirmaHatasi::class)
    fun `bos HTML govdesinde AyristirmaHatasi firlatir`() {
        HaberAyristirici.ayristir("   ")
    }

    @Test
    fun `bozuk veya eksik alanli HTML kartlari guvenle atlanir veya varsayilanlarla ayristirilir`() {
        val bozukHtml = """
            <html><body><section id="haberler">
                <!-- Başlığı boş olan öne çıkan kart atlanmalı -->
                <a href="/haberler/bos-baslik"><article class="news-feature"><h3>   </h3><p>Özet</p></article></a>
                <!-- data-src görselli, bağlantısız ve özetsiz öne çıkan kart -->
                <article class="news-feature">
                    <span class="nf-img"><img src="  " data-src="/media/kapak.webp"></span>
                    <h3>İl Hakem Semineri &amp; Sınavı!</h3>
                </article>
                <!-- Kapanmamış etiketli liste haberi -->
                <article class="news-item">
                    <span class="ni-date">14Kasım</span>
                    <h4>Masa Görevlisi Duyurusu
                </article>
            </section></body></html>
        """.trimIndent()

        val sonuc = HaberAyristirici.ayristir(bozukHtml)
        assertEquals(2, sonuc.size)

        val ilk = sonuc[0]
        assertTrue(ilk.oneCikan)
        assertEquals("İl Hakem Semineri & Sınavı!", ilk.baslik)
        assertEquals("", ilk.ozet)
        assertEquals("", ilk.baglanti)
        assertEquals("https://www.ankarabasket.org.tr/media/kapak.webp", ilk.gorselUrl)
        assertTrue(ilk.id.isNotBlank())

        val ikinci = sonuc[1]
        assertFalse(ikinci.oneCikan)
        assertEquals("Masa Görevlisi Duyurusu", ikinci.baslik)
        assertEquals("14Kasım", ikinci.tarih)
        assertNull(ikinci.gorselUrl)
    }

    @Test
    fun `tumHaberlerBaglantisi bos bozuk veya baglantisiz HTML icin null doner ve mutlakUrl guvenlidir`() {
        assertNull(HaberAyristirici.tumHaberlerBaglantisi(""))
        assertNull(HaberAyristirici.tumHaberlerBaglantisi("<html><body></body></html>"))
        assertNull(
            HaberAyristirici.tumHaberlerBaglantisi(
                """<section id="haberler"><a class="sec-more" href="   ">Tümü</a></section>""",
            ),
        )

        // http/https dışı şemalar (ör. javascript:) doğrudan çalıştırılabilir şema olarak dönmez, taban URL'ye eklenir
        val guvenli = HaberAyristirici.mutlakUrl("https://www.ankarabasket.org.tr", "javascript:alert(1)")
        assertTrue(guvenli.startsWith("https://www.ankarabasket.org.tr/"))
    }

    @Test
    fun `AltEkran kodla ve altEkranCoz iki nokta iceren anahtar ve URL ile gidis donus korur`() {
        val mac = AltEkran.MacAyrinti("ANK-ABEL-A-2026-099|2026-11-22|20:00")
        val haber = AltEkran.HaberAyrinti("https://www.ankarabasket.org.tr/haberler/duyuru?saat=20:00")
        val kazanc = AltEkran.KazancVeUcret
        val ayarlar = AltEkran.Ayarlar

        assertEquals(mac, altEkranCoz(mac.kodla()))
        assertEquals(haber, altEkranCoz(haber.kodla()))
        assertEquals(kazanc, altEkranCoz(kazanc.kodla()))
        assertEquals(ayarlar, altEkranCoz(ayarlar.kodla()))
        assertNull(altEkranCoz(AltEkran.Yok.kodla()))
        assertNull(altEkranCoz("bilinmeyen"))
    }
}
