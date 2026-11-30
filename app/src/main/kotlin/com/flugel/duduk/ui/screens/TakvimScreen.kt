package com.flugel.duduk.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Salon
import com.flugel.duduk.data.model.TbfPuanSatiri
import com.flugel.duduk.domain.IcsUretici
import com.flugel.duduk.domain.TakvimAyIzgarasi
import com.flugel.duduk.domain.TakvimGunu
import com.flugel.duduk.domain.TakvimHafta
import com.flugel.duduk.domain.TakvimHesaplayici
import com.flugel.duduk.ui.components.DudukAyirici
import com.flugel.duduk.ui.components.DudukBirincilDugme
import com.flugel.duduk.ui.components.DudukBosDurum
import com.flugel.duduk.ui.components.DudukKart
import com.flugel.duduk.ui.components.DudukKaydirmaIzleyici
import com.flugel.duduk.ui.components.DudukRozet
import com.flugel.duduk.ui.components.DudukRozetTuru
import com.flugel.duduk.ui.components.DudukUstCubuk
import com.flugel.duduk.ui.components.IskeletGorunumu
import com.flugel.duduk.ui.components.ListeGirisHafizasiSaglayici
import com.flugel.duduk.ui.components.MacKarti
import com.flugel.duduk.ui.components.basmaOlcegi
import com.flugel.duduk.ui.components.dudukListeDolgusu
import com.flugel.duduk.ui.components.dudukTiklanabilir
import com.flugel.duduk.ui.components.ilkGirisAnimasyonu
import com.flugel.duduk.ui.components.rememberAnimasyonlarAcikMi
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHareket
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import com.flugel.duduk.ui.theme.DudukTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

enum class TakvimGorunumModu(val etiket: String) {
    AY("Ay"),
    HAFTA("Hafta"),
}

private const val AY_YARICAPI = 120
private const val AY_SAYFA_SAYISI = AY_YARICAPI * 2 + 1
private const val HAFTA_YARICAPI = 520
private const val HAFTA_SAYFA_SAYISI = HAFTA_YARICAPI * 2 + 1

@Stable
class TakvimEkraniState internal constructor(
    val bugun: LocalDate,
    baslangicModu: TakvimGorunumModu,
    baslangicTarih: LocalDate,
) {
    var gorunumModu by mutableStateOf(baslangicModu)
    var seciliTarih by mutableStateOf(baslangicTarih)

    val merkezAy: YearMonth = YearMonth.from(bugun)
    val merkezPazartesi: LocalDate = bugun.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun sayfaToAy(sayfa: Int): YearMonth =
        merkezAy.plusMonths((sayfa - AY_YARICAPI).toLong())

    fun ayToSayfa(ay: YearMonth): Int =
        (AY_YARICAPI + ChronoUnit.MONTHS.between(merkezAy, ay).toInt())
            .coerceIn(0, AY_SAYFA_SAYISI - 1)

    fun sayfaToHaftaBaslangic(sayfa: Int): LocalDate =
        merkezPazartesi.plusWeeks((sayfa - HAFTA_YARICAPI).toLong())

    fun tarihToHaftaSayfa(tarih: LocalDate): Int {
        val pazartesi = tarih.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (HAFTA_YARICAPI + ChronoUnit.WEEKS.between(merkezPazartesi, pazartesi).toInt())
            .coerceIn(0, HAFTA_SAYFA_SAYISI - 1)
    }
}

@Composable
fun rememberTakvimEkraniState(
    bugun: LocalDate,
    baslangicModu: TakvimGorunumModu = TakvimGorunumModu.AY,
    baslangicTarih: LocalDate = bugun,
): TakvimEkraniState {
    val saver = remember(bugun, baslangicModu) {
        listSaver<TakvimEkraniState, String>(
            save = { listOf(it.gorunumModu.name, it.seciliTarih.toString()) },
            restore = { liste ->
                val mod = runCatching { TakvimGorunumModu.valueOf(liste[0]) }.getOrDefault(baslangicModu)
                val tarih = TakvimHesaplayici.tarihAyristir(liste.getOrElse(1) { "" }) ?: bugun
                TakvimEkraniState(
                    bugun = bugun,
                    baslangicModu = mod,
                    baslangicTarih = tarih,
                )
            },
        )
    }
    return rememberSaveable(bugun, saver = saver) {
        TakvimEkraniState(
            bugun = bugun,
            baslangicModu = baslangicModu,
            baslangicTarih = baslangicTarih,
        )
    }
}

