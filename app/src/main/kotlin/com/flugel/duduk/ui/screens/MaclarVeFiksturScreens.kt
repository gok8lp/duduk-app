package com.flugel.duduk.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.flugel.duduk.ui.components.rememberMacSaati
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Salon
import com.flugel.duduk.data.model.TbfPuanSatiri
import com.flugel.duduk.data.repo.SalonBulucu
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import com.flugel.duduk.ui.components.DudukKaydirmaIzleyici
import com.flugel.duduk.ui.components.IskeletGorunumu
import com.flugel.duduk.ui.components.TakimLogosu
import com.flugel.duduk.ui.components.basmaOlcegi
import com.flugel.duduk.ui.components.canliRozetNabiz
import com.flugel.duduk.ui.components.dudukTiklanabilir
import com.flugel.duduk.ui.components.geriSayimMetni
import com.flugel.duduk.ui.components.ilkGirisAnimasyonu
import com.flugel.duduk.ui.components.rememberAnimasyonlarAcikMi
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHareket
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.components.dudukListeDolgusu
import com.flugel.duduk.ui.theme.DudukSpacing
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.outlined.StarOutline
import com.flugel.duduk.domain.MacYildizi
import com.flugel.duduk.ui.components.YildizGostergesi
import com.flugel.duduk.ui.components.DudukBosDurum
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import com.flugel.duduk.domain.FiksturGunGrubu
import com.flugel.duduk.domain.FiksturGunSeridiOgesi
import com.flugel.duduk.domain.FiksturSecenekleri
import com.flugel.duduk.domain.FiksturSuzgec
import com.flugel.duduk.domain.FiksturSuzgecKategorisi
import com.flugel.duduk.domain.FiksturSuzgecKriteri
import com.flugel.duduk.domain.FiksturZamanAraligi
import com.flugel.duduk.domain.MacDurumu
import com.flugel.duduk.ui.components.DudukCamYuzey
import com.flugel.duduk.ui.components.DudukHataDurumu
import com.flugel.duduk.ui.components.DudukYukleniyor
import com.flugel.duduk.ui.components.LocalDudukIcerikBoslugu
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukRadius

// ============================================================================
// HLTV 3.0.67 Koyu Tema Renk ve Ölçü Sabitleri (tasarim-degerleri.md §2, §4, §5)
// Entegrasyon aşamasında com.flugel.duduk.ui.theme.DudukHltvColors / DudukDimens
// içine taşınmak üzere private sabit olarak tanımlanmıştır.
// ============================================================================







private val TR_AYLAR = listOf(
    "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
    "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık",
)

private val TR_GUNLER_UZUN = listOf(
    "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar",
)

private val TR_GUNLER_KISA = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")

/**
 * HLTV Matches / Results karşılığı: Kullanıcının görevli olduğu maçlar.
 * - Üstte HLTV alt çizgili sekme çubuğu: Gelecek (Matches) | Geçmiş (Results)
 * - Gün başlıkları altında gruplu yoğun HLTV maç satırları (`t77.java` düzeni):
 *   saat solda, iki takım alt alta (20.dp logo + ad + varsa TBF sıra/G-M), sağda skor ya da durum,
 *   üst şeritte lig/grup + canlı/yaklaşan rozeti + benim görevim rozeti,
 *   alt şeritte harita bağlantılı salon ve hakem soyadları.
 */
@Composable
fun MaclarimScreen(
    maclar: Collection<ArsivMaci>,
    kullaniciAdi: String,
    takimLogolari: Map<String, String>,
    yenileniyor: Boolean,
    macSiralamasi: (ArsivMaci) -> Pair<TbfPuanSatiri?, TbfPuanSatiri?>,
    salonBul: (String) -> Salon?,
    macSecildiginde: (String) -> Unit,
    modifier: Modifier = Modifier,
    icerikDolgusu: PaddingValues = dudukListeDolgusu(ekUst = DudukSpacing.md),
    baslangicAltSekme: Int = 0,
    altSekmeDegistiginde: ((Int) -> Unit)? = null,
    macYildizlari: Map<String, MacYildizi> = emptyMap(),
    yildizFiltresi: Boolean = false,
    yildizFiltresiniKapat: (() -> Unit)? = null,
) {
    com.flugel.duduk.util.AcilisZamani.isaret("maclarim_giris")
    // a14: seçimler sekme değişiminde korunsun diye rememberSaveable (uygulama-plani.md §3.3)
    var altSekme by rememberSaveable(baslangicAltSekme) { mutableIntStateOf(baslangicAltSekme) } // 0: Gelecek (Matches), 1: Geçmiş (Results)
    var rolFiltresi by rememberSaveable { mutableStateOf<String?>(null) } // null: Tümü, "1H", "2H", "3H", "MASA"

    val simdi = rememberMacSaati()
    val bugun = simdi.toLocalDate().toString()

    val benimMaclarim = remember(maclar, kullaniciAdi) {
        maclar.filter { it.etkin && it.gorevliMi(kullaniciAdi) }
    }
    val baglamSiradaki = LocalContext.current
    val siradakiGorev = remember(benimMaclarim, kullaniciAdi, simdi) {
        com.flugel.duduk.domain.SiradakiGorevHesaplayici.sec(maclar = benimMaclarim, hakemAdi = kullaniciAdi, simdi = simdi)
    }
    val gelecekMaclar = remember(benimMaclarim, simdi) {
        benimMaclarim
            .filter { it.skor == null && HatirlatmaHesaplayici.macZamani(it)?.isBefore(simdi) == false }
            .sortedBy { it.date + " " + it.time }
    }
    val gecmisMaclar = remember(benimMaclarim, simdi) {
        benimMaclarim
            .filter { it.skor != null || HatirlatmaHesaplayici.macZamani(it)?.isBefore(simdi) == true }
            .sortedByDescending { it.date + " " + it.time }
    }

    val aktifSekmeMaclari = if (altSekme == 0) gelecekMaclar else gecmisMaclar
    val mevcutRoller = remember(aktifSekmeMaclari, kullaniciAdi) {
        buildList {
            if (aktifSekmeMaclari.any { it.hakemPozisyonu(kullaniciAdi) == 1 }) add("1H" to "1. Hakem")
            if (aktifSekmeMaclari.any { it.hakemPozisyonu(kullaniciAdi) == 2 }) add("2H" to "2. Hakem")
            if (aktifSekmeMaclari.any { it.hakemPozisyonu(kullaniciAdi) == 3 }) add("3H" to "3. Hakem")
            if (aktifSekmeMaclari.any { it.masadaMi(kullaniciAdi) }) add("MASA" to "Masa")
        }
    }

    val gosterilen = remember(aktifSekmeMaclari, rolFiltresi, kullaniciAdi) {
        if (rolFiltresi == null) {
            aktifSekmeMaclari
        } else {
            aktifSekmeMaclari.filter { m ->
                when (rolFiltresi) {
                    "1H" -> m.hakemPozisyonu(kullaniciAdi) == 1
                    "2H" -> m.hakemPozisyonu(kullaniciAdi) == 2
                    "3H" -> m.hakemPozisyonu(kullaniciAdi) == 3
                    "MASA" -> m.masadaMi(kullaniciAdi)
                    else -> true
                }
            }
        }
    }

    val yildizliGosterilen = remember(gosterilen, yildizFiltresi, macYildizlari) {
        if (!yildizFiltresi) gosterilen
        else gosterilen.filter { macYildizlari[it.anahtar]?.yildizliMi == true }
    }
    val gelecekSayisi = remember(gelecekMaclar, yildizFiltresi, macYildizlari) {
        if (!yildizFiltresi) gelecekMaclar.size
        else gelecekMaclar.count { macYildizlari[it.anahtar]?.yildizliMi == true }
    }
    val gecmisSayisi = remember(gecmisMaclar, yildizFiltresi, macYildizlari) {
        if (!yildizFiltresi) gecmisMaclar.size
        else gecmisMaclar.count { macYildizlari[it.anahtar]?.yildizliMi == true }
    }
    val aktifSekmeSayisi = if (altSekme == 0) gelecekSayisi else gecmisSayisi

    val gunGruplari = remember(yildizliGosterilen) {
        yildizliGosterilen.groupBy { it.date }.entries.toList()
    }
    val listeDurumu = rememberLazyListState()
    DudukKaydirmaIzleyici(listeDurumu)

    LazyColumn(
        state = listeDurumu,
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary),
        contentPadding = icerikDolgusu,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // v0.4.0: Sıradaki görev kahraman kartı (siradaki lane'i)
        item(key = "siradaki_gorev", contentType = "kahraman") {
            com.flugel.duduk.ui.components.SiradakiGorevKarti(
                gorev = siradakiGorev,
                takimLogolari = takimLogolari,
                yukleniyor = yenileniyor && benimMaclarim.isEmpty(),
                yolTarifiTiklandi = { mac ->
                    val salon = salonBul(mac.hall)
                    runCatching {
                        baglamSiradaki.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SalonBulucu.yolTarifiUri(mac.hall, salon))))
                    }.onFailure {
                        runCatching {
                            baglamSiradaki.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SalonBulucu.webYolTarifiUrl(mac.hall, salon))))
                        }
                    }
                },
                takvimeEkleTiklandi = { mac -> maciTakvimeEkle(baglamSiradaki, mac) },
                ayrintiTiklandi = { mac -> macSecildiginde(mac.anahtar) },
                modifier = Modifier
                    .animateItem()
                    .ilkGirisAnimasyonu(anahtar = "siradaki_gorev", indeks = 0),
            )
        }
        // HLTV Matches / Results alt çizgili sekme çubuğu
        item(key = "maclarim_sekmeler") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .ilkGirisAnimasyonu(anahtar = "maclarim_sekmeler", indeks = 0)
                    .clip(DudukShape.Small)
                    .background(DudukHltvColors.SurfaceLevel1)
                    .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small),
            ) {
                HltvAltCizgiliSekmeler(
                    sekmeler = listOf(
                        "Gelecek ($gelecekSayisi)",
                        "Geçmiş ($gecmisSayisi)",
                    ),
                    seciliIndeks = altSekme,
                    sekmeSecildiginde = { yeni ->
                        altSekme = yeni
                        rolFiltresi = null
                        altSekmeDegistiginde?.invoke(yeni)
                    },
                )

                if (mevcutRoller.size > 1) {
                    HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item(key = "rol_tumu") {
                            HltvFiltreHapi(
                                etiket = "Tümü ($aktifSekmeSayisi)",
                                secili = rolFiltresi == null,
                                tiklandiginda = { rolFiltresi = null },
                            )
                        }
                        items(mevcutRoller, key = { it.first }) { (kod, ad) ->
                            HltvFiltreHapi(
                                etiket = ad,
                                secili = rolFiltresi == kod,
                                tiklandiginda = { rolFiltresi = if (rolFiltresi == kod) null else kod },
                            )
                        }
                    }
                }
            }
        }

        if (yenileniyor && benimMaclarim.isEmpty()) {
            item(key = "maclarim_iskelet") { IskeletGorunumu(3) }
        } else if (yildizFiltresi && gosterilen.isNotEmpty() && yildizliGosterilen.isEmpty()) {
            // HLTV: "No starred matches" + "Disable star filter"
            item(key = "maclarim_yildiz_bos") {
                DudukBosDurum(
                    baslik = "Yıldızlı maç yok",
                    aciklama = "Bu listedeki ${gosterilen.size} maçın hiçbiri en az 1 yıldız almadı.",
                    ikon = Icons.Outlined.StarOutline,
                    eylemEtiketi = if (yildizFiltresiniKapat != null) "Filtreyi kapat" else null,
                    eylem = yildizFiltresiniKapat,
                    modifier = Modifier.animateItem(),
                )
            }
        } else if (gosterilen.isEmpty()) {
            item(key = "maclarim_bos") {
                BosDurumKarti(
                    baslik = if (altSekme == 0) "Yaklaşan atamanız görünmüyor" else "Geçmiş maç kaydı bulunamadı",
                    aciklama = "Aşağı çekerek assignr ve ankarabasket verilerini yenileyebilirsiniz. Çekilen her atama arşivde kalıcı olarak saklanır.",
                )
            }
        } else {
            itemsIndexed(gunGruplari, key = { _, grup -> "gun_${grup.key}" }, contentType = { _, _ -> "gun_grubu" }) { indeks, (gunIso, gunMaclari) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "maclarim_gun_$gunIso", indeks = indeks + 1),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HltvGunBasligi(
                        gunMetni = gunBasligiBicimle(gunIso, bugun),
                        macSayisi = gunMaclari.size,
                        bugunMu = gunIso == bugun,
                    )
                    HltvGunMacGrubuKarti(
                        maclar = gunMaclari,
                        kullaniciAdi = kullaniciAdi,
                        takimLogolari = takimLogolari,
                        simdi = simdi,
                        macSiralamasi = macSiralamasi,
                        salonBul = salonBul,
                        macSecildiginde = macSecildiginde,
                        macYildizlari = macYildizlari,
                    )
                }
            }
        }
    }
}

