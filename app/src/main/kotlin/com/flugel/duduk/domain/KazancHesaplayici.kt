package com.flugel.duduk.domain

import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.repo.LigAdi
import com.flugel.duduk.data.repo.Normalizasyon
import com.flugel.duduk.data.store.JsonDosyasi
import kotlinx.serialization.Serializable
import java.io.File

@Serializable
enum class GorevRolu { HAKEM, MASA }

/**
 * Kullanıcının düzenleyebildiği ücret tablosunun bir satırı.
 * [tutarTl] == null ise "ücret tanımsız" demektir; kesinlikle 0 TL sayılmaz (Gereksinim 6).
 */
@Serializable
data class UcretKalemi(
    val kod: String,
    val baslik: String,
    val aciklama: String,
    val matchType: String,
    val kategori: String,
    val rol: GorevRolu,
    val tutarTl: Int? = null,
) {
    val tanimsiz: Boolean get() = tutarTl == null
}

@Serializable
data class UcretTablosu(
    val surum: Int = 1,
    val kalemler: List<UcretKalemi> = varsayilanKalemler(),
) {
    fun kalemGuncelle(kod: String, yeniTutarTl: Int?): UcretTablosu =
        copy(kalemler = kalemler.map { if (it.kod == kod) it.copy(tutarTl = yeniTutarTl) else it })

    companion object {
        /**
         * docs §6'daki başlangıç tarifesi:
         * - BÖLGE (resmî yerel lig) tutarı hiçbir açık kaynakta bulunamadı → boş (null = "ücret tanımsız") başlar.
         * - Özel müsabaka tarifesi (2026-2027):
         *   - İl içi kulüp altyapı: hakem 1.700 TL, masa görevlisi 850 TL
         *   - Büyükler erkek: hakem 3.250 TL, masa 1.100 TL
         *   - Büyükler kadın: hakem 2.600 TL, masa 1.100 TL
         *   - Okul sporları (18 yaş altı ½ tarife): hakem 850 TL, masa 425 TL
         */
        fun varsayilanKalemler(): List<UcretKalemi> = listOf(
            // BÖLGE (Yerel Lig) — Ücret tanımsız (null) başlar, sıfır sayılmaz!
            UcretKalemi(
                kod = "BOLGE_ALTYAPI_HAKEM",
                baslik = "BÖLGE · Altyapı (U14/U16/U18/U21) Hakem",
                aciklama = "Resmî yerel lig (GSB İl Müdürlüğü bütçesi — açık kaynakta tutar yok, bordronuzdan giriniz)",
                matchType = "BÖLGE",
                kategori = "ALTYAPI",
                rol = GorevRolu.HAKEM,
                tutarTl = null,
            ),
            UcretKalemi(
                kod = "BOLGE_BUYUK_ERKEK_HAKEM",
                baslik = "BÖLGE · Büyük Erkekler Hakem",
                aciklama = "Resmî yerel lig (ücret tanımsız — bordronuzdan giriniz)",
                matchType = "BÖLGE",
                kategori = "BUYUK_ERKEK",
                rol = GorevRolu.HAKEM,
                tutarTl = null,
            ),
            UcretKalemi(
                kod = "BOLGE_BUYUK_KADIN_HAKEM",
                baslik = "BÖLGE · Büyük Kadınlar Hakem",
                aciklama = "Resmî yerel lig (ücret tanımsız — bordronuzdan giriniz)",
                matchType = "BÖLGE",
                kategori = "BUYUK_KADIN",
                rol = GorevRolu.HAKEM,
                tutarTl = null,
            ),
            UcretKalemi(
                kod = "BOLGE_MASA",
                baslik = "BÖLGE · Masa Görevlisi",
                aciklama = "Resmî yerel lig masa görevi (ücret tanımsız — bordronuzdan giriniz)",
                matchType = "BÖLGE",
                kategori = "GENEL",
                rol = GorevRolu.MASA,
                tutarTl = null,
            ),
            // Özel Müsabaka Tarifesi (docs §6.1 & §6.2)
            UcretKalemi(
                kod = "OZEL_ALTYAPI_HAKEM",
                baslik = "İl İçi Altyapı (AGL vb.) · Hakem",
                aciklama = "2026-2027 Özel Müsabaka Tarifesi: Kulüp altyapı takımları (E/K)",
                matchType = "AGL",
                kategori = "ALTYAPI",
                rol = GorevRolu.HAKEM,
                tutarTl = 1700,
            ),
            UcretKalemi(
                kod = "OZEL_ALTYAPI_MASA",
                baslik = "İl İçi Altyapı (AGL vb.) · Masa Görevlisi",
                aciklama = "2026-2027 Özel Müsabaka Tarifesi: Kulüp altyapı takımları masa görevlisi",
                matchType = "AGL",
                kategori = "ALTYAPI",
                rol = GorevRolu.MASA,
                tutarTl = 850,
            ),
            UcretKalemi(
                kod = "OZEL_BUYUK_ERKEK_HAKEM",
                baslik = "Büyükler Erkek (ABL / Kurum) · Hakem",
                aciklama = "2026-2027 Özel Müsabaka Tarifesi: Büyükler (18+) Erkek",
                matchType = "ABL",
                kategori = "BUYUK_ERKEK",
                rol = GorevRolu.HAKEM,
                tutarTl = 3250,
            ),
            UcretKalemi(
                kod = "OZEL_BUYUK_KADIN_HAKEM",
                baslik = "Büyükler Kadın · Hakem",
                aciklama = "2026-2027 Özel Müsabaka Tarifesi: Büyükler (18+) Kadın",
                matchType = "ABL",
                kategori = "BUYUK_KADIN",
                rol = GorevRolu.HAKEM,
                tutarTl = 2600,
            ),
            UcretKalemi(
                kod = "OZEL_BUYUK_MASA",
                baslik = "Büyükler (ABL / Kurum) · Masa Görevlisi",
                aciklama = "2026-2027 Özel Müsabaka Tarifesi: Büyükler (18+) Masa görevlisi",
                matchType = "ABL",
                kategori = "GENEL",
                rol = GorevRolu.MASA,
                tutarTl = 1100,
            ),
            UcretKalemi(
                kod = "AA_KURUM_HAKEM",
                baslik = "Kurum Turnuvası (AA) · Hakem",
                aciklama = "Büyükler şirketler arası (3.250 TL) veya kamu/STK (1.700 TL) — düzenlenebilir",
                matchType = "AA",
                kategori = "GENEL",
                rol = GorevRolu.HAKEM,
                tutarTl = 3250,
            ),
            UcretKalemi(
                kod = "OKUL_HAKEM",
                baslik = "Okul Sporları (OKUL) · Hakem",
                aciklama = "MEB 18 yaş altı ½ tarife önerisi (1.700 TL × ½ = 850 TL)",
                matchType = "OKUL",
                kategori = "GENEL",
                rol = GorevRolu.HAKEM,
                tutarTl = 850,
            ),
            UcretKalemi(
                kod = "OKUL_MASA",
                baslik = "Okul Sporları (OKUL) · Masa Görevlisi",
                aciklama = "MEB 18 yaş altı ½ tarife önerisi (850 TL × ½ = 425 TL)",
                matchType = "OKUL",
                kategori = "GENEL",
                rol = GorevRolu.MASA,
                tutarTl = 425,
            ),
        )
    }
}

