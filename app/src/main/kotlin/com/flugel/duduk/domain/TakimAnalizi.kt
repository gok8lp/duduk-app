package com.flugel.duduk.domain

import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.GrupAdi
import com.flugel.duduk.data.model.TbfFaaliyet
import com.flugel.duduk.data.model.TbfPuanGrubu
import com.flugel.duduk.data.model.TbfPuanSatiri
import com.flugel.duduk.data.repo.LigAdi
import com.flugel.duduk.data.repo.LigCozucu
import com.flugel.duduk.data.repo.Normalizasyon
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import java.time.LocalDate

enum class MacSonucuTuru {
    GALIBIYET,
    MAGLUBIYET,
    BERABERLIK,
}

data class FormMacOgesi(
    val macAnahtari: String,
    val tarih: String,
    val saat: String,
    val rakipAdi: String,
    val rakipLogo: String?,
    val evSahibiMi: Boolean,
    val takimSkoru: Int,
    val rakipSkoru: Int,
    val sonuc: MacSonucuTuru,
    val hukmen: Boolean,
    val lig: String,
) {
    val sayiFarki: Int get() = takimSkoru - rakipSkoru
}

data class SahaAyrintisi(
    val oynananMac: Int,
    val galibiyet: Int,
    val maglubiyet: Int,
    val beraberlik: Int,
    val atilanToplam: Int,
    val yenenToplam: Int,
) {
    val averaj: Int get() = atilanToplam - yenenToplam
    val galibiyetYuzdesi: Double get() = if (oynananMac > 0) (galibiyet * 100.0) / oynananMac else 0.0
    val ortalamaAtilan: Double get() = if (oynananMac > 0) atilanToplam.toDouble() / oynananMac else 0.0
    val ortalamaYenen: Double get() = if (oynananMac > 0) yenenToplam.toDouble() / oynananMac else 0.0
    val ortalamaAveraj: Double get() = if (oynananMac > 0) averaj.toDouble() / oynananMac else 0.0

    companion object {
        val BOS = SahaAyrintisi(0, 0, 0, 0, 0, 0)
    }
}

data class AverajNoktasi(
    val macAnahtari: String,
    val tarih: String,
    val rakipAdi: String,
    val evSahibiMi: Boolean,
    val takimSkoru: Int,
    val rakipSkoru: Int,
    val sayiFarki: Int,
    val kumulatifAveraj: Int,
)

data class TakimMacKaydi(
    val mac: ArsivMaci,
    val evSahibiMi: Boolean,
    val rakipAdi: String,
    val rakipLogo: String?,
    val takimSkoru: Int?,
    val rakipSkoru: Int?,
    val sonuc: MacSonucuTuru?,
    val kullaniciRolEtiketi: String?,
) {
    val oynandi: Boolean get() = takimSkoru != null && rakipSkoru != null
    val kullaniciHakemliMi: Boolean get() = kullaniciRolEtiketi != null
}

data class RakipKarsilasmaOzeti(
    val rakipAdi: String,
    val rakipLogo: String?,
    val toplamMac: Int,
    val oynananMac: Int,
    val galibiyet: Int,
    val maglubiyet: Int,
    val beraberlik: Int,
    val atilanToplam: Int,
    val yenenToplam: Int,
    val sonMacTarihi: String?,
    val sonSkorMetni: String?,
    val maclar: List<TakimMacKaydi>,
) {
    val averaj: Int get() = atilanToplam - yenenToplam
}

data class PuanSirasiGecmisiNoktasi(
    val hafta: Int,
    val sira: Int,
    val puan: Int,
    val takimSayisi: Int,
    val galibiyet: Int,
    val maglubiyet: Int,
    val averaj: Int,
)