private val StringSetSaver: Saver<Set<String>, Any> = listSaver<Set<String>, String>(
    save = { it.toList() },
    restore = { it.toSet() },
)

/**
 * HLTV Matches / Events karşılığı: Ankara Fikstürü ekranı.
 * - Üstte 7 günlük gün şeridi (büyük gün numarası + gün adı / "Bugün" + alt çizgili seçili gün)
 *   ve "Bugün / Bu hafta / Tümü" hızlı geçiş + açılır ay takvimi.
 * - Lig / Küme / Yaş / Salon / Takım çoklu seçim süzgeç çipleri (seçili sayısı rozeti + "Temizle",
 *   durumlar `rememberSaveable` ile korunur).
 * - Yapışkan gün başlıkları (`stickyHeader`) altında akıcı maç satırları: CANLI (nabızlı) / BİTTİ /
 *   GELECEK durum rozetleri, varsa skor ve önem yıldızları (`YildizGostergesi`).
 */
private data class FiksturHazirVeri(
    val etkinler: List<ArsivMaci> = emptyList(),
    val secenekler: FiksturSecenekleri = FiksturSecenekleri(),
    val hazirMi: Boolean = false,
)

private data class FiksturSuzmeSonucu(
    val gunSeridi: List<FiksturGunSeridiOgesi> = emptyList(),
    val gunMacSayilari: Map<String, Int> = emptyMap(),
    val benimGorevGunleri: Set<String> = emptySet(),
    val suzulmus: List<ArsivMaci> = emptyList(),
    val gunGruplari: List<FiksturGunGrubu> = emptyList(),
    val hazirMi: Boolean = false,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FiksturScreen(
    maclar: Collection<ArsivMaci>,
    kullaniciAdi: String,
    takimLogolari: Map<String, String>,
    yenileniyor: Boolean,
    macSiralamasi: (ArsivMaci) -> Pair<TbfPuanSatiri?, TbfPuanSatiri?>,
    salonBul: (String) -> Salon?,
    macSecildiginde: (String) -> Unit,
    modifier: Modifier = Modifier,
    icerikDolgusu: PaddingValues = dudukListeDolgusu(ekUst = DudukSpacing.md),
    baslangicGun: String? = null,
    gunSecildiginde: ((String?) -> Unit)? = null,
    macYildizlari: Map<String, MacYildizi> = emptyMap(),
    hataMesaji: String? = null,
    tekrarDene: (() -> Unit)? = null,
    bugun: LocalDate? = null,
    simdi: LocalDateTime? = null,
    baslangicSalon: String? = null,
    baslangicLig: String? = null,
    onSecimOlayi: Int = 0,
) {
    val canliSimdi = rememberMacSaati()
    val bugunDate = bugun ?: canliSimdi.toLocalDate()
    val bugunIso = remember(bugunDate) { bugunDate.toString() }
    val simdiZaman = simdi ?: canliSimdi

    val hazirVeri by produceState(
        initialValue = FiksturHazirVeri(),
        maclar,
    ) {
        value = withContext(Dispatchers.Default) {
            val etkinListe = maclar.filter { it.etkin }
            FiksturHazirVeri(
                etkinler = etkinListe,
                secenekler = FiksturSuzgec.secenekleriOlustur(etkinListe),
                hazirMi = true,
            )
        }
    }
    val etkinler = hazirVeri.etkinler
    val secenekler = hazirVeri.secenekler

    val baslangicKriter = remember(baslangicGun) {
        if (!baslangicGun.isNullOrBlank()) {
            FiksturSuzgecKriteri(aralik = FiksturZamanAraligi.TUMU, seciliGun = baslangicGun)
        } else {
            FiksturSuzgecKriteri(aralik = FiksturZamanAraligi.TUMU, seciliGun = null)
        }
    }

    var kullaniciZamanSectiMi by rememberSaveable { mutableStateOf(baslangicGun != null) }
    var seciliAralikAdi by rememberSaveable { mutableStateOf(baslangicKriter.aralik.name) }
    var seciliGun by rememberSaveable { mutableStateOf(baslangicKriter.seciliGun) }

    var seciliLigler by rememberSaveable(stateSaver = StringSetSaver) { mutableStateOf(emptySet()) }
    var seciliKumeler by rememberSaveable(stateSaver = StringSetSaver) { mutableStateOf(emptySet()) }
    var seciliYaslar by rememberSaveable(stateSaver = StringSetSaver) { mutableStateOf(emptySet()) }
    var seciliSalonlar by rememberSaveable(stateSaver = StringSetSaver) { mutableStateOf(emptySet()) }
    var seciliTakimlar by rememberSaveable(stateSaver = StringSetSaver) { mutableStateOf(emptySet()) }
    var takimArama by rememberSaveable { mutableStateOf("") }
    var aktifKategoriAdi by rememberSaveable { mutableStateOf(FiksturSuzgecKategorisi.LIG.name) }
    var takvimAcik by rememberSaveable { mutableStateOf(false) }

    var gosterilenAyStr by rememberSaveable {
        mutableStateOf((isoTarihtenAy(baslangicKriter.seciliGun) ?: YearMonth.from(bugunDate)).toString())
    }

    val seciliAralik = remember(seciliAralikAdi) {
        runCatching { FiksturZamanAraligi.valueOf(seciliAralikAdi) }.getOrDefault(FiksturZamanAraligi.TUMU)
    }
    val aktifKategori = remember(aktifKategoriAdi) {
        runCatching { FiksturSuzgecKategorisi.valueOf(aktifKategoriAdi) }.getOrDefault(FiksturSuzgecKategorisi.LIG)
    }
    val gosterilenAy = remember(gosterilenAyStr, bugunDate) {
        runCatching { YearMonth.parse(gosterilenAyStr) }.getOrDefault(YearMonth.from(bugunDate))
    }

    LaunchedEffect(etkinler, baslangicGun, bugunDate) {
        if (!kullaniciZamanSectiMi && etkinler.isNotEmpty()) {
            val varsayilan = withContext(Dispatchers.Default) {
                FiksturSuzgec.varsayilanKriter(etkinler, bugunDate, baslangicGun)
            }
            seciliAralikAdi = varsayilan.aralik.name
            seciliGun = varsayilan.seciliGun
            (isoTarihtenAy(varsayilan.seciliGun) ?: YearMonth.from(bugunDate)).let {
                gosterilenAyStr = it.toString()
            }
        }
    }

    LaunchedEffect(baslangicSalon, baslangicLig, onSecimOlayi) {
        if (onSecimOlayi > 0 && (!baslangicSalon.isNullOrBlank() || !baslangicLig.isNullOrBlank())) {
            kullaniciZamanSectiMi = true
            seciliAralikAdi = FiksturZamanAraligi.TUMU.name
            seciliGun = null
            seciliSalonlar = baslangicSalon?.takeIf { it.isNotBlank() }?.let { setOf(it) } ?: emptySet()
            seciliLigler = baslangicLig?.takeIf { it.isNotBlank() }?.let { setOf(it) } ?: emptySet()
        }
    }

    val kriter = remember(
        seciliAralik,
        seciliGun,
        seciliLigler,
        seciliKumeler,
        seciliYaslar,
        seciliSalonlar,
        seciliTakimlar,
        takimArama,
    ) {
        FiksturSuzgecKriteri(
            aralik = seciliAralik,
            seciliGun = seciliGun,
            ligler = seciliLigler,
            kumeler = seciliKumeler,
            yaslar = seciliYaslar,
            salonlar = seciliSalonlar,
            takimlar = seciliTakimlar,
            takimArama = takimArama,
        )
    }

    val suzmeSonucu by produceState(
        initialValue = FiksturSuzmeSonucu(),
        etkinler,
        kriter,
        kullaniciAdi,
        bugunDate,
        hazirVeri.hazirMi,
    ) {
        if (!hazirVeri.hazirMi) return@produceState
        value = withContext(Dispatchers.Default) {
            val nitelikSuzulmus = FiksturSuzgec.nitelikSuzgecindenGecir(etkinler, kriter)
            val serit = FiksturSuzgec.gunSeridiOlustur(
                nitelikSuzulmusMaclar = nitelikSuzulmus,
                kullaniciAdi = kullaniciAdi,
                bugun = bugunDate,
                seciliGun = kriter.seciliGun,
            )
            val gunSayilari = nitelikSuzulmus.groupingBy { it.date }.eachCount()
            val benimGunler = if (kullaniciAdi.isBlank()) {
                emptySet()
            } else {
                nitelikSuzulmus.filter { it.gorevliMi(kullaniciAdi) }.map { it.date }.toSet()
            }
            val suzulen = FiksturSuzgec.suz(nitelikSuzulmus, kriter, bugunDate)
            val gruplar = FiksturSuzgec.gunlereGoreGrupla(suzulen, bugunDate)
            FiksturSuzmeSonucu(
                gunSeridi = serit,
                gunMacSayilari = gunSayilari,
                benimGorevGunleri = benimGunler,
                suzulmus = suzulen,
                gunGruplari = gruplar,
                hazirMi = true,
            )
        }
    }
    val gunSeridi = suzmeSonucu.gunSeridi
    val gunMacSayilari = suzmeSonucu.gunMacSayilari
    val benimGorevGunleri = suzmeSonucu.benimGorevGunleri
    val suzulmus = suzmeSonucu.suzulmus
    val gunGruplari = suzmeSonucu.gunGruplari

    val suzgecteTemizle: () -> Unit = {
        kullaniciZamanSectiMi = true
        seciliAralikAdi = FiksturZamanAraligi.TUMU.name
        seciliGun = null
        seciliLigler = emptySet()
        seciliKumeler = emptySet()
        seciliYaslar = emptySet()
        seciliSalonlar = emptySet()
        seciliTakimlar = emptySet()
        takimArama = ""
        gunSecildiginde?.invoke(null)
    }

    val gunSec: (String?) -> Unit = { gun ->
        kullaniciZamanSectiMi = true
        seciliGun = gun
        if (gun == bugunIso) {
            seciliAralikAdi = FiksturZamanAraligi.BUGUN.name
        } else if (gun != null) {
            seciliAralikAdi = FiksturZamanAraligi.TUMU.name
        }
        if (gun != null) {
            isoTarihtenAy(gun)?.let { gosterilenAyStr = it.toString() }
        }
        gunSecildiginde?.invoke(gun)
    }

    val aralikSec: (FiksturZamanAraligi) -> Unit = { aralik ->
        kullaniciZamanSectiMi = true
        seciliAralikAdi = aralik.name
        when (aralik) {
            FiksturZamanAraligi.BUGUN -> {
                seciliGun = bugunIso
                gosterilenAyStr = YearMonth.from(bugunDate).toString()
                gunSecildiginde?.invoke(bugunIso)
            }
            FiksturZamanAraligi.BU_HAFTA,
            FiksturZamanAraligi.TUMU -> {
                seciliGun = null
                gunSecildiginde?.invoke(null)
            }
        }
    }

    val yerlesimYonu = LocalLayoutDirection.current
    val sistemUstBosluk = LocalDudukIcerikBoslugu.current.calculateTopPadding()
    val ustDolgu = if (sistemUstBosluk > 0.dp) sistemUstBosluk else 0.dp
    val ekUstDolgu = (icerikDolgusu.calculateTopPadding() - ustDolgu).coerceAtLeast(DudukSpacing.sm)
    val listeIcerikDolgusu = PaddingValues(
        start = icerikDolgusu.calculateStartPadding(yerlesimYonu),
        end = icerikDolgusu.calculateEndPadding(yerlesimYonu),
        top = ekUstDolgu,
        bottom = icerikDolgusu.calculateBottomPadding(),
    )

    val listeDurumu = rememberLazyListState()
    DudukKaydirmaIzleyici(listeDurumu)

    LazyColumn(
        state = listeDurumu,
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary)
            .padding(top = ustDolgu),
        contentPadding = listeIcerikDolgusu,
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        // 1. Üst 7 Günlük Gün Şeridi + Bugün / Bu hafta / Tümü Hızlı Geçiş + Açılır Takvim
        item(key = "fikstur_ust_serit") {
            FiksturGunSeridiKarti(
                gunSeridi = gunSeridi,
                seciliGun = seciliGun,
                seciliAralik = seciliAralik,
                takvimAcik = takvimAcik,
                gosterilenAy = gosterilenAy,
                bugunIso = bugunIso,
                gunMacSayilari = gunMacSayilari,
                benimGorevGunleri = benimGorevGunleri,
                aralikSecildiginde = aralikSec,
                gunTiklandiginda = { tiklanan ->
                    gunSec(if (seciliGun == tiklanan) null else tiklanan)
                },
                takvimAcKapa = { takvimAcik = !takvimAcik },
                oncekiAyTiklandiginda = { gosterilenAyStr = gosterilenAy.minusMonths(1).toString() },
                sonrakiAyTiklandiginda = { gosterilenAyStr = gosterilenAy.plusMonths(1).toString() },
                tumGunlerTiklandiginda = { aralikSec(FiksturZamanAraligi.TUMU) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = DudukSpacing.base)
                    .animateItem()
                    .ilkGirisAnimasyonu(anahtar = "fikstur_ust_serit", indeks = 0),
            )
        }

        // 2. Lig / Küme / Yaş / Salon / Takım Çoklu Seçim Süzgeç Çipleri
        item(key = "fikstur_filtreler") {
            FiksturSuzgecKarti(
                secenekler = secenekler,
                kriter = kriter,
                aktifKategori = aktifKategori,
                sonucSayisi = suzulmus.size,
                kategoriSecildiginde = { aktifKategoriAdi = it.name },
                ligTiklandiginda = { seciliLigler = seciliLigler.toggleOge(it) },
                kumeTiklandiginda = { seciliKumeler = seciliKumeler.toggleOge(it) },
                yasTiklandiginda = { seciliYaslar = seciliYaslar.toggleOge(it) },
                salonTiklandiginda = { seciliSalonlar = seciliSalonlar.toggleOge(it) },
                takimTiklandiginda = { seciliTakimlar = seciliTakimlar.toggleOge(it) },
                takimAramaDegistiginde = { takimArama = it },
                temizleTiklandiginda = suzgecteTemizle,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = DudukSpacing.base)
                    .animateItem()
                    .ilkGirisAnimasyonu(anahtar = "fikstur_filtreler", indeks = 1),
            )
        }

        // 3. Hata uyarısı (mevcut veri varken ağ/yenileme hatası olursa)
        if (!hataMesaji.isNullOrBlank() && etkinler.isNotEmpty()) {
            item(key = "fikstur_hata_uyari") {
                DudukCamYuzey(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = DudukSpacing.base)
                        .animateItem(),
                    sekil = DudukShape.Small,
                    kenarRengiAndroid12 = DudukHltvColors.AlertCoral,
                    kenarRengiEski = DudukHltvColors.AlertCoral,
                ) {
                    DudukHataDurumu(
                        mesaj = hataMesaji,
                        tekrarDene = tekrarDene,
                    )
                }
            }
        }

        // 4. Durumlar: Hata / Yükleniyor / Boş / Gün Gruplu Akıcı Liste (stickyHeader)
        if (!hataMesaji.isNullOrBlank() && etkinler.isEmpty()) {
            item(key = "fikstur_hata") {
                DudukCamYuzey(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    sekil = DudukShape.Small,
                ) {
                    DudukHataDurumu(
                        mesaj = hataMesaji,
                        tekrarDene = tekrarDene,
                    )
                }
            }
        } else if ((!hazirVeri.hazirMi || !suzmeSonucu.hazirMi) || (yenileniyor && etkinler.isEmpty())) {
            item(key = "fikstur_iskelet") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DudukYukleniyor(metin = "Fikstür yükleniyor...")
                    IskeletGorunumu(4)
                }
            }
        } else if (etkinler.isEmpty()) {
            item(key = "fikstur_arsiv_bos") {
                DudukCamYuzey(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    sekil = DudukShape.Small,
                ) {
                    DudukBosDurum(
                        baslik = "Fikstür verisi henüz yok",
                        aciklama = "Aşağı çekerek assignr ve ankarabasket fikstür verilerini yükleyebilirsiniz.",
                        ikon = Icons.Outlined.CalendarMonth,
                        eylemEtiketi = if (tekrarDene != null) "Yenile" else null,
                        eylem = tekrarDene,
                    )
                }
            }
        } else if (gunGruplari.isEmpty()) {
            item(key = "fikstur_bos") {
                val aciklama = when {
                    kriter.seciliNitelikSayisi > 0 ->
                        "Seçilen ${kriter.seciliNitelikSayisi} süzgeçle eşleşen maç bulunamadı."
                    seciliGun != null ->
                        "${gunBasligiBicimle(seciliGun!!, bugunIso)} için kayıtlı maç görünmüyor."
                    seciliAralik == FiksturZamanAraligi.BUGUN ->
                        "Bugün için kayıtlı maç görünmüyor."
                    seciliAralik == FiksturZamanAraligi.BU_HAFTA ->
                        "Önümüzdeki 7 gün için kayıtlı maç görünmüyor."
                    else -> "Gösterilecek fikstür maçı bulunamadı."
                }
                DudukCamYuzey(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    sekil = DudukShape.Small,
                ) {
                    DudukBosDurum(
                        baslik = "Eşleşen maç bulunamadı",
                        aciklama = aciklama,
                        ikon = Icons.Outlined.FilterList,
                        eylemEtiketi = if (kriter.herhangiBirSuzgecAktifMi) "Tüm fikstürü göster" else null,
                        eylem = if (kriter.herhangiBirSuzgecAktifMi) suzgecteTemizle else null,
                    )
                }
            }
        } else {
            gunGruplari.forEach { grup ->
                stickyHeader(key = "fikstur_gun_baslik_${grup.gunIso}", contentType = "gun_baslik") {
                    HltvYapiskanGunBasligi(
                        gunMetni = gunBasligiBicimle(grup.gunIso, bugunIso),
                        macSayisi = grup.maclar.size,
                        bugunMu = grup.gunIso == bugunIso,
                    )
                }
                itemsIndexed(
                    items = grup.maclar,
                    key = { _, mac -> "fikstur_mac_${grup.gunIso}_${mac.anahtar}" },
                    contentType = { _, _ -> "fikstur_mac" },
                ) { indeks, mac ->
                    val ilkMi = indeks == 0
                    val sonMu = indeks == grup.maclar.lastIndex
                    val ustKose = if (ilkMi) DudukRadius.Small else 0.dp
                    val altKose = if (sonMu) DudukRadius.Small else 0.dp
                    val satirSekli = RoundedCornerShape(
                        topStart = ustKose,
                        topEnd = ustKose,
                        bottomStart = altKose,
                        bottomEnd = altKose,
                    )
                    val (evSira, depSira) = remember(mac.anahtar, mac.teamA, mac.teamB, macSiralamasi) {
                        macSiralamasi(mac)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (sonMu) DudukSpacing.base else 0.dp)
                            .animateItem()
                            .ilkGirisAnimasyonu(
                                anahtar = "fikstur_mac_${grup.gunIso}_${mac.anahtar}",
                                indeks = indeks,
                            )
                            .clip(satirSekli)
                            .background(DudukHltvColors.SurfaceLevel1)
                            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, satirSekli),
                    ) {
                        HltvMacSatiri(
                            mac = mac,
                            kullaniciAdi = kullaniciAdi,
                            evSirasi = evSira,
                            depSirasi = depSira,
                            evLogo = takimLogolari[mac.teamA],
                            depLogo = takimLogolari[mac.teamB],
                            salon = salonBul(mac.hall),
                            simdi = simdiZaman,
                            tiklandiginda = { macSecildiginde(mac.anahtar) },
                            macYildizi = macYildizlari[mac.anahtar],
                            fiksturModu = true,
                        )
                        if (!sonMu) {
                            HorizontalDivider(
                                thickness = DudukDimens.dividerThickness,
                                color = DudukHltvColors.BorderLevel3.copy(alpha = 0.55f),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Set<String>.toggleOge(oge: String): Set<String> =
    if (oge in this) this - oge else this + oge

/**
 * HLTV Matches üst şeridi (§1) + Bugün / Bu hafta / Tümü hızlı geçiş + açılır ay takvimi.
 */
@Composable
private fun FiksturGunSeridiKarti(
    gunSeridi: List<FiksturGunSeridiOgesi>,
    seciliGun: String?,
    seciliAralik: FiksturZamanAraligi,
    takvimAcik: Boolean,
    gosterilenAy: YearMonth,
    bugunIso: String,
    gunMacSayilari: Map<String, Int>,
    benimGorevGunleri: Set<String>,
    aralikSecildiginde: (FiksturZamanAraligi) -> Unit,
    gunTiklandiginda: (String) -> Unit,
    takvimAcKapa: () -> Unit,
    oncekiAyTiklandiginda: () -> Unit,
    sonrakiAyTiklandiginda: () -> Unit,
    tumGunlerTiklandiginda: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    DudukCamYuzey(
        modifier = modifier,
        sekil = DudukShape.Small,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            // Hızlı zaman aralığı geçişi + Takvim aç/kapa düğmesi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FiksturZamanAraligi.entries.forEach { aralik ->
                        val aktif = when (aralik) {
                            FiksturZamanAraligi.BUGUN ->
                                seciliGun == bugunIso || (seciliGun == null && seciliAralik == FiksturZamanAraligi.BUGUN)
                            FiksturZamanAraligi.BU_HAFTA ->
                                seciliGun == null && seciliAralik == FiksturZamanAraligi.BU_HAFTA
                            FiksturZamanAraligi.TUMU ->
                                seciliGun == null && seciliAralik == FiksturZamanAraligi.TUMU
                        }
                        HltvFiltreHapi(
                            etiket = aralik.etiket,
                            secili = aktif,
                            tiklandiginda = { aralikSecildiginde(aralik) },
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(DudukShape.Chip)
                        .background(if (takvimAcik) DudukHltvColors.LinkCyanBg else DudukHltvColors.SurfaceLevel2)
                        .border(
                            DudukDimens.cardBorderWidth,
                            if (takvimAcik) DudukHltvColors.LinkCyan else DudukHltvColors.BorderLevel2,
                            DudukShape.Chip,
                        )
                        .dudukTiklanabilir(tiklandi = takvimAcKapa)
                        .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = if (takvimAcik) "Takvimi gizle" else "Takvimi göster",
                        tint = if (takvimAcik) DudukHltvColors.LinkCyan else DudukHltvColors.TextPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Takvim",
                        style = DudukHltvType.Caption10,
                        fontWeight = FontWeight.SemiBold,
                        color = if (takvimAcik) DudukHltvColors.LinkCyan else DudukHltvColors.TextPrimary,
                    )
                    Icon(
                        imageVector = if (takvimAcik) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = if (takvimAcik) DudukHltvColors.LinkCyan else DudukHltvColors.TextSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.GlassBorderLight)

            // 7 günlük şerit: büyük gün numarası + gün adı ("Bugün"), seçili gün alt çizgili
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                gunSeridi.forEach { oge ->
                    val secili = seciliGun == oge.iso
                    val zemin by animateColorAsState(
                        targetValue = if (secili) DudukHltvColors.SurfaceLevel2 else Color.Transparent,
                        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                        label = "gunSeridiZemin",
                    )
                    val numaraRengi by animateColorAsState(
                        targetValue = when {
                            secili -> DudukHltvColors.TextPureWhite
                            oge.macSayisi > 0 -> DudukHltvColors.TextPrimary
                            else -> DudukHltvColors.TextSecondary
                        },
                        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                        label = "gunSeridiSayiRenk",
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(DudukShape.Chip)
                            .background(zemin)
                            .dudukTiklanabilir { gunTiklandiginda(oge.iso) }
                            .padding(top = DudukSpacing.sm),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = oge.gunNumarasi,
                            style = DudukHltvType.TitleStat20,
                            color = numaraRengi,
                            maxLines = 1,
                        )
                        Text(
                            text = oge.gunAdi,
                            style = DudukHltvType.Caption10,
                            fontWeight = if (secili || oge.bugunMu) FontWeight.Bold else FontWeight.Normal,
                            color = when {
                                secili -> DudukHltvColors.TextPureWhite
                                oge.bugunMu -> DudukHltvColors.LinkCyan
                                else -> DudukHltvColors.TextSecondary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(DudukSpacing.xxs))
                        if (oge.macSayisi > 0) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xxs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(if (secili) DudukHltvColors.TextPureWhite else DudukHltvColors.LinkCyan),
                                )
                                if (oge.gorevVarMi) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(DudukHltvColors.StarGold),
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.height(4.dp))
                        }
                        Spacer(Modifier.height(DudukSpacing.xs))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(if (secili) DudukHltvColors.BrandBlue else Color.Transparent),
                        )
                    }
                }
            }

            // İsteğe bağlı açılır tam ay takvimi
            AnimatedVisibility(
                visible = takvimAcik,
                enter = expandVertically(tween(DudukHareket.SURE_ORTA_MS, easing = DudukHareket.EgriIos)),
                exit = shrinkVertically(tween(DudukHareket.SURE_HIZLI_MS, easing = DudukHareket.EgriCikis)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
                    HorizontalDivider(
                        thickness = DudukDimens.dividerThickness,
                        color = DudukHltvColors.GlassBorderLight,
                    )
                    HltvTakvimKarti(
                        gosterilenAy = gosterilenAy,
                        seciliGun = seciliGun,
                        bugunIso = bugunIso,
                        gunMacSayilari = gunMacSayilari,
                        benimGorevGunleri = benimGorevGunleri,
                        oncekiAyTiklandiginda = oncekiAyTiklandiginda,
                        sonrakiAyTiklandiginda = sonrakiAyTiklandiginda,
                        gunTiklandiginda = gunTiklandiginda,
                        tumGunlerTiklandiginda = tumGunlerTiklandiginda,
                    )
                }
            }
        }
    }
}

