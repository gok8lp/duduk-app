package com.flugel.duduk.domain

import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import java.time.LocalDateTime

data class HakemGecmisGelecekProfili(
    val gecmis: List<ArsivMaci>,
    val gelecek: List<ArsivMaci>,
    val aylik: Map<String, Int>,
    val ligler: Map<String, Int>,
    val roller: Map<String, Int>,
)

object HakemProfilHesaplayici {
    fun hesapla(maclar: Collection<ArsivMaci>, ad: String, simdi: LocalDateTime): HakemGecmisGelecekProfili {
        val benim = maclar.filter { it.etkin && it.gorevliMi(ad) }
        val gecmis = benim.filter {
            it.skor != null || HatirlatmaHesaplayici.macZamani(it)?.isBefore(simdi) == true
        }.sortedByDescending { it.date + " " + it.time }
        val gelecek = benim.filter {
            it.skor == null && HatirlatmaHesaplayici.macZamani(it)?.isBefore(simdi) == false
        }.sortedBy { it.date + " " + it.time }
        return HakemGecmisGelecekProfili(
            gecmis, gelecek,
            gecmis.groupingBy { it.date.take(7) }.eachCount().toSortedMap(),
            gecmis.groupingBy { it.league.ifBlank { it.matchType } }.eachCount()
                .entries.sortedByDescending { it.value }.associate { it.key to it.value },
            gecmis.groupingBy { it.hakemPozisyonu(ad)?.let { p -> "$p. Hakem" } ?: "Masa" }.eachCount(),
        )
    }
}