data class TakimPuanBilgisi(
    val faaliyetId: Long?,
    val ligAdi: String,
    val grupAdi: String,
    val sira: Int,
    val gruptakiTakimSayisi: Int,
    val hafta: Int,
    val puan: Int,
    val oynanan: Int,
    val galibiyet: Int,
    val maglubiyet: Int,
    val atilan: Int,
    val yenen: Int,
    val averaj: Int,
    val ihrac: Int,
    val logoUrl: String?,
) {
    val ortalamaAtilan: Double get() = if (oynanan > 0) atilan.toDouble() / oynanan else 0.0
    val ortalamaYenen: Double get() = if (oynanan > 0) yenen.toDouble() / oynanan else 0.0
    val ortalamaAveraj: Double get() = if (oynanan > 0) averaj.toDouble() / oynanan else 0.0
    val galibiyetYuzdesi: Double get() = if (oynanan > 0) (galibiyet * 100.0) / oynanan else 0.0
}

/**
 * Tek bir takımın analiz ekranı için arşiv, fikstür ve TBF puan durumundan türetilen birleşik durum.
 * Tüm sayısal veriler yalnız gerçek kayıtlardan hesaplanır; eksik veri için null/boş liste döner.
 */
data class TakimAnalizi(
    val takimAdi: String,
    val logoUrl: String?,
    val ligAdi: String?,
    val kume: String?,
    val grupAdi: String?,
    val mevcutLigler: List<String>,
    val seciliLigFiltresi: String?,
    val puanBilgisi: TakimPuanBilgisi?,
    /** En son oynanan 5 maç (kronolojik sırada: soldan sağa eskiden yeniye). */
    val form: List<FormMacOgesi>,
    val genelIstatistik: SahaAyrintisi,
    val evIstatistik: SahaAyrintisi,
    val deplasmanIstatistik: SahaAyrintisi,
    val enYuksekAtilan: Int?,
    val enDusukAtilan: Int?,
    val enYuksekYenen: Int?,
    /** Skorlu maçların kronolojik averaj serisi (eskiden yeniye). */
    val averajGecmisi: List<AverajNoktasi>,
    val rakipSonuclari: List<RakipKarsilasmaOzeti>,
    /** Çoklu hafta TBF puan durumu verisi sağlandıysa haftalara göre sıra geçmişi. */
    val puanSirasiGecmisi: List<PuanSirasiGecmisiNoktasi>,
    val tumMaclar: List<TakimMacKaydi>,
    val gelecekMaclar: List<TakimMacKaydi>,
    val gecmisMaclar: List<TakimMacKaydi>,
    val hakemliMaclar: List<TakimMacKaydi>,
) {
    val gosterilenGalibiyet: Int get() = puanBilgisi?.galibiyet ?: genelIstatistik.galibiyet
    val gosterilenMaglubiyet: Int get() = puanBilgisi?.maglubiyet ?: genelIstatistik.maglubiyet
    val gosterilenOynanan: Int get() = puanBilgisi?.oynanan ?: genelIstatistik.oynananMac
    val gosterilenOrtAtilan: Double
        get() = if (genelIstatistik.oynananMac > 0) genelIstatistik.ortalamaAtilan else (puanBilgisi?.ortalamaAtilan ?: 0.0)
    val gosterilenOrtYenen: Double
        get() = if (genelIstatistik.oynananMac > 0) genelIstatistik.ortalamaYenen else (puanBilgisi?.ortalamaYenen ?: 0.0)
}

/**
 * Takım analizi hesaplayıcısı (saf fonksiyonlar; I/O veya Android bağımlılığı içermez).
 * Takım adı eşleştirmesi Türkçe karakter katlama ([AdKarsilastirma.katla] + [Normalizasyon]) kullanır.
 */
object TakimAnaliziHesaplayici {

    private const val ESZAMANLI_BENZERLIK_ESIGI = 0.80
    private const val ORAN_ALT_ESIGI = 0.72
    private const val FORM_MAC_LIMITI = 5

