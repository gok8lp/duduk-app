package com.flugel.duduk.data.net

import com.flugel.duduk.data.model.Degisiklik
import com.flugel.duduk.data.model.Arsiv
import com.flugel.duduk.data.model.AbGun
import com.flugel.duduk.data.model.AssignrAtama
import com.flugel.duduk.data.model.Salon
import com.flugel.duduk.data.model.TbfFaaliyet
import com.flugel.duduk.data.model.TbfMac
import com.flugel.duduk.data.model.TbfPuanGrubu
import kotlinx.serialization.builtins.ListSerializer
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient

/** Uygulamanın ihtiyaç duyduğu bütün uzak veriler. Doğrudan kaynaklar ya da (ileride) kendi sunucumuz sağlar. */
interface VeriKaynagi {
    val ad: String
    fun tumArsiv(): Arsiv? = null
    fun bildirimTesti(): Degisiklik? = null
    fun hakemAtamalari(): List<AssignrAtama>
    fun masaAtamalari(): List<AssignrAtama>
    fun salonlar(): List<Salon>
    fun ankarabasketGunleri(): List<AbGun>
    fun tbfMaclar(faaliyetId: Long, hafta: String = "*"): List<TbfMac>
    fun tbfPuanDurumu(faaliyetId: Long): List<TbfPuanGrubu>
    fun tbfLigKatalogu(sezon: String): List<TbfFaaliyet>
}

/** Açık kaynaklara doğrudan GET (docs §1–§3). */
class DogrudanKaynak(
    private val istemci: OkHttpClient,
    private val assignrTaban: String = "https://assignr.immensus.io",
    private val ankarabasketTaban: String = "https://www.ankarabasket.org.tr",
    private val tbfTaban: String = "https://miniappapi.tbf.org.tr/webapi-service",
) : VeriKaynagi {
    override val ad = "Doğrudan kaynaklar"

    private fun get(url: String) = Http.getir(istemci, url)

    override fun hakemAtamalari() =
        AssignrAyristirici.atamalar(get("$assignrTaban/api/public/assignments/recent-weeks"))

    override fun masaAtamalari() =
        AssignrAyristirici.atamalar(get("$assignrTaban/api/public/assignments/recent-weeks/masa"))

    override fun salonlar() = AssignrAyristirici.salonlar(get("$assignrTaban/api/public/venues"))

    /** Yalnız ana sayfa HTML'i; /api yolu robots.txt'te yasaklı olduğu için çağrılmaz. */
    override fun ankarabasketGunleri() = AnkarabasketAyristirici.gunler(get("$ankarabasketTaban/"))

    override fun tbfMaclar(faaliyetId: Long, hafta: String): List<TbfMac> {
        val url = "$tbfTaban/api/Match/get-all-matches-for-filter".toHttpUrl().newBuilder()
            .addQueryParameter("ActivityId", faaliyetId.toString())
            .addQueryParameter("Page", "1")
            .addQueryParameter("PageSize", "-1")
            .addQueryParameter("WeekFilter", hafta)
            .build().toString()
        return TbfAyristirici.maclar(get(url))
    }

    override fun tbfPuanDurumu(faaliyetId: Long) =
        TbfAyristirici.puanDurumu(get("$tbfTaban/api/League/get-standings-table?leagueId=$faaliyetId"))

    override fun tbfLigKatalogu(sezon: String): List<TbfFaaliyet> {
        val url = "$tbfTaban/api/Altyapilar/filters-results".toHttpUrl().newBuilder()
            .addQueryParameter("CityNameForLocalLeague", "ANKARA")
            .addQueryParameter("Season", sezon)
            .addQueryParameter("Page", "1")
            .addQueryParameter("PageSize", "300")
            .build().toString()
        return TbfAyristirici.faaliyetler(get(url))
    }
}

/**
 * Kendi sunucumuz (Cloudflare ya da Tailscale adresi). Sunucu kaynakların aynasını `/v1/…` altında JSON olarak sunar
 * (bkz. server/README.md). Adres ve anahtar ayarlardan gelir; koda gömülmez.
 */
