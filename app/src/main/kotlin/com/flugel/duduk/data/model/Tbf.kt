package com.flugel.duduk.data.model

import kotlinx.serialization.Serializable
import java.time.LocalDate

/** TBF zarfı: `{ data, isSuccess, message, problemDetails }` (docs §3). */
@Serializable
data class TbfZarf<T>(
    val data: T? = null,
    val isSuccess: Boolean = false,
    val message: String? = null,
)

@Serializable
data class TbfTakim(
    @Serializable(with = EsnekDouble::class) val id: Double = 0.0,
    val name: String = "",
    @Serializable(with = EsnekMetin::class) val logoUrl: String = "",
    @Serializable(with = EsnekMetin::class) val score: String = "",
    val isHome: Boolean = false,
) {
    val skor: Int? get() = score.trim().toIntOrNull()
    val kimlik: Long get() = id.toLong()
}

/** TBF `get-all-matches-for-filter` kaydı (docs §3.3). */
@Serializable
data class TbfMac(
    @Serializable(with = EsnekDouble::class) val matchId: Double,
    @Serializable(with = EsnekDouble::class) val activityId: Double = 0.0,
    @Serializable(with = EsnekMetin::class) val matchDate: String = "",
    @Serializable(with = EsnekMetin::class) val matchDateOnly: String = "",
    @Serializable(with = EsnekMetin::class) val matchTime: String = "",
    @Serializable(with = EsnekMetin::class) val week: String = "",
    val homeTeam: TbfTakim = TbfTakim(),
    val awayTeam: TbfTakim = TbfTakim(),
    @Serializable(with = EsnekDouble::class) val matchStatusId: Double = 0.0,
    @Serializable(with = EsnekMetin::class) val salonAdi: String = "",
    @Serializable(with = EsnekMetin::class) val matchCode: String = "",
) {
    val kimlik: Long get() = matchId.toLong()
    val faaliyetId: Long get() = activityId.toLong()
    val durum: Int get() = matchStatusId.toInt()

    /** Oynanmamış maçlarda alan "10. Hafta" gibi metin taşır → null. */
    val tarih: LocalDate?
        get() = if (ISO_TARIH.containsMatchIn(matchDateOnly)) {
            runCatching { LocalDate.parse(matchDateOnly.take(10)) }.getOrNull()
        } else if (ISO_TARIH.containsMatchIn(matchDate)) {
            runCatching { LocalDate.parse(matchDate.take(10)) }.getOrNull()
        } else null

    /** "HH:MM" ya da null. */
    val saat: String? get() = matchTime.trim().takeIf { SAAT.matches(it) }

    val hukmen: Boolean get() = durum in HUKMEN_DURUMLARI

    /** Statüye körü körüne güvenme (docs §3.3): iki skor dolu ve tarih ISO ise oynanmış say. */
    val oynandi: Boolean get() = tarih != null && homeTeam.skor != null && awayTeam.skor != null

    companion object {
        private val ISO_TARIH = Regex("""^\d{4}-\d{2}-\d{2}""")
        private val SAAT = Regex("""^\d{2}:\d{2}$""")
        val HUKMEN_DURUMLARI = setOf(8, 9, 13, 14)
    }
}

/** TBF `get-standings-table` grup kaydı (docs §3.4). */
@Serializable
data class TbfPuanGrubu(
    val grup: String = "",
    val weeksByGroup: List<String> = emptyList(),
    val standings: List<TbfPuanSatiri> = emptyList(),
)

@Serializable
data class TbfPuanSatiri(
    @Serializable(with = EsnekDouble::class) val takimIslemId: Double = 0.0,
    @Serializable(with = EsnekDouble::class) val faaliyetAltAlanId: Double = 0.0,
    val takimAdi: String = "",
    val grup: String = "",
    @Serializable(with = EsnekInt::class) val hafta: Int = 0,
    @Serializable(with = EsnekInt::class) val sira: Int = 0,
    @Serializable(with = EsnekInt::class) val o: Int = 0,
    @Serializable(with = EsnekInt::class) val g: Int = 0,
    @Serializable(with = EsnekInt::class) val m: Int = 0,
    @Serializable(with = EsnekInt::class) val a: Int = 0,
    @Serializable(with = EsnekInt::class) val y: Int = 0,
    @Serializable(with = EsnekInt::class) val puan: Int = 0,
    @Serializable(with = EsnekMetin::class) val toA: String = "",
    @Serializable(with = EsnekInt::class) val ihrac: Int = 0,
    @Serializable(with = EsnekMetin::class) val teamLogo: String = "",
) {
    val takimKimlik: Long get() = takimIslemId.toLong()
    /** Toplam averaj; toA boşsa atılan−yenen. */
    val averaj: Int get() = toA.trim().toDoubleOrNull()?.toInt() ?: (a - y)
}

/** TBF `filters-results` lig kataloğu kaydı (docs §3.1). */
@Serializable
data class TbfFaaliyet(
    @Serializable(with = EsnekDouble::class) val faaliyetId: Double,
    val sezonAdi: String = "",
    @Serializable(with = EsnekDouble::class) val seasonId: Double = 0.0,
    val faaliyetAdi: String = "",
    val yasGrubu: String = "",
    val cinsiyet: String = "",
    val il: String = "",
) {
    val kimlik: Long get() = faaliyetId.toLong()
}
