package com.flugel.duduk.data.store

import com.flugel.duduk.data.model.AbGun
import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.AssignrAtama
import com.flugel.duduk.data.model.Degisiklik
import com.flugel.duduk.data.model.DegisiklikTuru
import com.flugel.duduk.data.model.GrupAdi
import com.flugel.duduk.data.model.MacAnahtari
import com.flugel.duduk.data.model.Skor
import java.time.Instant

data class BirlestirmeSonucu(val arsiv: Arsiv, val degisiklikler: List<Degisiklik>)

/**
 * Yeni çekilen veriyi arşive ekler; hiçbir kaydı silmez.
 *
 * - Yeni anahtar → eklenir. Var olan anahtar → alanlar güncellenir (skor, TBF bağı, ilk görülme korunur).
 * - Çekilen pencerede (snapshot'taki en eski–en yeni tarih) olup yanıtta artık bulunmayan kayıt → `kaldirildi` işaretlenir.
 * - Aynı matchNumber'ın birden çok etkin kaydı varsa en ileri tarihli dışındakiler `yerineGelen` ile işaretlenir (erteleme).
 * - Kullanıcının (ad: [kullaniciAdi]) görevleri için yeni / değişen / kaldırılan atama, yeni hafta ve skor değişiklikleri üretilir.
 *   Arşiv boşken (ilk kurulum) bildirim üretilmez.
 */
class Birlestirici(private val kullaniciAdi: String) {
    private fun ArsivMaci.benimMi(): Boolean = gorevliMi(kullaniciAdi)

    private fun ArsivMaci.benimRolum(): String? {
        hakemPozisyonu(kullaniciAdi)?.let { return "$it. hakem" }
        return if (masadaMi(kullaniciAdi)) "masa görevlisi" else null
    }