class SunucuKaynagi(
    override val ad: String,
    tabanUrl: String,
    private val anahtar: String?,
    private val istemci: OkHttpClient,
) : VeriKaynagi {
    private val taban = tabanUrl.trimEnd('/')

    private fun get(yol: String): String = Http.getir(
        istemci, "$taban$yol",
        if (anahtar.isNullOrBlank()) emptyMap() else mapOf("Authorization" to "Bearer $anahtar"),
    )

    override fun bildirimTesti(): Degisiklik = DudukJson.decodeFromString(Degisiklik.serializer(), get("/v1/notification-test"))

    override fun tumArsiv(): Arsiv = DudukJson.decodeFromString(Arsiv.serializer(), get("/v1/archive"))

    private val atamaListesi = ListSerializer(AssignrAtama.serializer())

    override fun hakemAtamalari() = DudukJson.decodeFromString(atamaListesi, get("/v1/assignr/recent-weeks"))
    override fun masaAtamalari() = DudukJson.decodeFromString(atamaListesi, get("/v1/assignr/recent-weeks/masa"))
    override fun salonlar() = DudukJson.decodeFromString(ListSerializer(Salon.serializer()), get("/v1/assignr/venues"))
    override fun ankarabasketGunleri() =
        DudukJson.decodeFromString(ListSerializer(AbGun.serializer()), get("/v1/ankarabasket/days"))
    override fun tbfMaclar(faaliyetId: Long, hafta: String) =
        TbfAyristirici.maclar(get("/v1/tbf/matches?activityId=$faaliyetId&week=$hafta"))
    override fun tbfPuanDurumu(faaliyetId: Long) =
        TbfAyristirici.puanDurumu(get("/v1/tbf/standings?activityId=$faaliyetId"))
    override fun tbfLigKatalogu(sezon: String) = TbfAyristirici.faaliyetler(get("/v1/tbf/catalog?season=$sezon"))
}

/**
 * Bağlantı sırası (gereksinim 11): Cloudflare → Tailscale → doğrudan. Her çağrı sırayla denenir; ilk başarılı
 * kaynağın sonucu döner. Hepsi başarısızsa son hata fırlatılır. [sonKullanilan] ayarlar ekranında gösterilir.
 */
class ZincirKaynak(private val kaynaklar: List<VeriKaynagi>) : VeriKaynagi {
    init { require(kaynaklar.isNotEmpty()) }

    @Volatile var sonKullanilan: String? = null
        private set

    val hatalar = mutableListOf<String>()

    override val ad: String get() = kaynaklar.joinToString(" → ") { it.ad }

    private fun <T> dene(blok: (VeriKaynagi) -> T): T {
        var son: Exception? = null
        for (k in kaynaklar) {
            try {
                return blok(k).also { sonKullanilan = k.ad }
            } catch (e: Exception) {
                son = e
                synchronized(hatalar) { hatalar += "${k.ad}: ${e.message}" }
            }
        }
        throw son!!
    }

    override fun bildirimTesti() = dene { it.bildirimTesti() }
    override fun tumArsiv() = dene { it.tumArsiv() }
    override fun hakemAtamalari() = dene { it.hakemAtamalari() }
    override fun masaAtamalari() = dene { it.masaAtamalari() }
    override fun salonlar() = dene { it.salonlar() }
    override fun ankarabasketGunleri() = dene { it.ankarabasketGunleri() }
    override fun tbfMaclar(faaliyetId: Long, hafta: String) = dene { it.tbfMaclar(faaliyetId, hafta) }
    override fun tbfPuanDurumu(faaliyetId: Long) = dene { it.tbfPuanDurumu(faaliyetId) }
    override fun tbfLigKatalogu(sezon: String) = dene { it.tbfLigKatalogu(sezon) }

    companion object {
        /** Ayarlarda girilmiş adreslere göre zinciri kurar; boş adresler atlanır, doğrudan kaynak hep sonda. */
        fun kur(
            cloudflareUrl: String?,
            tailscaleUrl: String?,
            anahtar: String?,
            istemci: OkHttpClient,
            sunucuIstemcisi: OkHttpClient = istemci,
        ): ZincirKaynak {
            val liste = buildList {
                cloudflareUrl?.trim()?.takeIf { it.startsWith("https://") }?.let {
                    add(SunucuKaynagi("Cloudflare", it, anahtar, sunucuIstemcisi))
                }
                tailscaleUrl?.trim()?.takeIf { it.startsWith("http") }?.let {
                    add(SunucuKaynagi("Tailscale", it, anahtar, sunucuIstemcisi))
                }
                add(DogrudanKaynak(istemci))
            }
            return ZincirKaynak(liste)
        }
    }
}
