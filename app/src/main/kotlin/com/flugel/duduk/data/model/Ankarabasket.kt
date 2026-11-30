package com.flugel.duduk.data.model

import kotlinx.serialization.Serializable

/** ankarabasket.org.tr ana sayfasındaki gömülü `days` dizisinin bir günü (docs §2.1). */
@Serializable
data class AbGun(
    val dateKey: String,
    val label: String = "",
    val isToday: Boolean = false,
    val isPast: Boolean = false,
    val matches: List<AbMac> = emptyList(),
)

/** `code` = assignr matchNumber. Ad yazımları assignr ile aynı. */
@Serializable
data class AbMac(
    val league: String = "",
    val group: String? = null,
    val time: String = "",
    val venue: String = "",
    val code: String,
    val home: String = "",
    val away: String = "",
    val homeLogo: String? = null,
    val awayLogo: String? = null,
    val score: AbSkor? = null,
    val forfeit: Boolean = false,
)

@Serializable
data class AbSkor(
    @Serializable(with = EsnekInt::class) val home: Int,
    @Serializable(with = EsnekInt::class) val away: Int,
)

/** Payload `season-teams` kaydı (uygulamaya gömülü katalog; docs §2.4). */
@Serializable
data class SezonTakimi(
    val id: Int,
    val club: Int? = null,
    val placeholder: String? = null,
    val season: String = "",
    val ageCategory: String = "",
    val gender: String = "",
    val league: String = "",
    val group: String? = null,
    val teamName: String? = null,
)

/** Payload `clubs` kaydı (gömülü katalog). */
@Serializable
data class Kulup(
    val id: Int,
    val name: String,
    val slug: String = "",
    val district: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
)

@Serializable
data class PayloadSayfa<T>(val docs: List<T> = emptyList(), val totalDocs: Int = 0)
