package com.flugel.duduk.data.repo

import android.content.Context
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Degisiklik
import com.flugel.duduk.data.model.GrupAdi
import com.flugel.duduk.data.model.Kulup
import com.flugel.duduk.data.model.LigDurumu
import com.flugel.duduk.data.model.LigKaydi
import com.flugel.duduk.data.model.Salon
import com.flugel.duduk.data.model.SezonTakimi
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.data.model.TbfFaaliyet
import com.flugel.duduk.data.model.TbfMac
import com.flugel.duduk.data.model.TbfPuanGrubu
import com.flugel.duduk.data.model.TbfPuanSatiri
import com.flugel.duduk.data.net.AssignrAyristirici
import com.flugel.duduk.data.net.KatalogAyristirici
import com.flugel.duduk.data.net.TbfAyristirici
import com.flugel.duduk.data.net.VeriKaynagi
import com.flugel.duduk.data.store.SunucuArsivAktarici
import com.flugel.duduk.data.store.ArsivDeposu
import com.flugel.duduk.data.store.Birlestirici
import com.flugel.duduk.data.store.OnbellekDeposu
import com.flugel.duduk.data.store.OnbellekVerisi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.LocalDate

/**
 * Uygulamaya gömülü statik katalog (`assets/katalog/`).
 * ankarabasket.org.tr `/api` yolu robots.txt'te yasaklı olduğu için çalışma sırasında çağrılmaz.
 */
data class GomuluKatalog(
    val sezonTakimlari: List<SezonTakimi> = emptyList(),
    val kulupler: List<Kulup> = emptyList(),
    val salonlar: List<Salon> = emptyList(),
    val faaliyetler: List<TbfFaaliyet> = emptyList(),
) {
    /** Katalogda bilinen (league, grup) çiftleri (normalize edilmiş). */
    val bilinenLigGruplar: Set<Pair<String, String?>> by lazy {
        sezonTakimlari.map { Normalizasyon.fold(it.league).trim() to GrupAdi.normalle(it.group, it.league) }.toSet()
    }

    val bilinenLigler: Set<String> by lazy {
        sezonTakimlari.map { Normalizasyon.fold(it.league).trim() }.toSet()
    }

    companion object {
        fun yukle(context: Context): GomuluKatalog {
            fun oku(ad: String): String =
                context.assets.open("katalog/$ad").bufferedReader(Charsets.UTF_8).use { it.readText() }
            return GomuluKatalog(
                sezonTakimlari = runCatching { KatalogAyristirici.sezonTakimlari(oku("season-teams.json")) }.getOrDefault(emptyList()),
                kulupler = runCatching { KatalogAyristirici.kulupler(oku("clubs.json")) }.getOrDefault(emptyList()),
                salonlar = runCatching { AssignrAyristirici.salonlar(oku("venues.json")) }.getOrDefault(emptyList()),
                faaliyetler = runCatching { TbfAyristirici.faaliyetler(oku("tbf-catalog.json")) }.getOrDefault(emptyList()),
            )
        }

        fun hamMetinlerden(
            seasonTeamsJson: String,
            clubsJson: String,
            venuesJson: String,
            tbfCatalogJson: String,
        ): GomuluKatalog = GomuluKatalog(
            sezonTakimlari = KatalogAyristirici.sezonTakimlari(seasonTeamsJson),
            kulupler = KatalogAyristirici.kulupler(clubsJson),
            salonlar = AssignrAyristirici.salonlar(venuesJson),
            faaliyetler = TbfAyristirici.faaliyetler(tbfCatalogJson),
        )
    }
}

/** Dinamik lig/grup kaydını hesaplar: TBF faaliyeti varsa ESLESTI, yalnız katalogdaysa KATALOGDA, yoksa TANINMAYAN. */
object DinamikLigKaydedici {
    fun anahtar(matchType: String, league: String, grup: String?): String =
        "${matchType.trim()}|${league.trim()}|${grup.orEmpty()}"

