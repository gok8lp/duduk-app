package com.flugel.duduk.domain

import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.repo.LigAdi
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Maçın o anki saatine ve skor durumuna göre fikstür durum rozeti.
 */
enum class MacDurumu(val etiket: String) {
    CANLI("CANLI"),
    BITTI("BİTTİ"),
    GELECEK("GELECEK"),
}

/**
 * Fikstür üst hızlı zaman aralığı seçimi.
 */
enum class FiksturZamanAraligi(val etiket: String) {
    BUGUN("Bugün"),
    BU_HAFTA("Bu hafta"),
    TUMU("Tümü"),
}

/**
 * Yatay süzgeç çubuğundaki çoklu seçim kategorileri.
 */
enum class FiksturSuzgecKategorisi(val etiket: String) {
    LIG("Lig"),
    KUME("Küme"),
    YAS("Yaş"),
    SALON("Salon"),
    TAKIM("Takım"),
}

/**
 * Fikstür ekranı için saf süzgeç ve zaman seçimi ölçütü.
 */
data class FiksturSuzgecKriteri(
    val aralik: FiksturZamanAraligi = FiksturZamanAraligi.TUMU,
    val seciliGun: String? = null,
    val ligler: Set<String> = emptySet(),
    val kumeler: Set<String> = emptySet(),
    val yaslar: Set<String> = emptySet(),
    val salonlar: Set<String> = emptySet(),
    val takimlar: Set<String> = emptySet(),
    val takimArama: String = "",
) {
    /** Zaman seçimi dışındaki aktif süzgeç sayısı (rozet göstergesi için). */
    val seciliNitelikSayisi: Int
        get() = ligler.size +
            kumeler.size +
            yaslar.size +
            salonlar.size +
            takimlar.size +
            if (takimArama.isNotBlank()) 1 else 0

    val herhangiBirSuzgecAktifMi: Boolean
        get() = seciliNitelikSayisi > 0 || seciliGun != null || aralik != FiksturZamanAraligi.TUMU

    fun kategoriSeciliSayisi(kategori: FiksturSuzgecKategorisi): Int = when (kategori) {
        FiksturSuzgecKategorisi.LIG -> ligler.size
        FiksturSuzgecKategorisi.KUME -> kumeler.size
        FiksturSuzgecKategorisi.YAS -> yaslar.size
        FiksturSuzgecKategorisi.SALON -> salonlar.size
        FiksturSuzgecKategorisi.TAKIM -> takimlar.size + if (takimArama.isNotBlank()) 1 else 0
    }
}

/**
 * Fikstür süzgeç çipleri için mevcut seçenekler.
 */
data class FiksturSecenekleri(
    val ligler: List<String> = emptyList(),
    val kumeler: List<String> = emptyList(),
    val yaslar: List<String> = emptyList(),
    val salonlar: List<String> = emptyList(),
    val takimlar: List<String> = emptyList(),
) {
    fun secenekler(kategori: FiksturSuzgecKategorisi): List<String> = when (kategori) {
        FiksturSuzgecKategorisi.LIG -> ligler
        FiksturSuzgecKategorisi.KUME -> kumeler
        FiksturSuzgecKategorisi.YAS -> yaslar
        FiksturSuzgecKategorisi.SALON -> salonlar
        FiksturSuzgecKategorisi.TAKIM -> takimlar
    }
}

/**
 * Üst 5–7 günlük gün şeridindeki tek bir gün öğesi.
 */
data class FiksturGunSeridiOgesi(
    val tarih: LocalDate,
    val iso: String,
    val gunNumarasi: String,
    val gunAdi: String,
    val ayKisa: String,
    val bugunMu: Boolean,
    val macSayisi: Int,
    val gorevVarMi: Boolean,
)

/**
 * Yapışkan gün başlığı altında gösterilecek gün grubu.
 */
data class FiksturGunGrubu(
    val gunIso: String,
    val maclar: List<ArsivMaci>,
)

/**
 * Fikstür ekranı için saf süzme, gruplama, gün şeridi ve canlı/bitti/gelecek durum hesaplayıcı.
 * Tüm tarih/saat işlevleri test edilebilirlik için `bugun` / `simdi` parametreleri alır.
 */
object FiksturSuzgec {
    val TR_SAAT_DILIMI: ZoneId = ZoneId.of("Europe/Istanbul")
    const val CANLI_PENCERE_DAKIKA: Long = 105L
    const val VARSAYILAN_SERIT_GUN_SAYISI: Int = 7