/**
 * Lig / Küme / Yaş / Salon / Takım yatay kaydırılan çoklu seçim süzgeç kartı.
 * Seçili sayısı rozeti, kategori sekmeleri, Türkçe uyumlu takım araması ve "Temizle" eylemi içerir.
 */
@Composable
private fun FiksturSuzgecKarti(
    secenekler: com.flugel.duduk.domain.FiksturSecenekleri,
    kriter: FiksturSuzgecKriteri,
    aktifKategori: FiksturSuzgecKategorisi,
    sonucSayisi: Int,
    kategoriSecildiginde: (FiksturSuzgecKategorisi) -> Unit,
    ligTiklandiginda: (String) -> Unit,
    kumeTiklandiginda: (String) -> Unit,
    yasTiklandiginda: (String) -> Unit,
    salonTiklandiginda: (String) -> Unit,
    takimTiklandiginda: (String) -> Unit,
    takimAramaDegistiginde: (String) -> Unit,
    temizleTiklandiginda: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val seciliSayisi = kriter.seciliNitelikSayisi

    DudukCamYuzey(
        modifier = modifier,
        sekil = DudukShape.Small,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DudukSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            // Başlık satırı: ikon + "Süzgeçler" + seçili sayısı rozeti + maç sayısı + "Temizle"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FilterList,
                        contentDescription = null,
                        tint = DudukHltvColors.LinkCyan,
                        modifier = Modifier.size(DudukDimens.rowIcon),
                    )
                    Text(
                        text = "Süzgeçler",
                        style = DudukHltvType.BodyMediumBold13,
                        color = DudukHltvColors.TextPrimary,
                    )
                    if (seciliSayisi > 0) {
                        Box(
                            modifier = Modifier
                                .clip(DudukShape.Pill)
                                .background(DudukHltvColors.BrandBlue)
                                .padding(horizontal = DudukSpacing.sm, vertical = DudukSpacing.xxs),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$seciliSayisi",
                                style = DudukHltvType.BadgeMicro,
                                color = DudukHltvColors.TextPureWhite,
                            )
                        }
                    }
                    Text(
                        text = "· $sonucSayisi maç",
                        style = DudukHltvType.BodyMedium13,
                        color = DudukHltvColors.TextSecondary,
                    )
                }

                if (kriter.herhangiBirSuzgecAktifMi) {
                    Row(
                        modifier = Modifier
                            .clip(DudukShape.Chip)
                            .background(DudukHltvColors.LinkCyanBg)
                            .dudukTiklanabilir(tiklandi = temizleTiklandiginda)
                            .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = "Süzgeçleri temizle",
                            tint = DudukHltvColors.LinkCyan,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Temizle",
                            style = DudukHltvType.Caption10,
                            fontWeight = FontWeight.Bold,
                            color = DudukHltvColors.LinkCyan,
                        )
                    }
                }
            }

            // Kategori seçici şerit (Lig · Küme · Yaş · Salon · Takım)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(FiksturSuzgecKategorisi.entries, key = { "kat_${it.name}" }) { kategori ->
                    val katSecili = kategori == aktifKategori
                    val katAdet = kriter.kategoriSeciliSayisi(kategori)
                    val etiket = if (katAdet > 0) "${kategori.etiket} ($katAdet)" else kategori.etiket
                    Box(
                        modifier = Modifier
                            .clip(DudukShape.Chip)
                            .background(
                                when {
                                    katSecili -> DudukHltvColors.BrandBlue
                                    katAdet > 0 -> DudukHltvColors.LinkCyanBg
                                    else -> DudukHltvColors.SurfaceLevel2
                                },
                            )
                            .border(
                                DudukDimens.cardBorderWidth,
                                when {
                                    katSecili -> DudukHltvColors.BrandBlue
                                    katAdet > 0 -> DudukHltvColors.LinkCyan
                                    else -> DudukHltvColors.BorderLevel2
                                },
                                DudukShape.Chip,
                            )
                            .dudukTiklanabilir { kategoriSecildiginde(kategori) }
                            .padding(horizontal = DudukSpacing.base, vertical = DudukSpacing.sm),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = etiket,
                            style = DudukHltvType.Caption10,
                            fontWeight = if (katSecili || katAdet > 0) FontWeight.Bold else FontWeight.SemiBold,
                            color = when {
                                katSecili -> DudukHltvColors.TextPureWhite
                                katAdet > 0 -> DudukHltvColors.LinkCyan
                                else -> DudukHltvColors.TextPrimary
                            },
                            maxLines = 1,
                        )
                    }
                }
            }

            // Takım sekmesinde hızlı Türkçe katlamalı arama kutusu
            if (aktifKategori == FiksturSuzgecKategorisi.TAKIM) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clip(DudukShape.Chip)
                        .background(DudukHltvColors.SurfaceLevel2)
                        .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Chip)
                        .padding(horizontal = DudukSpacing.base),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = DudukHltvColors.TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (kriter.takimArama.isEmpty()) {
                            Text(
                                text = "Takım ara (ör. Cankaya, DSI)...",
                                style = DudukHltvType.BodyMedium13,
                                color = DudukHltvColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = kriter.takimArama,
                            onValueChange = takimAramaDegistiginde,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = DudukHltvType.BodyMedium13.fontFamily,
                                fontSize = 13.sp,
                                color = DudukHltvColors.TextPrimary,
                            ),
                            cursorBrush = SolidColor(DudukHltvColors.LinkCyan),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (kriter.takimArama.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Aramayı temizle",
                            tint = DudukHltvColors.TextSecondary,
                            modifier = Modifier
                                .size(16.dp)
                                .dudukTiklanabilir { takimAramaDegistiginde("") },
                        )
                    }
                }
            }

            // Aktif kategori için yatay kaydırılan çoklu seçim çipleri
            val katSecenekleri = remember(secenekler, aktifKategori, kriter.takimArama) {
                val ham = secenekler.secenekler(aktifKategori)
                if (aktifKategori == FiksturSuzgecKategorisi.TAKIM && kriter.takimArama.isNotBlank()) {
                    val q = AdKarsilastirma.katla(kriter.takimArama)
                    ham.filter { q in AdKarsilastirma.katla(it) }
                } else {
                    ham
                }
            }
            val seciliSet = when (aktifKategori) {
                FiksturSuzgecKategorisi.LIG -> kriter.ligler
                FiksturSuzgecKategorisi.KUME -> kriter.kumeler
                FiksturSuzgecKategorisi.YAS -> kriter.yaslar
                FiksturSuzgecKategorisi.SALON -> kriter.salonlar
                FiksturSuzgecKategorisi.TAKIM -> kriter.takimlar
            }
            val ogeTiklandi: (String) -> Unit = when (aktifKategori) {
                FiksturSuzgecKategorisi.LIG -> ligTiklandiginda
                FiksturSuzgecKategorisi.KUME -> kumeTiklandiginda
                FiksturSuzgecKategorisi.YAS -> yasTiklandiginda
                FiksturSuzgecKategorisi.SALON -> salonTiklandiginda
                FiksturSuzgecKategorisi.TAKIM -> takimTiklandiginda
            }

            if (katSecenekleri.isEmpty()) {
                Text(
                    text = "Bu kategoride uygun seçenek bulunamadı.",
                    style = DudukHltvType.BodyMedium13,
                    color = DudukHltvColors.TextSecondary,
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
                    items(katSecenekleri, key = { "cip_${aktifKategori.name}_$it" }) { oge ->
                        HltvFiltreHapi(
                            etiket = oge,
                            secili = oge in seciliSet,
                            tiklandiginda = { ogeTiklandi(oge) },
                        )
                    }
                }
            }

            // Farklı kategorilerde seçili olan tüm süzgeçlerin tek dokunuşla kaldırılabilir özeti
            if (seciliSayisi > 0) {
                val aktifEtiketler = remember(kriter) {
                    buildList {
                        kriter.ligler.forEach { add(Triple("Lig", it) { ligTiklandiginda(it) }) }
                        kriter.kumeler.forEach { add(Triple("Küme", it) { kumeTiklandiginda(it) }) }
                        kriter.yaslar.forEach { add(Triple("Yaş", it) { yasTiklandiginda(it) }) }
                        kriter.salonlar.forEach { add(Triple("Salon", it) { salonTiklandiginda(it) }) }
                        kriter.takimlar.forEach { add(Triple("Takım", it) { takimTiklandiginda(it) }) }
                        if (kriter.takimArama.isNotBlank()) {
                            add(Triple("Arama", kriter.takimArama) { takimAramaDegistiginde("") })
                        }
                    }
                }
                HorizontalDivider(
                    thickness = DudukDimens.dividerThickness,
                    color = DudukHltvColors.GlassBorderLight,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(aktifEtiketler, key = { "secili_${it.first}_${it.second}" }) { (kat, ad, kaldir) ->
                        Row(
                            modifier = Modifier
                                .clip(DudukShape.Chip)
                                .background(DudukHltvColors.LinkCyanBg)
                                .border(DudukDimens.cardBorderWidth, DudukHltvColors.LinkCyan, DudukShape.Chip)
                                .dudukTiklanabilir(tiklandi = kaldir)
                                .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                        ) {
                            Text(
                                text = "$kat: $ad",
                                style = DudukHltvType.Caption10,
                                fontWeight = FontWeight.SemiBold,
                                color = DudukHltvColors.LinkCyan,
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "$ad kaldır",
                                tint = DudukHltvColors.LinkCyan,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Yapışkan (`stickyHeader`) gün başlığı — kaydırılan maç satırlarının üstüne temiz zeminle oturur.
 */
@Composable
private fun HltvYapiskanGunBasligi(
    gunMetni: String,
    macSayisi: Int,
    bugunMu: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DudukHltvColors.BgPrimary)
            .padding(top = DudukSpacing.xs, bottom = DudukSpacing.sm),
    ) {
        HltvGunBasligi(
            gunMetni = gunMetni,
            macSayisi = macSayisi,
            bugunMu = bugunMu,
        )
    }
}

/**
 * HLTV Takvim Kartı (play-store-gorselleri.md §Ekranlar - Takvim/Etkinlikler):
 * - Üstte ay başlığı ("Kasım 2026") + önceki/sonraki ay okları
 * - 7 sütun (`Pzt Sal Çar Per Cum Cmt Paz`) gün ızgarası
 * - Maç olan günlerde nokta (kullanıcının kendi görevi varsa altın + mavi çift nokta)
 * - Seçili gün HLTV mavisi (`#0D73CA`)
 */
@Composable
private fun HltvTakvimKarti(
    gosterilenAy: YearMonth,
    seciliGun: String?,
    bugunIso: String,
    gunMacSayilari: Map<String, Int>,
    benimGorevGunleri: Set<String>,
    oncekiAyTiklandiginda: () -> Unit,
    sonrakiAyTiklandiginda: () -> Unit,
    gunTiklandiginda: (String) -> Unit,
    tumGunlerTiklandiginda: () -> Unit,
) {
    val ayAdi = TR_AYLAR[(gosterilenAy.monthValue - 1).coerceIn(0, 11)]
    val ayOneki = "%04d-%02d-".format(gosterilenAy.year, gosterilenAy.monthValue)
    val aydakiMacSayisi = remember(gunMacSayilari, ayOneki) {
        gunMacSayilari.entries.sumOf { (k, v) -> if (k.startsWith(ayOneki)) v else 0 }
    }

    val ilkGunOfset = remember(gosterilenAy) {
        // Pazartesi = 0 .. Pazar = 6
        gosterilenAy.atDay(1).dayOfWeek.value - 1
    }
    val gunSayisi = remember(gosterilenAy) { gosterilenAy.lengthOfMonth() }
    val satirSayisi = remember(ilkGunOfset, gunSayisi) {
        (ilkGunOfset + gunSayisi + 6) / 7
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DudukShape.Small)
            .background(DudukHltvColors.SurfaceLevel1)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Ay başlığı + önceki/sonraki okları
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = oncekiAyTiklandiginda,
                modifier = Modifier
                    .size(36.dp)
                    .clip(DudukShape.Chip)
                    .background(DudukHltvColors.SurfaceLevel2)
                    .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Chip),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChevronLeft,
                    contentDescription = "Önceki ay",
                    tint = DudukHltvColors.TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(DudukShape.Chip)
                    .clickable(onClick = tumGunlerTiklandiginda)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "$ayAdi ${gosterilenAy.year}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DudukHltvColors.TextPureWhite,
                )
                Text(
                    text = "$aydakiMacSayisi maç · ${if (seciliGun == null) "Tüm günler seçili" else "Tümü için dokun"}",
                    fontSize = 10.sp,
                    color = DudukHltvColors.TextSecondary,
                )
            }

            IconButton(
                onClick = sonrakiAyTiklandiginda,
                modifier = Modifier
                    .size(36.dp)
                    .clip(DudukShape.Chip)
                    .background(DudukHltvColors.SurfaceLevel2)
                    .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Chip),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = "Sonraki ay",
                    tint = DudukHltvColors.TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)

        // 7 Sütun Haftanın Günleri Başlığı (Pzt Sal Çar Per Cum Cmt Paz)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TR_GUNLER_KISA.forEach { kisaGun ->
                Text(
                    text = kisaGun,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DudukHltvColors.TextSecondary,
                )
            }
        }

        // 7 Sütun Gün Izgarası
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (satir in 0 until satirSayisi) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (sutun in 0 until 7) {
                        val hucreIndeksi = satir * 7 + sutun
                        val gunNo = hucreIndeksi - ilkGunOfset + 1
                        if (gunNo in 1..gunSayisi) {
                            val gunIso = "%04d-%02d-%02d".format(gosterilenAy.year, gosterilenAy.monthValue, gunNo)
                            val macAdet = gunMacSayilari[gunIso] ?: 0
                            val gorevVar = gunIso in benimGorevGunleri
                            val secili = seciliGun == gunIso
                            val bugunMu = gunIso == bugunIso

                            val hucreZemin = when {
                                secili -> DudukHltvColors.BrandBlue
                                macAdet > 0 -> DudukHltvColors.SurfaceLevel2
                                else -> Color.Transparent
                            }
                            val hucreKenarlik = when {
                                secili -> DudukHltvColors.TextPureWhite.copy(alpha = 0.35f)
                                bugunMu -> DudukHltvColors.BrandBlue
                                macAdet > 0 -> DudukHltvColors.BorderLevel2
                                else -> Color.Transparent
                            }
                            val metinRengi = when {
                                secili -> DudukHltvColors.TextPureWhite
                                macAdet > 0 -> DudukHltvColors.TextPrimary
                                else -> DudukHltvColors.TextSecondary
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(DudukShape.Chip)
                                    .background(hucreZemin)
                                    .border(
                                        width = if (bugunMu || secili) DudukDimens.selectedBorderWidth else DudukDimens.cardBorderWidth,
                                        color = hucreKenarlik,
                                        shape = DudukShape.Chip,
                                    )
                                    .dudukTiklanabilir { gunTiklandiginda(gunIso) }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "$gunNo",
                                    fontSize = 12.sp,
                                    fontWeight = if (secili || macAdet > 0 || bugunMu) FontWeight.Bold else FontWeight.Normal,
                                    color = metinRengi,
                                )

                                // Maç olan günlerde nokta göstergesi
                                if (macAdet > 0) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (secili) DudukHltvColors.TextPureWhite else DudukHltvColors.LinkCyan),
                                        )
                                        if (gorevVar) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(DudukHltvColors.StarGold),
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.height(5.dp))
                                }
                            }
                        } else {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * HLTV alt çizgili sekme çubuğu (Matches | Results / HLTV Ranking | VRS Ranking karşılığı).
 * Seçili sekme alt çizgisi [animateDpAsState] ile kayar, metin rengi [animateColorAsState] ile geçiş yapar.
 */
@Composable
private fun HltvAltCizgiliSekmeler(
    sekmeler: List<String>,
    seciliIndeks: Int,
    sekmeSecildiginde: (Int) -> Unit,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val guvenliIndeks = seciliIndeks.coerceIn(0, (sekmeler.size - 1).coerceAtLeast(0))

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(DudukHltvColors.SurfaceLevel1),
    ) {
        val sekmeSayisi = sekmeler.size.coerceAtLeast(1)
        val sekmeGenisligi = maxWidth / sekmeSayisi
        val gostergeOfsetState = animateDpAsState(
            targetValue = sekmeGenisligi * guvenliIndeks,
            animationSpec = if (animasyonAcik) DudukHareket.yaySekmeDp() else snap(),
            label = "maclarSekmeOfset",
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            sekmeler.forEachIndexed { indeks, baslik ->
                val secili = indeks == guvenliIndeks
                val metinRengi by animateColorAsState(
                    targetValue = if (secili) DudukHltvColors.TextPureWhite else DudukHltvColors.TextSecondary,
                    animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                    label = "maclarSekmeRenk",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .dudukTiklanabilir { sekmeSecildiginde(indeks) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = baslik,
                        fontSize = 13.sp,
                        fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal,
                        color = metinRengi,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.5.dp))
                }
            }
        }

        if (sekmeler.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset { IntOffset(gostergeOfsetState.value.roundToPx(), 0) }
                    .width(sekmeGenisligi)
                    .height(2.5.dp)
                    .background(DudukHltvColors.BrandBlue),
            )
        }
    }
}

