package com.flugel.duduk.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KuralBasvuruTest {

    @Test
    fun `turkce katlama aramasi sut saati ile Sut saati kaydini en ustte bulur`() {
        val sonuclar = KuralBasvuru.ara("sut saati")
        assertTrue(sonuclar.isNotEmpty())
        assertTrue(
            "İlk sonuç 'Şut saati' ile başlamalı: ${sonuclar.first().konu.baslik}",
            sonuclar.first().konu.baslik.startsWith("Şut saati"),
        )

        // Tüm Türkçe karakterler (ı/i, ş/s, ğ/g, ç/c, ö/o, ü/u) katlanarak eşleşmelidir
        val degisiklikKucuk = KuralBasvuru.ara("oyuncu degisikligi")
        val degisiklikTurkce = KuralBasvuru.ara("OYUNCU DEĞİŞİKLİĞİ")
        assertEquals(
            degisiklikTurkce.map { it.konu.id },
            degisiklikKucuk.map { it.konu.id },
        )
        assertTrue(degisiklikKucuk.any { it.konu.id == "zaman-oyuncu-degisikligi" })

        // Büyük İ / küçük ı farkı olmamalı
        val isaretArama = KuralBasvuru.ara("ISARET")
        assertTrue(isaretArama.isNotEmpty())
        assertTrue(isaretArama.any { it.konu.kategori == KuralKategorisi.HAKEM_ISARETLERI })
    }

    @Test
    fun `kategori suzgeci yalniz secili kategorideki kayitlari dondurur`() {
        for (kategori in KuralKategorisi.entries) {
            val sonuclar = KuralBasvuru.ara(sorgu = "", kategori = kategori)
            assertTrue("Kategori boş olmamalı: $kategori", sonuclar.isNotEmpty())
            assertTrue(
                "Tüm sonuçlar $kategori kategorisinde olmalı",
                sonuclar.all { it.konu.kategori == kategori },
            )
        }

        // Sorgu + kategori birleşimi yalnız o kategoriden eşleşenleri döndürür
        val zaman24 = KuralBasvuru.ara(
            sorgu = "24",
            kategori = KuralKategorisi.ZAMAN_KURALLARI,
        )
        assertTrue(zaman24.isNotEmpty())
        assertTrue(zaman24.all { it.konu.kategori == KuralKategorisi.ZAMAN_KURALLARI })
        assertFalse(zaman24.any { it.konu.kategori == KuralKategorisi.MASA_GOREVLILERI })
    }

    @Test
    fun `siralama baslik tam ve onek eslesmelerini ozet eslesmelerinin ustunde tutar`() {
        val ozelListe = listOf(
            KuralKonusu(
                id = "k-ozet",
                baslik = "Diğer kural",
                kategori = KuralKategorisi.IHLALLER,
                ozet = "Bu not yalnızca açıklama içinde adım kelimesini geçirir.",
            ),
            KuralKonusu(
                id = "k-kelime",
                baslik = "Hatalı adım ihlali",
                kategori = KuralKategorisi.IHLALLER,
                ozet = "Pivot ayak kuralı.",
            ),
            KuralKonusu(
                id = "k-onek",
                baslik = "Adım ihlali (hatalı yürüme)",
                kategori = KuralKategorisi.IHLALLER,
                ozet = "Pivot ayağın kalkıp inmesi.",
            ),
            KuralKonusu(
                id = "k-tam",
                baslik = "Adım",
                kategori = KuralKategorisi.IHLALLER,
                ozet = "Kısa özet.",
            ),
        )

        val sonuclar = KuralBasvuru.ara("adim", kaynak = ozelListe)
        assertEquals(
            listOf("k-tam", "k-onek", "k-kelime", "k-ozet"),
            sonuclar.map { it.konu.id },
        )
        assertTrue(sonuclar[0].skor > sonuclar[1].skor)
        assertTrue(sonuclar[1].skor > sonuclar[2].skor)
        assertTrue(sonuclar[2].skor > sonuclar[3].skor)
    }

    @Test
    fun `kimlikler benzersizdir ve alanlar bos degildir`() {
        val tumu = KuralBasvuru.tumKurallar
        assertTrue("En az 35 kayıt beklenir, mevcut: ${tumu.size}", tumu.size >= 35)

        val benzersizIdler = tumu.map { it.id }.toSet()
        assertEquals("Tüm kural kimlikleri benzersiz olmalı", tumu.size, benzersizIdler.size)

        for (konu in tumu) {
            assertTrue("id boş olmamalı", konu.id.isNotBlank())
            assertTrue("baslik boş olmamalı (${konu.id})", konu.baslik.isNotBlank())
            assertTrue("ozet boş olmamalı (${konu.id})", konu.ozet.isNotBlank())
        }
    }

    @Test
    fun `her kategoride en az 3 kayit bulunur`() {
        val gruplu = KuralBasvuru.tumKurallar.groupBy { it.kategori }
        for (kategori in KuralKategorisi.entries) {
            val sayi = gruplu[kategori]?.size ?: 0
            assertTrue(
                "${kategori.etiket} kategorisinde en az 3 kayıt olmalı (mevcut: $sayi)",
                sayi >= 3,
            )
        }
    }

    @Test
    fun `favori suzgeci yalniz favori kimlikleri dondurur ve eslesenAraliklar dogru calisir`() {
        val favoriler = setOf("faul-sportmenlik-disi", "mekanik-uclu-pozisyon")
        val yalnizFav = KuralBasvuru.filtrele(
            favoriIdler = favoriler,
            yalnizFavoriler = true,
        )
        assertEquals(2, yalnizFav.size)
        assertEquals(favoriler, yalnizFav.map { it.id }.toSet())

        val araliklar = KuralBasvuru.eslesenAraliklar("Şut saati (24 saniye)", "sut saati")
        assertEquals(listOf(0..8), araliklar)
    }
}
