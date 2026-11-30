package com.flugel.duduk.data.repo

import java.util.Locale

/**
 * Ad normalleştirme ve benzerlik (docs §5.2). samples/mac-eslesme-testi.py ile aynı davranış:
 * benzerlik oranı Python difflib.SequenceMatcher (Ratcliff/Obershelp) ile birebir hesaplanır.
 */
object Normalizasyon {
    private val CEVIR = mapOf('Ç' to 'C', 'Ğ' to 'G', 'Ö' to 'O', 'Ş' to 'S', 'Ü' to 'U', 'Â' to 'A', 'Î' to 'I', 'Û' to 'U')
    private val HARF_RAKAM_DISI = Regex("""[^A-Z0-9 ]""")
    private val SONEK = Regex("""\(([A-Z])\)\s*$""")
    private val SALON_ATILAN = setOf("SPOR", "SALONU", "KOMPLEKSI", "ANKARA", "BESEVLER")
    private val TAKIM_ATILAN = setOf("SK", "SPOR", "KULUBU", "GSK", "S", "K")
    private val TAKMA_AD = mapOf("GB" to "GLOBAL BASKETBALL", "BASKETBOL" to "BASKETBALL")

    /** İ/ı/i → I, büyük harf (Locale.ROOT), ÇĞÖŞÜ → CGOSU. Türkçe locale ile uppercase kullanılmaz (docs §5.3). */
    fun fold(s: String): String {
        val b = s.replace('İ', 'I').replace('ı', 'I').replace('i', 'I').uppercase(Locale.ROOT)
        return buildString(b.length) { b.forEach { append(CEVIR[it] ?: it) } }
    }

    fun salonAnahtari(salon: String): String =
        HARF_RAKAM_DISI.replace(fold(salon), " ").split(' ').filter { it.isNotEmpty() && it !in SALON_ATILAN }
            .joinToString(" ")

    /** (anahtar, sonek) — sonek "(A)"/"(B)" harfi ya da "". */
    fun takimAnahtari(ad: String): Pair<String, String> {
        val f = fold(ad).trim()
        val sonek = SONEK.find(f)?.groupValues?.get(1).orEmpty()
        val govde = HARF_RAKAM_DISI.replace(SONEK.replace(f, ""), " ")
        val parcalar = govde.split(' ').filter { it.isNotEmpty() }.mapNotNull { t ->
            if (t in TAKIM_ATILAN) null
            else {
                var x = TAKMA_AD[t] ?: t
                if (x.length > 6 && x.endsWith("SPOR")) x = x.dropLast(4)
                x
            }
        }
        return parcalar.joinToString("").replace(" ", "") to sonek
    }

    fun takimBenzerligi(a: String, b: String): Double {
        val (ka, sa) = takimAnahtari(a)
        val (kb, sb) = takimAnahtari(b)
        var ceza = 0.0
        if (sa != sb) {
            if (sa.isNotEmpty() && sb.isNotEmpty()) return 0.0
            ceza = 0.15
        }
        if (ka == kb) return 1.0 - ceza
        var r = oran(ka, kb)
        if (minOf(ka.length, kb.length) >= 4 && (ka in kb || kb in ka)) r = maxOf(r, 0.85)
        return r - ceza
    }

    /** difflib.SequenceMatcher(None, a, b).ratio() — kısa dizilerde (otomatik çöp sezgisi devre dışı) birebir. */
    fun oran(a: String, b: String): Double {
        val t = a.length + b.length
        if (t == 0) return 1.0
        return 2.0 * eslesenKarakter(a, 0, a.length, b, 0, b.length) / t
    }

    private fun eslesenKarakter(a: String, alo: Int, ahi: Int, b: String, blo: Int, bhi: Int): Int {
        if (alo >= ahi || blo >= bhi) return 0
        // En uzun ortak blok; eşitlikte a'da (sonra b'de) en erken olan (difflib find_longest_match sırası).
        var enI = alo
        var enJ = blo
        var enK = 0
        var onceki = IntArray(bhi - blo + 1)
        for (i in alo until ahi) {
            val simdiki = IntArray(bhi - blo + 1)
            for (j in blo until bhi) {
                if (a[i] == b[j]) {
                    val k = onceki[j - blo] + 1
                    simdiki[j - blo + 1] = k
                    if (k > enK) {
                        enI = i - k + 1
                        enJ = j - k + 1
                        enK = k
                    }
                }
            }
            onceki = simdiki
        }
        if (enK == 0) return 0
        return enK +
            eslesenKarakter(a, alo, enI, b, blo, enJ) +
            eslesenKarakter(a, enI + enK, ahi, b, enJ + enK, bhi)
    }
}