    fun assignr(
        arsiv: Arsiv,
        hakem: List<AssignrAtama>?,
        masa: List<AssignrAtama>?,
        simdi: Instant = Instant.now(),
    ): BirlestirmeSonucu {
        if (hakem == null && masa == null) return BirlestirmeSonucu(arsiv, emptyList())
        val z = simdi.toString()
        val ilkKurulum = arsiv.maclar.isEmpty()
        val eskiBenim = arsiv.maclar.values.filter { it.etkin && it.benimMi() }.associateBy { it.anahtar }

        val hakemDizin = hakem?.associateBy { it.anahtar }.orEmpty()
        val masaDizin = masa?.associateBy { it.anahtar }.orEmpty()
        val maclar = arsiv.maclar.toMutableMap()

        for (anahtar in (hakemDizin.keys + masaDizin.keys)) {
            val h = hakemDizin[anahtar]
            val m = masaDizin[anahtar]
            val temel = h ?: m!!
            var eski = maclar[anahtar]
            if (eski == null) {
                // Ana sayfadan gelmiş yer tutucu kayıt (aynı numara + tarih, saat farklı olabilir) varsa onu emer.
                val yerTutucu = maclar.values.firstOrNull {
                    it.kaynaklar == setOf(KAYNAK_AB) && it.matchNumber == temel.matchNumber && it.date == temel.date
                }
                if (yerTutucu != null) {
                    maclar.remove(yerTutucu.anahtar)
                    eski = yerTutucu
                }
            }
            maclar[anahtar] = ArsivMaci(
                anahtar = anahtar,
                matchNumber = temel.matchNumber,
                matchType = temel.matchType,
                date = temel.date,
                time = temel.time,
                hall = temel.hall,
                league = temel.league,
                grup = temel.grup,
                week = temel.week,
                teamA = temel.teamA,
                teamB = temel.teamB,
                hakemler = if (h != null) pozisyonlar(h) else eski?.hakemler.orEmpty(),
                masa = if (m != null) m.masaGorevlileri else eski?.masa.orEmpty(),
                kaynaklar = eski?.kaynaklar.orEmpty() + setOfNotNull(h?.let { KAYNAK_HAKEM }, m?.let { KAYNAK_MASA }),
                ilkGorulme = eski?.ilkGorulme?.ifEmpty { null } ?: z,
                sonGorulme = z,
                kaldirildi = null,
                yerineGelen = null,
                skor = eski?.skor,
                tbfMacId = eski?.tbfMacId,
                tbfFaaliyetId = eski?.tbfFaaliyetId,
            )
        }

        // Listeden düşenler: yanıtın kapsadığı haftalarda veya tarih aralığında olup artık yanıtta bulunmayan kayıtlar.
        val hakemAralik = hakem?.takeIf { it.isNotEmpty() }?.let { l -> l.minOf { it.date } to l.maxOf { it.date } }
        val hakemHaftalar = hakem?.mapNotNull { it.week.takeIf(String::isNotBlank) }?.toSet().orEmpty()
        val masaAralik = masa?.takeIf { it.isNotEmpty() }?.let { l -> l.minOf { it.date } to l.maxOf { it.date } }
        val masaHaftalar = masa?.mapNotNull { it.week.takeIf(String::isNotBlank) }?.toSet().orEmpty()
        for ((k, e) in maclar.toMap()) {
            if (e.kaldirildi != null) continue
            val hakemPenceresinde = (e.week.isNotBlank() && e.week in hakemHaftalar) ||
                (hakemAralik != null && e.date in hakemAralik.first..hakemAralik.second)
            val masaPenceresinde = (e.week.isNotBlank() && e.week in masaHaftalar) ||
                (masaAralik != null && e.date in masaAralik.first..masaAralik.second)
            val hakemdenDustu = hakem != null && KAYNAK_HAKEM in e.kaynaklar && k !in hakemDizin && hakemPenceresinde
            val masadanDustu = KAYNAK_HAKEM !in e.kaynaklar && masa != null && KAYNAK_MASA in e.kaynaklar &&
                k !in masaDizin && masaPenceresinde
            if (hakemdenDustu || masadanDustu) maclar[k] = e.copy(kaldirildi = z)
        }

        ertelemeleriIsaretle(maclar)

        val degisiklikler = mutableListOf<Degisiklik>()
        val haftalar = arsiv.haftalar.toMutableMap()
        val yeniHaftalar = (hakem.orEmpty().map { it.week } + masa.orEmpty().map { it.week })
            .filter { it.isNotBlank() && it !in haftalar }.distinct()
        yeniHaftalar.forEach { haftalar[it] = z }
        if (!ilkKurulum && arsiv.haftalar.isNotEmpty()) {
            yeniHaftalar.forEach {
                degisiklikler += Degisiklik(DegisiklikTuru.YENI_HAFTA, null, "Yeni atama haftası yayınlandı", it, z)
            }
        }

        if (!ilkKurulum) {
            val yeniBenim = maclar.values.filter { it.etkin && it.benimMi() }.associateBy { it.anahtar }
            val eklenen = yeniBenim.keys - eskiBenim.keys
            val cikan = eskiBenim.keys - yeniBenim.keys
            val eslenenCikan = mutableSetOf<String>()
            for (k in eklenen.sorted()) {
                val y = yeniBenim.getValue(k)
                val onceki = cikan.firstOrNull { it !in eslenenCikan && eskiBenim.getValue(it).matchNumber == y.matchNumber }
                if (onceki != null) {
                    eslenenCikan += onceki
                    degisiklikler += degisti(eskiBenim.getValue(onceki), y, z)
                } else {
                    degisiklikler += Degisiklik(
                        DegisiklikTuru.YENI_ATAMA, k, "Yeni maç atandı",
                        "${ozet(y)} · ${y.benimRolum() ?: ""}", z,
                    )
                }
            }
            for (k in (cikan - eslenenCikan).sorted()) {
                val e = eskiBenim.getValue(k)
                degisiklikler += Degisiklik(DegisiklikTuru.ATAMA_KALDIRILDI, k, "Atamanız kaldırıldı", ozet(e), z)
            }
            for (k in (eskiBenim.keys intersect yeniBenim.keys).sorted()) {
                val e = eskiBenim.getValue(k)
                val y = yeniBenim.getValue(k)
                if (farklar(e, y).isNotEmpty()) degisiklikler += degisti(e, y, z)
            }
        }

        return BirlestirmeSonucu(
            arsiv.copy(maclar = maclar, haftalar = haftalar, gecmis = gecmiseEkle(arsiv.gecmis, degisiklikler)),
            degisiklikler,
        )
    }

