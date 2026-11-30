package com.flugel.duduk.data.model

/**
 * Hakem adı karşılaştırma.
 *
 * - [anahtar]: assignr adları BÜYÜK HARF; gruplama/dizinleme için tr-TR büyük harf + tek boşluk (docs §1.1).
 *   Hakem listesi, takım ve salon dizinleri bu birebir anahtarla çalışmaya devam eder.
 * - [ayniKisi]: "bu ad kullanıcının kendisi mi?" sorusu için toleranslı eşleştirme. Kaynaklarda (assignr,
 *   ankarabasket, TBF) ad zaman zaman yanlış girilir (ör. "AHMET GÖKALP AKSU"); bu durumda maç kullanıcıdan
 *   kaybolmasın diye:
 *   1. Türkçe harfler ASCII'ye katlanır (Ö→O, İ/ı→I, Ş→S …), noktalama boşluğa çevrilir, büyük/küçük harf farkı yok sayılır.
 *   2. Küçük yazım hatası: kelime sayısı aynı, her kelimede en çok 1 harf farkı (yalnız ≥4 harfli kelimelerde),
 *      toplamda 3+ kelimeli adlarda en çok 2, 2 kelimeli adlarda en çok 1 harf farkı.
 *   3. Soyad hatası: kullanıcının adı en az ad + ikinci ad + soyad (3+ kelime) ise ve ad/ikinci ad(lar) birebir
 *      aynıysa, soyadlar arasında en çok 2 harf farkı (Levenshtein) kabul edilir ("GÖKSU" ↔ "AKSU").
 *   4. Kullanıcının ayarladığı alternatif yazımlar ([takmaAdlariAyarla]) katlanmış hâlde birebir eşleşirse.
 *   Yanlış pozitifi önlemek için kelime sayısı farklı adlar (ör. ikinci adı eksik "AHMET GÖKSU") yalnız
 *   alternatif listesine yazılırsa eşleşir.
 */
object AdKarsilastirma {

    /** Varsayılan alternatif yazımlar: bilinen hatalı kayıt (soyad "AKSU" girilmiş maç). */
    val VARSAYILAN_TAKMA_ADLAR: List<String> = listOf("AHMET GÖKALP AKSU")

    @Volatile
    private var takmaAdlar: List<String> = VARSAYILAN_TAKMA_ADLAR

    /*
     * Performans (v0.4.1): Maçlarım/istatistik her maçta her hakem adını katlıyordu; eski sürümde her çağrı
     * `uppercase(tr)` (ICU) + iki `Regex` (ICU, JNI) çalıştırıyordu ve soğuk açılışta ana iş parçacığının ~%70'ini
     * yiyordu (simpleperf, 2026-11-24). Şimdi tek geçişli döngü + sınırlı önbellek; çıktı eskisiyle birebir aynı
     * (AdKarsilastirmaTest'te eski uygulamayla karşılaştırılır).
     */
    private const val ONBELLEK_SINIRI = 4096
    private val anahtarOnbellegi = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val katlaOnbellegi = java.util.concurrent.ConcurrentHashMap<String, String>()

    private fun onbellekli(harita: java.util.concurrent.ConcurrentHashMap<String, String>, ad: String, hesapla: (String) -> String): String {
        harita[ad]?.let { return it }
        val sonuc = hesapla(ad)
        if (harita.size >= ONBELLEK_SINIRI) harita.clear()
        harita[ad] = sonuc
        return sonuc
    }

    /** Java `\s` kümesi (Regex("\\s+") ile aynı): boşluk, \t, \n, \u000B, \f, \r. */
    private fun regexBoslugu(c: Char): Boolean =
        c == ' ' || c == '\t' || c == '\n' || c == '\u000B' || c == '\u000C' || c == '\r'

    /** Baştaki/sondaki boşlukları atar, aradaki boşluk dizilerini tek " " yapar ([bosluk] ölçütüyle). */
    private inline fun tekBosluk(metin: CharSequence, bosluk: (Char) -> Boolean): String {
        val b = StringBuilder(metin.length)
        var bekleyenBosluk = false
        for (c in metin) {
            if (bosluk(c)) {
                if (b.isNotEmpty()) bekleyenBosluk = true
            } else {
                if (bekleyenBosluk) { b.append(' '); bekleyenBosluk = false }
                b.append(c)
            }
        }
        return b.toString()
    }

    fun anahtar(ad: String): String = onbellekli(anahtarOnbellegi, ad) {
        // Eski: ad.trim().uppercase(TR).replace(\s+, " "). trim() Kotlin'de ≤ ' ' ve Unicode boşluklarını da atar.
        tekBosluk(it.trim().uppercase(TR), ::regexBoslugu)
    }