/**
 * HLTV tarzı filtre hapı (`ShapeChip = 6.dp`) — basma ölçeği ve renk geçişli.
 */
@Composable
private fun HltvFiltreHapi(
    etiket: String,
    secili: Boolean,
    tiklandiginda: () -> Unit,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val zemin by animateColorAsState(
        targetValue = if (secili) DudukHltvColors.LinkCyanBg else DudukHltvColors.RowOdd,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
        label = "filtreHapiZemin",
    )
    val kenarlik by animateColorAsState(
        targetValue = if (secili) DudukHltvColors.LinkCyan else DudukHltvColors.BorderSubtle,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
        label = "filtreHapiKenar",
    )
    val metinRengi by animateColorAsState(
        targetValue = if (secili) DudukHltvColors.LinkCyan else DudukHltvColors.TextPrimary,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
        label = "filtreHapiMetin",
    )

    Box(
        modifier = Modifier
            .clip(DudukShape.Chip)
            .background(zemin)
            .border(DudukDimens.cardBorderWidth, kenarlik, DudukShape.Chip)
            .dudukTiklanabilir(tiklandi = tiklandiginda)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = etiket,
            fontSize = 12.sp,
            fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal,
            color = metinRengi,
            maxLines = 1,
        )
    }
}

/**
 * HLTV Gün Başlığı: Solda dikey mavi vurgu çubuğu (`vi6.java:173`) + tarih metni, sağda `'N maç'` çipi.
 */