    fun guncelle(
        mevcut: Map<String, LigKaydi>,
        maclar: Collection<ArsivMaci>,
        cozucu: LigCozucu,
        katalog: GomuluKatalog,
        zaman: String,
    ): Map<String, LigKaydi> {
        val sonuc = mevcut.toMutableMap()
        for (m in maclar) {
            if (m.league.isBlank()) continue
            val k = anahtar(m.matchType, m.league, m.grup)
            val eski = sonuc[k]
            val f = cozucu.faaliyet(m.matchType, m.league)
            val katLig = Normalizasyon.fold(m.league).trim()
            val (durum, neden) = when {
                f != null -> LigDurumu.ESLESTI to null
                katLig in katalog.bilinenLigler -> LigDurumu.KATALOGDA to "Gömülü katalogda var, TBF puan/skor kaynağı yok"
                else -> LigDurumu.TANINMAYAN to "${m.matchType} türünde TBF veya katalog eşleşmesi bulunamadı"
            }
            sonuc[k] = LigKaydi(
                matchType = m.matchType,
                league = m.league,
                grup = m.grup,
                ilkGorulme = eski?.ilkGorulme?.ifEmpty { null } ?: zaman,
                tbfFaaliyetId = f?.kimlik,
                durum = durum,
                neden = neden,
            )
        }
        return sonuc
    }
}

data class SenkronRaporu(
    val degisiklikler: List<Degisiklik>,
    val kaynakAdi: String,
    val hatalar: List<String>,
    val zamanMs: Long,
)

/**
 * Arşiv, önbellek ve uzak kaynakları birleştiren ana depo.
 * Her kaynak ayrı `try/catch` ile çağrılır; biri hata verse bile diğer kaynakların verisi ve mevcut arşiv korunur.
 */
