package com.flugel.duduk.data.model

import kotlinx.serialization.Serializable

/**
 * Hakemin tek bir maç için tuttuğu yerel görev notu.
 */
@Serializable
data class MacNotu(
    val macAnahtari: String,
    val metin: String = "",
    val olusturmaMs: Long = 0L,
    val guncellemeMs: Long = 0L,
) {
    val bosMu: Boolean get() = metin.isBlank()
}

/**
 * Maç sonu öz-değerlendirme ve disiplin/oyun raporu (yalnızca yerel cihazda saklanır).
 * [puan] ve [zorluk] değerleri 1..5 aralığındadır; 0 henüz seçilmediğini gösterir.
 */
@Serializable
data class MacRaporu(
    val macAnahtari: String,
    val puan: Int = 0,
    val zorluk: Int = 0,
    val teknikFaul: Int = 0,
    val sportmenlikDisi: Int = 0,
    val diskalifiye: Int = 0,
    val oyunKurallariNotlari: String = "",
    val iletisimNotu: String = "",
    val gelisimHedefi: String = "",
    val tamamlandi: Boolean = false,
    val guncellemeMs: Long = 0L,
) {
    val puanSeciliMi: Boolean get() = puan in MIN_DERECE..MAX_DERECE
    val zorlukSeciliMi: Boolean get() = zorluk in MIN_DERECE..MAX_DERECE

    val bosMu: Boolean
        get() = !puanSeciliMi &&
            !zorlukSeciliMi &&
            teknikFaul == 0 &&
            sportmenlikDisi == 0 &&
            diskalifiye == 0 &&
            oyunKurallariNotlari.isBlank() &&
            iletisimNotu.isBlank() &&
            gelisimHedefi.isBlank() &&
            !tamamlandi

    /** Değerleri güvenli aralıklara ([1..5] veya 0, sayımlar ≥ 0) sabitler. */
    fun normalizeEt(): MacRaporu = copy(
        puan = if (puan in MIN_DERECE..MAX_DERECE) puan else 0,
        zorluk = if (zorluk in MIN_DERECE..MAX_DERECE) zorluk else 0,
        teknikFaul = teknikFaul.coerceAtLeast(0),
        sportmenlikDisi = sportmenlikDisi.coerceAtLeast(0),
        diskalifiye = diskalifiye.coerceAtLeast(0),
    )

    companion object {
        const val MIN_DERECE = 1
        const val MAX_DERECE = 5
    }
}

/**
 * Bir maça ait görev notu ve maç sonu raporunu birlikte tutan değişmez kapsayıcı.
 */
@Serializable
data class MacNotlari(
    val macAnahtari: String,
    val not: MacNotu? = null,
    val rapor: MacRaporu? = null,
) {
    val icerikVarMi: Boolean
        get() = (not != null && !not.bosMu) || (rapor != null && !rapor.bosMu)
}

/**
 * `mac-notlari.json` dosyasının kök şeması.
 */
@Serializable
data class MacNotlariArsivi(
    val surum: Int = 1,
    val kayitlar: Map<String, MacNotlari> = emptyMap(),
)
