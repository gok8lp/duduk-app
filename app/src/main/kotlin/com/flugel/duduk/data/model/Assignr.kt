package com.flugel.duduk.data.model

import kotlinx.serialization.Serializable

/**
 * assignr `recent-weeks` ve `recent-weeks/masa` kaydı (docs §1.1, §1.2).
 * Hakem ucunda tableOfficial alanları, masa ucunda referee alanları null gelir.
 */
@Serializable
data class AssignrAtama(
    val week: String = "",
    val matchType: String = "",
    val date: String,
    val time: String = "",
    val hall: String = "",
    val league: String = "",
    val groupName: String? = null,
    val matchNumber: String,
    val teamA: String = "",
    val teamB: String = "",
    val referee1: String? = null,
    val referee2: String? = null,
    val referee3: String? = null,
    val tableOfficial1: String? = null,
    val tableOfficial2: String? = null,
    val tableOfficial3: String? = null,
    val tableOfficial4: String? = null,
) {
    /** Sıralı hakem listesi (1. hakem başta). Boş ve null alanlar atlanır; ad sırası korunur. */
    val hakemler: List<String>
        get() = listOf(referee1, referee2, referee3).mapNotNull { it?.trim()?.ifEmpty { null } }

    /** Hakem pozisyonları: 1, 2, 3 → ad (boş olanlar yok). */
    val hakemPozisyonlari: Map<Int, String>
        get() = listOf(referee1, referee2, referee3)
            .mapIndexedNotNull { i, ad -> ad?.trim()?.ifEmpty { null }?.let { (i + 1) to it } }
            .toMap()

    val masaGorevlileri: List<String>
        get() = listOf(tableOfficial1, tableOfficial2, tableOfficial3, tableOfficial4)
            .mapNotNull { it?.trim()?.ifEmpty { null } }

    /** Yerel birincil anahtar: matchNumber tek başına benzersiz değil (ertelenen maç iki kez gelir). */
    val anahtar: String get() = MacAnahtari.olustur(matchNumber, date, time)

    val grup: String? get() = GrupAdi.normalle(groupName, league)
}

/** assignr `venues` kaydı (docs §1.3). */
@Serializable
data class Salon(
    val name: String,
    val aliases: List<String> = emptyList(),
    val lat: Double? = null,
    val lng: Double? = null,
)

object MacAnahtari {
    fun olustur(matchNumber: String, date: String, time: String): String =
        "${matchNumber.trim()}|${date.trim()}|${time.trim()}"
}

/** assignr groupName biçimleri: "F", "Grup D", "-", "AA" (lig adıyla aynı) → "F", "D", null, null. */
object GrupAdi {
    private val GRUP_ON_EKI = Regex("""^\s*GRUP\s+""", RegexOption.IGNORE_CASE)

    fun normalle(ham: String?, lig: String? = null): String? {
        val s = ham?.trim().orEmpty().replace(GRUP_ON_EKI, "").trim()
        if (s.isEmpty() || s == "-" || s == "—") return null
        if (lig != null && s.equals(lig.trim(), ignoreCase = true)) return null
        return s.uppercase(TR)
    }
}

internal val TR: java.util.Locale = java.util.Locale.forLanguageTag("tr-TR")