@Composable
private fun HltvGunBasligi(
    gunMetni: String,
    macSayisi: Int,
    bugunMu: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(if (bugunMu) DudukHltvColors.LinkCyan else DudukHltvColors.BrandBlue),
            )
            Text(
                text = gunMetni,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = DudukHltvColors.TextPureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .clip(DudukShape.Chip)
                .background(DudukHltvColors.SurfaceLevel2)
                .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Chip)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(
                text = "$macSayisi maç",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = DudukHltvColors.LinkCyan,
            )
        }
    }
}

/**
 * Bir günün maçlarını HLTV Level-1 (`#292F36`, `8.dp` köşe, `1.dp` `#313A46` kenarlık)
 * kapsayıcı kartında yoğun satırlar olarak çizer.
 */
@Composable
private fun HltvGunMacGrubuKarti(
    maclar: List<ArsivMaci>,
    kullaniciAdi: String,
    takimLogolari: Map<String, String>,
    simdi: LocalDateTime,
    macSiralamasi: (ArsivMaci) -> Pair<TbfPuanSatiri?, TbfPuanSatiri?>,
    salonBul: (String) -> Salon?,
    macSecildiginde: (String) -> Unit,
    macYildizlari: Map<String, MacYildizi> = emptyMap(),
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DudukShape.Small)
            .background(DudukHltvColors.SurfaceLevel1)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small),
    ) {
        maclar.forEachIndexed { indeks, mac ->
            val (evSira, depSira) = remember(mac.anahtar, mac.teamA, mac.teamB, macSiralamasi) {
                macSiralamasi(mac)
            }
            HltvMacSatiri(
                mac = mac,
                kullaniciAdi = kullaniciAdi,
                evSirasi = evSira,
                depSirasi = depSira,
                evLogo = takimLogolari[mac.teamA],
                depLogo = takimLogolari[mac.teamB],
                salon = salonBul(mac.hall),
                simdi = simdi,
                tiklandiginda = { macSecildiginde(mac.anahtar) },
                macYildizi = macYildizlari[mac.anahtar],
            )
            if (indeks < maclar.lastIndex) {
                HorizontalDivider(
                    thickness = DudukDimens.dividerThickness,
                    color = DudukHltvColors.BorderLevel3.copy(alpha = 0.55f),
                )
            }
        }
    }
}