class DudukDeposu(
    private val arsivDeposu: ArsivDeposu,
    private val onbellekDeposu: OnbellekDeposu,
    val katalog: GomuluKatalog,
) {
    private val _arsiv = MutableStateFlow(arsivDeposu.oku())
    val arsivFlow: StateFlow<Arsiv> = _arsiv.asStateFlow()

    private val _onbellek = MutableStateFlow(baslangicOnbellegi())
    val onbellekFlow: StateFlow<OnbellekVerisi> = _onbellek.asStateFlow()

    private fun baslangicOnbellegi(): OnbellekVerisi {
        val o = onbellekDeposu.oku()
        val salonlar = o.salonlar.ifEmpty { katalog.salonlar }
        val faaliyetler = o.faaliyetler.ifEmpty { katalog.faaliyetler }
        return if (salonlar != o.salonlar || faaliyetler != o.faaliyetler) {
            o.copy(salonlar = salonlar, faaliyetler = faaliyetler).also { onbellekDeposu.yaz(it) }
        } else o
    }

    fun salonBulucu(): SalonBulucu = SalonBulucu(_onbellek.value.salonlar.ifEmpty { katalog.salonlar })

    fun ligCozucu(): LigCozucu = LigCozucu(_onbellek.value.faaliyetler.ifEmpty { katalog.faaliyetler })

    /** Maç kartında iki takımın sırası ve averajını döndürür. */
    fun macTakimSiralamasi(mac: ArsivMaci): Pair<TbfPuanSatiri?, TbfPuanSatiri?> {
        val fid = mac.tbfFaaliyetId ?: ligCozucu().faaliyet(mac.matchType, mac.league)?.kimlik ?: return null to null
        val gruplar = _onbellek.value.puanDurumlari[fid] ?: return null to null
        val grup = LigCozucu.puanGrubu(gruplar, mac.league, mac.grup) ?: return null to null
        return LigCozucu.takimSatiri(grup, mac.teamA) to LigCozucu.takimSatiri(grup, mac.teamB)
    }

    /**
     * Uzak kaynaklardan senkronize eder:
     * 1) assignr hakem + masa atamaları
     * 2) ankarabasket ana sayfa `days` (yakın maçlar ve hızlı skorlar)
     * 3) Gerekirse salonlar
     * 4) BÖLGE maçlarının ligleri için TBF puan durumu ve skoru eksik geçmiş maçlar için TBF maç eşleştirmesi
     */
    fun senkronizeEt(
        kaynak: VeriKaynagi,
        kullaniciAdi: String,
        bugun: LocalDate = LocalDate.now(),
        simdi: Instant = Instant.now(),
        tbfZorla: Boolean = false,
    ): SenkronRaporu {
        val hatalar = mutableListOf<String>()
        val tumDegisiklikler = mutableListOf<Degisiklik>()
        val birlestirici = Birlestirici(kullaniciAdi)
        var arsiv = arsivDeposu.oku()
        var onbellek = _onbellek.value


        val hakem = runCatching { kaynak.hakemAtamalari() }
            .onFailure { hatalar += "Hakem atamaları: ${it.message}" }.getOrNull()
        val masa = runCatching { kaynak.masaAtamalari() }
            .onFailure { hatalar += "Masa atamaları: ${it.message}" }.getOrNull()

        if (hakem != null || masa != null) {
            val s = birlestirici.assignr(arsiv, hakem, masa, simdi)
            arsiv = s.arsiv
            tumDegisiklikler += s.degisiklikler
        }

        // Değişiklikleri önce yerel son durumla karşılaştır; tam arşiv yeni atamaları önceden biliniyor gibi göstermesin.
        if (tbfZorla || arsiv.maclar.isEmpty() || simdi.toEpochMilli() - onbellek.sunucuArsivGuncellemeMs >= 30 * 60 * 1000L) {
            runCatching { kaynak.tumArsiv() }.getOrNull()?.let { uzak ->
                arsiv = SunucuArsivAktarici.birlestir(arsiv, uzak)
                onbellek = onbellek.copy(sunucuArsivGuncellemeMs = simdi.toEpochMilli())
            }
        }

        val gunler = runCatching { kaynak.ankarabasketGunleri() }
            .onFailure { hatalar += "Ankarabasket: ${it.message}" }.getOrNull()
        if (gunler != null) {
            val s = birlestirici.ankarabasket(arsiv, gunler, simdi)
            arsiv = s.arsiv
            tumDegisiklikler += s.degisiklikler
        }

        if (onbellek.salonlar.isEmpty()) {
            runCatching { kaynak.salonlar() }.getOrNull()?.takeIf { it.isNotEmpty() }?.let {
                onbellek = onbellek.copy(salonlar = it)
            }
        }

        val cozucu = LigCozucu(onbellek.faaliyetler.ifEmpty { katalog.faaliyetler })
        val ligler = DinamikLigKaydedici.guncelle(arsiv.ligler, arsiv.maclar.values, cozucu, katalog, simdi.toString())
        arsiv = arsiv.copy(ligler = ligler)

        // 1. Aşama biter bitmez (assignr + ankarabasket) arşivi diske ve ekrana anında yansıt:
        arsivDeposu.yaz(arsiv)
        _arsiv.value = arsiv

        // Hangi TBF faaliyetlerine ihtiyaç var? Kullanıcının maçlarının ligleri + varsayılan puan durumu faaliyeti (22328L)
        val ilgiliFaaliyetler = mutableSetOf<Long>(22328L)
        for (m in arsiv.maclar.values) {
            if (!m.etkin) continue
            val fid = m.tbfFaaliyetId ?: cozucu.faaliyet(m.matchType, m.league)?.kimlik ?: continue
            if (m.gorevliMi(kullaniciAdi)) ilgiliFaaliyetler += fid
        }
        val simdiMs = simdi.toEpochMilli()
        val yenilemeAraligiMs = 30 * 60 * 1000L
        val aktifLigFaaliyetleri = if (tbfZorla) {
            arsiv.ligler.values.mapNotNull { it.tbfFaaliyetId }.take(4).toSet()
        } else emptySet()
        for (fid in (ilgiliFaaliyetler + aktifLigFaaliyetleri)) {
            val sonGuncelleme = onbellek.puanGuncellemeMs[fid] ?: 0L
            if (tbfZorla || simdiMs - sonGuncelleme > yenilemeAraligiMs || fid !in onbellek.puanDurumlari) {
                runCatching { kaynak.tbfPuanDurumu(fid) }
                    .onSuccess { gruplar ->
                        onbellek = onbellek.copy(
                            puanDurumlari = onbellek.puanDurumlari + (fid to gruplar),
                            puanGuncellemeMs = onbellek.puanGuncellemeMs + (fid to simdiMs),
                        )
                        _onbellek.value = onbellek
                    }
                    .onFailure { hatalar += "TBF puan ($fid): ${it.message}" }
            }
        }

        // Skoru olmayan geçmiş BÖLGE maçları için (öncelikle kullanıcının kendi maçları) TBF maçlarını çek ve §5 algoritmasıyla eşleştir
        val skorsuzGecmis = arsiv.maclar.values.filter { m ->
            m.etkin && m.skor == null && m.matchType == Birlestirici.TUR_BOLGE &&
                (m.gorevliMi(kullaniciAdi) || tbfZorla) &&
                runCatching { !LocalDate.parse(m.date).isAfter(bugun) }.getOrDefault(false)
        }
        val faaliyetMaclari = mutableMapOf<Long, List<TbfMac>>()
        for (m in skorsuzGecmis) {
            val fid = m.tbfFaaliyetId ?: cozucu.faaliyet(m.matchType, m.league)?.kimlik ?: continue
            val adaylar = faaliyetMaclari.getOrPut(fid) {
                runCatching { kaynak.tbfMaclar(fid, "*") }
                    .onFailure { hatalar += "TBF maçlar ($fid): ${it.message}" }
                    .getOrDefault(emptyList())
            }
            if (adaylar.isEmpty()) continue
            val tarih = runCatching { LocalDate.parse(m.date) }.getOrNull() ?: continue
            val eslesme = TbfEslestirici.eslestir(tarih, m.time, m.hall, m.teamA, m.teamB, adaylar) ?: continue
            val tbfMac = eslesme.mac
            val skor = if (tbfMac.oynandi) {
                Skor(tbfMac.homeTeam.skor!!, tbfMac.awayTeam.skor!!, tbfMac.hukmen, "tbf", simdi.toString())
            } else null
            val s = birlestirici.tbfSkoru(arsiv, m.anahtar, tbfMac.kimlik, fid, skor, simdi)
            arsiv = s.arsiv
            tumDegisiklikler += s.degisiklikler
        }

        arsivDeposu.yaz(arsiv)
        onbellekDeposu.yaz(onbellek)
        _arsiv.value = arsiv
        _onbellek.value = onbellek

        return SenkronRaporu(
            degisiklikler = tumDegisiklikler,
            kaynakAdi = kaynak.ad,
            hatalar = hatalar,
            zamanMs = simdiMs,
        )
    }

    /** Belirli bir TBF faaliyetinin puan durumunu (istek üzerine) yeniler. */
    fun puanDurumuYenile(kaynak: VeriKaynagi, faaliyetId: Long, simdiMs: Long = System.currentTimeMillis()): List<TbfPuanGrubu> {
        val gruplar = kaynak.tbfPuanDurumu(faaliyetId)
        val yeni = _onbellek.value.copy(
            puanDurumlari = _onbellek.value.puanDurumlari + (faaliyetId to gruplar),
            puanGuncellemeMs = _onbellek.value.puanGuncellemeMs + (faaliyetId to simdiMs),
        )
        onbellekDeposu.yaz(yeni)
        _onbellek.value = yeni
        return gruplar
    }

    /** Yedekten içe aktarma (v0.4.0): arşivi atomik olarak dönüştürüp diske ve akışa yazar. Senkronla yarışmasın diye kilitli. */
    @Synchronized
    fun arsiviDonustur(donustur: (Arsiv) -> Arsiv): Arsiv {
        val yeni = donustur(arsivDeposu.oku())
        arsivDeposu.yaz(yeni)
        _arsiv.value = yeni
        return yeni
    }

    fun hatirlatmaGonderildiIsaretle(anahtar: String) {
        val yeni = _onbellek.value.copy(gonderilenHatirlatmalar = _onbellek.value.gonderilenHatirlatmalar + anahtar)
        onbellekDeposu.yaz(yeni)
        _onbellek.value = yeni
    }
}
