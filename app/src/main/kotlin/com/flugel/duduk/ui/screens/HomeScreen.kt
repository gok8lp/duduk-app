package com.flugel.duduk.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.domain.AramaSonucTuru
import com.flugel.duduk.domain.HakemProfili
import com.flugel.duduk.domain.SahaAyrintisi
import com.flugel.duduk.domain.TakimAnalizi
import com.flugel.duduk.ui.DudukViewModel
import com.flugel.duduk.ui.components.DudukAltCubuk
import com.flugel.duduk.ui.components.DudukAltCubukOgesi
import com.flugel.duduk.ui.components.DudukAyirici
import com.flugel.duduk.ui.components.DudukCamYuzey
import com.flugel.duduk.ui.components.DudukGecisler.altEkranAcilisGecisi
import com.flugel.duduk.ui.components.DudukGecisler.altEkranKapanisGecisi
import com.flugel.duduk.ui.components.DudukGecisler.sekmeGecisi
import com.flugel.duduk.ui.components.DudukListeSatiri
import com.flugel.duduk.ui.components.DudukUstCubuk
import com.flugel.duduk.ui.components.DudukUstCubukEylemi
import com.flugel.duduk.ui.components.DudukUstYazi
import com.flugel.duduk.ui.components.ListeGirisHafizasiSaglayici
import com.flugel.duduk.ui.components.LocalDudukAnimasyonAcik
import com.flugel.duduk.ui.components.LocalDudukHazeState
import com.flugel.duduk.domain.PaylasimKartiOlusturucu
import com.flugel.duduk.domain.SezonDagilimiHesaplayici
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.BarChart
import kotlinx.coroutines.launch
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import com.flugel.duduk.ui.components.LocalDudukIcerikBoslugu
import com.flugel.duduk.ui.components.LocalDudukKaydirmaBildirici
import com.flugel.duduk.ui.components.LocalDudukUstCubukKaydirildi
import com.flugel.duduk.ui.components.android12CamDestegiVarMi
import com.flugel.duduk.ui.components.rememberAnimasyonlarAcikMi
import com.flugel.duduk.ui.components.yildizFiltreOlcegi
import com.flugel.duduk.ui.nav.AltEkran
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHareket
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukSpacing
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.net.URLDecoder
import java.net.URLEncoder

/*
 * Ana iskelet — HLTV 3.0.67 navigasyonunun Düdük karşılığı (tasarim/uygulama-plani.md §3).
 *
 * HLTV alt çubuğu: Matches · News · Events + sağda Menü düğmesi (navigasyon.md §1-2).
 * Düdük:          Maçlar  · Haberler · Fikstür + Menü (Puan Durumu, Hakemler, İstatistik, Kazanç, Ayarlar, Yenile).
 * Alt çubuk yalnız kök ekranlarda görünür (HLTV `osa.java:1110`); alt ekranlarda (Maç ayrıntısı, Kazanç, Ayarlar)
 * üst çubukta geri oku vardır ve gerçek geri yığını tutulur.
 */

/** Kök (alt çubuğun görünür olduğu) ekranlar. [rota] değerleri "sekme" intent extra'sıyla aynıdır. */
enum class KokEkran(val rota: String, val baslik: String) {
    MACLAR("maclarim", "Maçlarım"),
    HABERLER("haberler", "Haberler"),
    FIKSTUR("fikstur", "Ankara Fikstürü"),
    PUAN("puan", "Puan Durumu"),
    HAKEMLER("hakemler", "Hakemler"),
    BEN("ben", "İstatistik & Kazanç"),
}