/**
 * Hakem atama takvimi ve `.ics` dışa aktarma ekranı:
 * - Üstte Ay / Hafta segment seçici (spring kayan gösterge)
 * - Yatay kaydırılabilir (`HorizontalPager`) Pazartesi başlangıçlı 6x7 ay ızgarası ve 7 günlük hafta şeridi
 * - Maç günü noktaları, bugün halkası ve seçili gün dolgusu
 * - Seçili günün maç listesi ve boş gün durumu
 * - Kullanıcının maçlarını RFC 5545 VCALENDAR biçiminde paylaşan "Takvime aktar (.ics)" eylem düğmesi.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TakvimScreen(
    maclar: Collection<ArsivMaci>,
    kullaniciAdi: String,
    onMacSec: (String) -> Unit,
    icsPaylas: (String) -> Unit,
    modifier: Modifier = Modifier,
    takimLogolari: Map<String, String> = emptyMap(),
    salonBul: (String) -> Salon? = { null },
    macSiralamasi: (ArsivMaci) -> Pair<TbfPuanSatiri?, TbfPuanSatiri?> = { null to null },
    yukleniyor: Boolean = false,
    bugun: LocalDate = LocalDate.now(TakvimHesaplayici.TR_SAAT_DILIMI),
    simdi: LocalDateTime = LocalDateTime.now(TakvimHesaplayici.TR_SAAT_DILIMI),
    icerikDolgusu: PaddingValues = dudukListeDolgusu(ekUst = DudukSpacing.md),
    ustCubukGoster: Boolean = false,
    geriDon: (() -> Unit)? = null,
    yenile: (() -> Unit)? = null,
) {
    val state = rememberTakvimEkraniState(bugun = bugun)
    val coroutineScope = rememberCoroutineScope()
    val animasyonAcik = rememberAnimasyonlarAcikMi()

    val kullaniciMaclari = remember(maclar, kullaniciAdi) {
        TakvimHesaplayici.kullaniciMaclari(maclar, kullaniciAdi)
    }

    val ayPagerState = rememberPagerState(
        initialPage = state.ayToSayfa(YearMonth.from(state.seciliTarih)),
        pageCount = { AY_SAYFA_SAYISI },
    )
    val haftaPagerState = rememberPagerState(
        initialPage = state.tarihToHaftaSayfa(state.seciliTarih),
        pageCount = { HAFTA_SAYFA_SAYISI },
    )

    var beklenenAyHedefi by remember { mutableStateOf<YearMonth?>(null) }
    var beklenenHaftaHedefi by remember { mutableStateOf<LocalDate?>(null) }

    fun tariheGit(hedefTarih: LocalDate) {
        state.seciliTarih = hedefTarih
        val hedefAy = YearMonth.from(hedefTarih)
        val hedefHafta = hedefTarih.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        if (state.gorunumModu == TakvimGorunumModu.AY) {
            val hedefSayfa = state.ayToSayfa(hedefAy)
            if (ayPagerState.currentPage != hedefSayfa) {
                beklenenAyHedefi = hedefAy
                coroutineScope.launch {
                    if (animasyonAcik) ayPagerState.animateScrollToPage(hedefSayfa)
                    else ayPagerState.scrollToPage(hedefSayfa)
                }
            }
        } else {
            val hedefSayfa = state.tarihToHaftaSayfa(hedefTarih)
            if (haftaPagerState.currentPage != hedefSayfa) {
                beklenenHaftaHedefi = hedefHafta
                coroutineScope.launch {
                    if (animasyonAcik) haftaPagerState.animateScrollToPage(hedefSayfa)
                    else haftaPagerState.scrollToPage(hedefSayfa)
                }
            }
        }
    }

    // Ay pager kaydırıldığında seçili tarihi yeni aya uyarla (programatik atlamayı ezmeden)
    LaunchedEffect(ayPagerState.currentPage, state.gorunumModu) {
        if (state.gorunumModu != TakvimGorunumModu.AY) return@LaunchedEffect
        val sayfaAy = state.sayfaToAy(ayPagerState.currentPage)
        val beklenen = beklenenAyHedefi
        if (beklenen != null) {
            if (sayfaAy == beklenen) beklenenAyHedefi = null
            return@LaunchedEffect
        }
        if (YearMonth.from(state.seciliTarih) != sayfaAy) {
            state.seciliTarih = if (sayfaAy == YearMonth.from(bugun)) bugun else sayfaAy.atDay(1)
        }
    }

    // Hafta pager kaydırıldığında seçili tarihi yeni haftanın aynı gününe taşı
    LaunchedEffect(haftaPagerState.currentPage, state.gorunumModu) {
        if (state.gorunumModu != TakvimGorunumModu.HAFTA) return@LaunchedEffect
        val sayfaPazartesi = state.sayfaToHaftaBaslangic(haftaPagerState.currentPage)
        val beklenen = beklenenHaftaHedefi
        if (beklenen != null) {
            if (sayfaPazartesi == beklenen) beklenenHaftaHedefi = null
            return@LaunchedEffect
        }
        val seciliPazartesi = state.seciliTarih.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        if (seciliPazartesi != sayfaPazartesi) {
            val gunIndeksi = state.seciliTarih.dayOfWeek.value - 1
            state.seciliTarih = sayfaPazartesi.plusDays(gunIndeksi.toLong())
        }
    }

    // Görünüm modu değiştiğinde diğer pager'ı seçili tarihe hizala
    LaunchedEffect(state.gorunumModu) {
        if (state.gorunumModu == TakvimGorunumModu.AY) {
            val hedefSayfa = state.ayToSayfa(YearMonth.from(state.seciliTarih))
            if (ayPagerState.currentPage != hedefSayfa) {
                beklenenAyHedefi = YearMonth.from(state.seciliTarih)
                ayPagerState.scrollToPage(hedefSayfa)
            }
        } else {
            val hedefSayfa = state.tarihToHaftaSayfa(state.seciliTarih)
            if (haftaPagerState.currentPage != hedefSayfa) {
                beklenenHaftaHedefi = state.seciliTarih.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                haftaPagerState.scrollToPage(hedefSayfa)
            }
        }
    }

    val gorunenAy by remember {
        derivedStateOf { state.sayfaToAy(ayPagerState.currentPage) }
    }
    val gorunenHaftaBaslangic by remember {
        derivedStateOf { state.sayfaToHaftaBaslangic(haftaPagerState.currentPage) }
    }

    val aktifAyIzgarasi = remember(gorunenAy, kullaniciMaclari, bugun) {
        TakvimHesaplayici.ayIzgarasi(gorunenAy, kullaniciMaclari, bugun)
    }
    val aktifHafta = remember(gorunenHaftaBaslangic, kullaniciMaclari, bugun) {
        TakvimHesaplayici.hafta(gorunenHaftaBaslangic, kullaniciMaclari, bugun)
    }

    val seciliGununMaclari = remember(state.seciliTarih, kullaniciMaclari) {
        TakvimHesaplayici.gunMaclari(state.seciliTarih, kullaniciMaclari)
    }
    val sonrakiMacTarihi = remember(state.seciliTarih, kullaniciMaclari, bugun) {
        val enYakinGelecek = kullaniciMaclari
            .mapNotNull { TakvimHesaplayici.tarihAyristir(it.date) }
            .firstOrNull { !it.isBefore(bugun) && it != state.seciliTarih }
        enYakinGelecek ?: kullaniciMaclari
            .mapNotNull { TakvimHesaplayici.tarihAyristir(it.date) }
            .lastOrNull { it != state.seciliTarih }
    }

    val listeDurumu = rememberLazyListState()
    DudukKaydirmaIzleyici(listeDurumu)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary),
    ) {
        if (ustCubukGoster) {
            DudukUstCubuk(
                baslik = "Takvim",
                geriTiklandi = geriDon,
                yukleniyor = yukleniyor,
            )
        }

        ListeGirisHafizasiSaglayici(anahtar = "takvim_ekrani") {
            LazyColumn(
                state = listeDurumu,
                modifier = Modifier.fillMaxSize(),
                contentPadding = if (ustCubukGoster) {
                    PaddingValues(
                        top = DudukSpacing.lg,
                        bottom = icerikDolgusu.calculateBottomPadding() + DudukSpacing.xl,
                        start = DudukSpacing.xl,
                        end = DudukSpacing.xl,
                    )
                } else {
                    icerikDolgusu
                },
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
            ) {
                if (yukleniyor && maclar.isEmpty()) {
                    item(key = "takvim_iskelet", contentType = "iskelet") {
                        TakvimIskeleti()
                    }
                } else {
                    // 1. Üstte Ay / Hafta segment seçici (yaylı kayan gösterge)
                    item(key = "takvim_segment", contentType = "segment") {
                        TakvimSegmentSecici(
                            seciliMod = state.gorunumModu,
                            modSecildi = { state.gorunumModu = it },
                            modifier = Modifier.ilkGirisAnimasyonu(anahtar = "takvim_segment", indeks = 0),
                        )
                    }

                    // 2. Takvim kartı: Ay/Hafta başlığı + gün adları + HorizontalPager
                    item(key = "takvim_karti", contentType = "takvim_karti") {
                        val baslik = if (state.gorunumModu == TakvimGorunumModu.AY) {
                            aktifAyIzgarasi.baslik
                        } else {
                            aktifHafta.baslik
                        }
                        val ozetSayi = if (state.gorunumModu == TakvimGorunumModu.AY) {
                            aktifAyIzgarasi.ayMacSayisi
                        } else {
                            aktifHafta.haftaMacSayisi
                        }
                        val ozetMetin = when {
                            state.gorunumModu == TakvimGorunumModu.AY && ozetSayi > 0 ->
                                "$ozetSayi maç · ${aktifAyIzgarasi.ayGorevGunSayisi} gün"
                            state.gorunumModu == TakvimGorunumModu.HAFTA && ozetSayi > 0 ->
                                "$ozetSayi maç bu hafta"
                            state.gorunumModu == TakvimGorunumModu.AY -> "Bu ay maç yok"
                            else -> "Bu hafta maç yok"
                        }
                        val bugundeMiyiz = if (state.gorunumModu == TakvimGorunumModu.AY) {
                            state.seciliTarih == bugun && gorunenAy == YearMonth.from(bugun)
                        } else {
                            state.seciliTarih == bugun && gorunenHaftaBaslangic == state.merkezPazartesi
                        }

                        DudukKart(
                            modifier = Modifier
                                .fillMaxWidth()
                                .ilkGirisAnimasyonu(anahtar = "takvim_karti", indeks = 1),
                            kademe = 1,
                            icDolgu = PaddingValues(DudukSpacing.lg),
                        ) {
                            TakvimBaslikSatiri(
                                baslik = baslik,
                                ozetMetin = ozetMetin,
                                bugundeMiyiz = bugundeMiyiz,
                                buguneGit = { tariheGit(bugun) },
                                oncekiTiklandi = {
                                    coroutineScope.launch {
                                        if (state.gorunumModu == TakvimGorunumModu.AY) {
                                            val hedef = (ayPagerState.currentPage - 1).coerceAtLeast(0)
                                            if (animasyonAcik) ayPagerState.animateScrollToPage(hedef)
                                            else ayPagerState.scrollToPage(hedef)
                                        } else {
                                            val hedef = (haftaPagerState.currentPage - 1).coerceAtLeast(0)
                                            if (animasyonAcik) haftaPagerState.animateScrollToPage(hedef)
                                            else haftaPagerState.scrollToPage(hedef)
                                        }
                                    }
                                },
                                sonrakiTiklandi = {
                                    coroutineScope.launch {
                                        if (state.gorunumModu == TakvimGorunumModu.AY) {
                                            val hedef = (ayPagerState.currentPage + 1).coerceAtMost(AY_SAYFA_SAYISI - 1)
                                            if (animasyonAcik) ayPagerState.animateScrollToPage(hedef)
                                            else ayPagerState.scrollToPage(hedef)
                                        } else {
                                            val hedef = (haftaPagerState.currentPage + 1).coerceAtMost(HAFTA_SAYFA_SAYISI - 1)
                                            if (animasyonAcik) haftaPagerState.animateScrollToPage(hedef)
                                            else haftaPagerState.scrollToPage(hedef)
                                        }
                                    }
                                },
                            )

                            Spacer(Modifier.height(DudukSpacing.base))
                            HaftaninGunleriBasligi()
                            Spacer(Modifier.height(DudukSpacing.xs))

                            AnimatedContent(
                                targetState = state.gorunumModu,
                                transitionSpec = {
                                    if (animasyonAcik) {
                                        fadeIn(tween(DudukHareket.SURE_HIZLI_MS)) togetherWith
                                            fadeOut(tween(DudukHareket.SURE_HIZLI_MS))
                                    } else {
                                        fadeIn(snap()) togetherWith fadeOut(snap())
                                    }
                                },
                                label = "takvimGorunumModuGecisi",
                            ) { mod ->
                                when (mod) {
                                    TakvimGorunumModu.AY -> {
                                        HorizontalPager(
                                            state = ayPagerState,
                                            beyondViewportPageCount = 1,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) { sayfa ->
                                            val sayfaAy = state.sayfaToAy(sayfa)
                                            val izgara = remember(sayfaAy, kullaniciMaclari, bugun) {
                                                TakvimHesaplayici.ayIzgarasi(sayfaAy, kullaniciMaclari, bugun)
                                            }
                                            AyIzgarasiIcerigi(
                                                izgara = izgara,
                                                seciliTarih = state.seciliTarih,
                                                gunSecildi = { gun -> tariheGit(gun.tarih) },
                                            )
                                        }
                                    }
                                    TakvimGorunumModu.HAFTA -> {
                                        HorizontalPager(
                                            state = haftaPagerState,
                                            beyondViewportPageCount = 1,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) { sayfa ->
                                            val baslangic = state.sayfaToHaftaBaslangic(sayfa)
                                            val hafta = remember(baslangic, kullaniciMaclari, bugun) {
                                                TakvimHesaplayici.hafta(baslangic, kullaniciMaclari, bugun)
                                            }
                                            HaftaSeridiIcerigi(
                                                hafta = hafta,
                                                seciliTarih = state.seciliTarih,
                                                gunSecildi = { gun -> tariheGit(gun.tarih) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. "Takvime aktar (.ics)" eylem kartı
                    item(key = "takvim_ics_eylem", contentType = "ics_eylem") {
                        TakvimIcsAktarKarti(
                            toplamMacSayisi = kullaniciMaclari.size,
                            ayMacSayisi = aktifAyIzgarasi.ayMacSayisi,
                            etkin = kullaniciMaclari.isNotEmpty(),
                            aktarTiklandi = {
                                coroutineScope.launch {
                                    val icsMetni = withContext(Dispatchers.Default) {
                                        IcsUretici.uret(kullaniciMaclari, kullaniciAdi)
                                    }
                                    icsPaylas(icsMetni)
                                }
                            },
                            modifier = Modifier.ilkGirisAnimasyonu(anahtar = "takvim_ics_eylem", indeks = 2),
                        )
                    }

                    // 4. Seçili gün başlığı
                    item(key = "takvim_secili_gun_baslik", contentType = "gun_baslik") {
                        SeciliGunBaslikSatiri(
                            seciliTarih = state.seciliTarih,
                            bugunMu = state.seciliTarih == bugun,
                            macSayisi = seciliGununMaclari.size,
                        )
                    }

                    // 5. Seçili günün maçları ya da boş gün durumu
                    if (seciliGununMaclari.isEmpty()) {
                        item(key = "takvim_bos_gun_${state.seciliTarih}", contentType = "bos_gun") {
                            DudukKart(
                                modifier = Modifier.fillMaxWidth(),
                                kademe = 1,
                                icDolgu = PaddingValues(DudukSpacing.xs),
                            ) {
                                DudukBosDurum(
                                    baslik = "Bu günde maçınız yok",
                                    aciklama = if (kullaniciAdi.isBlank()) {
                                        "Ayarlardan hakem adınızı girdiğinizde görevli olduğunuz maçlar takvimde görünür."
                                    } else {
                                        "${TakvimHesaplayici.tarihBasligi(state.seciliTarih)} tarihinde atanmış göreviniz bulunmuyor."
                                    },
                                    ikon = Icons.Outlined.EventBusy,
                                    eylemEtiketi = when {
                                        sonrakiMacTarihi != null ->
                                            "Maça git (${TakvimHesaplayici.tarihKisa(sonrakiMacTarihi)})"
                                        yenile != null -> "Yenile"
                                        else -> null
                                    },
                                    eylem = when {
                                        sonrakiMacTarihi != null -> ({ tariheGit(sonrakiMacTarihi) })
                                        else -> yenile
                                    },
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = seciliGununMaclari,
                            key = { _, mac -> mac.anahtar },
                            contentType = { _, _ -> "takvim_mac" },
                        ) { indeks, mac ->
                            val (evSira, depSira) = remember(mac.anahtar, macSiralamasi) {
                                macSiralamasi(mac)
                            }
                            MacKarti(
                                mac = mac,
                                kullaniciAdi = kullaniciAdi,
                                evSirasi = evSira,
                                depSirasi = depSira,
                                evLogo = takimLogolari[mac.teamA],
                                depLogo = takimLogolari[mac.teamB],
                                salon = salonBul(mac.hall),
                                simdi = simdi,
                                tiklandiginda = { onMacSec(mac.anahtar) },
                                modifier = Modifier
                                    .animateItem()
                                    .ilkGirisAnimasyonu(
                                        anahtar = "takvim_mac_${state.seciliTarih}_${mac.anahtar}",
                                        indeks = indeks + 3,
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Üstte Ay / Hafta segment seçici — [DudukHareket.yaySekmeDp] spring ile kayan gösterge.
 */
