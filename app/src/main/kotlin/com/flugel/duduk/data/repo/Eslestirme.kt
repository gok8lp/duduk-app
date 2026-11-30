package com.flugel.duduk.data.repo

import com.flugel.duduk.data.model.TbfFaaliyet
import com.flugel.duduk.data.model.TbfMac
import com.flugel.duduk.data.model.TbfPuanGrubu
import com.flugel.duduk.data.model.TbfPuanSatiri
import java.time.LocalDate

/** assignr lig adının parçaları: "U 14 ERKEK B" → taban "U 14 ERKEK", sev "B". */
data class LigAdi(
    val taban: String,
    val sev: String?,
    val onEleme: Boolean,
    /** "U14", "U21", "BUYUKLER" … (fold edilmiş) ya da null. */
    val yas: String?,
    /** "ERKEK" / "KADIN" ya da null. */
    val cinsiyet: String?,
) {
    companion object {
        private val BOSLUK = Regex("""\s+""")
        private val U_YAS = Regex("""^U\s*(\d+)\b""")

        fun ayristir(lig: String): LigAdi {
            var s = Normalizasyon.fold(lig).replace(BOSLUK, " ").trim()
            val onEleme = s.contains("ON ELEME")
            s = s.replace("ON ELEME", " ").replace(BOSLUK, " ").trim()
            val parca = s.split(' ')
            val sev = parca.lastOrNull()?.takeIf { parca.size >= 2 && it.length == 1 && it[0] in 'A'..'D' }
            val taban = (if (sev != null) parca.dropLast(1) else parca).joinToString(" ")
            val yas = U_YAS.find(taban)?.let { "U" + it.groupValues[1] }
                ?: if (taban.startsWith("BUYUK")) "BUYUKLER" else null
            val cinsiyet = when {
                taban.contains("ERKEK") -> "ERKEK"
                taban.contains("KIZ") || taban.contains("KADIN") -> "KADIN"
                else -> null
            }
            // Ekranda gösterilecek taban: orijinal yazımla (son harf atılmış)
            val orijinal = lig.trim().replace(BOSLUK, " ")
            val gosterimTaban = if (sev != null && orijinal.length > 2) orijinal.dropLast(2).trim() else orijinal
            return LigAdi(gosterimTaban, sev, onEleme, yas, cinsiyet)
        }
    }

    /** Ücret tablosu ve istatistikte kullanılan kategori: sev harfi ve "ÖN ELEME" olmadan taban. */
    val kategori: String get() = taban.replace(Regex("""\s*ÖN ELEME""", RegexOption.IGNORE_CASE), "").trim()
}

/**
 * assignr lig adını TBF faaliyetine bağlar (docs §4). Lig listesi sabit kodlanmaz: TBF lig kataloğundaki
 * yaş grubu + cinsiyet + "Ön Eleme" bilgisinden çözülür; katalog güncellendikçe yeni ligler kendiliğinden eşleşir.
 */
class LigCozucu(private val faaliyetler: List<TbfFaaliyet>) {

    private fun yasAnahtari(yasGrubu: String): String {
        val f = Normalizasyon.fold(yasGrubu).replace(" ", "")
        return when {
            f.startsWith("BUYUK") -> "BUYUKLER"
            f.startsWith("UMIT") -> "UMITLER"
            else -> f
        }
    }

    private fun cinsiyetAnahtari(c: String): String =
        if (Normalizasyon.fold(c).startsWith("ERKEK")) "ERKEK" else "KADIN"

    /** Yalnız BÖLGE (resmî yerel lig) TBF'de karşılık bulur; diğer türlerin skor/puan kaynağı yok (docs §4). */
    fun faaliyet(matchType: String, league: String): TbfFaaliyet? {
        if (Normalizasyon.fold(matchType) != "BOLGE") return null
        val l = LigAdi.ayristir(league)
        val yas = l.yas ?: return null
        val cins = l.cinsiyet ?: return null
        // U21 = TBF "Ümit Erkekler" (docs §4: leagueName "U 21 ERKEK A GRUBU"); boş U21 faaliyeti ikinci aday.
        val yaslar = if (yas == "U21") listOf("UMITLER", "U21") else listOf(yas)
        for (y in yaslar) {
            faaliyetler.firstOrNull { f ->
                yasAnahtari(f.yasGrubu) == y && cinsiyetAnahtari(f.cinsiyet) == cins &&
                    Normalizasyon.fold(f.faaliyetAdi).contains("ON ELEME") == l.onEleme
            }?.let { return it }
        }
        return null
    }