    /**
     * İki takım adının aynı takıma işaret edip etmediğini Türkçe karakter katlama ve (A)/(B) sonek korumasıyla denetler.
     */
    fun ayniTakimMi(hedefAd: String, adayAd: String): Boolean {
        if (hedefAd.isBlank() || adayAd.isBlank()) return false
        if (AdKarsilastirma.tamEsit(hedefAd, adayAd)) return true

        val (ka, sa) = Normalizasyon.takimAnahtari(hedefAd)
        val (kb, sb) = Normalizasyon.takimAnahtari(adayAd)
        if (ka.isEmpty() || kb.isEmpty()) return false

        // (A) ile (B) gibi farklı takım harfleri kesinlikle ayrılır.
        if (sa.isNotEmpty() && sb.isNotEmpty() && sa != sb) return false
        // Ana takım (soneksiz) ile yedek (B)/(C) takımı karıştırılmaz; yalnız (A) soneki toleranslıdır.
        if (sa.isEmpty() && sb.isNotEmpty() && sb != "A") return false
        if (sb.isEmpty() && sa.isNotEmpty() && sa != "A") return false

        if (ka == kb) return true
        val benzerlik = Normalizasyon.takimBenzerligi(hedefAd, adayAd)
        val hamOran = Normalizasyon.oran(ka, kb)
        return benzerlik >= ESZAMANLI_BENZERLIK_ESIGI && hamOran >= ORAN_ALT_ESIGI
    }