@Composable
private fun TakvimSegmentSecici(
    seciliMod: TakvimGorunumModu,
    modSecildi: (TakvimGorunumModu) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val modlar = TakvimGorunumModu.entries
    val seciliIndeks = modlar.indexOf(seciliMod).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(DudukDimens.tabRowHeight)
            .clip(DudukShape.Small)
            .background(DudukHltvColors.SurfaceLevel1)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small)
            .padding(DudukSpacing.xs),
    ) {
        val segmentGenisligi = maxWidth / modlar.size
        val gostergeOfsetState = animateDpAsState(
            targetValue = segmentGenisligi * seciliIndeks,
            animationSpec = if (animasyonAcik) DudukHareket.yaySekmeDp() else snap(),
            label = "takvimSegmentOfset",
        )

        // Kayan spring seçili arka plan göstergesi
        Box(
            modifier = Modifier
                .offset { IntOffset(gostergeOfsetState.value.roundToPx(), 0) }
                .width(segmentGenisligi)
                .fillMaxHeight()
                .clip(DudukShape.ExtraSmall)
                .background(DudukHltvColors.BrandBlue),
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            modlar.forEach { mod ->
                val secili = mod == seciliMod
                val metinRengi by animateColorAsState(
                    targetValue = if (secili) DudukHltvColors.TextPureWhite else DudukHltvColors.TextSecondary,
                    animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                    label = "takvimSegmentMetinRengi",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(DudukShape.ExtraSmall)
                        .dudukTiklanabilir { modSecildi(mod) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = mod.etiket,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (secili) FontWeight.SemiBold else FontWeight.Normal,
                        color = metinRengi,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun TakvimBaslikSatiri(
    baslik: String,
    ozetMetin: String,
    bugundeMiyiz: Boolean,
    buguneGit: () -> Unit,
    oncekiTiklandi: () -> Unit,
    sonrakiTiklandi: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = baslik,
                style = MaterialTheme.typography.titleLarge,
                color = DudukHltvColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(DudukSpacing.xxs))
            Text(
                text = ozetMetin,
                style = MaterialTheme.typography.bodySmall,
                color = DudukHltvColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (!bugundeMiyiz) {
            Box(
                modifier = Modifier
                    .heightIn(min = DudukDimens.badgeHeight + DudukSpacing.md)
                    .clip(DudukShape.Chip)
                    .background(DudukHltvColors.LinkCyanBg)
                    .border(DudukDimens.cardBorderWidth, DudukHltvColors.LinkCyan, DudukShape.Chip)
                    .dudukTiklanabilir(tiklandi = buguneGit)
                    .padding(horizontal = DudukSpacing.base, vertical = DudukSpacing.xs),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Bugün",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = DudukHltvColors.LinkCyan,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(DudukSpacing.xs))
        }

        IconButton(
            onClick = oncekiTiklandi,
            modifier = Modifier
                .size(DudukDimens.topBarTouchTarget)
                .basmaOlcegi(),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = "Önceki",
                tint = DudukHltvColors.TextPrimary,
                modifier = Modifier.size(DudukDimens.navIconSize),
            )
        }
        IconButton(
            onClick = sonrakiTiklandi,
            modifier = Modifier
                .size(DudukDimens.topBarTouchTarget)
                .basmaOlcegi(),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = "Sonraki",
                tint = DudukHltvColors.TextPrimary,
                modifier = Modifier.size(DudukDimens.navIconSize),
            )
        }
    }
}

@Composable
private fun HaftaninGunleriBasligi() {
    Row(modifier = Modifier.fillMaxWidth()) {
        TakvimHesaplayici.GUN_KISA_ADLARI.forEach { gunAdi ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = DudukSpacing.xs),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = gunAdi,
                    style = MaterialTheme.typography.labelMedium,
                    color = DudukHltvColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AyIzgarasiIcerigi(
    izgara: TakvimAyIzgarasi,
    seciliTarih: LocalDate,
    gunSecildi: (TakvimGunu) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
    ) {
        izgara.satirlar.forEach { haftaSatiri ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
            ) {
                haftaSatiri.forEach { gun ->
                    TakvimGunHucresi(
                        gun = gun,
                        secili = gun.tarih == seciliTarih,
                        tiklandi = { gunSecildi(gun) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HaftaSeridiIcerigi(
    hafta: TakvimHafta,
    seciliTarih: LocalDate,
    gunSecildi: (TakvimGunu) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
    ) {
        hafta.gunler.forEach { gun ->
            TakvimGunHucresi(
                gun = gun,
                secili = gun.tarih == seciliTarih,
                tiklandi = { gunSecildi(gun) },
                modifier = Modifier.weight(1f),
                ayBilgisiGoster = true,
            )
        }
    }
}

@Composable
private fun TakvimGunHucresi(
    gun: TakvimGunu,
    secili: Boolean,
    tiklandi: () -> Unit,
    modifier: Modifier = Modifier,
    ayBilgisiGoster: Boolean = false,
) {
    val dolguRengi = when {
        secili -> DudukHltvColors.BrandBlue
        gun.bugunMu -> DudukHltvColors.SelectedRowBg
        else -> Color.Transparent
    }
    val kenarRengi = when {
        gun.bugunMu -> DudukHltvColors.LinkCyan
        secili -> DudukHltvColors.BrandBlue
        else -> Color.Transparent
    }
    val kenarKalinligi = if (gun.bugunMu || secili) {
        DudukDimens.selectedBorderWidth
    } else {
        DudukDimens.cardBorderWidth
    }
    val metinRengi = when {
        secili -> DudukHltvColors.TextPureWhite
        gun.bugunMu -> DudukHltvColors.LinkCyan
        gun.ayIciMi -> DudukHltvColors.TextPrimary
        else -> DudukHltvColors.MetaSlate
    }
    val noktaRengi = when {
        secili -> DudukHltvColors.TextPureWhite
        gun.ayIciMi -> DudukHltvColors.StarGold
        else -> DudukHltvColors.MetaSlate
    }
    val erisilebilirlik = buildString {
        append(TakvimHesaplayici.tarihBasligi(gun.tarih))
        if (gun.bugunMu) append(", bugün")
        if (gun.macSayisi > 0) append(", ${gun.macSayisi} maç") else append(", maç yok")
    }

    Column(
        modifier = modifier
            .height(DudukDimens.listRowCompactHeight)
            .clip(DudukShape.Small)
            .background(dolguRengi)
            .then(
                if (kenarRengi != Color.Transparent) {
                    Modifier.border(kenarKalinligi, kenarRengi, DudukShape.Small)
                } else {
                    Modifier
                },
            )
            .dudukTiklanabilir(tiklandi = tiklandi)
            .semantics { contentDescription = erisilebilirlik }
            .padding(vertical = DudukSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = gun.tarih.dayOfMonth.toString(),
            style = DudukHltvType.Numeric13,
            fontWeight = when {
                secili || gun.bugunMu -> FontWeight.Bold
                gun.ayIciMi -> FontWeight.SemiBold
                else -> FontWeight.Normal
            },
            color = metinRengi,
            maxLines = 1,
        )

        Spacer(Modifier.height(DudukSpacing.xxs))

        if (gun.macSayisi > 0) {
            val noktaAdedi = gun.macSayisi.coerceAtMost(3)
            Row(
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xxs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(noktaAdedi) {
                    Box(
                        modifier = Modifier
                            .size(DudukDimens.bottomNavDot)
                            .clip(CircleShape)
                            .background(noktaRengi),
                    )
                }
            }
        } else if (ayBilgisiGoster) {
            Text(
                text = TakvimHesaplayici.ayKisaAdi(gun.tarih.month),
                style = DudukHltvType.BadgeMicro,
                color = if (secili) DudukHltvColors.TextPureWhite else DudukHltvColors.TextSecondary,
                maxLines = 1,
            )
        } else {
            Spacer(Modifier.height(DudukDimens.bottomNavDot))
        }
    }
}

@Composable
private fun TakvimIcsAktarKarti(
    toplamMacSayisi: Int,
    ayMacSayisi: Int,
    etkin: Boolean,
    aktarTiklandi: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DudukKart(
        modifier = modifier.fillMaxWidth(),
        kademe = 1,
        icDolgu = PaddingValues(DudukSpacing.lg),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(DudukDimens.teamLogoRow)
                    .clip(DudukShape.Small)
                    .background(DudukHltvColors.SurfaceLevel2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = DudukHltvColors.LinkCyan,
                    modifier = Modifier.size(DudukDimens.navIconSize),
                )
            }
            Spacer(Modifier.width(DudukSpacing.base))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Takvim Dışa Aktarma",
                    style = MaterialTheme.typography.titleMedium,
                    color = DudukHltvColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (toplamMacSayisi > 0) {
                        "$toplamMacSayisi atanmış maç ($ayMacSayisi bu ay)"
                    } else {
                        "Aktarılacak atanmış maç bulunmuyor"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(DudukSpacing.base))
        DudukAyirici()
        Spacer(Modifier.height(DudukSpacing.base))

        DudukBirincilDugme(
            metin = "Takvime aktar (.ics)",
            tiklandi = aktarTiklandi,
            etkin = etkin,
            ikon = Icons.Outlined.EventAvailable,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SeciliGunBaslikSatiri(
    seciliTarih: LocalDate,
    bugunMu: Boolean,
    macSayisi: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = DudukSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = TakvimHesaplayici.tarihBasligi(seciliTarih),
                style = MaterialTheme.typography.titleMedium,
                color = DudukHltvColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (bugunMu) {
                Text(
                    text = "Bugünün görevleri",
                    style = MaterialTheme.typography.bodySmall,
                    color = DudukHltvColors.LinkCyan,
                )
            }
        }
        Spacer(Modifier.width(DudukSpacing.sm))
        DudukRozet(
            metin = if (macSayisi > 0) "$macSayisi maç" else "Boş",
            tur = if (macSayisi > 0) DudukRozetTuru.VURGU else DudukRozetTuru.NOTR,
        )
    }
}

@Composable
private fun TakvimIskeleti() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(DudukDimens.tabRowHeight)
                .clip(DudukShape.Small)
                .background(DudukHltvColors.SkeletonBase),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(DudukDimens.listRowCompactHeight * 6 + DudukDimens.topBarHeight)
                .clip(DudukShape.Small)
                .background(DudukHltvColors.SkeletonBase),
        )
        IskeletGorunumu(satirSayisi = 3)
    }
}

@Preview(showBackground = true)
@Composable
private fun TakvimScreenOnizleme() {
    val bugun = LocalDate.of(2026, 11, 24)
    val ornekMaclar = listOf(
        ArsivMaci(
            anahtar = "ANK-1|2026-11-24|19:30",
            matchNumber = "ANK-1",
            matchType = "BÖLGE",
            date = "2026-11-24",
            time = "19:30",
            hall = "MEB SPOR SALONU",
            league = "U 16 ERKEK A",
            grup = "A",
            teamA = "ÇANKAYA ÜNİVERSİTESİ SK",
            teamB = "ANKARA DSİ SK",
            hakemler = listOf("AHMET GÖKALP GÖKSU", "HAKEM 001"),
        ),
        ArsivMaci(
            anahtar = "ANK-2|2026-11-28|14:00",
            matchNumber = "ANK-2",
            matchType = "BÖLGE",
            date = "2026-11-28",
            time = "14:00",
            hall = "ANKARA SPOR SALONU KÜÇÜK",
            league = "BÜYÜK ERKEK A",
            teamA = "TÜRK TELEKOM",
            teamB = "TED ANKARA",
            hakemler = listOf("HAKEM 015", "AHMET GÖKALP GÖKSU"),
        ),
    )
    DudukTheme {
        TakvimScreen(
            maclar = ornekMaclar,
            kullaniciAdi = "AHMET GÖKALP GÖKSU",
            onMacSec = {},
            icsPaylas = {},
            bugun = bugun,
            simdi = bugun.atTime(12, 0),
        )
    }
}
