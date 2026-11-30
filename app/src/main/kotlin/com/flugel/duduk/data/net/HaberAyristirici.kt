package com.flugel.duduk.data.net

import com.flugel.duduk.data.model.Haber
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

/**
 * ankarabasket.org.tr ana sayfasındaki `<section id="haberler">` bölümünü Jsoup ile ayrıştırır.
 *
 * Yapı (veri-sozlesmesi.md §1.4.b, §2.1 ve docs/samples/ankarabasket/anasayfa.html):
 * - 1 adet öne çıkan haber (`article.news-feature`: `span.nf-img img[src]`, `span.kicker`, `h3`, `p`, `span.dt`, üst/iç `a[href]`)
 * - 3 adet liste haberi (`article.news-item`: `span.ni-date` + `small`, `span.cat`, `h4`, `p`, üst/iç `a[href]`)
 */
object HaberAyristirici {
    const val VARSAYILAN_TABAN_URL = "https://www.ankarabasket.org.tr"

    /**
     * Ana sayfa HTML gövdesinden öne çıkan ve liste haberlerini sırasıyla döndürür.
     * `section#haberler` bulunamazsa veya HTML boşsa [AyristirmaHatasi] fırlatır.
     */
    fun ayristir(html: String, tabanUrl: String = VARSAYILAN_TABAN_URL): List<Haber> {
        if (html.isBlank()) {
            throw AyristirmaHatasi("ankarabasket haberler: HTML gövdesi boş")
        }
        val doc = try {
            Jsoup.parse(html, tabanUrl)
        } catch (e: Exception) {
            throw AyristirmaHatasi("ankarabasket haberler ayrıştırılamadı: ${e.message}", e)
        }

        val bolum = doc.selectFirst("section#haberler")
            ?: throw AyristirmaHatasi("ankarabasket haberler: section#haberler bulunamadı")

        val sonuc = mutableListOf<Haber>()

        // 1) Öne çıkan haber(ler) (article.news-feature)
        for (article in bolum.select("article.news-feature")) {
            oneCikanAyristir(article, tabanUrl)?.let { sonuc += it }
        }

        // 2) Liste haberleri (article.news-item)
        for (article in bolum.select("article.news-item")) {
            listeHaberiAyristir(article, tabanUrl)?.let { sonuc += it }
        }

        return sonuc
    }

    /**
     * Haberleri `(oneCikan, listeHaberleri)` çifti olarak döndürür.
     */
    fun oneCikanVeListe(html: String, tabanUrl: String = VARSAYILAN_TABAN_URL): Pair<Haber?, List<Haber>> {
        val tumu = ayristir(html, tabanUrl)
        val oneCikan = tumu.firstOrNull { it.oneCikan }
        val liste = if (oneCikan != null) tumu.filterNot { it === oneCikan } else tumu
        return oneCikan to liste
    }

    /**
     * `section#haberler` başlığındaki "TÜM HABERLER →" (`a.sec-more`) mutlak bağlantısını döndürür.
     */
    fun tumHaberlerBaglantisi(html: String, tabanUrl: String = VARSAYILAN_TABAN_URL): String? {
        if (html.isBlank()) return null
        val doc = runCatching { Jsoup.parse(html, tabanUrl) }.getOrNull() ?: return null
        val href = doc.selectFirst("section#haberler a.sec-more[href]")
            ?.attr("href")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: return null
        return mutlakUrl(tabanUrl, href)
    }

    private fun oneCikanAyristir(article: Element, tabanUrl: String): Haber? {
        val baslik = article.selectFirst("h3, h2, h4")?.text()?.trim().orEmpty()
        if (baslik.isBlank()) return null

        val ozet = article.selectFirst("p")?.text()?.trim().orEmpty()
        val kategori = article.selectFirst("span.kicker, .kicker, span.cat, .cat")?.text()?.trim().orEmpty()
        val tarih = article.selectFirst("span.dt, .dt, time")?.text()?.trim().orEmpty()

        val hamGorsel = article.selectFirst("span.nf-img img, img")?.let { img ->
            img.attr("src").trim().ifBlank { img.attr("data-src").trim() }
        }.orEmpty()
        val gorselUrl = hamGorsel.takeIf { it.isNotBlank() }?.let { mutlakUrl(tabanUrl, it) }

        val baglanti = baglantiCikar(article, tabanUrl)
        val id = kimlikOlustur(baglanti, baslik)

        return Haber(
            id = id,
            baslik = baslik,
            ozet = ozet,
            tarih = tarih,
            kategori = kategori,
            gorselUrl = gorselUrl,
            baglanti = baglanti,
            oneCikan = true,
        )
    }

    private fun listeHaberiAyristir(article: Element, tabanUrl: String): Haber? {
        val baslik = article.selectFirst("h4, h3, h2")?.text()?.trim().orEmpty()
        if (baslik.isBlank()) return null

        val ozet = article.selectFirst("p")?.text()?.trim().orEmpty()
        val kategori = article.selectFirst("span.cat, .cat, span.kicker, .kicker")?.text()?.trim().orEmpty()
        val tarih = listeTarihiAyristir(article.selectFirst("span.ni-date, .ni-date, span.dt, .dt, time"))

        val hamGorsel = article.selectFirst("img")?.let { img ->
            img.attr("src").trim().ifBlank { img.attr("data-src").trim() }
        }.orEmpty()
        val gorselUrl = hamGorsel.takeIf { it.isNotBlank() }?.let { mutlakUrl(tabanUrl, it) }

        val baglanti = baglantiCikar(article, tabanUrl)
        val id = kimlikOlustur(baglanti, baslik)

        return Haber(
            id = id,
            baslik = baslik,
            ozet = ozet,
            tarih = tarih,
            kategori = kategori,
            gorselUrl = gorselUrl,
            baglanti = baglanti,
            oneCikan = false,
        )
    }

    /**
     * `<span class="ni-date">26<small>EKİ</small></span>` yapısında Jsoup `.text()` doğrudan
     * çağrıldığında inline `<small>` yüzünden `"26EKİ"` birleşik döner.
     * `ownText()` ve `small.text()` parçalarını boşlukla birleştirerek `"26 EKİ"` üretir.
     */
    internal fun listeTarihiAyristir(tarihEl: Element?): String {
        if (tarihEl == null) return ""
        val ay = tarihEl.selectFirst("small")?.text()?.trim().orEmpty()
        val gun = tarihEl.ownText().trim()
        return when {
            gun.isNotEmpty() && ay.isNotEmpty() -> "$gun $ay"
            else -> tarihEl.text().trim()
        }
    }

    private fun baglantiCikar(article: Element, tabanUrl: String): String {
        val aEl = article.closest("a[href]") ?: article.selectFirst("a[href]")
        val href = aEl?.attr("href")?.trim().orEmpty()
        return if (href.isNotBlank()) mutlakUrl(tabanUrl, href) else ""
    }

    private fun kimlikOlustur(baglanti: String, baslik: String): String {
        val slug = baglanti.trimEnd('/').substringAfterLast('/')
        if (slug.isNotBlank() && slug != "haberler") return slug
        return baslik.lowercase()
            .replace(Regex("[^a-z0-9çğıöşü]+"), "-")
            .trim('-')
            .ifBlank { "haber" }
    }

    internal fun mutlakUrl(tabanUrl: String, yol: String): String {
        val temizYol = yol.trim()
        if (temizYol.startsWith("http://") || temizYol.startsWith("https://")) {
            return temizYol
        }
        return tabanUrl.trimEnd('/') + "/" + temizYol.trimStart('/')
    }
}
