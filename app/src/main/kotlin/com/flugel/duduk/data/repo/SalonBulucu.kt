package com.flugel.duduk.data.repo

import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.Salon

/**
 * Salon adı → koordinat. Eşleştirme assignr sayfasıyla aynı: trim → tr büyük harf → çoklu boşluk teke (docs §1.3),
 * `name` ve `aliases` üzerinden.
 */
class SalonBulucu(salonlar: List<Salon>) {
    private val dizin: Map<String, Salon> = buildMap {
        salonlar.forEach { s ->
            put(AdKarsilastirma.anahtar(s.name), s)
            s.aliases.forEach { putIfAbsent(AdKarsilastirma.anahtar(it), s) }
        }
    }

    fun bul(salon: String): Salon? = dizin[AdKarsilastirma.anahtar(salon)]

    companion object {
        /** Harita bağlantısı: koordinat varsa geo URI, yoksa salon adıyla arama. */
        fun haritaUri(salonAdi: String, salon: Salon?): String {
            val lat = salon?.lat
            val lng = salon?.lng
            val ad = java.net.URLEncoder.encode("$salonAdi, Ankara", "UTF-8")
            return if (lat != null && lng != null) "geo:$lat,$lng?q=$lat,$lng(${java.net.URLEncoder.encode(salonAdi, "UTF-8")})"
            else "geo:0,0?q=$ad"
        }

        fun webHaritaUrl(salonAdi: String, salon: Salon?): String {
            val lat = salon?.lat
            val lng = salon?.lng
            return if (lat != null && lng != null) "https://www.google.com/maps/search/?api=1&query=$lat,$lng"
            else "https://www.google.com/maps/search/?api=1&query=" + java.net.URLEncoder.encode("$salonAdi, Ankara", "UTF-8")
        }

        /**
         * Yol tarifi URI'si: koordinat varsa doğrudan navigasyon (`google.navigation:q=lat,lng`),
         * yoksa Google Haritalar web yol tarifi bağlantısı döndürür.
         */
        fun yolTarifiUri(salon: Salon): String = yolTarifiUri(salon.name, salon)

        fun yolTarifiUri(salonAdi: String, salon: Salon?): String {
            val lat = salon?.lat
            val lng = salon?.lng
            return if (lat != null && lng != null) {
                "google.navigation:q=$lat,$lng"
            } else {
                webYolTarifiUrl(salonAdi, salon)
            }
        }

        fun webYolTarifiUrl(salonAdi: String, salon: Salon?): String {
            val lat = salon?.lat
            val lng = salon?.lng
            if (lat != null && lng != null) {
                return "https://www.google.com/maps/dir/?api=1&destination=$lat,$lng"
            }
            val hedef = (salon?.name?.takeIf { it.isNotBlank() } ?: salonAdi)
                .trim()
                .let { if (it.isBlank()) "Ankara" else "$it, Ankara" }
            return "https://www.google.com/maps/dir/?api=1&destination=" +
                java.net.URLEncoder.encode(hedef, "UTF-8")
        }
    }
}
