package com.flugel.duduk.domain

import com.flugel.duduk.data.model.ArsivMaci
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * RFC 5545 uyumlu VCALENDAR (.ics) üreticisi.
 *
 * Özellikler:
 * - Sabit UTC+3 (`Europe/Istanbul`, `+0300`, `TZNAME:+03`) `VTIMEZONE` bloğu.
 * - Her etkinlik için benzersiz `UID=<macAnahtari>@duduk`.
 * - Saati bilinen maçlar `DTSTART;TZID=Europe/Istanbul` ve `+2` saat `DTEND`.
 * - Saati olmayan maçlar `VALUE=DATE` tüm gün etkinliği (`DTEND` ertesi gün, RFC 5545 §3.6.1).
 * - RFC 5545 metin kaçışı (`\\`, `\,`, `\;`, `\n`).
 * - UTF-8 oktet sınırına göre 75 oktette satır katlama (çok baytlı Türkçe karakterleri bölmeden) ve `CRLF` (`\r\n`) satır sonları.
 */
object IcsUretici {
    const val CRLF: String = "\r\n"
    const val MAX_OKTET: Int = 75
    const val TZID_ISTANBUL: String = "Europe/Istanbul"
    const val PRODID: String = "-//Flugel//Duduk//TR"

    private val ICS_TARIH_BICIMI: DateTimeFormatter = DateTimeFormatter.BASIC_ISO_DATE
    private val ICS_TARIH_SAAT_BICIMI: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private val ICS_UTC_ZAMAN_BICIMI: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

    /**
     * Verilen maç listesinden RFC 5545 VCALENDAR metni üretir.
     * Etkin olmayan (`kaldirildi` veya `yerineGelen` dolu) ya da tarihi geçersiz kayıtlar dışlanır;
     * aynı `anahtar` değerine sahip tekrarlar tekilleştirilir.
     */
    fun uret(
        maclar: Collection<ArsivMaci>,
        kullaniciAdi: String = "",
        uretimZamani: Instant = Instant.now(),
    ): String {
        val siraliMaclar = maclar.asSequence()
            .filter { it.etkin && TakvimHesaplayici.tarihAyristir(it.date) != null }
            .distinctBy { it.anahtar }
            .sortedWith(
                compareBy<ArsivMaci> { it.date.trim() }
                    .thenBy { it.time.isBlank() }
                    .thenBy { it.time.trim() }
                    .thenBy { it.matchNumber }
                    .thenBy { it.anahtar },
            )
            .toList()

        val dtStamp = ICS_UTC_ZAMAN_BICIMI.format(uretimZamani)
        val satirlar = mutableListOf<String>()

        satirlar += "BEGIN:VCALENDAR"
        satirlar += "VERSION:2.0"
        satirlar += "PRODID:$PRODID"
        satirlar += "CALSCALE:GREGORIAN"
        satirlar += "METHOD:PUBLISH"
        satirlar += "X-WR-CALNAME:${metinKacis("Düdük Maç Takvimi")}"
        satirlar += "X-WR-TIMEZONE:$TZID_ISTANBUL"

        // Sabit UTC+3 Türkiye zaman dilimi tanımı
        satirlar += "BEGIN:VTIMEZONE"
        satirlar += "TZID:$TZID_ISTANBUL"
        satirlar += "X-LIC-LOCATION:$TZID_ISTANBUL"
        satirlar += "BEGIN:STANDARD"
        satirlar += "TZOFFSETFROM:+0300"
        satirlar += "TZOFFSETTO:+0300"
        satirlar += "TZNAME:+03"
        satirlar += "DTSTART:19700101T000000"
        satirlar += "END:STANDARD"
        satirlar += "END:VTIMEZONE"

        for (mac in siraliMaclar) {
            val tarih = TakvimHesaplayici.tarihAyristir(mac.date) ?: continue
            val saat = saatAyristir(mac.time)
            val temizUid = mac.anahtar.replace("\r", "").replace("\n", "")

            satirlar += "BEGIN:VEVENT"
            satirlar += "UID:$temizUid@duduk"
            satirlar += "DTSTAMP:$dtStamp"

            if (saat != null) {
                val baslangic = LocalDateTime.of(tarih, saat)
                val bitis = baslangic.plusHours(2)
                satirlar += "DTSTART;TZID=$TZID_ISTANBUL:${baslangic.format(ICS_TARIH_SAAT_BICIMI)}"
                satirlar += "DTEND;TZID=$TZID_ISTANBUL:${bitis.format(ICS_TARIH_SAAT_BICIMI)}"
            } else {
                satirlar += "DTSTART;VALUE=DATE:${tarih.format(ICS_TARIH_BICIMI)}"
                satirlar += "DTEND;VALUE=DATE:${tarih.plusDays(1).format(ICS_TARIH_BICIMI)}"
            }

            satirlar += "SUMMARY:${metinKacis(ozetMetni(mac))}"

            val salon = mac.hall.trim()
            if (salon.isNotEmpty()) {
                satirlar += "LOCATION:${metinKacis(salon)}"
            }

            val aciklama = aciklamaMetni(mac, kullaniciAdi)
            if (aciklama.isNotEmpty()) {
                satirlar += "DESCRIPTION:${metinKacis(aciklama)}"
            }

            satirlar += "END:VEVENT"
        }

        satirlar += "END:VCALENDAR"

        return buildString(satirlar.size * 64) {
            for (satir in satirlar) {
                append(satirKatla(satir))
                append(CRLF)
            }
        }
    }