    /**
     * Arşiv, puan durumu haritası ve fikstür verilerinden takım analizi modelini üretir.
     */
    fun hesapla(
        takimAdi: String,
        maclar: Collection<ArsivMaci>,
        puanDurumlari: Map<Long, List<TbfPuanGrubu>> = emptyMap(),
        faaliyetler: List<TbfFaaliyet> = emptyList(),
        takimLogolari: Map<String, String> = emptyMap(),
        kullaniciAdi: String = "",
        ligFiltresi: String? = null,
        grupFiltresi: String? = null,
        tbfFaaliyetId: Long? = null,
        haftalikPuanDurumlari: Map<Int, List<TbfPuanGrubu>> = emptyMap(),
        bugunIso: String = LocalDate.now(HatirlatmaHesaplayici.TR_SAAT_DILIMI).toString(),
    ): TakimAnalizi {
        val tumTakimMaclari = maclar
            .filter { it.etkin && (ayniTakimMi(takimAdi, it.teamA) || ayniTakimMi(takimAdi, it.teamB)) }
            .sortedBy { "${it.date} ${it.time}" }

        val mevcutLigler = tumTakimMaclari
            .mapNotNull { it.league.ifBlank { it.matchType }.takeIf(String::isNotBlank) }
            .distinctBy { AdKarsilastirma.katla(it) }

        val katliLigFiltresi = ligFiltresi?.takeIf { it.isNotBlank() }?.let { AdKarsilastirma.katla(it) }
        val katliGrupFiltresi = GrupAdi.normalle(grupFiltresi, ligFiltresi)?.let { AdKarsilastirma.katla(it) }

        val suzulmusMaclar = if (katliLigFiltresi == null) {
            tumTakimMaclari
        } else {
            tumTakimMaclari.filter { m ->
                val macLig = AdKarsilastirma.katla(m.league.ifBlank { m.matchType })
                val ligUygun = macLig == katliLigFiltresi ||
                    LigCozucu.grupAnahtari(m.league) == LigCozucu.grupAnahtari(ligFiltresi)
                val macGrup = GrupAdi.normalle(m.grup, m.league)?.let { AdKarsilastirma.katla(it) }
                val grupUygun = katliGrupFiltresi == null || macGrup == null || macGrup == katliGrupFiltresi
                ligUygun && grupUygun
            }
        }

        val puanBilgisi = puanBilgisiBul(
            takimAdi = takimAdi,
            puanDurumlari = puanDurumlari,
            faaliyetler = faaliyetler,
            ornekMac = suzulmusMaclar.firstOrNull() ?: tumTakimMaclari.firstOrNull(),
            ligFiltresi = ligFiltresi,
            grupFiltresi = grupFiltresi,
            tbfFaaliyetId = tbfFaaliyetId,
        )

        val kayitlar = suzulmusMaclar.map { mac ->
            val evSahibiMi = ayniTakimMi(takimAdi, mac.teamA)
            val rakipAdi = if (evSahibiMi) mac.teamB else mac.teamA
            val skor = mac.skor
            val takimSkoru = if (skor != null) (if (evSahibiMi) skor.ev else skor.deplasman) else null
            val rakipSkoru = if (skor != null) (if (evSahibiMi) skor.deplasman else skor.ev) else null
            val sonuc = if (takimSkoru != null && rakipSkoru != null) {
                when {
                    takimSkoru > rakipSkoru -> MacSonucuTuru.GALIBIYET
                    takimSkoru < rakipSkoru -> MacSonucuTuru.MAGLUBIYET
                    else -> MacSonucuTuru.BERABERLIK
                }
            } else null

            val pozisyon = if (kullaniciAdi.isNotBlank()) mac.hakemPozisyonu(kullaniciAdi) else null
            val masadayim = if (kullaniciAdi.isNotBlank()) mac.masadaMi(kullaniciAdi) else false
            val rolEtiketi = when {
                pozisyon != null -> "$pozisyon. HAKEM"
                masadayim -> "MASA"
                else -> null
            }

            TakimMacKaydi(
                mac = mac,
                evSahibiMi = evSahibiMi,
                rakipAdi = rakipAdi,
                rakipLogo = logoBul(rakipAdi, takimLogolari, null),
                takimSkoru = takimSkoru,
                rakipSkoru = rakipSkoru,
                sonuc = sonuc,
                kullaniciRolEtiketi = rolEtiketi,
            )
        }

        val skorluKayitlar = kayitlar.filter { it.oynandi } // kronolojik (eskiden yeniye)
        val form = skorluKayitlar.takeLast(FORM_MAC_LIMITI).map { k ->
            FormMacOgesi(
                macAnahtari = k.mac.anahtar,
                tarih = k.mac.date,
                saat = k.mac.time,
                rakipAdi = k.rakipAdi,
                rakipLogo = k.rakipLogo,
                evSahibiMi = k.evSahibiMi,
                takimSkoru = k.takimSkoru!!,
                rakipSkoru = k.rakipSkoru!!,
                sonuc = k.sonuc!!,
                hukmen = k.mac.skor?.hukmen == true,
                lig = k.mac.league.ifBlank { k.mac.matchType },
            )
        }

        val genelIstatistik = sahaIstatistigiHesapla(skorluKayitlar)
        val evIstatistik = sahaIstatistigiHesapla(skorluKayitlar.filter { it.evSahibiMi })
        val deplasmanIstatistik = sahaIstatistigiHesapla(skorluKayitlar.filter { !it.evSahibiMi })

        var kumulatif = 0
        val averajGecmisi = skorluKayitlar.map { k ->
            val fark = k.takimSkoru!! - k.rakipSkoru!!
            kumulatif += fark
            AverajNoktasi(
                macAnahtari = k.mac.anahtar,
                tarih = k.mac.date,
                rakipAdi = k.rakipAdi,
                evSahibiMi = k.evSahibiMi,
                takimSkoru = k.takimSkoru,
                rakipSkoru = k.rakipSkoru,
                sayiFarki = fark,
                kumulatifAveraj = kumulatif,
            )
        }

        val enYuksekAtilan = skorluKayitlar.maxOfOrNull { it.takimSkoru!! }
        val enDusukAtilan = skorluKayitlar.minOfOrNull { it.takimSkoru!! }
        val enYuksekYenen = skorluKayitlar.maxOfOrNull { it.rakipSkoru!! }

        val rakipSonuclari = rakipSonuclariniHesapla(kayitlar, takimLogolari)

        val puanSirasiGecmisi = puanSirasiGecmisiHesapla(
            takimAdi = takimAdi,
            puanBilgisi = puanBilgisi,
            haftalikPuanDurumlari = haftalikPuanDurumlari,
        )

        val gelecekMaclar = kayitlar
            .filter { !it.oynandi && it.mac.date >= bugunIso }
            .sortedBy { "${it.mac.date} ${it.mac.time}" }
        val gecmisMaclar = kayitlar
            .filter { it.oynandi || it.mac.date < bugunIso }
            .sortedByDescending { "${it.mac.date} ${it.mac.time}" }
        val tumMaclarSirali = kayitlar.sortedByDescending { "${it.mac.date} ${it.mac.time}" }
        val hakemliMaclar = tumMaclarSirali.filter { it.kullaniciHakemliMi }

        val gorunenTakimAdi = gorunenAdSec(takimAdi, suzulmusMaclar, puanBilgisi)
        val ilkMac = suzulmusMaclar.firstOrNull() ?: tumTakimMaclari.firstOrNull()
        val belirlenenLig = ligFiltresi?.takeIf { it.isNotBlank() }
            ?: puanBilgisi?.ligAdi?.takeIf { it.isNotBlank() }
            ?: ilkMac?.league?.ifBlank { ilkMac.matchType }?.takeIf { it.isNotBlank() }
        val kume = belirlenenLig?.let { l ->
            val ayr = LigAdi.ayristir(l)
            when {
                ayr.sev != null -> "${ayr.sev} Kümesi"
                ilkMac?.matchType?.isNotBlank() == true -> ilkMac.matchType
                else -> null
            }
        }
        val belirlenenGrup = grupFiltresi?.takeIf { it.isNotBlank() }
            ?: puanBilgisi?.grupAdi?.takeIf { it.isNotBlank() }
            ?: ilkMac?.grup?.takeIf { it.isNotBlank() }

        return TakimAnalizi(
            takimAdi = gorunenTakimAdi,
            logoUrl = logoBul(gorunenTakimAdi, takimLogolari, puanBilgisi?.logoUrl)
                ?: logoBul(takimAdi, takimLogolari, puanBilgisi?.logoUrl),
            ligAdi = belirlenenLig,
            kume = kume,
            grupAdi = belirlenenGrup,
            mevcutLigler = mevcutLigler,
            seciliLigFiltresi = ligFiltresi,
            puanBilgisi = puanBilgisi,
            form = form,
            genelIstatistik = genelIstatistik,
            evIstatistik = evIstatistik,
            deplasmanIstatistik = deplasmanIstatistik,
            enYuksekAtilan = enYuksekAtilan,
            enDusukAtilan = enDusukAtilan,
            enYuksekYenen = enYuksekYenen,
            averajGecmisi = averajGecmisi,
            rakipSonuclari = rakipSonuclari,
            puanSirasiGecmisi = puanSirasiGecmisi,
            tumMaclar = tumMaclarSirali,
            gelecekMaclar = gelecekMaclar,
            gecmisMaclar = gecmisMaclar,
            hakemliMaclar = hakemliMaclar,
        )
    }