    /** Türkçe karakterleri katlanmış, yalnız A-Z/0-9 ve tek boşluktan oluşan biçim. */
    fun katla(ad: String): String = onbellekli(katlaOnbellegi, ad) { katlaHesapla(anahtar(it)) }

    private fun katlaHesapla(buyuk: String): String {
        val b = StringBuilder(buyuk.length)
        for (c in buyuk) {
            val k = when (c) {
                'Ç' -> 'C'
                'Ğ' -> 'G'
                'İ', 'I', 'Î', 'Ì', 'Í' -> 'I'
                'Ö', 'Ô', 'Ò', 'Ó' -> 'O'
                'Ş' -> 'S'
                'Ü', 'Û', 'Ù', 'Ú' -> 'U'
                'Â', 'À', 'Á', 'Ä' -> 'A'
                'Ê', 'È', 'É', 'Ë' -> 'E'
                else -> if (c in 'A'..'Z' || c in '0'..'9') c else ' '
            }
            b.append(k)
        }
        // Eski: toString().trim().replace(\s+, " "); bu noktada yalnız ' ' boşluk olabilir.
        return tekBosluk(b) { it == ' ' }
    }

    /** Kullanıcının adı için kabul edilecek alternatif yazımlar (ayarlardan beslenir). */
    fun takmaAdlariAyarla(liste: Collection<String>) {
        takmaAdlar = liste.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    fun takmaAdlar(): List<String> = takmaAdlar

    /**
     * [ben] kullanıcının (ayarlardaki) adı, [aday] kaynaktaki yazım. Aynı kişiyse true.
     * [alternatifler] verilmezse ayarlardaki alternatif yazımlar kullanılır.
     */
    fun ayniKisi(ben: String, aday: String, alternatifler: Collection<String> = takmaAdlar): Boolean {
        if (ben.isBlank() || aday.isBlank()) return false
        val a = katla(aday)
        if (a.isEmpty()) return false
        val b = katla(ben)
        if (b.isNotEmpty() && benzer(b, a)) return true
        return alternatifler.any { val t = katla(it); t.isNotEmpty() && t == a }
    }

    /** Birebir (katlanmış) eşitlik; toleranslı eşleşmeden önce tercih edilir. */
    fun tamEsit(ben: String, aday: String): Boolean {
        if (ben.isBlank() || aday.isBlank()) return false
        return katla(ben) == katla(aday)
    }

    private fun benzer(b: String, a: String): Boolean {
        if (b == a) return true
        val bt = b.split(' ')
        val at = a.split(' ')
        if (bt.size != at.size) return false

        // Küçük yazım hatası
        val izin = if (bt.size >= 3) 2 else 1
        var toplam = 0
        var uygun = true
        for (i in bt.indices) {
            val x = bt[i]
            val y = at[i]
            if (x == y) continue
            val d = levenshtein(x, y, 1)
            if (d > 1 || minOf(x.length, y.length) < 4) {
                uygun = false
                break
            }
            toplam += d
        }
        if (uygun && toplam <= izin) return true

        // Ad + ikinci ad aynı, soyad farklı
        if (bt.size >= 3 && bt.subList(0, bt.size - 1) == at.subList(0, at.size - 1)) {
            val s1 = bt.last()
            val s2 = at.last()
            if (minOf(s1.length, s2.length) >= 3 && levenshtein(s1, s2, 2) <= 2) return true
        }
        return false
    }

    /** Levenshtein uzaklığı; [sinir] aşılınca erken çıkar (sinir + 1 döner). */
    internal fun levenshtein(x: String, y: String, sinir: Int = Int.MAX_VALUE): Int {
        if (x == y) return 0
        if (kotlin.math.abs(x.length - y.length) > sinir) return sinir + 1
        var onceki = IntArray(y.length + 1) { it }
        var simdiki = IntArray(y.length + 1)
        for (i in 1..x.length) {
            simdiki[0] = i
            var satirEnKucuk = simdiki[0]
            for (j in 1..y.length) {
                val maliyet = if (x[i - 1] == y[j - 1]) 0 else 1
                simdiki[j] = minOf(onceki[j] + 1, simdiki[j - 1] + 1, onceki[j - 1] + maliyet)
                if (simdiki[j] < satirEnKucuk) satirEnKucuk = simdiki[j]
            }
            if (satirEnKucuk > sinir) return sinir + 1
            val t = onceki
            onceki = simdiki
            simdiki = t
        }
        return onceki[y.length]
    }
}