/** HLTV sırasıyla alt çubuk sekmeleri (Matches · News · Events karşılığı). */
private val altCubukOgeleri = listOf(
    DudukAltCubukOgesi(KokEkran.MACLAR.rota, "Maçlar", Icons.Filled.SportsBasketball, Icons.Outlined.SportsBasketball),
    DudukAltCubukOgesi(KokEkran.HABERLER.rota, "Haberler", Icons.Filled.Newspaper, Icons.Outlined.Newspaper),
    DudukAltCubukOgesi(KokEkran.FIKSTUR.rota, "Fikstür", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
)

/** Menü ile açılan kök ekranlar (alt çubukta Menü düğmesi seçili görünür). */
private val menuKokleri = setOf(KokEkran.PUAN, KokEkran.HAKEMLER, KokEkran.BEN)

private fun parcaKodla(deger: String): String =
    URLEncoder.encode(deger, "UTF-8")

private fun parcaCoz(deger: String): String =
    runCatching { URLDecoder.decode(deger, "UTF-8") }.getOrDefault(deger)

internal fun AltEkran.kodla(): String = when (this) {
    is AltEkran.MacAyrinti -> "mac:$macAnahtari"
    AltEkran.KazancVeUcret -> "kazanc"
    AltEkran.Ayarlar -> "ayarlar"
    is AltEkran.HaberAyrinti -> "haber:$baglanti"
    AltEkran.EnIyiMaclar -> "en_iyi_maclar"
    AltEkran.Arama -> "arama"
    AltEkran.KuralBasvuru -> "kurallar"
    AltEkran.Takvim -> "takvim"
    AltEkran.LigFiksturleri -> "lig_fiksturleri"
    is AltEkran.SezonDagilimi -> "sezon_dagilimi:${parcaKodla(sezon.orEmpty())}"
    is AltEkran.Takim ->
        "takim:${parcaKodla(takimAdi)}|${parcaKodla(ligAdi.orEmpty())}|${parcaKodla(grupAdi.orEmpty())}|${faaliyetId ?: ""}"
    is AltEkran.HakemProfil -> "hakem:${parcaKodla(ad)}"
    AltEkran.Yok -> "yok"
}

internal fun altEkranCoz(kod: String): AltEkran? = when {
    kod.startsWith("mac:") -> AltEkran.MacAyrinti(kod.removePrefix("mac:"))
    kod.startsWith("haber:") -> AltEkran.HaberAyrinti(kod.removePrefix("haber:"))
    kod.startsWith("takim:") -> {
        val parcalar = kod.removePrefix("takim:").split('|')
        val ad = parcaCoz(parcalar.getOrElse(0) { "" })
        val lig = parcaCoz(parcalar.getOrElse(1) { "" }).ifEmpty { null }
        val grup = parcaCoz(parcalar.getOrElse(2) { "" }).ifEmpty { null }
        val fid = parcalar.getOrNull(3)?.toLongOrNull()
        AltEkran.Takim(ad, lig, grup, fid)
    }
    kod.startsWith("hakem:") -> AltEkran.HakemProfil(parcaCoz(kod.removePrefix("hakem:")))
    kod == "kazanc" -> AltEkran.KazancVeUcret
    kod == "ayarlar" -> AltEkran.Ayarlar
    kod == "en_iyi_maclar" -> AltEkran.EnIyiMaclar
    kod == "arama" -> AltEkran.Arama
    kod == "kurallar" -> AltEkran.KuralBasvuru
    kod == "takvim" -> AltEkran.Takvim
    kod == "lig_fiksturleri" -> AltEkran.LigFiksturleri
    kod.startsWith("sezon_dagilimi:") -> AltEkran.SezonDagilimi(parcaCoz(kod.removePrefix("sezon_dagilimi:")).ifEmpty { null })
    else -> null
}

private val altYiginSaver = listSaver<SnapshotStateList<AltEkran>, String>(
    save = { yigin -> yigin.map { it.kodla() } },
    restore = { kodlar -> kodlar.mapNotNull(::altEkranCoz).toMutableStateList() },
)

/**
 * @param baslangicMacAnahtari bildirimden gelen `extra_mac_anahtari` → Maç ayrıntısı açılır.
 * @param baslangicSekme `sekme` extra'sı: maclarim, haberler, fikstur, puan, hakemler, ben, kazanc, ayarlar, takvim, kurallar, dagilim.
 * @param acilisOlayi her yeni intent'te artan sayaç; aynı extra ile tekrar açılışların da işlenmesini sağlar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    baslangicMacAnahtari: String? = null,
    baslangicSekme: String? = null,
    acilisOlayi: Int = 0,
    vm: DudukViewModel = viewModel(),
) {
    val durum by vm.durum.collectAsState()
    val aramaSorgusu by vm.aramaSorgusu.collectAsState()
    val aramaSonuclari by vm.aramaSonuclari.collectAsState()
    val titresim = LocalHapticFeedback.current
    val baglam = LocalContext.current
    val sistemAnimasyonAcik = rememberAnimasyonlarAcikMi()
    val animasyonAcik = sistemAnimasyonAcik && !durum.ayarlar.animasyonlariAzalt
    val android12 = android12CamDestegiVarMi()
    val hazeState = rememberHazeState()

    var kok by rememberSaveable { mutableStateOf(KokEkran.MACLAR) }
    val altYigin = rememberSaveable(saver = altYiginSaver) { mutableStateListOf<AltEkran>() }
    var menuAcik by rememberSaveable { mutableStateOf(false) }
    val macNotlari by vm.macNotlari.collectAsState()
    // v0.4.0: Ayarlar › Arşiv ve yedekleme (Android depolama erişim çerçevesi)
    val sonucKapsami = androidx.compose.runtime.rememberCoroutineScope()
    val arsivSonucuGoster: (String) -> Unit = { mesaj ->
        android.widget.Toast.makeText(baglam, mesaj, android.widget.Toast.LENGTH_LONG).show()
    }
    val arsivDisaAktarici = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) sonucKapsami.launch { arsivSonucuGoster(vm.arsiviDisaAktar(uri)) } }
    val arsivIceAktarici = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) sonucKapsami.launch { arsivSonucuGoster(vm.arsiviIceAktar(uri)) } }
    var paylasilacakMacAnahtari by rememberSaveable { mutableStateOf<String?>(null) }
    // HLTV "Star filter" karşılığı (a16): Maçlar'da yalnız ≥1 yıldızlı maçlar.
    var yildizFiltresi by rememberSaveable { mutableStateOf(false) }
    var fiksturBaslangicSalon by rememberSaveable { mutableStateOf<String?>(null) }
    var fiksturBaslangicLig by rememberSaveable { mutableStateOf<String?>(null) }
    var fiksturOnSecimOlayi by rememberSaveable { mutableIntStateOf(0) }
    var ustCubukKaydirildi by remember { mutableStateOf(false) }
    val durumSaklayici = rememberSaveableStateHolder()

    fun alteAc(ekran: AltEkran) {
        if (altYigin.lastOrNull() != ekran) {
            ustCubukKaydirildi = false
            altYigin.add(ekran)
        }
    }

    fun geriGit() {
        if (altYigin.isNotEmpty()) {
            ustCubukKaydirildi = false
            val cikan = altYigin.removeAt(altYigin.lastIndex)
            if (cikan !in altYigin) durumSaklayici.removeState("alt:" + cikan.kodla())
        }
    }

    fun kokSec(ekran: KokEkran) {
        if (altYigin.isNotEmpty() || kok != ekran) {
            ustCubukKaydirildi = false
        }
        altYigin.forEach { durumSaklayici.removeState("alt:" + it.kodla()) }
        altYigin.clear()
        kok = ekran
    }

    // Herhangi bir ekranın kaydırıldığını yakalayan hafif NestedScrollConnection
    val kaydirmaBaglantisi = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (consumed.y < -2f) {
                    ustCubukKaydirildi = true
                } else if (consumed.y >= 0f && available.y > 2f) {
                    ustCubukKaydirildi = false
                }
                return Offset.Zero
            }
        }
    }

    // v0.4.0: ayarlardaki açılış ekranı (bildirim/derin bağlantı yoksa, oturumda bir kez)
    var acilisEkraniUygulandi by rememberSaveable { mutableStateOf(false) }
    // Açılış ölçümü: içerik (arşiv) ekrana geldiğinde sistem "Fully drawn" kaydı düşülür.
    LaunchedEffect(durum.hazir) {
        if (durum.hazir) {
            com.flugel.duduk.util.AcilisZamani.isaret("icerik_cizildi")
            runCatching { (baglam as? android.app.Activity)?.reportFullyDrawn() }
        }
    }
    LaunchedEffect(durum.hazir) {
        if (!durum.hazir || acilisEkraniUygulandi) return@LaunchedEffect
        acilisEkraniUygulandi = true
        if (baslangicSekme == null && baslangicMacAnahtari == null && altYigin.isEmpty() && kok == KokEkran.MACLAR) {
            KokEkran.entries.firstOrNull { it.rota == durum.ayarlar.acilisEkrani }?.let { if (it != KokEkran.MACLAR) kokSec(it) }
        }
    }

    LaunchedEffect(baslangicSekme, acilisOlayi) {
        when (baslangicSekme?.lowercase()) {
            "maclarim", "maclar" -> kokSec(KokEkran.MACLAR)
            "haberler" -> kokSec(KokEkran.HABERLER)
            "fikstur" -> kokSec(KokEkran.FIKSTUR)
            "puan" -> kokSec(KokEkran.PUAN)
            "hakemler" -> kokSec(KokEkran.HAKEMLER)
            "ben" -> kokSec(KokEkran.BEN)
            "kazanc" -> alteAc(AltEkran.KazancVeUcret)
            "ayarlar" -> alteAc(AltEkran.Ayarlar)
            "takvim" -> alteAc(AltEkran.Takvim)
            "ligler" -> alteAc(AltEkran.LigFiksturleri)
            "kurallar" -> alteAc(AltEkran.KuralBasvuru)
            "dagilim" -> alteAc(AltEkran.SezonDagilimi(null))
            else -> return@LaunchedEffect
        }
        menuAcik = false
    }

    LaunchedEffect(baslangicMacAnahtari, acilisOlayi) {
        if (!baslangicMacAnahtari.isNullOrBlank()) {
            menuAcik = false
            alteAc(AltEkran.MacAyrinti(baslangicMacAnahtari))
        }
    }

    val ustEkran = altYigin.lastOrNull()

    // Haberler sekmesi ilk kez görüldüğünde veya süreç ölümü sonrası haber ayrıntısı
    // geri yüklendiğinde (ya da seçili haber listede yoksa) duyuruları çek (D1).
    LaunchedEffect(kok, ustEkran) {
        if (kok == KokEkran.HABERLER) {
            vm.haberleriGerekirseYukle()
        } else if (ustEkran is AltEkran.HaberAyrinti &&
            durum.haber.haberler.none { it.baglanti == ustEkran.baglanti }
        ) {
            vm.haberleriYenile()
        }
    }

    fun tumunuYenile(tumuZorla: Boolean = false) {
        val haberdeMi = altYigin.lastOrNull() is AltEkran.HaberAyrinti ||
            (altYigin.isEmpty() && kok == KokEkran.HABERLER)
        if (haberdeMi && !tumuZorla) {
            vm.haberleriYenile()
        } else {
            vm.yenile(tbfZorla = true)
            if (haberdeMi) vm.haberleriYenile()
        }
    }

    // Geri: alt ekran yığını → başlangıç sekmesi (Maçlar) → uygulamadan çıkış.
    BackHandler(enabled = altYigin.isNotEmpty() || kok != KokEkran.MACLAR) {
        if (altYigin.isNotEmpty()) geriGit() else kokSec(KokEkran.MACLAR)
    }

    val yiginDerinligi = altYigin.size
    val altCubukGorunur = ustEkran == null
    val ustCubukBaslik = when (ustEkran) {
        is AltEkran.MacAyrinti -> "Maç Ayrıntısı"
        AltEkran.KazancVeUcret -> "Kazanç & Ücret Tablosu"
        AltEkran.Ayarlar -> "Ayarlar & Sunucu"
        is AltEkran.HaberAyrinti -> "Duyuru Ayrıntısı"
        AltEkran.EnIyiMaclar -> "En İyi Maçlar"
        AltEkran.Arama -> "Ara"
        AltEkran.KuralBasvuru -> "Kural & İşaret Rehberi"
        AltEkran.Takvim -> "Takvim"
        AltEkran.LigFiksturleri -> "Lig Fikstürleri"
        is AltEkran.SezonDagilimi -> "Sezon Dağılımı"
        is AltEkran.Takim -> ustEkran.takimAdi.ifBlank { "Takım Analizi" }
        is AltEkran.HakemProfil -> ustEkran.ad.ifBlank { "Hakem Profili" }
        AltEkran.Yok, null -> kok.baslik
    }
    val uriHandler = LocalUriHandler.current
    val baglamAc: (String) -> Unit = { url -> if (url.isNotBlank()) runCatching { uriHandler.openUri(url) } }
    val macSiralamasiFn = remember(vm, durum.onbellek.puanDurumlari) {
        { mac: ArsivMaci -> vm.macSiralamasi(mac) }
    }
    // İlk açılışta denendi=false iken tek karelik boş durum parlamasını önlemek için iskelet göster (D7).
    val haberYukleniyor = durum.haber.yukleniyor ||
        (!durum.haber.denendi && durum.haber.haberler.isEmpty() && durum.haber.hataMesaji == null)
    val yenilemeSuruyor = durum.yenileniyor ||
        (durum.haber.yukleniyor && (kok == KokEkran.HABERLER || ustEkran is AltEkran.HaberAyrinti))

    val ustBosluk = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
        DudukDimens.topBarHeight + DudukDimens.dividerThickness
    val altBosluk = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        if (altCubukGorunur) DudukDimens.bottomListPadding else DudukSpacing.xl
    val icerikBoslugu = PaddingValues(top = ustBosluk, bottom = altBosluk)
    // Kök liste ekranlarının dolgusu (§3.5): üst çubuk altı + 8dp, yatay 16dp.
    val listeDolgusu = PaddingValues(
        top = ustBosluk + DudukSpacing.md,
        bottom = altBosluk,
        start = DudukSpacing.xl,
        end = DudukSpacing.xl,
    )

    val ptrDurumu = rememberPullToRefreshState()

    // Alt sayfa (Menü) açıkken Android 12+ cihazlarda arkada kalan içeriğe tek katman gerçek BlurEffect uygula
    val arkaPlanBulanikState = animateDpAsState(
        targetValue = if (menuAcik && android12) DudukDimens.glassSheetBackdropBlurRadius else 0.dp,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_ORTA_MS, easing = DudukHareket.EgriIos) else snap(),
        label = "altSayfaArkaPlanBulanik",
    )

    CompositionLocalProvider(
        LocalDudukIcerikBoslugu provides icerikBoslugu,
        LocalDudukAnimasyonAcik provides !durum.ayarlar.animasyonlariAzalt,
        LocalDudukHazeState provides hazeState,
        LocalDudukUstCubukKaydirildi provides ustCubukKaydirildi,
        LocalDudukKaydirmaBildirici provides { ustCubukKaydirildi = it },
    ) {
        ListeGirisHafizasiSaglayici {
            PullToRefreshBox(
                state = ptrDurumu,
                isRefreshing = yenilemeSuruyor,
                onRefresh = {
                    titresim.performHapticFeedback(HapticFeedbackType.LongPress)
                    tumunuYenile()
                },
                indicator = {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = ustBosluk + DudukSpacing.md)
                            .graphicsLayer {
                                val f = if (yenilemeSuruyor) 1f else ptrDurumu.distanceFraction.coerceIn(0f, 1.15f)
                                val s = (0.75f + 0.25f * f).coerceIn(0.75f, 1.06f)
                                scaleX = s
                                scaleY = s
                                alpha = if (yenilemeSuruyor) 1f else (f * 1.25f).coerceIn(0f, 1f)
                            },
                    ) {
                        DudukCamYuzey(
                            sekil = CircleShape,
                            golgeYuksekligi = if (yenilemeSuruyor || ptrDurumu.distanceFraction > 0.05f) 8.dp else 0.dp,
                            bulanikYaricap = DudukDimens.glassBlurRadius,
                        ) {
                            PullToRefreshDefaults.Indicator(
                                state = ptrDurumu,
                                isRefreshing = yenilemeSuruyor,
                                color = DudukHltvColors.LinkCyan,
                                containerColor = Color.Transparent,
                            )
                        }
                    }
                },
                modifier = modifier
                    .fillMaxSize()
                    .background(DudukHltvColors.BgPrimary)
                    .nestedScroll(kaydirmaBaglantisi)
                    .graphicsLayer {
                        if (android12) {
                            val rPx = arkaPlanBulanikState.value.toPx()
                            renderEffect = if (rPx > 0.5f) BlurEffect(rPx, rPx, TileMode.Clamp) else null
                        }
                    },
            ) {
                AnimatedContent(
                    targetState = Triple(ustEkran, yiginDerinligi, kok),
                    transitionSpec = {
                        val (oncekiAlt, oncekiDerinlik, oncekiKok) = initialState
                        val (sonrakiAlt, sonrakiDerinlik, sonrakiKok) = targetState
                        when {
                            // Alt ekran açıldı (ileri / iOS push): sağdan kayarak + fade ile gelir
                            sonrakiAlt != null && (oncekiAlt == null || sonrakiDerinlik > oncekiDerinlik) ->
                                altEkranAcilisGecisi(animasyonAcik)
                            // Alt ekran kapandı (geri / iOS pop): sağa kayarak + fade ile çıkar
                            oncekiAlt != null && (sonrakiAlt == null || sonrakiDerinlik < oncekiDerinlik) ->
                                altEkranKapanisGecisi(animasyonAcik)
                            // Aynı derinlikte başka alt ekrana geçiş
                            sonrakiAlt != null && sonrakiAlt != oncekiAlt ->
                                altEkranAcilisGecisi(animasyonAcik)
                            // Kök sekme değişimi: crossfade + sekme sırasına göre hafif yatay kayma
                            else -> sekmeGecisi(
                                ileri = sonrakiKok.ordinal >= oncekiKok.ordinal,
                                animasyonAcik = animasyonAcik,
                            )
                        }
                    },
                    label = "ekranGecisi",
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DudukHltvColors.BgPrimary)
                        .hazeSource(state = hazeState),
                ) { (hedefAlt, _, hedefKok) ->
                    // K-1: hazeSource alt ağacında döngüsel hazeBlur'u ve liste satırlarında aşırı blur'u önle;
                    // yalnız hazeSource kardeşleri (üst çubuk, alt çubuk, yenileme göstergesi) gerçek hazeBlur kullanır.
                    CompositionLocalProvider(LocalDudukHazeState provides null) {
                        val anahtar = if (hedefAlt != null) "alt:" + hedefAlt.kodla() else "kok:" + hedefKok.name
                        durumSaklayici.SaveableStateProvider(anahtar) {
                            if (!durum.hazir) {
                                com.flugel.duduk.ui.components.IskeletGorunumu(3)
                            } else when (hedefAlt) {
                            is AltEkran.MacAyrinti -> {
                                val mac = durum.arsiv.maclar[hedefAlt.macAnahtari]
                                val (evSira, depSira) = remember(mac, durum.onbellek.puanDurumlari) {
                                    if (mac != null) vm.macSiralamasi(mac) else null to null
                                }
                                MacAyrintiScreen(
                                    mac = mac,
                                    kullaniciAdi = durum.ayarlar.hakemAdi,
                                    evSirasi = evSira,
                                    depSirasi = depSira,
                                    evLogo = mac?.let { durum.arsiv.takimLogolari[it.teamA] },
                                    depLogo = mac?.let { durum.arsiv.takimLogolari[it.teamB] },
                                    salon = mac?.let { vm.salonBul(it.hall) },
                                    geriDon = { geriGit() },
                                    ustCubukGoster = false,
                                    icerikUstBosluk = icerikBoslugu.calculateTopPadding(),
                                    icerikAltBosluk = icerikBoslugu.calculateBottomPadding(),
                                    ucretTablosu = durum.ucretTablosu,
                                    macSecildiginde = { alteAc(AltEkran.MacAyrinti(it)) },
                                    hakemSecildiginde = { ad -> alteAc(AltEkran.HakemProfil(ad)) },
                                    takimSecildiginde = { takim ->
                                        alteAc(
                                            AltEkran.Takim(
                                                takimAdi = takim,
                                                ligAdi = mac?.league,
                                                grupAdi = mac?.grup,
                                                faaliyetId = mac?.tbfFaaliyetId,
                                            ),
                                        )
                                    },
                                    macYildizi = mac?.let { durum.macYildizlari[it.anahtar] },
                                    bilgiEkBolumu = { m ->
                                        com.flugel.duduk.ui.screens.MacNotlariBolumu(
                                            mac = m,
                                            notlar = macNotlari[m.anahtar],
                                            onNotKaydet = { metin -> vm.macNotuKaydet(m.anahtar, metin) },
                                            onRaporKaydet = vm::macRaporuKaydet,
                                            onNotSil = { vm.macNotuSil(m.anahtar) },
                                            onDisaAktar = { bicim ->
                                                val (ad, icerik) = vm.macRaporuMetni(m, bicim)
                                                dosyaPaylas(baglam, ad, icerik, bicim.mimeTuru, "Maç raporunu paylaş")
                                            },
                                        )
                                    },
                                )
                            }
                            is AltEkran.HaberAyrinti -> {
                                val haber = durum.haber.haberler.firstOrNull { it.baglanti == hedefAlt.baglanti }
                                HaberAyrintiScreen(
                                    haber = haber,
                                    geriDon = { geriGit() },
                                    sitedeAc = baglamAc,
                                    yukleniyor = haberYukleniyor,
                                    hataMesaji = durum.haber.hataMesaji,
                                    yenidenDene = vm::haberleriYenile,
                                    icerikDolgusu = PaddingValues(
                                        top = icerikBoslugu.calculateTopPadding() + DudukSpacing.lg,
                                        bottom = icerikBoslugu.calculateBottomPadding(),
                                        start = DudukSpacing.xl,
                                        end = DudukSpacing.xl,
                                    ),
                                )
                            }
                            AltEkran.KazancVeUcret -> KazancVeUcretScreen(
                                rapor = durum.kazancRaporu,
                                ucretTablosu = durum.ucretTablosu,
                                kalemGuncelle = vm::ucretKalemiGuncelle,
                                varsayilanaSifirla = vm::ucretTablosuSifirla,
                                geriDon = { geriGit() },
                                ustCubukGoster = false,
                                icerikUstBosluk = icerikBoslugu.calculateTopPadding(),
                                icerikAltBosluk = icerikBoslugu.calculateBottomPadding(),
                            )
                            AltEkran.Ayarlar -> AyarlarScreen(
                                ayarlar = durum.ayarlar,
                                sabahHatirlatmaKaydet = vm::sabahHatirlatmaKaydet,
                                acilisEkraniKaydet = vm::acilisEkraniKaydet,
                                hedefleriKaydet = vm::hedefleriKaydet,
                                notluMacSayisi = macNotlari.size,
                                tumRaporlariDisaAktar = {
                                    vm.tumRaporlarMetni()?.let { (ad, icerik) ->
                                        dosyaPaylas(baglam, ad, icerik, "text/markdown", "Maç raporlarını paylaş")
                                    }
                                },
                                favorileriSifirla = vm::favorileriSifirla,
                                arsivDisaAktarTiklandiginda = {
                                    arsivDisaAktarici.launch(com.flugel.duduk.domain.ArsivYedekleme.dosyaAdi(java.time.LocalDate.now()))
                                },
                                arsivIceAktarTiklandiginda = { arsivIceAktarici.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                                gecmisDegisiklikler = durum.arsiv.gecmis,
                                hakemAdiKaydet = vm::hakemAdiKaydet,
                                sunucuKaydet = vm::sunucuAyarlariKaydet,
                                bildirimTercihleriKaydet = vm::bildirimTercihleriKaydet,
                                bildirimTesti = vm::sunucudanBildirimTesti,
                                geriDon = { geriGit() },
                                ustCubukGoster = false,
                                icerikUstBosluk = icerikBoslugu.calculateTopPadding(),
                                icerikAltBosluk = icerikBoslugu.calculateBottomPadding(),
                                degisiklikSecildiginde = { d ->
                                    d.anahtar?.takeIf { it in durum.arsiv.maclar }?.let { alteAc(AltEkran.MacAyrinti(it)) }
                                },
                                bildirimTurleriKaydet = vm::bildirimTurleriKaydet,
                                hatirlatmaZamaniKaydet = vm::hatirlatmaZamaniKaydet,
                                vurguRengiKaydet = vm::vurguRengiKaydet,
                                animasyonlariAzaltKaydet = vm::animasyonlariAzaltKaydet,
                                veriYenilemeSikligiKaydet = vm::veriYenilemeSikligiKaydet,
                            )
                            AltEkran.LigFiksturleri -> {
                                val faaliyetler = remember(durum.onbellek.faaliyetler) { vm.tbfFaaliyetleri() }
                                LigFiksturleriScreen(
                                    faaliyetler = faaliyetler,
                                    favoriIdler = durum.ayarlar.favoriLigIdleri,
                                    onFavoriDegistir = vm::ligFavoriDegistir,
                                    fiksturGetir = vm::ligFiksturuGetir,
                                    icerikDolgusu = listeDolgusu,
                                    bugun = java.time.LocalDate.now(com.flugel.duduk.notify.HatirlatmaHesaplayici.TR_SAAT_DILIMI),
                                    takimSecildiginde = { ad -> alteAc(AltEkran.Takim(ad)) },
                                )
                            }
                            AltEkran.Takvim -> TakvimScreen(
                                maclar = durum.arsiv.maclar.values,
                                kullaniciAdi = durum.ayarlar.hakemAdi,
                                onMacSec = { alteAc(AltEkran.MacAyrinti(it)) },
                                icsPaylas = { icsMetni -> icsDosyasiniPaylas(baglam, icsMetni) },
                                takimLogolari = durum.arsiv.takimLogolari,
                                salonBul = vm::salonBul,
                                macSiralamasi = macSiralamasiFn,
                                yukleniyor = durum.yenileniyor,
                                bugun = durum.bugun,
                                icerikDolgusu = listeDolgusu,
                                yenile = { tumunuYenile() },
                            )
                            is AltEkran.SezonDagilimi -> {
                                var seciliSezon by rememberSaveable(hedefAlt) {
                                    mutableStateOf(hedefAlt.sezon ?: durum.ayarlar.sezon)
                                }
                                val mevcutSezonlar = remember(durum.arsiv.maclar, durum.ayarlar.hakemAdi) {
                                    vm.mevcutSezonlariGetir()
                                }
                                val bosDagilim = remember(durum.ayarlar.hakemAdi, seciliSezon) {
                                    SezonDagilimiHesaplayici.hesapla(
                                        maclar = emptyList(),
                                        hakemAdi = durum.ayarlar.hakemAdi,
                                        sezon = seciliSezon,
                                    )
                                }
                                val dagilim by produceState(bosDagilim, seciliSezon, durum.arsiv.maclar, durum.ayarlar.hakemAdi) {
                                    value = vm.sezonDagilimiHesapla(seciliSezon)
                                }
                                SezonDagilimiScreen(
                                    dagilim = dagilim,
                                    mevcutSezonlar = mevcutSezonlar,
                                    seciliSezon = seciliSezon,
                                    sezonSecildi = { seciliSezon = it },
                                    geriDon = { geriGit() },
                                    yukleniyor = !durum.hazir,
                                    hakemSecildiginde = { ad -> alteAc(AltEkran.HakemProfil(ad)) },
                                    ustCubukGoster = false,
                                    icerikUstBosluk = icerikBoslugu.calculateTopPadding(),
                                    icerikAltBosluk = icerikBoslugu.calculateBottomPadding(),
                                )
                            }
                            AltEkran.KuralBasvuru -> KuralBasvuruScreen(
                                favoriIdler = durum.ayarlar.favoriKuralIdleri,
                                onFavoriDegistir = vm::kuralFavoriDegistir,
                                icerikDolgusu = listeDolgusu,
                            )
                            AltEkran.EnIyiMaclar -> EnIyiMaclarScreen(
                                maclar = durum.enIyiMaclar,
                                yukleniyor = durum.yenileniyor,
                                onMacSec = { alteAc(AltEkran.MacAyrinti(it)) },
                                takimLogolari = durum.arsiv.takimLogolari,
                                salonBul = vm::salonBul,
                                macSiralamasi = macSiralamasiFn,
                                kullaniciAdi = durum.ayarlar.hakemAdi,
                                icerikDolgusu = listeDolgusu,
                                yenile = { tumunuYenile() },
                            )
                            AltEkran.Arama -> AramaScreen(
                                sorgu = aramaSorgusu,
                                onSorguDegisti = vm::aramaSorgusuGuncelle,
                                sonuclar = aramaSonuclari,
                                sonAramalar = durum.ayarlar.sonAramalar,
                                onSonucSec = { sonuc ->
                                    if (aramaSorgusu.isNotBlank()) vm.sonAramaKaydet(aramaSorgusu)
                                    when (sonuc.tur) {
                                        AramaSonucTuru.MAC -> alteAc(AltEkran.MacAyrinti(sonuc.anahtar))
                                        AramaSonucTuru.TAKIM -> alteAc(AltEkran.Takim(sonuc.anahtar))
                                        AramaSonucTuru.HAKEM -> alteAc(AltEkran.HakemProfil(sonuc.anahtar))
                                        AramaSonucTuru.SALON -> {
                                            fiksturBaslangicSalon = sonuc.anahtar
                                            fiksturBaslangicLig = null
                                            fiksturOnSecimOlayi++
                                            kokSec(KokEkran.FIKSTUR)
                                        }
                                        AramaSonucTuru.LIG -> {
                                            if (sonuc.anahtar.startsWith("tbf:")) {
                                                sonuc.anahtar.removePrefix("tbf:").toLongOrNull()?.let { fid ->
                                                    vm.puanFaaliyetiSec(fid)
                                                }
                                                kokSec(KokEkran.PUAN)
                                            } else {
                                                fiksturBaslangicLig = sonuc.baslik
                                                fiksturBaslangicSalon = null
                                                fiksturOnSecimOlayi++
                                                kokSec(KokEkran.FIKSTUR)
                                            }
                                        }
                                    }
                                },
                                onSonAramaSil = vm::sonAramaSil,
                                onGeri = { geriGit() },
                                onSonAramalariTemizle = vm::sonAramalariTemizle,
                                icerikDolgusu = PaddingValues(bottom = icerikBoslugu.calculateBottomPadding()),
                            )
                            is AltEkran.Takim -> {
                                var seciliLigFiltresi by rememberSaveable(hedefAlt) { mutableStateOf(hedefAlt.ligAdi) }
                                val bosAnaliz = remember(hedefAlt) {
                                    TakimAnalizi(
                                        takimAdi = hedefAlt.takimAdi,
                                        logoUrl = durum.arsiv.takimLogolari[hedefAlt.takimAdi],
                                        ligAdi = hedefAlt.ligAdi,
                                        kume = null,
                                        grupAdi = hedefAlt.grupAdi,
                                        mevcutLigler = emptyList(),
                                        seciliLigFiltresi = seciliLigFiltresi,
                                        puanBilgisi = null,
                                        form = emptyList(),
                                        genelIstatistik = SahaAyrintisi.BOS,
                                        evIstatistik = SahaAyrintisi.BOS,
                                        deplasmanIstatistik = SahaAyrintisi.BOS,
                                        enYuksekAtilan = null,
                                        enDusukAtilan = null,
                                        enYuksekYenen = null,
                                        averajGecmisi = emptyList(),
                                        rakipSonuclari = emptyList(),
                                        puanSirasiGecmisi = emptyList(),
                                        tumMaclar = emptyList(),
                                        gelecekMaclar = emptyList(),
                                        gecmisMaclar = emptyList(),
                                        hakemliMaclar = emptyList(),
                                    )
                                }
                                val analiz by produceState(
                                    initialValue = bosAnaliz,
                                    hedefAlt,
                                    seciliLigFiltresi,
                                    durum.arsiv.maclar,
                                    durum.onbellek.puanDurumlari,
                                    durum.ayarlar.hakemAdi,
                                ) {
                                    value = vm.takimAnaliziHesapla(
                                        takimAdi = hedefAlt.takimAdi,
                                        ligFiltresi = seciliLigFiltresi,
                                        grupFiltresi = if (seciliLigFiltresi == hedefAlt.ligAdi) hedefAlt.grupAdi else null,
                                        tbfFaaliyetId = if (seciliLigFiltresi == hedefAlt.ligAdi) hedefAlt.faaliyetId else null,
                                    )
                                }
                                TakimAnalizScreen(
                                    durum = analiz,
                                    onMacSec = { alteAc(AltEkran.MacAyrinti(it)) },
                                    onGeri = { geriGit() },
                                    ustCubukGoster = false,
                                    icerikUstBosluk = icerikBoslugu.calculateTopPadding(),
                                    icerikAltBosluk = icerikBoslugu.calculateBottomPadding(),
                                    seciliLigDegistiginde = { seciliLigFiltresi = it },
                                    onRakipSec = { rakip ->
                                        alteAc(
                                            AltEkran.Takim(
                                                takimAdi = rakip,
                                                ligAdi = analiz.ligAdi,
                                                grupAdi = analiz.grupAdi,
                                                faaliyetId = analiz.puanBilgisi?.faaliyetId,
                                            ),
                                        )
                                    },
                                )
                            }
                            is AltEkran.HakemProfil -> {
                                val bosProfil = remember(hedefAlt.ad) {
                                    HakemProfili(
                                        ad = hedefAlt.ad,
                                        toplamMac = 0,
                                        hakemMacSayisi = 0,
                                        masaMacSayisi = 0,
                                        birinciHakemSayisi = 0,
                                        ikinciHakemSayisi = 0,
                                        ucuncuHakemSayisi = 0,
                                        birlikteGorevSayisi = 0,
                                        benzersizPartnerSayisi = 0,
                                        kullaniciIleBirlikteMacSayisi = 0,
                                        sonMacTarihi = null,
                                        ilkMacTarihi = null,
                                        maclar = emptyList(),
                                        ligDagilimi = emptyMap(),
                                        salonDagilimi = emptyMap(),
                                        partnerler = emptyList(),
                                        aylikDagilim = emptyList(),
                                        rolDagilimi = emptyMap(),
                                    )
                                }
                                val profil by produceState(
                                    initialValue = bosProfil,
                                    hedefAlt.ad,
                                    durum.arsiv.maclar,
                                    durum.tumHakemler,
                                    durum.ayarlar.hakemAdi,
                                ) {
                                    value = vm.hakemProfiliHesapla(hedefAlt.ad)
                                }
                                HakemProfilScreen(
                                    profil = profil,
                                    kullaniciAdi = durum.ayarlar.hakemAdi,
                                    onMacSec = { alteAc(AltEkran.MacAyrinti(it)) },
                                    onPartnerSec = { partnerAd -> alteAc(AltEkran.HakemProfil(partnerAd)) },
                                    geriDon = { geriGit() },
                                    ustCubukGoster = false,
                                    icerikUstBosluk = icerikBoslugu.calculateTopPadding() + DudukSpacing.lg,
                                    icerikAltBosluk = icerikBoslugu.calculateBottomPadding(),
                                )
                            }
                            AltEkran.Yok, null -> when (hedefKok) {
                                KokEkran.MACLAR -> MaclarimScreen(
                                    maclar = durum.arsiv.maclar.values,
                                    kullaniciAdi = durum.ayarlar.hakemAdi,
                                    takimLogolari = durum.arsiv.takimLogolari,
                                    yenileniyor = durum.yenileniyor,
                                    macSiralamasi = macSiralamasiFn,
                                    salonBul = vm::salonBul,
                                    macSecildiginde = { alteAc(AltEkran.MacAyrinti(it)) },
                                    icerikDolgusu = listeDolgusu,
                                    macYildizlari = durum.macYildizlari,
                                    yildizFiltresi = yildizFiltresi,
                                    yildizFiltresiniKapat = { yildizFiltresi = false },
                                )
                                KokEkran.HABERLER -> HaberListesiScreen(
                                    haberler = durum.haber.haberler,
                                    yukleniyor = haberYukleniyor,
                                    hataMesaji = durum.haber.hataMesaji,
                                    haberSecildiginde = { haber ->
                                        if (haber.baglanti.isNotBlank()) alteAc(AltEkran.HaberAyrinti(haber.baglanti))
                                    },
                                    yenileTiklandiginda = vm::haberleriYenile,
                                    tumHaberleriAcTiklandiginda = durum.haber.tumHaberlerUrl?.let { url -> { baglamAc(url) } },
                                    icerikDolgusu = listeDolgusu,
                                )
                                KokEkran.FIKSTUR -> FiksturScreen(
                                    maclar = durum.arsiv.maclar.values,
                                    kullaniciAdi = durum.ayarlar.hakemAdi,
                                    takimLogolari = durum.arsiv.takimLogolari,
                                    yenileniyor = durum.yenileniyor,
                                    macSiralamasi = macSiralamasiFn,
                                    salonBul = vm::salonBul,
                                    macSecildiginde = { alteAc(AltEkran.MacAyrinti(it)) },
                                    icerikDolgusu = listeDolgusu,
                                    macYildizlari = durum.macYildizlari,
                                    tekrarDene = { tumunuYenile() },
                                    bugun = durum.bugun,
                                    baslangicSalon = fiksturBaslangicSalon,
                                    baslangicLig = fiksturBaslangicLig,
                                    onSecimOlayi = fiksturOnSecimOlayi,
                                )
                                KokEkran.PUAN -> PuanDurumuScreen(
                                    faaliyetler = vm.faaliyetListesi(),
                                    seciliFaaliyetId = durum.seciliPuanFaaliyetId,
                                    gruplar = vm.puanGruplari(durum.seciliPuanFaaliyetId),
                                    dinamikLigler = durum.arsiv.ligler.values,
                                    yenileniyor = durum.yenileniyor,
                                    faaliyetSecildiginde = vm::puanFaaliyetiSec,
                                    icerikDolgusu = listeDolgusu,
                                    takimLogolari = durum.arsiv.takimLogolari,
                                    sonGuncellemeMs = durum.onbellek.puanGuncellemeMs[durum.seciliPuanFaaliyetId],
                                    takimSecildiginde = { s ->
                                        alteAc(
                                            AltEkran.Takim(
                                                takimAdi = s.takimAdi,
                                                grupAdi = s.grup,
                                                faaliyetId = s.faaliyetAltAlanId.toLong(),
                                            ),
                                        )
                                    },
                                    digerLigGruplari = durum.digerLigPuanGruplari,
                                    kaynakAcildiginde = baglamAc,
                                    digerLigTakimSecildiginde = { grup, satir ->
                                        alteAc(
                                            AltEkran.Takim(
                                                takimAdi = satir.takimAdi,
                                                ligAdi = grup.lig,
                                                grupAdi = grup.grup,
                                            ),
                                        )
                                    },
                                )
                                KokEkran.HAKEMLER -> HakemlerScreen(
                                    hakemler = durum.tumHakemler,
                                    kullaniciAdi = durum.ayarlar.hakemAdi,
                                    icerikDolgusu = listeDolgusu,
                                    maclar = durum.arsiv.maclar.values,
                                    hakemListeOgeleri = durum.hakemListeOgeleri,
                                    profilSecildiginde = { ad -> alteAc(AltEkran.HakemProfil(ad)) },
                                )
                                KokEkran.BEN -> BenIstatistikScreen(
                                    istatistik = durum.kisiselIstatistik,
                                    kazancRaporu = durum.kazancRaporu,
                                    kazancEkraninaGit = { alteAc(AltEkran.KazancVeUcret) },
                                    ayarlarEkraninaGit = { alteAc(AltEkran.Ayarlar) },
                                    icerikUstBosluk = icerikBoslugu.calculateTopPadding() + DudukSpacing.lg,
                                    icerikAltBosluk = icerikBoslugu.calculateBottomPadding(),
                                    partnerSecildiginde = { ad -> alteAc(AltEkran.HakemProfil(ad)) },
                                    takimSecildiginde = { ad -> alteAc(AltEkran.Takim(ad)) },
                                    sezon = durum.ayarlar.sezon,
                                    hedefAylikMac = durum.ayarlar.hedefAylikMac,
                                    hedefAylikKazancTl = durum.ayarlar.hedefAylikKazancTl,
                                    hedeflerKaydedildiginde = vm::hedefleriKaydet,
                                )
                            }
                        }
                        }
                    }
                }

                // HLTV sabit üst çubuğu (kaydırınca iOS buzlu cam): ortada başlık, alt ekranda geri oku, sağda Ara/Yenile.
                if (ustEkran != AltEkran.Arama) {
                    DudukUstCubuk(
                        baslik = ustCubukBaslik,
                        modifier = Modifier.align(Alignment.TopCenter),
                        geriTiklandi = if (ustEkran != null) ({ geriGit() }) else null,
                        yukleniyor = yenilemeSuruyor,
                    ) {
                        when (ustEkran) {
                            is AltEkran.MacAyrinti -> durum.arsiv.maclar[ustEkran.macAnahtari]?.let { mac ->
                                DudukUstCubukEylemi(
                                    ikon = Icons.Outlined.EventAvailable,
                                    aciklama = "Takvime ekle",
                                    tiklandi = { maciTakvimeEkle(baglam, mac) },
                                )
                                DudukUstCubukEylemi(
                                    ikon = Icons.Outlined.Share,
                                    aciklama = "Maç bilgisini paylaş",
                                    tiklandi = { paylasilacakMacAnahtari = mac.anahtar },
                                )
                            }
                            is AltEkran.HaberAyrinti -> DudukUstCubukEylemi(
                                ikon = Icons.AutoMirrored.Outlined.OpenInNew,
                                aciklama = "Sitede aç",
                                tiklandi = { baglamAc(ustEkran.baglanti) },
                            )
                            else -> {
                                if (ustEkran == null && kok == KokEkran.MACLAR) {
                                    DudukUstCubukEylemi(
                                        ikon = if (yildizFiltresi) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                        aciklama = if (yildizFiltresi) "Yıldız filtresini kapat" else "Yıldız filtresi (≥1 ★)",
                                        tiklandi = {
                                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            yildizFiltresi = !yildizFiltresi
                                        },
                                        modifier = Modifier.yildizFiltreOlcegi(yildizFiltresi),
                                        renk = if (yildizFiltresi) DudukHltvColors.StarGold else DudukHltvColors.TextPrimary,
                                    )
                                }
                                if (ustEkran == null && kok in setOf(KokEkran.MACLAR, KokEkran.FIKSTUR, KokEkran.PUAN, KokEkran.HAKEMLER)) {
                                    DudukUstCubukEylemi(
                                        ikon = Icons.Outlined.Search,
                                        aciklama = "Ara",
                                        tiklandi = { alteAc(AltEkran.Arama) },
                                    )
                                }
                                DudukUstCubukEylemi(
                                    ikon = Icons.Outlined.Refresh,
                                    aciklama = "Yenile",
                                    tiklandi = { tumunuYenile() },
                                )
                            }
                        }
                    }
                }

                // HLTV yüzen cam alt çubuğu (yalnız kök ekranlarda, yumuşak giriş/çıkış ile).
                AnimatedVisibility(
                    visible = altCubukGorunur,
                    enter = if (animasyonAcik) {
                        fadeIn(tween(DudukHareket.SURE_ORTA_MS)) +
                            slideInVertically(tween(DudukHareket.SURE_ORTA_MS, easing = DudukHareket.EgriIos)) { it / 2 }
                    } else {
                        fadeIn(snap())
                    },
                    exit = if (animasyonAcik) {
                        fadeOut(tween(DudukHareket.SURE_HIZLI_MS)) +
                            slideOutVertically(tween(DudukHareket.SURE_HIZLI_MS, easing = DudukHareket.EgriCikis)) { it / 2 }
                    } else {
                        fadeOut(snap())
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    DudukAltCubuk(
                        ogeler = altCubukOgeleri,
                        seciliAnahtar = kok.rota.takeIf { kok !in menuKokleri },
                        ogeSecildi = { oge ->
                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            KokEkran.entries.firstOrNull { it.rota == oge.anahtar }?.let(::kokSec)
                        },
                        menuTiklandi = {
                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            menuAcik = true
                        },
                        menuSecili = kok in menuKokleri,
                        menuUzunBasildi = {
                            titresim.performHapticFeedback(HapticFeedbackType.LongPress)
                            alteAc(AltEkran.Arama)
                        },
                    )
                }
            }

            paylasilacakMacAnahtari?.let { anahtar ->
                val paylasilacakMac = durum.arsiv.maclar[anahtar]
                val paylasimKarti = remember(paylasilacakMac, durum.ayarlar.hakemAdi, durum.onbellek.puanDurumlari, durum.arsiv.takimLogolari) {
                    paylasilacakMac?.let { m ->
                        val (evSira, depSira) = vm.macSiralamasi(m)
                        PaylasimKartiOlusturucu.olustur(
                            mac = m,
                            kullaniciAdi = durum.ayarlar.hakemAdi,
                            evSirasi = evSira,
                            depSirasi = depSira,
                            evLogoUrl = durum.arsiv.takimLogolari[m.teamA],
                            depLogoUrl = durum.arsiv.takimLogolari[m.teamB],
                        )
                    }
                }
                PaylasimOnizlemeSheet(
                    kart = paylasimKarti,
                    onKapat = { paylasilacakMacAnahtari = null },
                )
            }

            if (menuAcik) {
                val menuDurumu = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                val ustKose = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                ModalBottomSheet(
                    onDismissRequest = { menuAcik = false },
                    sheetState = menuDurumu,
                    containerColor = DudukHltvColors.GlassSheetLegacy,
                    contentColor = DudukHltvColors.TextPrimary,
                    scrimColor = DudukHltvColors.ShadowScrim,
                    shape = ustKose,
                ) {
                    DudukCamYuzey(
                        modifier = Modifier.fillMaxWidth(),
                        sekil = ustKose,
                        hazeState = null,
                        zeminRengiAndroid12 = DudukHltvColors.GlassSheetLegacy,
                        zeminRengiEski = DudukHltvColors.GlassSheetLegacy,
                    ) {
                        DudukMenu(
                            hakemAdi = durum.ayarlar.hakemAdi,
                            kaynakBilgisi = when {
                                durum.yenileniyor -> "Veriler senkronize ediliyor…"
                                durum.ayarlar.sonKaynakAdi.isNotBlank() -> "Son kaynak: ${durum.ayarlar.sonKaynakAdi}"
                                else -> null
                            },
                            seciliKok = kok.takeIf { ustEkran == null },
                            kokSecildi = { kokSec(it); menuAcik = false },
                            aramaAc = { alteAc(AltEkran.Arama); menuAcik = false },
                            enIyiMaclarAc = { alteAc(AltEkran.EnIyiMaclar); menuAcik = false },
                            kurallarAc = { alteAc(AltEkran.KuralBasvuru); menuAcik = false },
                            takvimAc = { alteAc(AltEkran.Takvim); menuAcik = false },
                            liglerAc = { alteAc(AltEkran.LigFiksturleri); menuAcik = false },
                            dagilimAc = { alteAc(AltEkran.SezonDagilimi(durum.ayarlar.sezon)); menuAcik = false },
                            kazancAc = { alteAc(AltEkran.KazancVeUcret); menuAcik = false },
                            ayarlarAc = { alteAc(AltEkran.Ayarlar); menuAcik = false },
                            yenile = { tumunuYenile(tumuZorla = true); menuAcik = false },
                        )
                    }
                }
            }
        }
    }
}

/** HLTV Menü sayfası karşılığı: alt çubukta olmayan bölümler gruplu satırlarla. */
@Composable
private fun DudukMenu(
    hakemAdi: String,
    kaynakBilgisi: String?,
    seciliKok: KokEkran?,
    kokSecildi: (KokEkran) -> Unit,
    aramaAc: () -> Unit,
    enIyiMaclarAc: () -> Unit,
    kurallarAc: () -> Unit,
    takvimAc: () -> Unit,
    liglerAc: () -> Unit,
    dagilimAc: () -> Unit,
    kazancAc: () -> Unit,
    ayarlarAc: () -> Unit,
    yenile: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.xs)) {
            Text(text = "Menü", style = DudukHltvType.ScreenTitle22, color = DudukHltvColors.TextPrimary)
            Text(text = hakemAdi, style = DudukHltvType.BodyMedium13, color = DudukHltvColors.TextSecondary)
            if (kaynakBilgisi != null) {
                Text(text = kaynakBilgisi, style = DudukHltvType.Caption10, color = DudukHltvColors.TextSecondary)
            }
        }
        DudukUstYazi("Keşfet")
        MenuSatiri("Ara", "Takım, hakem, salon, lig ve maç ara", Icons.Outlined.Search, false, aramaAc)
        MenuSatiri("Takvim", "Aylık/haftalık maç programı ve .ics aktarımı", Icons.Outlined.CalendarMonth, false, takvimAc)
        MenuSatiri("Lig Fikstürleri", "TBF'deki tüm liglerin haftalık fikstür ve skorları", Icons.Outlined.EmojiEvents, false, liglerAc)
        MenuSatiri("En İyi Maçlar", "Bu hafta Ankara'nın öne çıkan maçları", Icons.Outlined.StarOutline, false, enIyiMaclarAc)
        MenuSatiri("Kural & İşaret Rehberi", "Süreler, faul kriterleri, işaretler ve mekanik notları", Icons.AutoMirrored.Outlined.MenuBook, false, kurallarAc)
        DudukAyirici()
        DudukUstYazi("Sıralamalar")
        MenuSatiri("Puan Durumu", "TBF puan tabloları", Icons.Outlined.EmojiEvents, seciliKok == KokEkran.PUAN) { kokSecildi(KokEkran.PUAN) }
        DudukAyirici()
        DudukUstYazi("Görevliler")
        MenuSatiri("Hakemler", "Atamalardaki tüm hakemler", Icons.Outlined.Groups, seciliKok == KokEkran.HAKEMLER) { kokSecildi(KokEkran.HAKEMLER) }
        DudukAyirici()
        DudukUstYazi("Profilim")
        MenuSatiri("İstatistik", "Kişisel maç ve görev istatistikleri", Icons.Outlined.Person, seciliKok == KokEkran.BEN) { kokSecildi(KokEkran.BEN) }
        MenuSatiri("Sezon Dağılımı", "Lig, salon, rol ve birlikte görev grafikleri", Icons.Outlined.BarChart, false, dagilimAc)
        MenuSatiri("Kazanç & Ücret Tablosu", "Sezonluk kazanç ve ücret kalemleri", Icons.Outlined.AccountBalanceWallet, false, kazancAc)
        DudukAyirici()
        DudukUstYazi("Ayarlar")
        MenuSatiri("Uygulama ayarları", "Hakem adı, sunucu, bildirimler", Icons.Outlined.Settings, false, ayarlarAc)
        MenuSatiri("Şimdi yenile", "Atamaları ve skorları senkronize et", Icons.Outlined.Refresh, false, yenile)
        Spacer(Modifier.height(DudukSpacing.xl))
    }
}