    private fun sahaIstatistigiHesapla(kayitlar: List<TakimMacKaydi>): SahaAyrintisi {
        if (kayitlar.isEmpty()) return SahaAyrintisi.BOS
        var g = 0
        var m = 0
        var b = 0
        var a = 0
        var y = 0
        for (k in kayitlar) {
            val ts = k.takimSkoru ?: continue
            val rs = k.rakipSkoru ?: continue
            a += ts
            y += rs
            when (k.sonuc) {
                MacSonucuTuru.GALIBIYET -> g++
                MacSonucuTuru.MAGLUBIYET -> m++
                MacSonucuTuru.BERABERLIK -> b++
                null -> Unit
            }
        }
        return SahaAyrintisi(
            oynananMac = g + m + b,
            galibiyet = g,
            maglubiyet = m,
            beraberlik = b,
            atilanToplam = a,
            yenenToplam = y,
        )
    }

    private fun rakipSonuclariniHesapla(
        kayitlar: List<TakimMacKaydi>,
        takimLogolari: Map<String, String>,
    ): List<RakipKarsilasmaOzeti> {
        if (kayitlar.isEmpty()) return emptyList()

        // Benzer yazımlı rakipleri tek anahtar altında topla
        val gruplar = mutableListOf<Pair<String, MutableList<TakimMacKaydi>>>()
        for (k in kayitlar) {
            if (k.rakipAdi.isBlank()) continue
            val mevcut = gruplar.firstOrNull { (ad, _) -> ayniTakimMi(ad, k.rakipAdi) }
            if (mevcut != null) {
                mevcut.second.add(k)
            } else {
                gruplar.add(k.rakipAdi to mutableListOf(k))
            }
        }

        return gruplar.map { (ad, maclar) ->
            val sirali = maclar.sortedByDescending { "${it.mac.date} ${it.mac.time}" }
            val oynanan = sirali.filter { it.oynandi }
            val ist = sahaIstatistigiHesapla(oynanan)
            val sonOynanan = oynanan.firstOrNull()
            RakipKarsilasmaOzeti(
                rakipAdi = ad,
                rakipLogo = sirali.firstNotNullOfOrNull { it.rakipLogo } ?: logoBul(ad, takimLogolari, null),
                toplamMac = sirali.size,
                oynananMac = ist.oynananMac,
                galibiyet = ist.galibiyet,
                maglubiyet = ist.maglubiyet,
                beraberlik = ist.beraberlik,
                atilanToplam = ist.atilanToplam,
                yenenToplam = ist.yenenToplam,
                sonMacTarihi = sonOynanan?.mac?.date ?: sirali.firstOrNull()?.mac?.date,
                sonSkorMetni = sonOynanan?.let { "${it.takimSkoru}-${it.rakipSkoru}" },
                maclar = sirali,
            )
        }.sortedWith(
            compareByDescending<RakipKarsilasmaOzeti> { it.oynananMac }
                .thenByDescending { it.toplamMac }
                .thenBy { it.rakipAdi },
        )
    }