    /** ankarabasket ana sayfası: skorları `code == matchNumber` ve tarih ile bağlar; atamada olmayan maçları fikstüre ekler. */
    fun ankarabasket(
        arsiv: Arsiv,
        gunler: List<AbGun>,
        simdi: Instant = Instant.now(),
        logoTaban: String = "https://www.ankarabasket.org.tr",
    ): BirlestirmeSonucu {
        val z = simdi.toString()
        val maclar = arsiv.maclar.toMutableMap()
        val logolar = arsiv.takimLogolari.toMutableMap()
        val degisiklikler = mutableListOf<Degisiklik>()
        val numaraTarih = maclar.values.groupBy { it.matchNumber to it.date }

        for (gun in gunler) for (m in gun.matches) {
            m.homeLogo?.takeIf { it.isNotBlank() }?.let { logolar[m.home] = mutlak(logoTaban, it) }
            m.awayLogo?.takeIf { it.isNotBlank() }?.let { logolar[m.away] = mutlak(logoTaban, it) }
            val skor = m.score?.let { Skor(it.home, it.away, m.forfeit, KAYNAK_AB, z) }
            val adaylar = numaraTarih[m.code to gun.dateKey].orEmpty()
            if (adaylar.isEmpty()) {
                val k = MacAnahtari.olustur(m.code, gun.dateKey, m.time)
                maclar[k] = ArsivMaci(
                    anahtar = k, matchNumber = m.code, matchType = TUR_BOLGE, date = gun.dateKey, time = m.time,
                    hall = m.venue, league = m.league, grup = GrupAdi.normalle(m.group, m.league),
                    teamA = m.home, teamB = m.away, kaynaklar = setOf(KAYNAK_AB),
                    ilkGorulme = z, sonGorulme = z, skor = skor,
                )
                continue
            }
            for (a in adaylar) {
                val guncel = maclar.getValue(a.anahtar)
                var yeni = guncel
                if (guncel.kaynaklar == setOf(KAYNAK_AB)) {
                    yeni = yeni.copy(time = m.time, hall = m.venue, teamA = m.home, teamB = m.away, sonGorulme = z)
                }
                if (skor != null && (guncel.skor == null || guncel.skor.ev != skor.ev || guncel.skor.deplasman != skor.deplasman)) {
                    yeni = yeni.copy(skor = skor)
                    if (guncel.etkin && guncel.benimMi()) {
                        degisiklikler += Degisiklik(
                            DegisiklikTuru.SKOR_GIRILDI, a.anahtar,
                            if (guncel.skor == null) "Skor girildi" else "Skor düzeltildi",
                            "${guncel.teamA} ${skor.ev}–${skor.deplasman} ${guncel.teamB}", z,
                        )
                    }
                }
                maclar[a.anahtar] = yeni
            }
        }
        return BirlestirmeSonucu(
            arsiv.copy(maclar = maclar, takimLogolari = logolar, gecmis = gecmiseEkle(arsiv.gecmis, degisiklikler)),
            degisiklikler,
        )
    }

