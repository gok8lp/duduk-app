package com.flugel.duduk.domain

/**
 * Hakem kural ve işaret hızlı başvuru kategorileri.
 */
enum class KuralKategorisi(val etiket: String) {
    IHLALLER("İhlaller"),
    FAULLER("Fauller"),
    ZAMAN_KURALLARI("Zaman kuralları"),
    HAKEM_ISARETLERI("Hakem işaretleri"),
    MEKANIK_POZISYON("Mekanik/pozisyon"),
    MASA_GOREVLILERI("Masa görevlileri"),
}

/**
 * Tekil hakem başvuru maddesi.
 * İçerik, saha içi hızlı hatırlatma amacıyla özetlenmiş özgün hakem notlarından oluşur.
 */
data class KuralKonusu(
    val id: String,
    val baslik: String,
    val kategori: KuralKategorisi,
    val ozet: String,
    val anahtarKelimeler: List<String> = emptyList(),
    val maddeNo: String? = null,
)

/**
 * Kural arama çıktısı. [skor] büyükten küçüğe sıralanır; sorgu boşken 0 olabilir.
 */
data class KuralAramaSonucu(
    val konu: KuralKonusu,
    val skor: Int = 0,
)

/**
 * Basketbol hakemliği kural, mekanik, işaret ve masa görevleri hızlı başvuru dizini.
 * Android bağımlılığı olmayan saf Kotlin domain bileşenidir.
 */
object KuralBasvuru {

    /**
     * Verilen [sorgu], [kategori] ve [favoriIdler] ölçütlerine göre [kaynak] listesini süzer ve puanlar.
     * Sorgu boşsa mevcut sıra korunur; sorgu doluysa ön ek, kelime ve özet eşleşme puanına göre sıralanır.
     */
    fun ara(
        sorgu: String = "",
        kategori: KuralKategorisi? = null,
        favoriIdler: Set<String> = emptySet(),
        yalnizFavoriler: Boolean = false,
        kaynak: List<KuralKonusu> = tumKurallar,
    ): List<KuralAramaSonucu> {
        val suzulmus = kaynak.filter { konu ->
            (kategori == null || konu.kategori == kategori) &&
                (!yalnizFavoriler || konu.id in favoriIdler)
        }
        val sorguKatli = turkceKatla(sorgu)
        if (sorguKatli.isEmpty()) {
            return suzulmus.map { KuralAramaSonucu(konu = it, skor = 0) }
        }

        val sorguKelimeleri = sorguKatli.split(' ').filter { it.isNotEmpty() }
        return suzulmus.mapNotNull { konu ->
            val puan = konuPuanla(sorguKatli, sorguKelimeleri, konu)
            if (puan > 0) KuralAramaSonucu(konu = konu, skor = puan) else null
        }.sortedWith(
            compareByDescending<KuralAramaSonucu> { it.skor }
                .thenByDescending { it.konu.id in favoriIdler }
                .thenBy { it.konu.baslik },
        )
    }

    /** Yalnız [KuralKonusu] listesi gereken yerler için [ara] kısayolu. */
    fun filtrele(
        sorgu: String = "",
        kategori: KuralKategorisi? = null,
        favoriIdler: Set<String> = emptySet(),
        yalnizFavoriler: Boolean = false,
        kaynak: List<KuralKonusu> = tumKurallar,
    ): List<KuralKonusu> = ara(
        sorgu = sorgu,
        kategori = kategori,
        favoriIdler = favoriIdler,
        yalnizFavoriler = yalnizFavoriler,
        kaynak = kaynak,
    ).map { it.konu }

    /**
     * Türkçe karakterleri (`ı/i/İ/I`, `ş/Ş`, `ğ/Ğ`, `ç/Ç`, `ö/Ö`, `ü/Ü`) ASCII karşılığına katlar,
     * noktalama ve fazla boşlukları tek boşluğa indirger.
     */
    fun turkceKatla(metin: String): String {
        if (metin.isEmpty()) return ""
        return katlaVeIndeksle(metin).first
    }

    /**
     * [metin] içinde [sorgu] ile eşleşen orijinal karakter aralıklarını (vurgulama için) döndürür.
     */
    fun eslesenAraliklar(metin: String, sorgu: String): List<IntRange> {
        if (metin.isEmpty() || sorgu.isBlank()) return emptyList()
        val sorguKatli = turkceKatla(sorgu)
        if (sorguKatli.isEmpty()) return emptyList()

        val (katliMetin, indeksHaritasi) = katlaVeIndeksle(metin)
        if (katliMetin.isEmpty()) return emptyList()

        val araliklar = mutableListOf<IntRange>()
        tumAltDiziAraliklari(katliMetin, sorguKatli, indeksHaritasi, araliklar)

        if (araliklar.isEmpty()) {
            val kelimeler = sorguKatli.split(' ').filter { it.isNotEmpty() }
            for (kelime in kelimeler) {
                tumAltDiziAraliklari(katliMetin, kelime, indeksHaritasi, araliklar)
            }
        }
        return araliklariBirlestir(araliklar)
    }