    private fun puanBilgisiBul(
        takimAdi: String,
        puanDurumlari: Map<Long, List<TbfPuanGrubu>>,
        faaliyetler: List<TbfFaaliyet>,
        ornekMac: ArsivMaci?,
        ligFiltresi: String?,
        grupFiltresi: String?,
        tbfFaaliyetId: Long?,
    ): TakimPuanBilgisi? {
        if (puanDurumlari.isEmpty()) return null
        val cozucu = LigCozucu(faaliyetler)
        val hedefLig = ligFiltresi ?: ornekMac?.league
        val hedefGrup = grupFiltresi ?: ornekMac?.grup
        val hedefFid = tbfFaaliyetId
            ?: ornekMac?.tbfFaaliyetId
            ?: if (!hedefLig.isNullOrBlank()) cozucu.faaliyet(ornekMac?.matchType?.ifBlank { "BÖLGE" } ?: "BÖLGE", hedefLig)?.kimlik else null

        val adayGruplar = buildList {
            if (hedefFid != null && hedefFid in puanDurumlari) {
                val gruplar = puanDurumlari[hedefFid].orEmpty()
                if (!hedefLig.isNullOrBlank()) {
                    LigCozucu.puanGrubu(gruplar, hedefLig, hedefGrup)?.let { add(hedefFid to it) }
                }
                gruplar.forEach { g ->
                    if (none { it.second === g }) add(hedefFid to g)
                }
            }
            for ((fid, gruplar) in puanDurumlari) {
                if (fid == hedefFid) continue
                if (!hedefLig.isNullOrBlank()) {
                    LigCozucu.puanGrubu(gruplar, hedefLig, hedefGrup)?.let { add(fid to it) }
                }
            }
            if (hedefLig.isNullOrBlank()) {
                for ((fid, gruplar) in puanDurumlari) {
                    if (fid == hedefFid) continue
                    gruplar.forEach { add(fid to it) }
                }
            }
        }

        for ((fid, grup) in adayGruplar) {
            val satir = takimSatiriEsles(grup, takimAdi) ?: continue
            val ligMetni = hedefLig?.takeIf { it.isNotBlank() }
                ?: faaliyetler.firstOrNull { it.kimlik == fid }?.faaliyetAdi
                ?: grup.grup
            val sira = if (satir.sira > 0) satir.sira else (grup.standings.indexOf(satir) + 1)
            return TakimPuanBilgisi(
                faaliyetId = fid,
                ligAdi = ligMetni,
                grupAdi = grup.grup,
                sira = sira,
                gruptakiTakimSayisi = grup.standings.size,
                hafta = satir.hafta,
                puan = satir.puan,
                oynanan = satir.o,
                galibiyet = satir.g,
                maglubiyet = satir.m,
                atilan = satir.a,
                yenen = satir.y,
                averaj = satir.averaj,
                ihrac = satir.ihrac,
                logoUrl = satir.teamLogo.takeIf { it.isNotBlank() },
            )
        }
        return null
    }

