package com.flugel.duduk.data.model

import com.flugel.duduk.data.repo.Normalizasyon

/**
 * TBF dışındaki lig/turnuvalara ait puan durumu satırı modeli.
 * Not: Şu an için doğrulanmış bir TBF-dışı puan durumu veri kaynağı bulunmadığından
 * bu model yalnızca tip güvenli UI sözleşmesi ve gelecekteki ayrıştırıcı entegrasyonu içindir.
 */
data class DigerLigPuanSatiri(
    val sira: Int,
    val takimAdi: String,
    val oynanan: Int,
    val galibiyet: Int,
    val maglubiyet: Int,
    val atilan: Int,
    val yenen: Int,
    val averaj: Int = atilan - yenen,
    val puan: Int,
    val logoUrl: String? = null,
)

/**
 * TBF dışındaki bir lig veya turnuvaya ait puan durumu grubu.
 */
data class DigerLigPuanGrubu(
    val lig: String,
    val grup: String? = null,
    val kaynakAdi: String,
    val kaynakUrl: String,
    val satirlar: List<DigerLigPuanSatiri> = emptyList(),
    val hafta: String? = null,
    val guncellemeMetni: String? = null,
)

/**
 * TBF dışı lig listeleme ve kaynak biçimleme yardımcıları (uydurma veri üretmez).
 */
object DigerLigYardimcisi {
    private val TUR_ACIKLAMALARI = mapOf(
        "OKUL" to "MEB Okul Sporları",
        "AGL" to "Ankara Gelişim Ligi",
        "ABL" to "Ankara Basketbol Ligi",
        "AA" to "Anadolu Ajansı Turnuvası",
        "TBL" to "Türkiye Basketbol Ligi",
        "KBSL" to "Kadınlar Basketbol Süper Ligi",
        "TKBL" to "Türkiye Kadınlar Basketbol Ligi",
        "TB2L" to "Türkiye Basketbol 2. Ligi",
        "BSL" to "Basketbol Süper Ligi",
    )

    /**
     * Dinamik olarak kaydedilen ligler arasından TBF puan tablosu karşılığı olmayanları
     * (`durum != LigDurumu.ESLESTI` veya `tbfFaaliyetId == null`) tekrarsız ve sıralı döndürür.
     */
    fun tbfDisiLigleriSuz(dinamikLigler: Collection<LigKaydi>): List<LigKaydi> =
        dinamikLigler
            .filter { it.durum != LigDurumu.ESLESTI || it.tbfFaaliyetId == null }
            .distinctBy { "${it.matchType.trim()}|${it.league.trim()}|${it.grup.orEmpty().trim()}" }
            .sortedWith(compareBy<LigKaydi>({ Normalizasyon.fold(it.matchType) }, { Normalizasyon.fold(it.league) }, { it.grup.orEmpty() }))

    /**
     * Puan gruplarını seçili lig adına göre süzer. [seciliLigAdi] boşsa tüm grupları döndürür.
     */
    fun ligGruplariniSuz(
        gruplar: List<DigerLigPuanGrubu>,
        seciliLigAdi: String?,
    ): List<DigerLigPuanGrubu> {
        if (seciliLigAdi.isNullOrBlank()) return gruplar
        val hedef = Normalizasyon.fold(seciliLigAdi).trim()
        return gruplar.filter { Normalizasyon.fold(it.lig).trim() == hedef }
    }

    /**
     * Kaynak adı ve varsa URL'sini `"Kaynak: …"` biçiminde okunaklı metne dönüştürür.
     */
    fun kaynakGosterimMetni(kaynakAdi: String, kaynakUrl: String? = null): String {
        val temizAd = kaynakAdi.trim()
        val temizUrl = kaynakUrl?.trim()?.takeIf { it.isNotBlank() }
        return when {
            temizAd.isNotEmpty() && temizUrl != null -> "Kaynak: $temizAd · $temizUrl"
            temizAd.isNotEmpty() -> "Kaynak: $temizAd"
            temizUrl != null -> "Kaynak: $temizUrl"
            else -> "Kaynak: Belirtilmedi"
        }
    }

    /**
     * Bilinen `matchType` kısaltmalarının açıklamasını döndürür (kaynak: docs/VERI-KAYNAKLARI.md §7).
     */
    fun turAciklamasi(matchType: String): String {
        val anahtar = Normalizasyon.fold(matchType).trim()
        return TUR_ACIKLAMALARI[anahtar] ?: matchType.trim()
    }
}