    /** TBF eşleşmesinden gelen skor. ankarabasket skoru varsa onu ezmez (daha hızlı ve aynı kaynak zinciri). */
    fun tbfSkoru(
        arsiv: Arsiv,
        anahtar: String,
        tbfMacId: Long,
        faaliyetId: Long,
        skor: Skor?,
        simdi: Instant = Instant.now(),
    ): BirlestirmeSonucu {
        val e = arsiv.maclar[anahtar] ?: return BirlestirmeSonucu(arsiv, emptyList())
        val degisiklikler = mutableListOf<Degisiklik>()
        var yeni = e.copy(tbfMacId = tbfMacId, tbfFaaliyetId = faaliyetId)
        if (skor != null && e.skor == null) {
            yeni = yeni.copy(skor = skor.copy(zaman = simdi.toString()))
            if (e.etkin && e.benimMi()) {
                degisiklikler += Degisiklik(
                    DegisiklikTuru.SKOR_GIRILDI, anahtar, "Skor girildi",
                    "${e.teamA} ${skor.ev}–${skor.deplasman} ${e.teamB}", simdi.toString(),
                )
            }
        }
        return BirlestirmeSonucu(
            arsiv.copy(maclar = arsiv.maclar + (anahtar to yeni), gecmis = gecmiseEkle(arsiv.gecmis, degisiklikler)),
            degisiklikler,
        )
    }

    private fun degisti(e: ArsivMaci, y: ArsivMaci, z: String): Degisiklik {
        val f = farklar(e, y).ifEmpty { listOf("kayıt güncellendi") }
        return Degisiklik(DegisiklikTuru.ATAMA_DEGISTI, y.anahtar, "Atamanız değişti", "${ozet(y)} · ${f.joinToString(", ")}", z)
    }

    private fun farklar(e: ArsivMaci, y: ArsivMaci): List<String> = buildList {
        if (e.date != y.date) add("tarih ${e.date} → ${y.date}")
        if (e.time != y.time) add("saat ${e.time} → ${y.time}")
        if (AdKarsilastirma.anahtar(e.hall) != AdKarsilastirma.anahtar(y.hall)) add("salon ${y.hall}")
        if (e.teamA != y.teamA || e.teamB != y.teamB) add("takımlar değişti")
        if (e.benimRolum() != y.benimRolum()) add("göreviniz: ${y.benimRolum()}")
        val eh = e.hakemListesi.toSet()
        val yh = y.hakemListesi.toSet()
        if (eh != yh) add("hakem ekibi değişti")
    }

    private fun ozet(m: ArsivMaci) = "${m.date} ${m.time} · ${m.teamA} – ${m.teamB} · ${m.hall}"

    companion object {
        const val KAYNAK_HAKEM = "hakem"
        const val KAYNAK_MASA = "masa"
        const val KAYNAK_AB = "ankarabasket"
        const val TUR_BOLGE = "BÖLGE"

        fun pozisyonlar(a: AssignrAtama): List<String> =
            listOf(a.referee1, a.referee2, a.referee3).map { it?.trim().orEmpty() }

        private fun mutlak(taban: String, yol: String) =
            if (yol.startsWith("http")) yol else taban.trimEnd('/') + "/" + yol.trimStart('/')

        /** Aynı numaranın birden çok etkin kaydında en ileri tarih/saatli olan güncel kabul edilir (docs §1.1). */
        internal fun ertelemeleriIsaretle(maclar: MutableMap<String, ArsivMaci>) {
            maclar.values.filter { it.kaldirildi == null }.groupBy { it.matchNumber }
                .filterValues { it.size > 1 }
                .forEach { (_, liste) ->
                    val guncel = liste.maxBy { it.date + " " + it.time }
                    liste.forEach { e ->
                        maclar[e.anahtar] = if (e.anahtar == guncel.anahtar) e.copy(yerineGelen = null)
                        else e.copy(yerineGelen = guncel.anahtar)
                    }
                }
        }

        fun gecmiseEkle(gecmis: List<Degisiklik>, yeni: List<Degisiklik>): List<Degisiklik> =
            if (yeni.isEmpty()) gecmis else (yeni.reversed() + gecmis).take(Arsiv.GECMIS_SINIRI)
    }
}