data class MacKazancKaydi(
    val mac: ArsivMaci,
    val rol: GorevRolu,
    val kalem: UcretKalemi?,
    /** null ise ücret tanımsızdır; sıfır sayılmaz! */
    val tutarTl: Int?,
) {
    val ucretTanimsiz: Boolean get() = tutarTl == null
}

data class DonemKazancOzeti(
    /** "2026-11" ya da "Sezon Toplamı". */
    val donem: String,
    val toplamMacSayisi: Int,
    val tanimliMacSayisi: Int,
    val tanimsizMacSayisi: Int,
    /** Yalnız ücreti tanımlı olan maçların toplamı (TL). Tanımsızlar 0 olarak eklenmez, ayrı raporlanır. */
    val kesinToplamTl: Int,
)

data class KazancRaporu(
    val macKayitlari: List<MacKazancKaydi>,
    val aylikOzetler: List<DonemKazancOzeti>,
    val sezonOzeti: DonemKazancOzeti,
)

class UcretTablosuDeposu(klasor: File) {
    private val json = JsonDosyasi(File(klasor, "ucret_tablosu.json"), UcretTablosu.serializer()) { UcretTablosu() }
    fun oku(): UcretTablosu = json.oku()
    fun yaz(tablo: UcretTablosu) = json.yaz(tablo)
    fun sifirla(): UcretTablosu = UcretTablosu().also { json.yaz(it) }
}