    private val TR_GUNLER_KISA = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
    private val TR_AYLAR_KISA = listOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara",
    )
    private val U_RAKAM_REGEX = Regex("""\bU\s*(\d+)\b""")

    /** Maç başlangıç zamanını (tarih + saat) ayrıştırır; geçersizse null döner. */
    fun macZamani(mac: ArsivMaci): LocalDateTime? = runCatching {
        val tarih = LocalDate.parse(mac.date.trim().take(10))
        val parca = mac.time.trim().split(':')
        if (parca.size < 2) return null
        val saat = LocalTime.of(parca[0].toInt(), parca[1].toInt())
        LocalDateTime.of(tarih, saat)
    }.getOrNull()

    /** Maç tarihini ayrıştırır; geçersizse null döner. */
    fun macTarihi(mac: ArsivMaci): LocalDate? = runCatching {
        LocalDate.parse(mac.date.trim().take(10))
    }.getOrNull()

    /**
     * Maçın [simdi] (Europe/Istanbul) anına göre durumunu hesaplar:
     * - Skoru girilmişse [MacDurumu.BITTI].
     * - Başlangıç saati [simdi]'den ilerideyse [MacDurumu.GELECEK].
     * - Başlangıç saatinden itibaren `0..105` dakika penceresindeyse [MacDurumu.CANLI].
     * - Başlangıç saati + `105` dakika geçmişse (veya saatsiz kayıtta tarihi bugünden önceyse) [MacDurumu.BITTI].
     */
    fun macDurumu(
        mac: ArsivMaci,
        simdi: LocalDateTime = LocalDateTime.now(TR_SAAT_DILIMI),
    ): MacDurumu {
        if (mac.skor != null) return MacDurumu.BITTI
        val baslangic = macZamani(mac)
        if (baslangic != null) {
            val gecenDakika = Duration.between(baslangic, simdi).toMinutes()
            return when {
                gecenDakika < 0L -> MacDurumu.GELECEK
                gecenDakika <= CANLI_PENCERE_DAKIKA -> MacDurumu.CANLI
                else -> MacDurumu.BITTI
            }
        }
        val tarih = macTarihi(mac) ?: return MacDurumu.GELECEK
        return if (tarih.isBefore(simdi.toLocalDate())) MacDurumu.BITTI else MacDurumu.GELECEK
    }

    /** "Bu hafta" hızlı geçişinin bitiş günü (bugün dahil 7 günlük fikstür penceresi). */
    fun buHaftaBitis(bugun: LocalDate): LocalDate = bugun.plusDays(6)

    /** Maçın gösterilecek lig etiketini döndürür. */
    fun ligEtiketi(mac: ArsivMaci): String = mac.league.ifBlank { mac.matchType }.trim()

    /**
     * Lig adından küme/seviye etiketini çıkarır (ör. `"U 14 ERKEK C"` → `"C Kümesi"`,
     * `"U12 ELİT"` → `"Elit"`, `"U10 PREMİUM"` → `"Premium"`). Bulunamazsa null döner.
     */
    fun kumeEtiketi(mac: ArsivMaci): String? {
        val lig = mac.league.trim()
        if (lig.isEmpty()) return null
        val ayrisan = LigAdi.ayristir(lig)
        if (!ayrisan.sev.isNullOrBlank()) {
            return "${ayrisan.sev} Kümesi"
        }
        val katli = AdKarsilastirma.katla(lig)
        val kelimeler = katli.split(' ')
        return when {
            "ELIT" in kelimeler -> "Elit"
            "PREMIUM" in kelimeler -> "Premium"
            "GELISIM" in kelimeler -> "Gelişim"
            "SUPER" in kelimeler -> "Süper"
            else -> null
        }
    }

    /**
     * Lig/tür bilgisinden yaş kategorisini çıkarır (ör. `"U 14 ERKEK C"` → `"U14"`,
     * `"BÜYÜK ERKEK A"` → `"Büyükler"`, `"GENÇ ERKEKLER A"` → `"Gençler"`).
     */
    fun yasEtiketi(mac: ArsivMaci): String? {
        val lig = mac.league.trim()
        if (lig.isNotEmpty()) {
            val ayrisan = LigAdi.ayristir(lig)
            if (ayrisan.yas != null) {
                return if (ayrisan.yas == "BUYUKLER") "Büyükler" else ayrisan.yas
            }
        }
        val birlesik = AdKarsilastirma.katla("${mac.league} ${mac.matchType}")
        if (birlesik.isEmpty()) return null

        val uEslesme = U_RAKAM_REGEX.find(birlesik)
        if (uEslesme != null) {
            return "U${uEslesme.groupValues[1]}"
        }

        val kelimeler = birlesik.split(' ')
        return when {
            kelimeler.any {
                it.startsWith("BUYUK") || it.startsWith("SAMPIYONA") || it in setOf(
                    "BSL", "KBSL", "TBL", "TKBL", "TB2L", "EBBL", "KBBL",
                    "TSBSL", "ABEL", "ABKL", "BGL", "BKL", "ABL", "AA",
                )
            } -> "Büyükler"
            kelimeler.any { it.startsWith("UMIT") || it.startsWith("UNILIG") || it.startsWith("UNIVERSITE") } -> "Ümitler"
            kelimeler.any { it.startsWith("GENC") } -> "Gençler"
            kelimeler.any { it.startsWith("YILDIZ") } -> "Yıldızlar"
            kelimeler.any { it.startsWith("KUCUK") } -> "Küçükler"
            kelimeler.any { it.startsWith("MINIK") } -> "Minikler"
            else -> null
        }
    }

    /** Maçın salon etiketini döndürür; boşsa null. */
    fun salonEtiketi(mac: ArsivMaci): String? = mac.hall.trim().takeIf { it.isNotEmpty() }

    /** Etkin maçlardan tüm süzgeç kategorileri için sıralı seçenek listelerini üretir. */
    fun secenekleriOlustur(maclar: Collection<ArsivMaci>): FiksturSecenekleri {
        val etkinler = maclar.filter { it.etkin }
        val ligler = etkinler
            .map(::ligEtiketi)
            .filter { it.isNotEmpty() }
            .distinct()
            .sortedBy { AdKarsilastirma.katla(it) }

        val kumeler = etkinler
            .mapNotNull(::kumeEtiketi)
            .distinct()
            .sortedWith(compareBy({ kumeSiraAnahtari(it) }, { AdKarsilastirma.katla(it) }))

        val yaslar = etkinler
            .mapNotNull(::yasEtiketi)
            .distinct()
            .sortedWith(compareBy({ yasSiraAnahtari(it) }, { AdKarsilastirma.katla(it) }))

        val salonlar = etkinler
            .mapNotNull(::salonEtiketi)
            .distinct()
            .sortedBy { AdKarsilastirma.katla(it) }

        val takimlar = etkinler
            .flatMap { listOf(it.teamA.trim(), it.teamB.trim()) }
            .filter { it.isNotEmpty() }
            .distinctBy { AdKarsilastirma.katla(it) }
            .sortedBy { AdKarsilastirma.katla(it) }

        return FiksturSecenekleri(
            ligler = ligler,
            kumeler = kumeler,
            yaslar = yaslar,
            salonlar = salonlar,
            takimlar = takimlar,
        )
    }

    /**
     * Yalnız nitelik süzgeçlerini (lig, küme, yaş, salon, takım, takım arama) uygular.
     * Gün şeridi sayıları ve takvim noktaları bu sonuç üzerinden hesaplanır.
     */
    fun nitelikSuzgecindenGecir(
        maclar: Collection<ArsivMaci>,
        kriter: FiksturSuzgecKriteri,
    ): List<ArsivMaci> {
        val katliLigler = kriter.ligler.map { AdKarsilastirma.katla(it) }.toSet()
        val katliSalonlar = kriter.salonlar.map { AdKarsilastirma.katla(it) }.toSet()
        val katliTakimlar = kriter.takimlar.map { AdKarsilastirma.katla(it) }.toSet()
        val katliArama = AdKarsilastirma.katla(kriter.takimArama)

        return maclar.filter { mac ->
            if (!mac.etkin) return@filter false

            if (katliLigler.isNotEmpty()) {
                val lig = AdKarsilastirma.katla(ligEtiketi(mac))
                if (lig !in katliLigler) return@filter false
            }

            if (kriter.kumeler.isNotEmpty()) {
                val kume = kumeEtiketi(mac)
                if (kume == null || kume !in kriter.kumeler) return@filter false
            }

            if (kriter.yaslar.isNotEmpty()) {
                val yas = yasEtiketi(mac)
                if (yas == null || yas !in kriter.yaslar) return@filter false
            }

            if (katliSalonlar.isNotEmpty()) {
                val salon = salonEtiketi(mac)?.let { AdKarsilastirma.katla(it) }
                if (salon == null || salon !in katliSalonlar) return@filter false
            }

            if (katliTakimlar.isNotEmpty()) {
                val ev = AdKarsilastirma.katla(mac.teamA)
                val dep = AdKarsilastirma.katla(mac.teamB)
                if (ev !in katliTakimlar && dep !in katliTakimlar) return@filter false
            }

            if (katliArama.isNotEmpty()) {
                val ev = AdKarsilastirma.katla(mac.teamA)
                val dep = AdKarsilastirma.katla(mac.teamB)
                if (katliArama !in ev && katliArama !in dep) return@filter false
            }

            true
        }
    }

    /**
     * Zaman aralığı (`seciliGun`, `Bugün`, `Bu hafta`, `Tümü`) süzgecini uygular.
     */
    fun zamanSuzgecindenGecir(
        maclar: Collection<ArsivMaci>,
        kriter: FiksturSuzgecKriteri,
        bugun: LocalDate = LocalDate.now(TR_SAAT_DILIMI),
    ): List<ArsivMaci> {
        val bugunIso = bugun.toString()
        val seciliGun = kriter.seciliGun?.takeIf { it.isNotBlank() }
        if (seciliGun != null) {
            return maclar.filter { it.date == seciliGun }
        }
        return when (kriter.aralik) {
            FiksturZamanAraligi.BUGUN -> maclar.filter { it.date == bugunIso }
            FiksturZamanAraligi.BU_HAFTA -> {
                val bitisIso = buHaftaBitis(bugun).toString()
                maclar.filter { it.date in bugunIso..bitisIso }
            }
            FiksturZamanAraligi.TUMU -> maclar.toList()
        }
    }

    /**
     * Tüm süzgeçleri (nitelik + zaman) uygular ve fikstür akışı için sıralar.
     * - Gelecek ve bugünkü maçlar tarih+saat artan sırada üstte,
     * - Geçmiş maçlar tarih azalan, gün içinde saat artan sırada altta yer alır.
     */
    fun suz(
        maclar: Collection<ArsivMaci>,
        kriter: FiksturSuzgecKriteri,
        bugun: LocalDate = LocalDate.now(TR_SAAT_DILIMI),
    ): List<ArsivMaci> {
        val nitelik = nitelikSuzgecindenGecir(maclar, kriter)
        val zaman = zamanSuzgecindenGecir(nitelik, kriter, bugun)
        return sirala(zaman, bugun)
    }

    /**
     * Maçları gün gruplarına ayırır. Sıra: bugün ve gelecek günler artan, geçmiş günler azalan;
     * her günün içinde saat artan.
     */
    fun gunlereGoreGrupla(
        maclar: Collection<ArsivMaci>,
        bugun: LocalDate = LocalDate.now(TR_SAAT_DILIMI),
    ): List<FiksturGunGrubu> {
        if (maclar.isEmpty()) return emptyList()
        val siralanmis = sirala(maclar, bugun)
        return siralanmis
            .filter { it.date.isNotBlank() }
            .groupBy { it.date }
            .entries
            .map { (gunIso, liste) ->
                FiksturGunGrubu(
                    gunIso = gunIso,
                    maclar = liste.sortedWith(compareBy<ArsivMaci> { it.time }.thenBy { it.matchNumber }),
                )
            }
    }

    /**
     * Üstte gösterilecek 5–7 günlük gün şeridini oluşturur.
     * Varsayılan olarak `bugun` ile başlayan [gunSayisi] günü üretir; eğer seçili gün bu pencerenin
     * dışındaysa seçili günü ortalayacak şekilde pencereyi kaydırır.
     */
    fun gunSeridiOlustur(
        nitelikSuzulmusMaclar: Collection<ArsivMaci>,
        kullaniciAdi: String,
        bugun: LocalDate = LocalDate.now(TR_SAAT_DILIMI),
        seciliGun: String? = null,
        gunSayisi: Int = VARSAYILAN_SERIT_GUN_SAYISI,
    ): List<FiksturGunSeridiOgesi> {
        val adet = gunSayisi.coerceIn(5, 7)
        val seciliTarih = seciliGun?.let { runCatching { LocalDate.parse(it.trim().take(10)) }.getOrNull() }
        val pencereSonu = bugun.plusDays((adet - 1).toLong())
        val baslangic = when {
            seciliTarih == null -> bugun
            !seciliTarih.isBefore(bugun) && !seciliTarih.isAfter(pencereSonu) -> bugun
            else -> seciliTarih.minusDays((adet / 2).toLong())
        }

        val gunMacSayilari = nitelikSuzulmusMaclar.groupingBy { it.date }.eachCount()
        val gorevGunleri = if (kullaniciAdi.isBlank()) {
            emptySet()
        } else {
            nitelikSuzulmusMaclar
                .filter { it.gorevliMi(kullaniciAdi) }
                .map { it.date }
                .toSet()
        }

        return (0 until adet).map { ofset ->
            val tarih = baslangic.plusDays(ofset.toLong())
            val iso = tarih.toString()
            val bugunMu = tarih == bugun
            val gunAdi = if (bugunMu) "Bugün" else TR_GUNLER_KISA[(tarih.dayOfWeek.value - 1).coerceIn(0, 6)]
            val ayKisa = TR_AYLAR_KISA[(tarih.monthValue - 1).coerceIn(0, 11)]
            FiksturGunSeridiOgesi(
                tarih = tarih,
                iso = iso,
                gunNumarasi = tarih.dayOfMonth.toString(),
                gunAdi = gunAdi,
                ayKisa = ayKisa,
                bugunMu = bugunMu,
                macSayisi = gunMacSayilari[iso] ?: 0,
                gorevVarMi = iso in gorevGunleri,
            )
        }
    }

    /**
     * İlk açılış için akıllı başlangıç ölçütü seçer:
     * - [baslangicGun] verilmişse o günü seçer.
     * - Bugün maç varsa "Bugün" aralığını seçer.
     * - Önümüzdeki 7 günde maç varsa "Bu hafta" aralığını seçer.
     * - Aksi halde (ör. arşivde yalnız geçmiş/daha uzak tarihler varsa) "Tümü"nü gösterir.
     */
    fun varsayilanKriter(
        maclar: Collection<ArsivMaci>,
        bugun: LocalDate = LocalDate.now(TR_SAAT_DILIMI),
        baslangicGun: String? = null,
    ): FiksturSuzgecKriteri {
        val temizBaslangic = baslangicGun?.takeIf { it.isNotBlank() }
        if (temizBaslangic != null) {
            return FiksturSuzgecKriteri(
                aralik = if (temizBaslangic == bugun.toString()) FiksturZamanAraligi.BUGUN else FiksturZamanAraligi.TUMU,
                seciliGun = temizBaslangic,
            )
        }
        val etkinler = maclar.filter { it.etkin }
        val bugunIso = bugun.toString()
        val haftaSonuIso = buHaftaBitis(bugun).toString()
        return when {
            etkinler.any { it.date == bugunIso } -> FiksturSuzgecKriteri(
                aralik = FiksturZamanAraligi.BUGUN,
                seciliGun = bugunIso,
            )
            etkinler.any { it.date in bugunIso..haftaSonuIso } -> FiksturSuzgecKriteri(
                aralik = FiksturZamanAraligi.BU_HAFTA,
                seciliGun = null,
            )
            else -> FiksturSuzgecKriteri(
                aralik = FiksturZamanAraligi.TUMU,
                seciliGun = null,
            )
        }
    }

    private fun sirala(maclar: Collection<ArsivMaci>, bugun: LocalDate): List<ArsivMaci> {
        val bugunIso = bugun.toString()
        val (gelecekVeBugun, gecmis) = maclar.partition { it.date >= bugunIso }
        val siraliGelecek = gelecekVeBugun.sortedWith(
            compareBy<ArsivMaci> { it.date }.thenBy { it.time }.thenBy { it.matchNumber },
        )
        val siraliGecmis = gecmis.sortedWith(
            compareByDescending<ArsivMaci> { it.date }.thenBy { it.time }.thenBy { it.matchNumber },
        )
        return siraliGelecek + siraliGecmis
    }

    private fun kumeSiraAnahtari(kume: String): Int = when {
        kume.startsWith("A ") -> 1
        kume.startsWith("B ") -> 2
        kume.startsWith("C ") -> 3
        kume.startsWith("D ") -> 4
        kume == "Süper" -> 5
        kume == "Elit" -> 6
        kume == "Premium" -> 7
        kume == "Gelişim" -> 8
        else -> 99
    }

    private fun yasSiraAnahtari(yas: String): Int {
        if (yas.startsWith("U") && yas.length > 1) {
            yas.drop(1).toIntOrNull()?.let { return it }
        }
        return when (yas) {
            "Minikler" -> 9
            "Küçükler" -> 13
            "Yıldızlar" -> 15
            "Gençler" -> 18
            "Ümitler" -> 21
            "Büyükler" -> 30
            else -> 99
        }
    }
}