/**
 * HLTV Yoğun Maç Satırı (`t77.java:16-625` karşılığı):
 * - Üst bilgi şeridi: Solda Lig · Grup · Maç No; Sağda Canlı/Yaklaşan rozeti + Benim Görevim rozeti
 * - Ana gövde:
 *   - Solda saat (`HH:MM`) ve maç türü (`BÖLGE`/`OKUL` vb.)
 *   - Ortada iki takım alt alta (`20.dp` `TakimLogosu` + takım adı + varsa TBF `#sıra (G-M)`)
 *   - Sağda iki takımın karşılıklı skoru (kazanan vurgulu, varsa hükmen etiketi) veya maç durumu
 * - Alt bilgi şeridi: Solda harita bağlantılı salon, sağda hakem ekibi soyadları.
 */
@Composable
private fun HltvMacSatiri(
    mac: ArsivMaci,
    kullaniciAdi: String,
    evSirasi: TbfPuanSatiri?,
    depSirasi: TbfPuanSatiri?,
    evLogo: String?,
    depLogo: String?,
    salon: Salon?,
    simdi: LocalDateTime,
    tiklandiginda: () -> Unit,
    macYildizi: MacYildizi? = null,
    fiksturModu: Boolean = false,
) {
    val context = LocalContext.current
    val benimPozisyon = remember(mac, kullaniciAdi) { mac.hakemPozisyonu(kullaniciAdi) }
    val masadayim = remember(mac, kullaniciAdi) { mac.masadaMi(kullaniciAdi) }
    val gorevliyim = benimPozisyon != null || masadayim

    val macZamani = remember(mac.date, mac.time) { HatirlatmaHesaplayici.macZamani(mac) }
    val farkDk = remember(macZamani, simdi) {
        macZamani?.let { Duration.between(simdi, it).toMinutes() }
    }
    val fiksturDurum = remember(mac, simdi, fiksturModu) {
        if (fiksturModu) FiksturSuzgec.macDurumu(mac, simdi) else null
    }
    // veri-sozlesmesi.md §2.3: [0, +105 dk] penceresinde skorsuz maç için tahmini "OYNANIYOR" durumu
    val oynaniyorTahmini = if (fiksturDurum != null) {
        fiksturDurum == MacDurumu.CANLI
    } else {
        mac.skor == null && farkDk != null && farkDk in -105L..0L
    }
    val geriSayim = remember(mac.date, mac.time, mac.skor, simdi) {
        if (mac.skor == null) geriSayimMetni(mac, simdi) else null
    }

    val satirZemin = if (gorevliyim) DudukHltvColors.SelectedRowBg else DudukHltvColors.SurfaceLevel1

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(satirZemin)
            .dudukTiklanabilir(tiklandi = tiklandiginda),
    ) {
        // Görevli olunan maçta sol 3.dp HLTV mavi vurgu şeridi
        if (gorevliyim) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(DudukHltvColors.BrandBlue),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // 1. Üst satır: Lig/Grup/Kod + Canlı/Yaklaşan/Durum rozeti + Benim görevim rozeti (`t77.java:174-283`)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val ligBaslik = remember(mac.league, mac.matchType, mac.grup, mac.matchNumber) {
                    buildString {
                        append(mac.league.ifBlank { mac.matchType })
                        if (!mac.grup.isNullOrBlank()) append(" · Grup ${mac.grup}")
                        if (mac.matchNumber.isNotBlank()) append(" · ${mac.matchNumber}")
                    }
                }
                Text(
                    text = ligBaslik,
                    fontSize = 10.sp,
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Canlı / Bitti / Gelecek / Yaklaşan / Hükmen rozeti
                    if (fiksturDurum != null) {
                        when (fiksturDurum) {
                            MacDurumu.CANLI -> {
                                HltvMikroRozet(
                                    metin = MacDurumu.CANLI.etiket,
                                    zeminRengi = DudukHltvColors.LiveBadgeBg,
                                    metinRengi = DudukHltvColors.TextPureWhite,
                                    modifier = Modifier.canliRozetNabiz(),
                                )
                            }
                            MacDurumu.BITTI -> {
                                val hukmen = mac.skor?.hukmen == true
                                HltvMikroRozet(
                                    metin = if (hukmen) "HÜKMEN" else MacDurumu.BITTI.etiket,
                                    zeminRengi = if (hukmen) DudukHltvColors.LossBarRed else DudukHltvColors.SurfaceLevel3,
                                    metinRengi = if (hukmen) DudukHltvColors.TextPureWhite else DudukHltvColors.TextPrimary,
                                )
                            }
                            MacDurumu.GELECEK -> {
                                HltvMikroRozet(
                                    metin = MacDurumu.GELECEK.etiket,
                                    zeminRengi = DudukHltvColors.AccentBlue,
                                    metinRengi = DudukHltvColors.TextPureWhite,
                                )
                            }
                        }
                    } else {
                        when {
                            oynaniyorTahmini -> {
                                HltvMikroRozet(
                                    metin = "CANLI",
                                    zeminRengi = DudukHltvColors.LiveBadgeBg,
                                    metinRengi = DudukHltvColors.TextPureWhite,
                                    modifier = Modifier.canliRozetNabiz(),
                                )
                            }
                            geriSayim != null -> {
                                HltvMikroRozet(
                                    metin = geriSayim,
                                    zeminRengi = DudukHltvColors.SurfaceLevel3,
                                    metinRengi = DudukHltvColors.LinkCyan,
                                )
                            }
                            mac.skor?.hukmen == true -> {
                                HltvMikroRozet(
                                    metin = "HÜKMEN",
                                    zeminRengi = DudukHltvColors.LossBarRed,
                                    metinRengi = DudukHltvColors.TextPureWhite,
                                )
                            }
                        }
                    }

                    // Benim görevim rozeti (`t77.java:254-272` Major rozeti karşılığı)
                    if (gorevliyim) {
                        val gorevMetni = if (benimPozisyon != null) "$benimPozisyon. HAKEM" else "MASA"
                        HltvMikroRozet(
                            metin = gorevMetni,
                            zeminRengi = DudukHltvColors.MajorBadgeBg,
                            metinRengi = DudukHltvColors.MajorBadgeText,
                        )
                    }

                    // a16 maç önem yıldızları (HLTV maç satırı ★, 0 ise çizilmez)
                    if (macYildizi != null) {
                        YildizGostergesi(macYildizi = macYildizi, renk = DudukHltvColors.StarGold)
                    }
                }
            }

            // 2. Orta gövde: Saat solda | İki takım alt alta | Sağda skor veya durum (`t77.java:284-424`)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Sol sütun: Saat + Maç türü
                Column(
                    modifier = Modifier.width(48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = mac.time.ifBlank { "--:--" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (mac.skor == null) DudukHltvColors.TextPrimary else DudukHltvColors.TextSecondary,
                    )
                    if (mac.matchType.isNotBlank()) {
                        Text(
                            text = mac.matchType,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DudukHltvColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Dikey ince ayırıcı
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(DudukHltvColors.BorderLevel2),
                )

                // Orta sütun: İki takım alt alta (`t77.java:315-324`)
                val skor = mac.skor
                val evKazandi = skor != null && skor.ev > skor.deplasman
                val depKazandi = skor != null && skor.deplasman > skor.ev

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HltvTakimSatiri(
                        takimAdi = mac.teamA,
                        logoUrl = evLogo ?: evSirasi?.teamLogo?.takeIf { it.isNotBlank() },
                        puanSatiri = evSirasi,
                        vurgulu = skor == null || evKazandi,
                    )
                    HltvTakimSatiri(
                        takimAdi = mac.teamB,
                        logoUrl = depLogo ?: depSirasi?.teamLogo?.takeIf { it.isNotBlank() },
                        puanSatiri = depSirasi,
                        vurgulu = skor == null || depKazandi,
                    )
                }

                Spacer(Modifier.width(8.dp))

                // Sağ sütun: Skor ya da durum (`t77.java:326-423, 477-560`)
                if (skor != null) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HltvSkorDegeri(
                            skor = skor.ev,
                            kazandi = evKazandi,
                            kaybetti = depKazandi,
                        )
                        HltvSkorDegeri(
                            skor = skor.deplasman,
                            kazandi = depKazandi,
                            kaybetti = evKazandi,
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        val durumMetni = when {
                            oynaniyorTahmini -> "OYNANIYOR"
                            fiksturDurum == MacDurumu.BITTI -> "SKOR YOK"
                            fiksturDurum == MacDurumu.GELECEK && geriSayim != null -> geriSayim
                            farkDk != null && farkDk > 0L -> "YAKLAŞAN"
                            else -> "BEKLENİYOR"
                        }
                        val durumRengi = when {
                            oynaniyorTahmini -> DudukHltvColors.LiveBadgeBg
                            fiksturDurum == MacDurumu.BITTI -> DudukHltvColors.SurfaceLevel2
                            farkDk != null && farkDk > 0L -> DudukHltvColors.AccentBlue
                            else -> DudukHltvColors.SurfaceLevel2
                        }
                        Box(
                            modifier = Modifier
                                .then(if (oynaniyorTahmini) Modifier.canliRozetNabiz() else Modifier)
                                .clip(DudukShape.ExtraSmall)
                                .background(durumRengi)
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = durumMetni,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = DudukHltvColors.TextPureWhite,
                            )
                        }
                        Text(
                            text = mac.date,
                            fontSize = 10.sp,
                            color = DudukHltvColors.TextSecondary,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }

            // 3. Alt satır: Harita bağlantılı salon + Hakem ekibi soyadları (mevcut işlevlerin korunması)
            if (mac.hall.isNotBlank() || mac.hakemListesi.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (mac.hall.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(DudukShape.ExtraSmall)
                                .clickable {
                                    val uri = Uri.parse(SalonBulucu.haritaUri(mac.hall, salon))
                                    val intent = Intent(Intent.ACTION_VIEW, uri)
                                    runCatching { context.startActivity(intent) }.onFailure {
                                        val web = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse(SalonBulucu.webHaritaUrl(mac.hall, salon)),
                                        )
                                        runCatching { context.startActivity(web) }
                                    }
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = "Haritada aç",
                                modifier = Modifier.size(13.dp),
                                tint = DudukHltvColors.LinkCyan,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = mac.hall,
                                fontSize = 11.sp,
                                color = DudukHltvColors.LinkCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }

                    if (mac.hakemListesi.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Sports,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = DudukHltvColors.TextSecondary,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = mac.hakemListesi.joinToString(" · ") { h ->
                                    val soyad = h.split(' ').lastOrNull() ?: h
                                    if (AdKarsilastirma.ayniKisi(kullaniciAdi, h)) "★$soyad" else soyad
                                },
                                fontSize = 10.sp,
                                color = if (gorevliyim) DudukHltvColors.TextPrimary else DudukHltvColors.TextSecondary,
                                fontWeight = if (gorevliyim) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * HLTV maç satırı içindeki tek bir takım satırı (`t77.java:586-624`):
 * `20.dp` `TakimLogosu` + `8.dp` boşluk + takım adı (`13.sp`) + varsa TBF sıra/G-M özeti.
 */
@Composable
private fun HltvTakimSatiri(
    takimAdi: String,
    logoUrl: String?,
    puanSatiri: TbfPuanSatiri?,
    vurgulu: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TakimLogosu(
            takimAdi = takimAdi,
            logoUrl = logoUrl,
            boyut = DudukDimens.teamLogoList,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = takimAdi.ifBlank { "—" },
            fontSize = 13.sp,
            fontWeight = if (vurgulu) FontWeight.SemiBold else FontWeight.Normal,
            color = if (vurgulu) DudukHltvColors.TextPrimary else DudukHltvColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (puanSatiri != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = "#${puanSatiri.sira} (${puanSatiri.g}-${puanSatiri.m})",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = DudukHltvColors.TextFadedLevel3,
                maxLines = 1,
            )
        }
    }
}

/**
 * HLTV maç satırı sağ sütunundaki tek takım skoru (`t77.java:477-560`).
 */
@Composable
private fun HltvSkorDegeri(
    skor: Int,
    kazandi: Boolean,
    kaybetti: Boolean,
) {
    val metinRengi = when {
        kazandi -> DudukHltvColors.WinBarGreen
        kaybetti -> DudukHltvColors.TextSecondary
        else -> DudukHltvColors.TextPrimary
    }
    Text(
        text = "$skor",
        fontSize = 13.sp,
        fontWeight = if (kazandi) FontWeight.Bold else FontWeight.SemiBold,
        color = metinRengi,
        textAlign = TextAlign.End,
        modifier = Modifier.width(30.dp),
    )
}

/**
 * HLTV mikro rozet (`t77.java:220,254`: `4.dp` köşe, `10.sp` Bold).
 */
@Composable
private fun HltvMikroRozet(
    metin: String,
    zeminRengi: Color,
    metinRengi: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = DudukShape.ExtraSmall,
        color = zeminRengi,
    ) {
        Text(
            text = metin,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = metinRengi,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1,
        )
    }
}

/**
 * Boş durum kartı (HLTV Level-1 kutu düzeninde; `AyrintiVeAyarlarScreens.kt` ve `PuanVeHakemlerScreens.kt`
 * tarafından da çağrıldığı için `internal` imzası korunmuştur).
 */
@Composable
internal fun BosDurumKarti(baslik: String, aciklama: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DudukShape.Small)
            .background(DudukHltvColors.SurfaceLevel1)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small)
            .padding(16.dp),
    ) {
        Text(
            text = baslik,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = DudukHltvColors.TextPureWhite,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = aciklama,
            fontSize = 13.sp,
            color = DudukHltvColors.TextSecondary,
        )
    }
}

private fun isoTarihtenAy(isoTarih: String?): YearMonth? {
    if (isoTarih.isNullOrBlank()) return null
    return runCatching { YearMonth.from(LocalDate.parse(isoTarih.trim().take(10))) }.getOrNull()
}

private fun gunBasligiBicimle(isoTarih: String, bugunIso: String): String {
    val tarih = runCatching { LocalDate.parse(isoTarih.trim().take(10)) }.getOrNull() ?: return isoTarih
    val bugun = runCatching { LocalDate.parse(bugunIso.trim().take(10)) }.getOrNull()
    val ayAdi = TR_AYLAR[(tarih.monthValue - 1).coerceIn(0, 11)]
    val gunAdi = TR_GUNLER_UZUN[(tarih.dayOfWeek.value - 1).coerceIn(0, 6)]
    val tarihMetni = "${tarih.dayOfMonth} $ayAdi ${tarih.year} $gunAdi"
    return when (tarih) {
        bugun -> "Bugün · $tarihMetni"
        bugun?.plusDays(1) -> "Yarın · $tarihMetni"
        bugun?.minusDays(1) -> "Dün · $tarihMetni"
        else -> tarihMetni
    }
}
