package com.flugel.duduk.data.model

import kotlinx.serialization.Serializable

/**
 * Yerel arşiv. assignr yalnız son 2 haftayı verdiği için her çekim buraya eklenir; hiçbir kayıt silinmez.
 * Listeden düşen atama [ArsivMaci.kaldirildi] ile, ertelenip yeni tarihe alınan maçın eski kaydı
 * [ArsivMaci.yerineGelen] ile işaretlenir. İstatistikler bu dosyadan hesaplanır.
 */
@Serializable
data class Arsiv(
    val surum: Int = 1,
    val maclar: Map<String, ArsivMaci> = emptyMap(),
    /** assignr hafta etiketi → ilk görülme zamanı (ISO). */
    val haftalar: Map<String, String> = emptyMap(),
    /** "matchType|league|grup" → kayıt. Yeni lig/grup geldikçe kendiliğinden eklenir. */
    val ligler: Map<String, LigKaydi> = emptyMap(),
    /** Takım adı (assignr yazımı) → logo adresi. */
    val takimLogolari: Map<String, String> = emptyMap(),
    /** Son değişiklikler (en yeni başta, en çok [GECMIS_SINIRI]). */
    val gecmis: List<Degisiklik> = emptyList(),
) {
    companion object {
        const val GECMIS_SINIRI = 300
    }
}

@Serializable
data class ArsivMaci(
    val anahtar: String,
    val matchNumber: String,
    val matchType: String = "",
    val date: String,
    val time: String = "",
    val hall: String = "",
    val league: String = "",
    val grup: String? = null,
    val week: String = "",
    val teamA: String = "",
    val teamB: String = "",
    /** Pozisyon sıralı 3 eleman: [1. hakem, 2. hakem, 3. hakem]; boş pozisyon "". */
    val hakemler: List<String> = emptyList(),
    val masa: List<String> = emptyList(),
    /** "hakem", "masa", "ankarabasket". */
    val kaynaklar: Set<String> = emptySet(),
    val ilkGorulme: String = "",
    val sonGorulme: String = "",
    val kaldirildi: String? = null,
    val yerineGelen: String? = null,
    val skor: Skor? = null,
    val tbfMacId: Long? = null,
    val tbfFaaliyetId: Long? = null,
) {
    /** Kaldırılmamış ve ertelemeyle geçersizleşmemiş kayıt. */
    val etkin: Boolean get() = kaldirildi == null && yerineGelen == null

    val hakemListesi: List<String> get() = hakemler.filter { it.isNotBlank() }

    /** 1, 2, 3 ya da null. */
    fun hakemPozisyonu(ad: String): Int? {
        // Önce birebir yazım, yoksa toleranslı eşleşme (yanlış girilmiş soyad, Türkçe karakter farkı vb.).
        var i = hakemler.indexOfFirst { it.isNotBlank() && AdKarsilastirma.tamEsit(ad, it) }
        if (i < 0) i = hakemler.indexOfFirst { it.isNotBlank() && AdKarsilastirma.ayniKisi(ad, it) }
        return if (i >= 0) i + 1 else null
    }

    fun masadaMi(ad: String): Boolean = masa.any { AdKarsilastirma.ayniKisi(ad, it) }

    fun gorevliMi(ad: String): Boolean = hakemPozisyonu(ad) != null || masadaMi(ad)
}

@Serializable
data class Skor(
    val ev: Int,
    val deplasman: Int,
    val hukmen: Boolean = false,
    /** "ankarabasket" ya da "tbf". */
    val kaynak: String,
    val zaman: String = "",
)

@Serializable
data class LigKaydi(
    val matchType: String,
    val league: String,
    val grup: String? = null,
    val ilkGorulme: String = "",
    val tbfFaaliyetId: Long? = null,
    val durum: LigDurumu = LigDurumu.TANINMAYAN,
    val neden: String? = null,
)

@Serializable
enum class LigDurumu {
    /** TBF faaliyetiyle eşleşti (skor ve puan durumu alınabilir). */
    ESLESTI,
    /** Gömülü katalogda var ama TBF karşılığı yok. */
    KATALOGDA,
    /** Ne katalogda ne TBF'de: "tanınmayan" listesinde gösterilir. */
    TANINMAYAN,
}

@Serializable
enum class DegisiklikTuru { YENI_HAFTA, YENI_ATAMA, ATAMA_DEGISTI, ATAMA_KALDIRILDI, SKOR_GIRILDI }

@Serializable
data class Degisiklik(
    val tur: DegisiklikTuru,
    val anahtar: String? = null,
    val baslik: String,
    val ayrinti: String = "",
    val zaman: String = "",
)
