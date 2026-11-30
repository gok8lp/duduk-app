package com.flugel.duduk.data.model

import kotlinx.serialization.Serializable

/**
 * ankarabasket.org.tr ana sayfasındaki `<section id="haberler">` bölümünden
 * ayrıştırılan duyuru / haber modeli (veri-sozlesmesi.md §2.1).
 *
 * @property id Bağlantı son segmentinden (slug) veya başlıktan türetilen tekil anahtar.
 * @property baslik Duyuru başlığı (`article.news-feature h3` veya `article.news-item h4`).
 * @property ozet Duyuru özet paragrafı (`p`).
 * @property tarih Yayın tarihi metni (öne çıkanda `span.dt`, listede `span.ni-date`).
 * @property kategori Duyuru kategorisi (`span.kicker` veya `span.cat`, ör. "Duyuru").
 * @property gorselUrl Varsa kapak görselinin mutlak URL'si (`span.nf-img img[src]`), yoksa `null`.
 * @property baglanti Duyuru detay sayfasının mutlak URL'si (`a[href]`).
 * @property oneCikan Öne çıkan manşet haberi (`article.news-feature`) ise `true`, liste haberi (`article.news-item`) ise `false`.
 */
@Serializable
data class Haber(
    val id: String,
    val baslik: String,
    val ozet: String = "",
    val tarih: String = "",
    val kategori: String = "",
    val gorselUrl: String? = null,
    val baglanti: String = "",
    val oneCikan: Boolean = false,
) {
    /** Bağlantı URL'sinin son segmenti (slug). */
    val slug: String
        get() = baglanti.trimEnd('/').substringAfterLast('/').ifBlank { id }
}