object KazancHesaplayici {

    /** Bir maç ve görev rolü için ücret tablosundaki ilgili kalemi bulur. */
    fun kalemBul(mac: ArsivMaci, rol: GorevRolu, tablo: UcretTablosu): UcretKalemi? {
        val tur = Normalizasyon.fold(mac.matchType)
        val lig = LigAdi.ayristir(mac.league)
        val kod = when (tur) {
            "BOLGE" -> when (rol) {
                GorevRolu.MASA -> "BOLGE_MASA"
                GorevRolu.HAKEM -> when {
                    lig.yas == "BUYUKLER" && lig.cinsiyet == "KADIN" -> "BOLGE_BUYUK_KADIN_HAKEM"
                    lig.yas == "BUYUKLER" -> "BOLGE_BUYUK_ERKEK_HAKEM"
                    else -> "BOLGE_ALTYAPI_HAKEM"
                }
            }
            "AGL" -> if (rol == GorevRolu.MASA) "OZEL_ALTYAPI_MASA" else "OZEL_ALTYAPI_HAKEM"
            "ABL" -> when (rol) {
                GorevRolu.MASA -> "OZEL_BUYUK_MASA"
                GorevRolu.HAKEM -> if (lig.cinsiyet == "KADIN") "OZEL_BUYUK_KADIN_HAKEM" else "OZEL_BUYUK_ERKEK_HAKEM"
            }
            "AA" -> if (rol == GorevRolu.MASA) "OZEL_BUYUK_MASA" else "AA_KURUM_HAKEM"
            "OKUL" -> if (rol == GorevRolu.MASA) "OKUL_MASA" else "OKUL_HAKEM"
            else -> null
        }
        if (kod != null) {
            tablo.kalemler.firstOrNull { it.kod == kod }?.let { return it }
        }
        return tablo.kalemler.firstOrNull {
            Normalizasyon.fold(it.matchType) == tur && it.rol == rol
        }
    }

    fun hesapla(
        maclar: Collection<ArsivMaci>,
        hakemAdi: String,
        tablo: UcretTablosu,
    ): KazancRaporu {
        val gorevMaclari = maclar
            .filter { it.etkin && it.gorevliMi(hakemAdi) }
            .sortedByDescending { it.date + " " + it.time }

        val kayitlar = gorevMaclari.map { m ->
            val rol = if (m.hakemPozisyonu(hakemAdi) != null) GorevRolu.HAKEM else GorevRolu.MASA
            val kalem = kalemBul(m, rol, tablo)
            MacKazancKaydi(
                mac = m,
                rol = rol,
                kalem = kalem,
                tutarTl = kalem?.tutarTl,
            )
        }

        val aylik = kayitlar
            .groupBy { it.mac.date.take(7).ifEmpty { "Bilinmeyen" } }
            .entries
            .sortedByDescending { it.key }
            .map { (ay, liste) -> donemOzeti(ay, liste) }

        val sezon = donemOzeti("Sezon Toplamı", kayitlar)

        return KazancRaporu(
            macKayitlari = kayitlar,
            aylikOzetler = aylik,
            sezonOzeti = sezon,
        )
    }

    private fun donemOzeti(donem: String, liste: List<MacKazancKaydi>): DonemKazancOzeti {
        val tanimlilar = liste.filter { !it.ucretTanimsiz }
        val tanimsizSayisi = liste.count { it.ucretTanimsiz }
        return DonemKazancOzeti(
            donem = donem,
            toplamMacSayisi = liste.size,
            tanimliMacSayisi = tanimlilar.size,
            tanimsizMacSayisi = tanimsizSayisi,
            kesinToplamTl = tanimlilar.sumOf { it.tutarTl ?: 0 },
        )
    }
}