    /**
     * Tüm arşiv maçlarından önce [kullaniciAdi]'nın görevli olduğu etkin maçları süzer ve `.ics` metni üretir.
     */
    fun kullaniciMaclarindanUret(
        tumMaclar: Collection<ArsivMaci>,
        kullaniciAdi: String,
        uretimZamani: Instant = Instant.now(),
    ): String = uret(
        maclar = TakvimHesaplayici.kullaniciMaclari(tumMaclar, kullaniciAdi),
        kullaniciAdi = kullaniciAdi,
        uretimZamani = uretimZamani,
    )

    /**
     * RFC 5545 §3.3.11 TEXT kaçış kurallarını uygular:
     * ters eğik çizgi, noktalı virgül, virgül ve satır sonlarını kaçırır.
     */
    fun metinKacis(deger: String): String {
        if (deger.isEmpty()) return ""
        val normalSatirSonu = deger
            .replace("\r\n", "\n")
            .replace("\r", "\n")
        val sonuc = StringBuilder(normalSatirSonu.length + 8)
        for (c in normalSatirSonu) {
            when (c) {
                '\\' -> sonuc.append("\\\\")
                ';' -> sonuc.append("\\;")
                ',' -> sonuc.append("\\,")
                '\n' -> sonuc.append("\\n")
                else -> sonuc.append(c)
            }
        }
        return sonuc.toString()
    }

    /**
     * RFC 5545 §3.1 satır katlama:
     * Bir içerik satırını UTF-8 bayt (oktet) uzunluğu [maxOktet] (varsayılan 75) sınırını aşmayacak
     * biçimde katlar; devam satırları `CRLF + ' '` ile başlar. Çok baytlı UTF-8 karakterler ortadan bölünmez.
     */
    fun satirKatla(satir: String, maxOktet: Int = MAX_OKTET): String {
        val sinir = maxOktet.coerceAtLeast(5)
        if (satir.toByteArray(Charsets.UTF_8).size <= sinir) return satir

        val sonuc = StringBuilder(satir.length + 16)
        var mevcutOktet = 0
        var i = 0
        while (i < satir.length) {
            val kodNoktasi = satir.codePointAt(i)
            val karakterSayisi = Character.charCount(kodNoktasi)
            val oktet = utf8OktetSayisi(kodNoktasi)

            if (mevcutOktet > 0 && mevcutOktet + oktet > sinir) {
                sonuc.append(CRLF)
                sonuc.append(' ')
                mevcutOktet = 1 // Devam satırı başındaki boşluk 1 oktet yer kaplar.
            }

            sonuc.append(satir, i, i + karakterSayisi)
            mevcutOktet += oktet
            i += karakterSayisi
        }
        return sonuc.toString()
    }

    /** `"HH:mm"` veya `"HH:mm:ss"` biçimindeki maç saatini ayrıştırır; saatsiz/geçersizse null döner. */
    fun saatAyristir(saatMetni: String): LocalTime? = runCatching {
        val temiz = saatMetni.trim()
        if (temiz.isEmpty()) return null
        val parcalar = temiz.split(':')
        if (parcalar.size < 2 || parcalar.size > 3) return null
        val saat = parcalar[0].toInt()
        val dakika = parcalar[1].toInt()
        val saniye = if (parcalar.size == 3) parcalar[2].toInt() else 0
        LocalTime.of(saat, dakika, saniye)
    }.getOrNull()

    private fun ozetMetni(mac: ArsivMaci): String {
        val ev = mac.teamA.trim()
        val dep = mac.teamB.trim()
        return when {
            ev.isNotEmpty() && dep.isNotEmpty() -> "$ev - $dep"
            ev.isNotEmpty() -> ev
            dep.isNotEmpty() -> dep
            mac.matchNumber.isNotBlank() -> "Maç ${mac.matchNumber.trim()}"
            else -> "Basketbol Maçı"
        }
    }

    private fun aciklamaMetni(mac: ArsivMaci, kullaniciAdi: String): String {
        val parcalar = mutableListOf<String>()
        val lig = buildString {
            append(mac.league.ifBlank { mac.matchType }.trim())
            if (!mac.grup.isNullOrBlank()) {
                if (isNotEmpty()) append(" · ")
                append("Grup ${mac.grup.trim()}")
            }
        }
        if (lig.isNotEmpty()) {
            parcalar += "Lig: $lig"
        }

        if (kullaniciAdi.isNotBlank()) {
            val poz = mac.hakemPozisyonu(kullaniciAdi)
            val masa = mac.masadaMi(kullaniciAdi)
            val rol = when {
                poz != null && masa -> "$poz. Hakem & Masa"
                poz != null -> "$poz. Hakem"
                masa -> "Masa Görevlisi"
                else -> null
            }
            if (rol != null) {
                parcalar += "Rol: $rol"
            }
        }

        if (mac.matchNumber.isNotBlank()) {
            parcalar += "Maç No: ${mac.matchNumber.trim()}"
        }

        val hakemler = mac.hakemListesi
        if (hakemler.isNotEmpty()) {
            parcalar += "Hakemler: ${hakemler.joinToString(", ")}"
        }

        val skor = mac.skor
        if (skor != null) {
            parcalar += if (skor.hukmen) {
                "Skor: ${skor.ev} - ${skor.deplasman} (Hükmen)"
            } else {
                "Skor: ${skor.ev} - ${skor.deplasman}"
            }
        }

        return parcalar.joinToString("\n")
    }

    private fun utf8OktetSayisi(kodNoktasi: Int): Int = when {
        kodNoktasi <= 0x7F -> 1
        kodNoktasi <= 0x7FF -> 2
        kodNoktasi <= 0xFFFF -> 3
        else -> 4
    }
}