@Composable
private fun MenuSatiri(
    baslik: String,
    aciklama: String,
    ikon: ImageVector,
    secili: Boolean,
    tiklandi: () -> Unit,
) {
    DudukListeSatiri(
        baslik = baslik,
        altBilgi = aciklama,
        secili = secili,
        vurguluBaslik = true,
        solIcerik = {
            Icon(ikon, contentDescription = null, tint = DudukHltvColors.TextPrimary, modifier = Modifier.size(DudukDimens.navIconSize))
        },
        tiklandi = tiklandi,
    )
}

/** Takvim ekranındaki .ics metnini önbelleğe yazıp FileProvider ile paylaşır (dosya yazımı IO'da). */
private fun icsDosyasiniPaylas(context: android.content.Context, icsMetni: String) {
    val kapsam = (context.applicationContext as com.flugel.duduk.DudukApp).uygulamaKapsami
    kapsam.launch(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            val klasor = java.io.File(context.cacheDir, "paylasim").apply { mkdirs() }
            val dosya = java.io.File(klasor, "duduk-mac-takvimi.ics")
            dosya.writeText(icsMetni, Charsets.UTF_8)
            val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dosya)
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/calendar"
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                putExtra(android.content.Intent.EXTRA_SUBJECT, "Düdük Maç Takvimi")
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val secici = android.content.Intent.createChooser(intent, "Takvime aktar (.ics)")
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { context.startActivity(secici) }
        }
    }
}

/** Metin içeriğini önbelleğe yazıp FileProvider ile paylaşır (rapor dışa aktarma). */
private fun dosyaPaylas(context: android.content.Context, dosyaAdi: String, icerik: String, mime: String, baslik: String) {
    val kapsam = (context.applicationContext as com.flugel.duduk.DudukApp).uygulamaKapsami
    kapsam.launch(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            val klasor = java.io.File(context.cacheDir, "paylasim").apply { mkdirs() }
            val dosya = java.io.File(klasor, dosyaAdi)
            dosya.writeText(icerik, Charsets.UTF_8)
            val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dosya)
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = mime
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                putExtra(android.content.Intent.EXTRA_TEXT, icerik)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val secici = android.content.Intent.createChooser(intent, baslik).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { context.startActivity(secici) }
        }
    }
}