    companion object {
        private val U_BOSLUK = Regex("""U\s*(\d+)""")
        private val BOSLUK = Regex("""\s+""")

        /** TBF grup adını karşılaştırma anahtarına çevirir: "U 14 ERKEK B LİGİ F GRUBU" → "U14 ERKEK B F". */
        fun grupAnahtari(ad: String): String =
            Normalizasyon.fold(ad).replace(U_BOSLUK, "U$1").split(BOSLUK)
                .filter { it.isNotEmpty() && it !in setOf("ANKARA", "LIGI", "GRUBU") }
                .map { when (it) { "ERKEKLER" -> "ERKEK"; "KADINLAR" -> "KADIN"; "KIZLAR" -> "KIZ"; else -> it } }
                .joinToString(" ")

        /** assignr lig + grup için TBF puan grubunu bulur. Tek gruplu liglerde TBF adında grup harfi yoktur. */
        fun puanGrubu(gruplar: List<TbfPuanGrubu>, league: String, grup: String?): TbfPuanGrubu? {
            val lig = grupAnahtari(league)
            val tam = if (grup != null) "$lig ${Normalizasyon.fold(grup)}" else lig
            return gruplar.firstOrNull { grupAnahtari(it.grup) == tam }
                ?: gruplar.firstOrNull { grupAnahtari(it.grup) == lig }
        }

        /** Puan grubunda takımı bulur: önce TBF takım kimliği, sonra ad benzerliği (≥ 0,70). */
        fun takimSatiri(grup: TbfPuanGrubu?, takimAdi: String, tbfTakimId: Long? = null): TbfPuanSatiri? {
            if (grup == null) return null
            tbfTakimId?.let { id -> grup.standings.firstOrNull { it.takimKimlik == id }?.let { return it } }
            return grup.standings.map { it to Normalizasyon.takimBenzerligi(takimAdi, it.takimAdi) }
                .filter { it.second >= 0.70 }.maxByOrNull { it.second }?.first
        }
    }
}

/** Kabul edilen TBF eşleşmesi. */
data class TbfEslesme(val mac: TbfMac, val takimBenzerligi: Double, val slotAyni: Boolean)

/**
 * assignr/ankarabasket maçını TBF maçına bağlar (docs §5.3):
 * adaylar = aynı faaliyette aynı tarihli maçlar; s = min(sim(ev), sim(dep)); slot = saat ve salon anahtarı aynı;
 * puan = s + 0,3·slot. En iyi aday s ≥ 0,70 ya da (slot ve s ≥ 0,45) ise kabul edilir.
 */
object TbfEslestirici {
    const val ESIK = 0.70
    const val SLOT_ESIK = 0.45

    fun eslestir(
        tarih: LocalDate,
        saat: String,
        salon: String,
        evSahibi: String,
        deplasman: String,
        adaylar: List<TbfMac>,
    ): TbfEslesme? {
        var enIyi: Triple<Double, Double, Boolean>? = null
        var enIyiMac: TbfMac? = null
        val salonK = Normalizasyon.salonAnahtari(salon)
        for (x in adaylar) {
            if (x.tarih != tarih) continue
            val s = minOf(
                Normalizasyon.takimBenzerligi(evSahibi, x.homeTeam.name),
                Normalizasyon.takimBenzerligi(deplasman, x.awayTeam.name),
            )
            val slot = x.matchTime == saat && Normalizasyon.salonAnahtari(x.salonAdi) == salonK
            val puan = s + if (slot) 0.3 else 0.0
            if (enIyi == null || puan > enIyi.first) {
                enIyi = Triple(puan, s, slot)
                enIyiMac = x
            }
        }
        val e = enIyi ?: return null
        return if (e.second >= ESIK || (e.third && e.second >= SLOT_ESIK)) TbfEslesme(enIyiMac!!, e.second, e.third) else null
    }
}