    private fun konuPuanla(
        sorguKatli: String,
        sorguKelimeleri: List<String>,
        konu: KuralKonusu,
    ): Int {
        var enYuksek = baslikPuanla(sorguKatli, sorguKelimeleri, turkceKatla(konu.baslik))

        for (anahtar in konu.anahtarKelimeler) {
            val p = ikincilAlanPuanla(
                sorguKatli = sorguKatli,
                sorguKelimeleri = sorguKelimeleri,
                alanKatli = turkceKatla(anahtar),
                tabanTam = 560,
                tabanOnek = 500,
                tabanKelime = 430,
                tabanIcerir = 340,
            )
            if (p > enYuksek) enYuksek = p
        }

        konu.maddeNo?.let { madde ->
            val p = ikincilAlanPuanla(
                sorguKatli = sorguKatli,
                sorguKelimeleri = sorguKelimeleri,
                alanKatli = turkceKatla(madde),
                tabanTam = 380,
                tabanOnek = 330,
                tabanKelime = 290,
                tabanIcerir = 240,
            )
            if (p > enYuksek) enYuksek = p
        }

        val kategoriPuan = ikincilAlanPuanla(
            sorguKatli = sorguKatli,
            sorguKelimeleri = sorguKelimeleri,
            alanKatli = turkceKatla(konu.kategori.etiket),
            tabanTam = 280,
            tabanOnek = 240,
            tabanKelime = 210,
            tabanIcerir = 170,
        )
        if (kategoriPuan > enYuksek) enYuksek = kategoriPuan

        val ozetPuan = ozetPuanla(sorguKatli, sorguKelimeleri, turkceKatla(konu.ozet))
        if (ozetPuan > enYuksek) enYuksek = ozetPuan

        // Çoklu kelime birden fazla alana dağılmışsa (ör. "24 saniye sifirlama")
        if (enYuksek == 0 && sorguKelimeleri.size > 1) {
            val birlesik = buildString {
                append(turkceKatla(konu.baslik))
                append(' ')
                append(turkceKatla(konu.kategori.etiket))
                konu.maddeNo?.let {
                    append(' ')
                    append(turkceKatla(it))
                }
                for (a in konu.anahtarKelimeler) {
                    append(' ')
                    append(turkceKatla(a))
                }
                append(' ')
                append(turkceKatla(konu.ozet))
            }
            val birlesikKelimeler = birlesik.split(' ').filter { it.isNotEmpty() }
            if (sorguKelimeleri.all { sk -> birlesikKelimeler.any { it.startsWith(sk) } }) {
                enYuksek = 140
            } else if (sorguKelimeleri.all { sk -> birlesik.contains(sk) }) {
                enYuksek = 110
            }
        }

        return enYuksek
    }

    private fun baslikPuanla(
        sorguKatli: String,
        sorguKelimeleri: List<String>,
        baslikKatli: String,
    ): Int {
        if (baslikKatli.isEmpty()) return 0
        if (baslikKatli == sorguKatli) return 1000
        if (baslikKatli.startsWith(sorguKatli)) {
            val uzunlukFarki = (baslikKatli.length - sorguKatli.length).coerceAtMost(80)
            return 850 - uzunlukFarki
        }
        val kelimeler = baslikKatli.split(' ').filter { it.isNotEmpty() }
        if (kelimeler.any { it == sorguKatli }) return 720
        val onekEslesen = kelimeler.filter { it.startsWith(sorguKatli) }
        if (onekEslesen.isNotEmpty()) {
            val enKisaFark = onekEslesen.minOf { it.length - sorguKatli.length }.coerceAtMost(50)
            return 640 - enKisaFark
        }
        if (sorguKelimeleri.size > 1) {
            if (sorguKelimeleri.all { sk -> kelimeler.any { it.startsWith(sk) } }) return 590
            if (sorguKelimeleri.all { sk -> baslikKatli.contains(sk) }) return 510
        }
        if (baslikKatli.contains(sorguKatli)) return 460
        return 0
    }

    private fun ikincilAlanPuanla(
        sorguKatli: String,
        sorguKelimeleri: List<String>,
        alanKatli: String,
        tabanTam: Int,
        tabanOnek: Int,
        tabanKelime: Int,
        tabanIcerir: Int,
    ): Int {
        if (alanKatli.isEmpty()) return 0
        if (alanKatli == sorguKatli) return tabanTam
        if (alanKatli.startsWith(sorguKatli)) return tabanOnek
        val kelimeler = alanKatli.split(' ').filter { it.isNotEmpty() }
        if (kelimeler.any { it == sorguKatli || it.startsWith(sorguKatli) }) return tabanKelime
        if (sorguKelimeleri.size > 1 && sorguKelimeleri.all { sk -> kelimeler.any { it.startsWith(sk) } }) {
            return tabanKelime - 20
        }
        if (alanKatli.contains(sorguKatli)) return tabanIcerir
        return 0
    }

    private fun ozetPuanla(
        sorguKatli: String,
        sorguKelimeleri: List<String>,
        ozetKatli: String,
    ): Int {
        if (ozetKatli.isEmpty()) return 0
        if (ozetKatli.contains(sorguKatli)) return 230
        val kelimeler = ozetKatli.split(' ').filter { it.isNotEmpty() }
        if (kelimeler.any { it.startsWith(sorguKatli) }) return 200
        if (sorguKelimeleri.size > 1 && sorguKelimeleri.all { sk -> kelimeler.any { it.startsWith(sk) } }) {
            return 180
        }
        if (sorguKelimeleri.size > 1 && sorguKelimeleri.all { ozetKatli.contains(it) }) return 150
        return 0
    }