    private fun takimSatiriEsles(grup: TbfPuanGrubu, takimAdi: String): TbfPuanSatiri? {
        // Önce tam ve güvenli eşleşme, sonra LigCozucu.takimSatiri
        grup.standings.firstOrNull { ayniTakimMi(takimAdi, it.takimAdi) }?.let { return it }
        return LigCozucu.takimSatiri(grup, takimAdi)
    }

    private fun puanSirasiGecmisiHesapla(
        takimAdi: String,
        puanBilgisi: TakimPuanBilgisi?,
        haftalikPuanDurumlari: Map<Int, List<TbfPuanGrubu>>,
    ): List<PuanSirasiGecmisiNoktasi> {
        if (haftalikPuanDurumlari.isEmpty()) return emptyList()
        val hedefGrup = puanBilgisi?.grupAdi?.let { AdKarsilastirma.katla(it) }

        val noktalar = mutableListOf<PuanSirasiGecmisiNoktasi>()
        for ((haftaAnahtari, gruplar) in haftalikPuanDurumlari.toSortedMap()) {
            val uygunGrup = if (hedefGrup != null) {
                gruplar.firstOrNull { AdKarsilastirma.katla(it.grup) == hedefGrup } ?: gruplar.firstOrNull()
            } else {
                gruplar.firstOrNull { takimSatiriEsles(it, takimAdi) != null }
            } ?: continue
            val satir = takimSatiriEsles(uygunGrup, takimAdi) ?: continue
            val sira = if (satir.sira > 0) satir.sira else (uygunGrup.standings.indexOf(satir) + 1)
            noktalar += PuanSirasiGecmisiNoktasi(
                hafta = satir.hafta.takeIf { it > 0 } ?: haftaAnahtari,
                sira = sira,
                puan = satir.puan,
                takimSayisi = uygunGrup.standings.size.coerceAtLeast(sira),
                galibiyet = satir.g,
                maglubiyet = satir.m,
                averaj = satir.averaj,
            )
        }
        // Tek haftalık anlık görüntü "geçmiş" değildir; gerçek çoklu hafta verisi varsa döndür.
        return if (noktalar.size >= 2) noktalar.sortedBy { it.hafta } else emptyList()
    }

    private fun logoBul(
        takimAdi: String,
        takimLogolari: Map<String, String>,
        yedekLogo: String?,
    ): String? {
        if (takimAdi.isBlank()) return yedekLogo?.takeIf { it.isNotBlank() }
        takimLogolari[takimAdi]?.takeIf { it.isNotBlank() }?.let { return it }
        takimLogolari.entries.firstOrNull { (ad, url) -> url.isNotBlank() && ayniTakimMi(takimAdi, ad) }
            ?.value?.let { return it }
        return yedekLogo?.takeIf { it.isNotBlank() }
    }

    private fun gorunenAdSec(
        istenenAd: String,
        maclar: List<ArsivMaci>,
        puanBilgisi: TakimPuanBilgisi?,
    ): String {
        if (istenenAd.isNotBlank()) return istenenAd.trim()
        val ilk = maclar.firstOrNull()
        if (ilk != null) {
            if (ilk.teamA.isNotBlank()) return ilk.teamA
            if (ilk.teamB.isNotBlank()) return ilk.teamB
        }
        return puanBilgisi?.ligAdi ?: ""
    }
}
