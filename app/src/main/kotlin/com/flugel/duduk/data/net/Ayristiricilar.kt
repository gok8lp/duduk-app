package com.flugel.duduk.data.net

import com.flugel.duduk.data.model.AbGun
import com.flugel.duduk.data.model.AssignrAtama
import com.flugel.duduk.data.model.Kulup
import com.flugel.duduk.data.model.PayloadSayfa
import com.flugel.duduk.data.model.Salon
import com.flugel.duduk.data.model.SezonTakimi
import com.flugel.duduk.data.model.TbfFaaliyet
import com.flugel.duduk.data.model.TbfMac
import com.flugel.duduk.data.model.TbfPuanGrubu
import com.flugel.duduk.data.model.TbfZarf
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Kaynak şemaları değişebilir: bilinmeyen alanları yok say, null'ları varsayılana çevir. */
val DudukJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    explicitNulls = false
    encodeDefaults = true
}

/** Ayrıştırma hatası: kaynak biçimi beklenenden farklı. Çağıran taraf son başarılı veriyle devam eder. */
class AyristirmaHatasi(mesaj: String, neden: Throwable? = null) : Exception(mesaj, neden)

private inline fun <T> sarmala(kaynak: String, blok: () -> T): T =
    try {
        blok()
    } catch (e: AyristirmaHatasi) {
        throw e
    } catch (e: Exception) {
        throw AyristirmaHatasi("$kaynak ayrıştırılamadı: ${e.message}", e)
    }

object AssignrAyristirici {
    private val liste = ListSerializer(AssignrAtama.serializer())

    /** `recent-weeks` ve `recent-weeks/masa` gövdesi. */
    fun atamalar(govde: String): List<AssignrAtama> = sarmala("assignr atamaları") {
        DudukJson.decodeFromString(liste, govde)
    }

    fun salonlar(govde: String): List<Salon> = sarmala("assignr salonları") {
        DudukJson.decodeFromString(ListSerializer(Salon.serializer()), govde)
    }
}

/**
 * ankarabasket ana sayfası: HTML'deki `self.__next_f.push([1,"…"])` parçaları birleştirilir (RSC flight),
 * içinden `"days":[ … ]` dizisi köşeli parantez dengelenerek kesilir (docs §2.1, flight_ayristir.py).
 */
object AnkarabasketAyristirici {
    private const val PUSH_BASI = "self.__next_f.push([1,\""
    private const val ANAHTAR = "\"days\":"

    /**
     * Python referansındaki `self\.__next_f\.push\(\[1,("(?:[^"\\]|\\.)*")\]\)` regex'inin elle yazılmış karşılığı.
     * (Java regex motoru bu deseni uzun parçalarda özyinelemeyle işleyip StackOverflowError veriyor.)
     */
    fun flight(html: String): String = buildString {
        var i = html.indexOf(PUSH_BASI)
        while (i >= 0) {
            val tirnak = i + PUSH_BASI.length - 1
            var j = tirnak + 1
            var kacis = false
            while (j < html.length) {
                val c = html[j]
                if (kacis) kacis = false
                else if (c == '\\') kacis = true
                else if (c == '"') break
                j++
            }
            if (j < html.length && html.startsWith("])", j + 1)) {
                append(DudukJson.decodeFromString<String>(html.substring(tirnak, j + 1)))
            }
            i = html.indexOf(PUSH_BASI, j)
        }
    }

    fun gunler(html: String): List<AbGun> = sarmala("ankarabasket ana sayfası") {
        val akis = flight(html)
        if (akis.isEmpty()) throw AyristirmaHatasi("ankarabasket: flight yükü bulunamadı")
        DudukJson.decodeFromString(ListSerializer(AbGun.serializer()), daysDizisi(akis))
    }

    /** Flight metninde `"days":[` ile başlayan ilk dengeli diziyi döndürür. */
    internal fun daysDizisi(akis: String): String {
        var ara = 0
        while (true) {
            val i = akis.indexOf(ANAHTAR, ara)
            if (i < 0) throw AyristirmaHatasi("ankarabasket: \"days\" dizisi bulunamadı")
            var bas = i + ANAHTAR.length
            while (bas < akis.length && akis[bas].isWhitespace()) bas++
            if (bas < akis.length && akis[bas] == '[') {
                val son = eslesenKapanis(akis, bas)
                if (son > bas) return akis.substring(bas, son + 1)
            }
            ara = i + 1
        }
    }

    /** `[` ile başlayan dizinin kapanış indeksini bulur; metin içindeki köşeli parantezleri ve kaçışları atlar. -1: bulunamadı. */
    internal fun eslesenKapanis(s: String, bas: Int): Int {
        var derinlik = 0
        var metinde = false
        var kacis = false
        for (i in bas until s.length) {
            val c = s[i]
            if (metinde) {
                when {
                    kacis -> kacis = false
                    c == '\\' -> kacis = true
                    c == '"' -> metinde = false
                }
                continue
            }
            when (c) {
                '"' -> metinde = true
                '[', '{' -> derinlik++
                ']', '}' -> {
                    derinlik--
                    if (derinlik == 0) return i
                }
            }
        }
        return -1
    }
}

object TbfAyristirici {
    private fun <T> zarf(govde: String, ser: kotlinx.serialization.KSerializer<T>, ad: String): T? = sarmala("TBF $ad") {
        val z = DudukJson.decodeFromString(TbfZarf.serializer(ser), govde)
        if (!z.isSuccess && z.data == null) throw AyristirmaHatasi("TBF $ad: isSuccess=false (${z.message})")
        z.data
    }

    fun maclar(govde: String): List<TbfMac> =
        zarf(govde, ListSerializer(TbfMac.serializer()), "maçlar").orEmpty()

    fun puanDurumu(govde: String): List<TbfPuanGrubu> =
        zarf(govde, ListSerializer(TbfPuanGrubu.serializer()), "puan durumu").orEmpty()

    fun faaliyetler(govde: String): List<TbfFaaliyet> =
        zarf(govde, ListSerializer(TbfFaaliyet.serializer()), "lig kataloğu").orEmpty()
}

/** Gömülü Payload kataloğu (season-teams, clubs). Çalışma sırasında ankarabasket /api çağrılmaz (robots.txt). */
object KatalogAyristirici {
    fun sezonTakimlari(govde: String): List<SezonTakimi> = sarmala("season-teams") {
        DudukJson.decodeFromString(PayloadSayfa.serializer(SezonTakimi.serializer()), govde).docs
    }

    fun kulupler(govde: String): List<Kulup> = sarmala("clubs") {
        DudukJson.decodeFromString(PayloadSayfa.serializer(Kulup.serializer()), govde).docs
    }
}