    private fun katlaVeIndeksle(metin: String): Pair<String, IntArray> {
        val sb = StringBuilder(metin.length)
        val indeksler = ArrayList<Int>(metin.length)
        var oncekiBosluk = true

        for (i in metin.indices) {
            val ham = metin[i]
            if (ham in '\u0300'..'\u036F') continue
            val k = karakterKatla(ham)
            if (k == ' ') {
                if (!oncekiBosluk) {
                    sb.append(' ')
                    indeksler.add(i)
                    oncekiBosluk = true
                }
            } else {
                sb.append(k)
                indeksler.add(i)
                oncekiBosluk = false
            }
        }
        if (sb.isNotEmpty() && sb.last() == ' ') {
            sb.deleteCharAt(sb.length - 1)
            indeksler.removeAt(indeksler.size - 1)
        }
        return sb.toString() to indeksler.toIntArray()
    }

    private fun karakterKatla(c: Char): Char = when (c) {
        'ç', 'Ç' -> 'c'
        'ğ', 'Ğ' -> 'g'
        'ı', 'I', 'i', 'İ', 'î', 'Î', 'ì', 'Ì', 'í', 'Í' -> 'i'
        'ö', 'Ö', 'ô', 'Ô', 'ò', 'Ò', 'ó', 'Ó' -> 'o'
        'ş', 'Ş' -> 's'
        'ü', 'Ü', 'û', 'Û', 'ù', 'Ù', 'ú', 'Ú' -> 'u'
        'â', 'Â', 'à', 'À', 'á', 'Á', 'ä', 'Ä' -> 'a'
        'ê', 'Ê', 'è', 'È', 'é', 'É', 'ë', 'Ë' -> 'e'
        in 'A'..'Z' -> (c.code + 32).toChar()
        in 'a'..'z', in '0'..'9' -> c
        else -> ' '
    }

    private fun tumAltDiziAraliklari(
        katliMetin: String,
        aranan: String,
        indeksHaritasi: IntArray,
        hedef: MutableList<IntRange>,
    ) {
        if (aranan.isEmpty()) return
        var bas = 0
        while (bas <= katliMetin.length - aranan.length) {
            val bulunan = katliMetin.indexOf(aranan, bas)
            if (bulunan < 0) break
            val orijinalBas = indeksHaritasi[bulunan]
            val orijinalBit = indeksHaritasi[bulunan + aranan.length - 1]
            hedef += (orijinalBas..orijinalBit)
            bas = bulunan + aranan.length
        }
    }

    private fun araliklariBirlestir(araliklar: List<IntRange>): List<IntRange> {
        if (araliklar.size <= 1) return araliklar
        val sirali = araliklar.sortedBy { it.first }
        val sonuc = mutableListOf<IntRange>()
        var guncel = sirali.first()
        for (i in 1 until sirali.size) {
            val sonraki = sirali[i]
            guncel = if (sonraki.first <= guncel.last + 1) {
                guncel.first..maxOf(guncel.last, sonraki.last)
            } else {
                sonuc += guncel
                sonraki
            }
        }
        sonuc += guncel
        return sonuc
    }

    /** Hakemin saha içinde ve maç öncesi hızlıca göz atabileceği gömülü 44 kural/işaret notu. */
    val tumKurallar: List<KuralKonusu> = listOf(
        // -------------------------------------------------------------------------------------
        // Zaman kuralları (8)
        // -------------------------------------------------------------------------------------
        KuralKonusu(
            id = "zaman-sut-saati-24",
            baslik = "Şut saati (24 saniye)",
            kategori = KuralKategorisi.ZAMAN_KURALLARI,
            ozet = "Canlı top kontrolü elde eden takım 24 saniye içinde şut denemelidir ve top çember demirine değmelidir. Süre dolduğunda şut havadaysa topun çembere temasına kadar korna çalsa da oyun sürer; değmezse ihlal verilir.",
            anahtarKelimeler = listOf("24 sn", "hücum süresi", "çember", "şut saati"),
            maddeNo = "Md. 29",
        ),
        KuralKonusu(
            id = "zaman-sut-saati-sifirlama",
            baslik = "Şut saati sıfırlama (14 / 24 saniye)",
            kategori = KuralKategorisi.ZAMAN_KURALLARI,
            ozet = "Hücum ribaundu, hava atışı sonrası aynı takımın hücumda kalması veya ön sahada savunma faulü/tekme sonrası 14 saniyenin altındaysa süre 14'e tamamlanır, 14 ve üzerindeyse olduğu gibi kalır. Yeni takım kontrolünde ya da geri sahada verilen yeni oyuna sokmada sayaç 24'e sıfırlanır.",
            anahtarKelimeler = listOf("14 saniye", "24 saniye", "reset", "hücum ribaundu", "sıfırlama"),
            maddeNo = "Md. 29",
        ),
        KuralKonusu(
            id = "zaman-8-saniye",
            baslik = "8 saniye geri saha geçişi",
            kategori = KuralKategorisi.ZAMAN_KURALLARI,
            ozet = "Kendi geri sahasında canlı top kontrolü kuran takım 8 saniye içinde topu ön sahaya geçirmelidir. Topun ve topu süren oyuncunun iki ayağının orta çizgiyi tamamen geçmiş olması gerekir.",
            anahtarKelimeler = listOf("8 sn", "orta saha", "geri saha", "ön saha"),
            maddeNo = "Md. 28",
        ),
        KuralKonusu(
            id = "zaman-5-saniye",
            baslik = "5 saniye (oyuna sokma ve sıkı savunma)",
            kategori = KuralKategorisi.ZAMAN_KURALLARI,
            ozet = "Kenar veya dip çizgiden topu oyuna sokan oyuncu 5 saniye içinde pası elinden çıkarmalıdır. Oyun içinde yaklaşık bir metre mesafeden aktif savunulan ve topu elinde tutan oyuncu da 5 saniye içinde pas, şut ya da dribling yapmalıdır.",
            anahtarKelimeler = listOf("5 sn", "kenardan sokma", "yakın savunma", "sıkı savunma"),
            maddeNo = "Md. 17 / 27",
        ),
        KuralKonusu(
            id = "zaman-3-saniye",
            baslik = "3 saniye kısıtlı alan kuralı",
            kategori = KuralKategorisi.ZAMAN_KURALLARI,
            ozet = "Top ön sahada takım kontrolündeyken hücum oyuncusu rakip boyalı alanda ardışık 3 saniyeden fazla kalamaz. Dışarı çıkmaya çalışıyorsa veya top şut için elden çıkmak üzereyse kısa süreli tolerans tanınır.",
            anahtarKelimeler = listOf("3 sn", "boyalı alan", "kısıtlı alan", "hücum"),
            maddeNo = "Md. 26",
        ),
        KuralKonusu(
            id = "zaman-periyot-uzatma",
            baslik = "Oyun süresi ve uzatma periyotları",
            kategori = KuralKategorisi.ZAMAN_KURALLARI,
            ozet = "Karşılaşma 10 dakikalık dört periyottan oluşur; eşitlik bozulmazsa kazanan çıkana kadar 5 dakikalık uzatma oynanır. 4. periyot ve her uzatmanın son 2 dakikasında geçerli saha içi sayı sonrası oyun saati durdurulur.",
            anahtarKelimeler = listOf("10 dakika", "uzatma", "son 2 dakika", "periyot"),
            maddeNo = "Md. 8",
        ),
        KuralKonusu(
            id = "zaman-mola-haklari",
            baslik = "Mola süreleri ve hakları",
            kategori = KuralKategorisi.ZAMAN_KURALLARI,
            ozet = "Her mola 1 dakikadır; ilk yarıda 2, ikinci yarıda 3 mola hakkı vardır ancak son 2 dakikada en fazla 2 mola kullanılabilir. Her uzatma periyodunda takımlara 1 yeni mola verilir ve kullanılmayanlar sonraki yarıya devredilmez.",
            anahtarKelimeler = listOf("mola", "1 dakika", "son 2 dakika", "hak"),
            maddeNo = "Md. 18",
        ),
        KuralKonusu(
            id = "zaman-oyuncu-degisikligi",
            baslik = "Oyuncu değişikliği kuralları",
            kategori = KuralKategorisi.ZAMAN_KURALLARI,
            ozet = "Değişiklik yalnızca oyun saati durduğunda ve masa önceden bilgilendirildiğinde yapılır. Son 2 dakikada sayı sonrası oyun durduğunda yalnız sayı yiyen takım değişiklik isteyebilir; o isterse rakip de eşlik edebilir.",
            anahtarKelimeler = listOf("değişiklik", "bench", "ölü top", "son 2 dakika"),
            maddeNo = "Md. 19",
        ),

        // -------------------------------------------------------------------------------------
        // İhlaller (7)
        // -------------------------------------------------------------------------------------
        KuralKonusu(
            id = "ihlal-geri-saha",
            baslik = "Topun geri sahaya dönmesi (geri saha ihlali)",
            kategori = KuralKategorisi.IHLALLER,
            ozet = "Ön sahada canlı top kontrolü sağlandıktan sonra top hücum takımı oyuncusunun temasıyla geri sahaya döndürülemez. Topun veya topu kontrol eden oyuncunun orta çizgiye teması geri saha sayılır; savunma dokunuşuyla geri kaçan top ihlal oluşturmaz.",
            anahtarKelimeler = listOf("backcourt", "orta çizgi", "geri pas", "ön saha"),
            maddeNo = "Md. 30",
        ),
        KuralKonusu(
            id = "ihlal-adim",
            baslik = "Adım ihlali (hatalı yürüme)",
            kategori = KuralKategorisi.IHLALLER,
            ozet = "Topu kontrol eden oyuncu sabitken belirlenen pivot ayağını yerden kaldırıp top elden çıkmadan tekrar yere basamaz. Driblinge başlarken top elden çıkmadan pivot ayak yerden kalkarsa da adım ihlali çalınır.",
            anahtarKelimeler = listOf("steps", "yürüme", "pivot ayak", "stop"),
            maddeNo = "Md. 25",
        ),
        KuralKonusu(
            id = "ihlal-cift-dribling",
            baslik = "Çift dribling ve top taşıma",
            kategori = KuralKategorisi.IHLALLER,
            ozet = "Dribling sonlandırılıp top iki elle tutulduktan veya durdurulduktan sonra pas ya da şut dışında yeniden top sürülemez. Top sürerken avuç içinin topun altına girerek topu duraklatıp sürüklemesi de top taşıma ihlalidir.",
            anahtarKelimeler = listOf("double dribble", "carrying", "top sürme", "taşıma"),
            maddeNo = "Md. 24",
        ),
        KuralKonusu(
            id = "ihlal-cizgi-disi",
            baslik = "Sınır çizgisi (saha dışı) ihlali",
            kategori = KuralKategorisi.IHLALLER,
            ozet = "Topun saha çizgilerine, çizgi dışındaki zemine veya saha dışındaki bir oyuncuya/nesneye temasıyla top ölü hale gelir. Sınır çizgisinin kendisi saha dışı kabul edilir ve oyuna sokma hakkı son dokunan oyuncunun rakibine geçer.",
            anahtarKelimeler = listOf("out of bounds", "çizgi", "saha dışı", "kenar"),
            maddeNo = "Md. 23",
        ),
        KuralKonusu(
            id = "ihlal-ayak-yumruk",
            baslik = "Topa kasıtlı ayak veya yumrukla temas",
            kategori = KuralKategorisi.IHLALLER,
            ozet = "Topa kasıtlı olarak ayakla vurmak, bacakla yönünü kesmek veya yumrukla müdahale etmek ihlaldir. Topun bacağa ya da ayağa istemsiz çarpması ise ihlal sayılmaz ve oyun akışı sürer.",
            anahtarKelimeler = listOf("tekme", "ayak", "yumruk", "kasıtlı"),
            maddeNo = "Md. 13",
        ),
        KuralKonusu(
            id = "ihlal-goaltending",
            baslik = "Çember müdahalesi ve goaltending",
            kategori = KuralKategorisi.IHLALLER,
            ozet = "Şut topu çembere doğru düşüşe geçtikten sonra veya panyaya çarpıp çember yüksekliğinin üzerindeyken iki takım oyuncusu da topa dokunamaz. Top çember silindiri üzerindeyken potaya ya da ağa tutunarak yön değiştirmek de yasaktır.",
            anahtarKelimeler = listOf("silindir", "panya", "düşüş", "blok", "interference"),
            maddeNo = "Md. 31",
        ),
        KuralKonusu(
            id = "ihlal-serbest-atis",
            baslik = "Serbest atış ihlalleri",
            kategori = KuralKategorisi.IHLALLER,
            ozet = "Atıcı top çembere değene kadar serbest atış çizgisine basamaz veya öne geçemez; ayrıca düdükten sonra 5 saniye içinde şutunu kullanmalıdır. Kulvardaki oyuncular atıcının elinden top çıkana dek yerinden çıkamaz, üç sayı dışındakiler çembere temas bekler.",
            anahtarKelimeler = listOf("faul atışı", "kulvar", "çizgi", "5 saniye"),
            maddeNo = "Md. 43",
        ),

        // -------------------------------------------------------------------------------------
        // Fauller (9)
        // -------------------------------------------------------------------------------------
        KuralKonusu(
            id = "faul-silindir",
            baslik = "Kişisel faul ve silindir ilkesi",
            kategori = KuralKategorisi.FAULLER,
            ozet = "Her oyuncunun zeminde kapladığı ve yukarı uzanan dikey bir silindir hakkı vardır. Rakibin silindirine izinsiz girip denge veya hareket avantajı bozan bedensel temas kişisel faul olarak değerlendirilir.",
            anahtarKelimeler = listOf("silindir", "temas", "dikeylik", "kişisel faul"),
            maddeNo = "Md. 33 / 34",
        ),
        KuralKonusu(
            id = "faul-hucum-sarj-blok",
            baslik = "Hücum faulü (şarj) ve savunma bloğu",
            kategori = KuralKategorisi.FAULLER,
            ozet = "Savunma oyuncusu temas anından önce iki ayağıyla zeminde yüzü rakibe dönük yasal savunma pozisyonu kurduysa çarpan hücumcuya hücum faulü çalınır. Pozisyon zamanında kurulmamışsa veya savunmacı yana/ileri geçip yol kesmişse blok faulü verilir.",
            anahtarKelimeler = listOf("şarj", "blok", "yasal pozisyon", "hücum faul"),
            maddeNo = "Md. 33",
        ),
        KuralKonusu(
            id = "faul-yari-daire",
            baslik = "Şarj olmayan yarım daire alanı",
            kategori = KuralKategorisi.FAULLER,
            ozet = "Pota altındaki yarım daire içinde veya çizgisine basarak duran savunmacıya havadaki hücumcunun çarpması hücum faulü olarak çalınmaz. Ancak hücumcunun kasıtlı dirsek, diz veya el itmesi ayrı faul olarak cezalandırılabilir.",
            anahtarKelimeler = listOf("no charge", "yarım daire", "pota altı", "hava teması"),
            maddeNo = "Md. 33",
        ),
        KuralKonusu(
            id = "faul-teknik",
            baslik = "Teknik faul",
            kategori = KuralKategorisi.FAULLER,
            ozet = "Hakemle aşırı tartışma, oyunu geciktirme, sahte düşüş (flop) veya sportmenlik dışı temassız davranışlarda teknik faul verilir. Rakip takım 1 serbest atış kullanır ve ardından oyun kesildiği noktadan aynı şekilde devam eder.",
            anahtarKelimeler = listOf("itiraz", "flop", "geciktirme", "bench teknik"),
            maddeNo = "Md. 36",
        ),
        KuralKonusu(
            id = "faul-sportmenlik-disi",
            baslik = "Sportmenlik dışı faul kriterleri (C1–C5)",
            kategori = KuralKategorisi.FAULLER,
            ozet = "Topa meşru oynamama (C1), aşırı sert temas (C2), hızlı hücumu kesen gereksiz temas (C3), açık sahada arkadan veya yandan müdahale (C4) ve son 2 dakikada top oyuna sokulmadan yapılan temas (C5) sportmenlik dışı sayılır. Rakibe 2 serbest atış ve ön saha oyuna sokma çizgisinden top verilir.",
            anahtarKelimeler = listOf("unsportsmanlike", "c1", "c2", "c3", "c4", "c5", "kasıtlı"),
            maddeNo = "Md. 37",
        ),
        KuralKonusu(
            id = "faul-diskalifiye",
            baslik = "Diskalifiye edici faul ve ihraç",
            kategori = KuralKategorisi.FAULLER,
            ozet = "Aşırı şiddetli, kasıtlı zarar verici davranışlarda doğrudan; ayrıca 2 teknik, 2 sportmenlik dışı veya 1 teknik + 1 sportmenlik dışı faulde oyuncu ihraç edilir. Rakip 2 serbest atış kullanır ve ön saha oyuna sokma çizgisinden topu oyuna sokar.",
            anahtarKelimeler = listOf("ihraç", "oyun dışı", "kavga", "2 teknik"),
            maddeNo = "Md. 38",
        ),
        KuralKonusu(
            id = "faul-cift-faul",
            baslik = "Çift faul uygulaması",
            kategori = KuralKategorisi.FAULLER,
            ozet = "İki rakip oyuncunun neredeyse aynı anda birbirine eşit şiddette kişisel faul yapması durumunda her ikisine de faul yazılır. Serbest atış verilmez; oyun son top kontrolüne sahip takımın kenardan başlamasıyla sürer.",
            anahtarKelimeler = listOf("karşılıklı faul", "aynı anda", "double foul"),
            maddeNo = "Md. 35",
        ),
        KuralKonusu(
            id = "faul-takim-limiti",
            baslik = "Takım faulü limiti (bonus durumu)",
            kategori = KuralKategorisi.FAULLER,
            ozet = "Bir takım periyot içinde 4 takım faulünü doldurduktan sonra yaptığı her savunma kişisel faulü rakibe 2 serbest atış kazandırır. Top kontrolüne sahip takımın yaptığı hücum faulleri takım faul sayısına eklense de serbest atış vermez.",
            anahtarKelimeler = listOf("bonus", "4 faul", "5. faul", "takım faulü"),
            maddeNo = "Md. 41",
        ),
        KuralKonusu(
            id = "faul-atis-halinde",
            baslik = "Atış halinde faul ve sayı devamlılığı",
            kategori = KuralKategorisi.FAULLER,
            ozet = "Şut hareketi başladıktan sonra savunma tarafından faul yapılırsa ve şut girerse sayı geçerli olur, ayrıca 1 serbest atış verilir. Şut kaçar ise denemenin bölgesine göre 2 veya 3 serbest atış kullanılır.",
            anahtarKelimeler = listOf("and one", "basket faul", "şut hareketi", "devamlılık"),
            maddeNo = "Md. 15 / 34",
        ),

        // -------------------------------------------------------------------------------------
        // Hakem işaretleri (9)
        // -------------------------------------------------------------------------------------
        KuralKonusu(
            id = "isaret-saat-durdurma",
            baslik = "Saati durdurma (ihlal ve faul)",
            kategori = KuralKategorisi.HAKEM_ISARETLERI,
            ozet = "İhlalde düdükle birlikte bir kol baş üstünde parmaklar bitişik açık el olarak dik uzatılır. Faulde ise düdükle bir kol baş üstünde sıkılı yumruk biçiminde kaldırılır, diğer kol bel hizasında faul tarafını işaret eder.",
            anahtarKelimeler = listOf("düdük", "yumruk", "açık el", "saat dur"),
            maddeNo = "İşaret 1–3",
        ),
        KuralKonusu(
            id = "isaret-uc-sayi",
            baslik = "3 sayı denemesi ve geçerli 3 sayı",
            kategori = KuralKategorisi.HAKEM_ISARETLERI,
            ozet = "Üç sayı bölgesinden şut kalktığında sorumlu hakem tek kolunu baş üstünde üç parmak açık şekilde kaldırır. Şut isabetli olduğunda iki kol birden baş üstünde üçer parmak açık biçimde yukarı uzatılır.",
            anahtarKelimeler = listOf("3 puan", "üç parmak", "isabet", "şut"),
            maddeNo = "İşaret 8–9",
        ),
        KuralKonusu(
            id = "isaret-sayiyi-iptal",
            baslik = "Sayıyı veya oyunu iptal etme",
            kategori = KuralKategorisi.HAKEM_ISARETLERI,
            ozet = "Sayı sayılmadığında veya oyun iptal edildiğinde iki kol göğüs önünde yatay olarak makas gibi birbirinin üzerinden açılıp kapatılır. Bu işaret masa ve takımlara atışın geçersiz olduğunu net biçimde bildirir.",
            anahtarKelimeler = listOf("no basket", "iptal", "makas", "geçersiz"),
            maddeNo = "İşaret 10",
        ),
        KuralKonusu(
            id = "isaret-adim-cift",
            baslik = "Adım ve çift dribling işaretleri",
            kategori = KuralKategorisi.HAKEM_ISARETLERI,
            ozet = "Adım ihlalinde iki sıkılı yumruk göğüs önünde birbirinin etrafında dairesel döndürülür. Çift driblingde iki el avuç içleri yere bakacak şekilde göğüs önünde sırayla yukarı aşağı hareket ettirilir.",
            anahtarKelimeler = listOf("steps", "döndürme", "çift sürme", "el hareketi"),
            maddeNo = "İşaret 17–18",
        ),
        KuralKonusu(
            id = "isaret-zaman-ihlalleri",
            baslik = "3, 5, 8 ve 24 saniye işaretleri",
            kategori = KuralKategorisi.HAKEM_ISARETLERI,
            ozet = "Üç saniyede kol ileri uzatılıp 3 parmak, 5 saniyede 5 parmak, 8 saniyede iki elde toplam 8 parmak gösterilir. Şut saati dolduğunda ise parmak uçları aynı taraftaki omuza dokundurulur.",
            anahtarKelimeler = listOf("parmak", "omuz", "süre ihlali", "şut saati"),
            maddeNo = "İşaret 22–25",
        ),
        KuralKonusu(
            id = "isaret-teknik-sportmenlik",
            baslik = "Teknik, sportmenlik dışı ve diskalifiye işaretleri",
            kategori = KuralKategorisi.HAKEM_ISARETLERI,
            ozet = "Teknik faulde bir elin açık avucu diğer dik avucun üstüne yatay koyularak T şekli yapılır. Sportmenlik dışıda bir el diğer bileği baş üstünde kavrar; diskalifiyede iki yumruk baş üstünde paralel kaldırılır.",
            anahtarKelimeler = listOf("T işareti", "bilek tutma", "çift yumruk", "ağır faul"),
            maddeNo = "İşaret 47–49",
        ),
        KuralKonusu(
            id = "isaret-geri-saha-ayak",
            baslik = "Geri saha ve ayakla temas işaretleri",
            kategori = KuralKategorisi.HAKEM_ISARETLERI,
            ozet = "Geri saha ihlalinde kol öne uzatılıp işaret parmağıyla vücut önünde sağa sola sallama hareketi yapılır. Ayakla temas ihlalinde kol aşağı indirilerek parmakla ayak ucuna işaret edilir.",
            anahtarKelimeler = listOf("parmak sallama", "ayak işareti", "backcourt"),
            maddeNo = "İşaret 26–27",
        ),
        KuralKonusu(
            id = "isaret-mola-degisiklik",
            baslik = "Mola ve oyuncu değişikliği işaretleri",
            kategori = KuralKategorisi.HAKEM_ISARETLERI,
            ozet = "Mola onayında işaret parmağı diğer elin avuç içine dik değdirilerek T şekli oluşturulur ve takım benchine dönülür. Oyuncu değişikliğinde ise iki ön kol göğüs önünde çaprazlanarak X biçimi verilir.",
            anahtarKelimeler = listOf("çapraz kol", "X işareti", "mola T", "masa"),
            maddeNo = "İşaret 12 / 14",
        ),
        KuralKonusu(
            id = "isaret-hucum-itme-tutma",
            baslik = "Hücum faulü, tutma ve itme işaretleri",
            kategori = KuralKategorisi.HAKEM_ISARETLERI,
            ozet = "Hücum faulünde bir el baş üstünde yumrukken diğer yumruk topu kaybeden takım potasına doğru itilir. Tutmada bel hizasında bilek kavranır; itmede ise iki avuç ileri doğru itme hareketi yapar.",
            anahtarKelimeler = listOf("tutma", "itme", "hücum faul", "bilek"),
            maddeNo = "İşaret 38–40",
        ),

        // -------------------------------------------------------------------------------------
        // Mekanik/pozisyon (6)
        // -------------------------------------------------------------------------------------
        KuralKonusu(
            id = "mekanik-uclu-pozisyon",
            baslik = "Lead, Trail ve Center pozisyonları (3'lü mekanik)",
            kategori = KuralKategorisi.MEKANIK_POZISYON,
            ozet = "Lead dip çizgi boyunca top tarafında boyalı alan ve pota altını; Trail top tarafı yan çizgide geriden şutçu ve çevreyi; Center ise karşı kanatta top dışı eşleşmeleri ve zayıf tarafı izler.",
            anahtarKelimeler = listOf("3 hakem", "lead", "trail", "center", "üçlü mekanik"),
            maddeNo = "Mekanik",
        ),
        KuralKonusu(
            id = "mekanik-ikili-pozisyon",
            baslik = "İkili hakem mekaniği (Lead & Trail)",
            kategori = KuralKategorisi.MEKANIK_POZISYON,
            ozet = "Lead dip çizgi üzerinde kalarak pota altı penetrelerini ve dip çizgi kararlarını alır; Trail yan çizginin gerisinde 3 sayı yayının üstünü, geçişleri ve topun çemberle temasını takip eder.",
            anahtarKelimeler = listOf("2 hakem", "ikili mekanik", "lead", "trail"),
            maddeNo = "Mekanik",
        ),
        KuralKonusu(
            id = "mekanik-rotasyon",
            baslik = "Top hareketine göre rotasyon (Lead geçişi)",
            kategori = KuralKategorisi.MEKANIK_POZISYON,
            ozet = "Top kanat değiştirip karşı tarafa yerleştiğinde Lead dip çizgiden yeni top tarafına kayarak rotasyonu başlatır. Bu geçişle birlikte eski Trail yeni Center olurken eski Center geri çekilip Trail rolünü alır.",
            anahtarKelimeler = listOf("rotasyon", "yer değişimi", "zayıf taraf", "güçlü taraf"),
            maddeNo = "Mekanik",
        ),
        KuralKonusu(
            id = "mekanik-sorumluluk-alani",
            baslik = "Birincil ve ikincil sorumluluk alanı",
            kategori = KuralKategorisi.MEKANIK_POZISYON,
            ozet = "Her hakem öncelikle kendi önündeki açık pencereden birincil bölgesindeki oyuncuları ve eşleşmeleri süzer. Uzak hakem yalnız yakın partnerin açısı tamamen kapalıysa veya açık kaçırılan bir temasta ikincil destek verir.",
            anahtarKelimeler = listOf("açık pencere", "destek düdüğü", "birincil alan", "göz teması"),
            maddeNo = "Mekanik",
        ),
        KuralKonusu(
            id = "mekanik-oyuna-sokma",
            baslik = "Kenar ve dip çizgiden oyuna sokma mekaniği",
            kategori = KuralKategorisi.MEKANIK_POZISYON,
            ozet = "Topu verecek hakem oyuncunun arkasında kalacak şekilde durmaz, yan açıyı ve tüm saha çizgisini görecek konum alır. Top elden bırakılmadan partneriyle göz teması kurar ve 5 saniyeyi net el sayımıyla ölçer.",
            anahtarKelimeler = listOf("throw in", "top verme", "göz teması", "çizgi"),
            maddeNo = "Mekanik",
        ),
        KuralKonusu(
            id = "mekanik-serbest-atis",
            baslik = "Serbest atış hakem konumları",
            kategori = KuralKategorisi.MEKANIK_POZISYON,
            ozet = "Lead dip çizgide potanın top tarafı dışında durarak çemberi ve karşı kulvarı izler, atış sayısını parmakla bildirir. Trail veya Center ise serbest atış çizgisi hizasında atıcıyı, 3 sayı çizgisini ve kendi taraf kulvarını kontrol eder.",
            anahtarKelimeler = listOf("serbest atış", "kulvar", "lead", "trail"),
            maddeNo = "Mekanik",
        ),

        // -------------------------------------------------------------------------------------
        // Masa görevlileri (5)
        // -------------------------------------------------------------------------------------
        KuralKonusu(
            id = "masa-skorer-gorevleri",
            baslik = "Sayı görevlisinin (skorer) temel görevleri",
            kategori = KuralKategorisi.MASA_GOREVLILERI,
            ozet = "Skorer her iki takımın sayılarını, oyuncu ve takım faullerini, mola haklarını resmi cetvele işler. Oyuncu 5. faulünü aldığında veya takım 4. faule ulaştığında uyarı tabelasını zamanında kaldırıp baş hakeme bildirir.",
            anahtarKelimeler = listOf("skorer", "cetvel", "5 faul", "takım faul tabelası"),
            maddeNo = "Md. 48",
        ),
        KuralKonusu(
            id = "masa-saat-gorevlisi",
            baslik = "Oyun saati görevlisinin sorumlulukları",
            kategori = KuralKategorisi.MASA_GOREVLILERI,
            ozet = "Hava atışında topa ilk dokunuşta saati başlatır, her hakem düdüğünde ve son 2 dakikada yenen sayıdan hemen sonra saati durdurur. Mola süresinin 50. saniyesinde ve periyot bitiminde sesli uyarı verir.",
            anahtarKelimeler = listOf("kronometre", "saatçi", "mola uyarısı", "son 2 dakika"),
            maddeNo = "Md. 49",
        ),
        KuralKonusu(
            id = "masa-24-saniye-gorevlisi",
            baslik = "Şut saati görevlisinin kontrolü",
            kategori = KuralKategorisi.MASA_GOREVLILERI,
            ozet = "Top değişiminde 24'e, hücum ribaundu veya ön saha sıfırlamalarında hakem işaretine göre 14'e sıfırlama yapar. Top havadayken süre dolduğunda topun çember demirine temasını görüp korna kararını ona göre uygular.",
            anahtarKelimeler = listOf("24 sn görevlisi", "14 sn", "sıfırlama", "korna"),
            maddeNo = "Md. 50",
        ),
        KuralKonusu(
            id = "masa-degisiklik-mola-iletimi",
            baslik = "Değişiklik ve mola taleplerinin iletilmesi",
            kategori = KuralKategorisi.MASA_GOREVLILERI,
            ozet = "Değişiklik isteyen oyuncu masa önünde hazır olduğunda ilk düdükte veya izin verilen sayı duraklamasında korna çalınır. Mola talepleri de bir sonraki ölü top ya da sayı anında anında hakeme aktarılır.",
            anahtarKelimeler = listOf("korna", "değişiklik", "mola talebi", "masa iletişimi"),
            maddeNo = "Md. 18 / 19",
        ),
        KuralKonusu(
            id = "masa-duzeltilebilir-hata",
            baslik = "Düzeltilebilir hatalar ve masa işbirliği",
            kategori = KuralKategorisi.MASA_GOREVLILERI,
            ozet = "Hakedilmiş serbest atışın unutulması, yanlış oyuncunun atması veya yanlış tarafa skor yazılması gibi hatalar masa ve baş hakem işbirliğiyle incelenir. Düzeltme, hatadan sonraki ilk ölü toptan doğan top canlanışı bitmeden yapılmalıdır.",
            anahtarKelimeler = listOf("hata düzeltme", "skor hatası", "unutulan atış", "itiraz"),
            maddeNo = "Md. 44",
        ),
    )
}
