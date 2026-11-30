package com.flugel.duduk.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHareket
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/*
 * HLTV 3.0.67 düzenine karşılık gelen ortak Düdük bileşenleri (a10, a14, a17-cam-animasyon).
 * Ölçü/renk kaynağı: tasarim/tasarim-degerleri.md; API sözleşmesi: tasarim/uygulama-plani.md §5.
 * a17: iPhone tarzı buzlu cam (blur/frosted glass) yüzeyler, kayan sekme göstergeleri ve basma ölçeği eklendi.
 */

/**
 * HomeScreen'in sabit üst çubuğu ve yüzen alt çubuğu içeriğin ÜSTÜNE çizilir.
 * Ekranlar liste `contentPadding` değerini bu yerelden almalıdır:
 * `val bosluk = LocalDudukIcerikBoslugu.current` → `contentPadding = bosluk + yatay 16.dp`.
 * Değer: üst = durum çubuğu + 48dp çubuk + 1dp ayırıcı; alt = gezinme çubuğu + (alt çubuk görünürse 72dp).
 */
val LocalDudukIcerikBoslugu = compositionLocalOf { PaddingValues(0.dp) }

/**
 * Liste ekranlarının varsayılan `contentPadding`'i: [LocalDudukIcerikBoslugu] üst/alt + [yatay] kenar (a14).
 * Eski sabit `top = 148.dp, bottom = 124.dp` değerlerinin yerine geçer (uygulama-plani.md §3.5).
 */
@Composable
fun dudukListeDolgusu(
    yatay: androidx.compose.ui.unit.Dp = DudukSpacing.xl,
    ekUst: androidx.compose.ui.unit.Dp = 0.dp,
): PaddingValues {
    val bosluk = LocalDudukIcerikBoslugu.current
    return PaddingValues(
        top = bosluk.calculateTopPadding() + ekUst,
        bottom = bosluk.calculateBottomPadding(),
        start = yatay,
        end = yatay,
    )
}

// ---------------------------------------------------------------------------------------------
// Üst çubuk (yd6.z: 48dp + 1dp ayırıcı; kaydırınca iPhone tarzı buzlu cam yüzey)
// ---------------------------------------------------------------------------------------------

/**
 * HLTV üst çubuğu: başlık ortada, solda isteğe bağlı geri oku, sağda eylem ikonları.
 * [LocalDudukUstCubukKaydirildi] true olduğunda (içerik kaydırıldığında) iOS tarzı yarı saydam
 * cam (Haze 2.1.0 `hazeBlur` ile gerçek arka plan bulanıklığı + üst parlama + %10 beyaz ayırıcı;
 * Android ≤11 veya `hazeState == null` iken yarı saydam renk) görünümüne yumuşak geçiş yapar.
 * Animasyon durumları (`zeminRengiState`, `ayiriciRengiState`, `camYogunluguState`) bileşimde değil,
 * yalnız `drawBehind` / `graphicsLayer` içinde okunur (a20: KRİTİK-1, ORTA-2).
 */
@Composable
fun DudukUstCubuk(
    baslik: String,
    modifier: Modifier = Modifier,
    geriTiklandi: (() -> Unit)? = null,
    yukleniyor: Boolean = false,
    eylemler: @Composable RowScope.() -> Unit = {},
) {
    val kaydirildi = LocalDudukUstCubukKaydirildi.current
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val android12 = android12CamDestegiVarMi()
    val hazeState = LocalDudukHazeState.current

    val hedefZemin = when {
        android12 && hazeState != null && kaydirildi -> DudukHltvColors.GlassTopBarAndroid12
        android12 && hazeState != null -> DudukHltvColors.BgPrimary.copy(alpha = 0.88f)
        kaydirildi -> DudukHltvColors.GlassTopBarLegacy
        else -> DudukHltvColors.BgPrimary
    }
    val camYogunluguState = animateFloatAsState(
        targetValue = if (kaydirildi) 1f else 0f,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_ORTA_MS, easing = DudukHareket.EgriIos) else snap(),
        label = "ustCubukCamYogunlugu",
    )
    val zeminRengiState = animateColorAsState(
        targetValue = hedefZemin,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_ORTA_MS) else snap(),
        label = "ustCubukZeminRengi",
    )
    val ayiriciRengiState = animateColorAsState(
        targetValue = if (kaydirildi) DudukHltvColors.GlassBorderLight else DudukHltvColors.BgHeaderDivider,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_ORTA_MS) else snap(),
        label = "ustCubukAyiriciRengi",
    )

    Box(modifier = modifier.fillMaxWidth()) {
        if (hazeState != null) {
            val yedekZemin = if (kaydirildi) DudukHltvColors.GlassTopBarLegacy else DudukHltvColors.BgPrimary
            val ustCubukCamStili = remember(hedefZemin, yedekZemin) {
                HazeBlurStyle {
                    blurRadius(DudukDimens.glassTopBarBlurRadius)
                    backgroundColor(DudukHltvColors.BgPrimary)
                    colorEffects(listOf(HazeColorEffect.tint(hedefZemin)))
                    fallbackColorEffect(HazeColorEffect.tint(yedekZemin))
                    noiseFactor(0f)
                }
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .hazeBlur(
                        HazeInput.Sources(hazeState),
                        ustCubukCamStili,
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind { drawRect(color = zeminRengiState.value) },
            )
        }
        if (android12) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = 0.35f + 0.65f * camYogunluguState.value }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                DudukHltvColors.GlassHighlightTop,
                                DudukHltvColors.GlassHighlightMid,
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DudukDimens.topBarHeight),
            ) {
                if (geriTiklandi != null) {
                    IconButton(
                        onClick = geriTiklandi,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(DudukDimens.topBarTouchTarget)
                            .basmaOlcegi(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Geri",
                            tint = DudukHltvColors.TextPrimary,
                            modifier = Modifier.size(DudukDimens.topBarBackIcon),
                        )
                    }
                }
                Text(
                    text = baslik,
                    style = DudukHltvType.TopBarTitle,
                    color = DudukHltvColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 96.dp),
                )
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    content = eylemler,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DudukDimens.dividerThickness)
                    .drawBehind { drawRect(color = ayiriciRengiState.value) },
            ) {
                if (yukleniyor) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                        color = DudukHltvColors.AccentBlue,
                        trackColor = Color.Transparent,
                    )
                }
            }
        }
    }
}

/** Üst çubuk sağ eylem düğmesi (48dp dokunma alanı, 24dp ikon, basma ölçeği geri bildirimli). */
@Composable
fun DudukUstCubukEylemi(
    ikon: ImageVector,
    aciklama: String,
    tiklandi: () -> Unit,
    modifier: Modifier = Modifier,
    renk: Color = DudukHltvColors.TextPrimary,
) {
    IconButton(
        onClick = tiklandi,
        modifier = modifier
            .size(DudukDimens.topBarTouchTarget)
            .basmaOlcegi(),
    ) {
        Icon(
            imageVector = ikon,
            contentDescription = aciklama,
            tint = renk,
            modifier = Modifier.size(DudukDimens.topBarActionIcon),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Alt gezinme çubuğu (i61: 56dp yüzen cam kapsül + sağda 56x56dp cam Menü düğmesi)
// ---------------------------------------------------------------------------------------------

@Immutable
data class DudukAltCubukOgesi(
    val anahtar: String,
    val etiket: String,
    val seciliIkon: ImageVector,
    val secilmemisIkon: ImageVector,
    val noktaGoster: Boolean = false,
)

/**
 * HLTV yüzen alt çubuğu:
 * - Soldaki hap (kapsül) çubuk ve sağdaki yuvarlak Menü düğmesi [DudukCamYuzey] ile buzlu cam olarak çizilir.
 * - Seçili sekme göstergesi [animateDpAsState] ile sekmeler arasında akıcı biçimde kayar,
 *   ikon ve etiket rengi [animateColorAsState] ile yumuşak geçiş yapar.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DudukAltCubuk(
    ogeler: List<DudukAltCubukOgesi>,
    seciliAnahtar: String?,
    ogeSecildi: (DudukAltCubukOgesi) -> Unit,
    menuTiklandi: () -> Unit,
    modifier: Modifier = Modifier,
    menuSecili: Boolean = false,
    menuUzunBasildi: (() -> Unit)? = null,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val seciliIndeks = ogeler.indexOfFirst { it.anahtar == seciliAnahtar }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = DudukDimens.bottomBarOuterMargin,
                end = DudukDimens.bottomBarOuterMargin,
                bottom = DudukDimens.bottomBarOuterMargin,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Sol: Yüzen hap (pill) cam çubuk
        DudukCamYuzey(
            modifier = Modifier
                .weight(1f)
                .height(DudukDimens.bottomBarHeight),
            sekil = DudukShape.Pill,
            golgeYuksekligi = 10.dp,
            bulanikYaricap = DudukDimens.glassBlurRadius,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val ogeSayisi = ogeler.size.coerceAtLeast(1)
                val ogeGenisligi = maxWidth / ogeSayisi
                val hedefOfsetState = animateDpAsState(
                    targetValue = if (seciliIndeks >= 0) ogeGenisligi * seciliIndeks else 0.dp,
                    animationSpec = if (animasyonAcik) DudukHareket.yaySekmeDp() else snap(),
                    label = "altCubukSeciliOfset",
                )
                val gostergeAlfaState = animateFloatAsState(
                    targetValue = if (seciliIndeks >= 0) 1f else 0f,
                    animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                    label = "altCubukGostergeAlfa",
                )

                // Kayan seçili sekme cam vurgusu (durum okuması layout/draw aşamalarında: a20 ORTA-2)
                if (ogeler.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(hedefOfsetState.value.roundToPx(), 0) }
                            .width(ogeGenisligi)
                            .fillMaxHeight()
                            .padding(horizontal = 5.dp, vertical = 5.dp)
                            .graphicsLayer { alpha = gostergeAlfaState.value }
                            .clip(DudukShape.Pill)
                            .background(DudukHltvColors.GlassPillIndicator)
                            .border(
                                width = 1.dp,
                                color = DudukHltvColors.GlassPillIndicatorBorder,
                                shape = DudukShape.Pill,
                            ),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ogeler.forEach { oge ->
                        val secili = oge.anahtar == seciliAnahtar
                        val vurguAlfaState = animateFloatAsState(
                            targetValue = if (secili) 1f else 0.55f,
                            animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                            label = "altCubukOgeAlfa",
                        )
                        val ikonOlcekState = animateFloatAsState(
                            targetValue = if (secili) 1.06f else 1.0f,
                            animationSpec = if (animasyonAcik) DudukHareket.yaySekmeFloat() else snap(),
                            label = "altCubukIkonOlcek",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .dudukTiklanabilir { ogeSecildi(oge) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    val s = ikonOlcekState.value
                                    scaleX = s
                                    scaleY = s
                                },
                            ) {
                                Icon(
                                    imageVector = if (secili) oge.seciliIkon else oge.secilmemisIkon,
                                    contentDescription = null,
                                    tint = DudukHltvColors.TextPureWhite,
                                    modifier = Modifier
                                        .size(DudukDimens.navIconSize)
                                        .graphicsLayer { alpha = vurguAlfaState.value },
                                )
                                if (oge.noktaGoster) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(DudukDimens.bottomNavDot)
                                            .canliRozetNabiz()
                                            .clip(CircleShape)
                                            .background(DudukHltvColors.LiveBadgeBg),
                                    )
                                }
                            }
                            Text(
                                text = oge.etiket,
                                style = DudukHltvType.BottomNavLabel,
                                fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal,
                                color = DudukHltvColors.TextPureWhite,
                                maxLines = 1,
                                modifier = Modifier.graphicsLayer { alpha = vurguAlfaState.value },
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.width(DudukDimens.bottomBarFabGap + DudukSpacing.xs))

        // Sağ: Yüzen yuvarlak cam Menü düğmesi
        val menuAlfaState = animateFloatAsState(
            targetValue = if (menuSecili) 1f else 0.55f,
            animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
            label = "menuIkonAlfa",
        )
        DudukCamYuzey(
            modifier = Modifier
                .size(DudukDimens.bottomBarFabSize)
                .dudukTiklanabilir(
                    uzunBasildi = menuUzunBasildi,
                    tiklandi = menuTiklandi,
                ),
            sekil = CircleShape,
            secili = menuSecili,
            golgeYuksekligi = 10.dp,
            bulanikYaricap = DudukDimens.glassBlurRadius,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Menu,
                    contentDescription = "Menü",
                    tint = DudukHltvColors.TextPureWhite,
                    modifier = Modifier
                        .size(DudukDimens.navIconSize)
                        .graphicsLayer { alpha = menuAlfaState.value },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Sekme şeridi (Match: Live | Stats | Info; Ranking: HLTV | VRS — kayan alt çizgili seçili sekme)
// ---------------------------------------------------------------------------------------------

@Composable
fun DudukSekmeSeridi(
    sekmeler: List<String>,
    seciliIndeks: Int,
    sekmeSecildi: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val guvenliIndeks = seciliIndeks.coerceIn(0, (sekmeler.size - 1).coerceAtLeast(0))

    Column(modifier = modifier.fillMaxWidth().background(DudukHltvColors.BgPrimary)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(DudukDimens.tabRowHeight)) {
            val sekmeSayisi = sekmeler.size.coerceAtLeast(1)
            val sekmeGenisligi = maxWidth / sekmeSayisi
            val gostergeOfsetState = animateDpAsState(
                targetValue = sekmeGenisligi * guvenliIndeks,
                animationSpec = if (animasyonAcik) DudukHareket.yaySekmeDp() else snap(),
                label = "sekmeSeridiOfset",
            )

            Row(modifier = Modifier.fillMaxSize()) {
                sekmeler.forEachIndexed { i, etiket ->
                    val secili = i == guvenliIndeks
                    val metinAlfaState = animateFloatAsState(
                        targetValue = if (secili) 1f else 0.55f,
                        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                        label = "sekmeMetinAlfa",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .dudukTiklanabilir { sekmeSecildi(i) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = etiket,
                            style = DudukHltvType.BodyMediumBold13,
                            fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal,
                            color = DudukHltvColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer { alpha = metinAlfaState.value },
                        )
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
        HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)
    }
}

// ---------------------------------------------------------------------------------------------
// Bölüm başlığı, kart, liste satırı, ayırıcı
// ---------------------------------------------------------------------------------------------

/** Bölüm başlığı: solda 16sp SemiBold başlık, sağda isteğe bağlı camgöbeği bağlantı ("Tümü") ya da çip. */
@Composable
fun DudukBolumBasligi(
    baslik: String,
    modifier: Modifier = Modifier,
    sagMetin: String? = null,
    sagTiklandi: (() -> Unit)? = null,
    sagIcerik: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = baslik,
            style = DudukHltvType.SectionTitle16,
            color = DudukHltvColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (sagIcerik != null) {
            sagIcerik()
        } else if (sagMetin != null) {
            Text(
                text = sagMetin,
                style = DudukHltvType.BodyMediumBold13,
                color = if (sagTiklandi != null) DudukHltvColors.LinkCyan else DudukHltvColors.TextSecondary,
                modifier = if (sagTiklandi != null) {
                    Modifier
                        .clip(DudukShape.ExtraSmall)
                        .dudukTiklanabilir(tiklandi = sagTiklandi)
                        .padding(DudukSpacing.xs)
                } else {
                    Modifier
                },
            )
        }
    }
}

/** Büyük harfli küçük bölüm etiketi (11sp Bold, 2sp aralık). */
@Composable
fun DudukUstYazi(metin: String, modifier: Modifier = Modifier) {
    Text(
        text = metin.uppercase(),
        style = DudukHltvType.SectionOverline,
        color = DudukHltvColors.TextSecondary,
        modifier = modifier.padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.md),
    )
}

/**
 * HLTV kademeli kutu: [kademe] 1/2/3 → SurfaceLevel1/2/3 zemin + 1dp kenarlık, 8dp köşe, gölge yok.
 * [secili] true → 1.5dp BrandBlue kenarlık. Tıklanabilir olduğunda 0.97 yay ölçeği uygular.
 */
@Composable
fun DudukKart(
    modifier: Modifier = Modifier,
    kademe: Int = 1,
    secili: Boolean = false,
    tiklandi: (() -> Unit)? = null,
    icDolgu: PaddingValues = PaddingValues(DudukSpacing.lg),
    icerik: @Composable ColumnScope.() -> Unit,
) {
    val (zemin, kenar) = when (kademe) {
        2 -> DudukHltvColors.SurfaceLevel2 to DudukHltvColors.BorderLevel2
        3 -> DudukHltvColors.SurfaceLevel3 to DudukHltvColors.BorderLevel3
        else -> DudukHltvColors.SurfaceLevel1 to DudukHltvColors.BorderLevel1
    }
    Column(
        modifier = modifier
            .clip(DudukShape.Small)
            .background(zemin)
            .border(
                width = if (secili) DudukDimens.selectedBorderWidth else DudukDimens.cardBorderWidth,
                color = if (secili) DudukHltvColors.BrandBlue else kenar,
                shape = DudukShape.Small,
            )
            .then(if (tiklandi != null) Modifier.dudukTiklanabilir(tiklandi = tiklandi) else Modifier)
            .padding(icDolgu),
        content = icerik,
    )
}

/** Liste satırları arası 1dp ayırıcı (varsayılan %10 TextSecondary). */
@Composable
fun DudukAyirici(
    modifier: Modifier = Modifier,
    renk: Color = DudukHltvColors.ListDivider,
) {
    HorizontalDivider(modifier = modifier, thickness = DudukDimens.dividerThickness, color = renk)
}

/**
 * Yoğun HLTV liste satırı: 16dp yatay / 10dp dikey dolgu; [ustBilgi] (10sp meta), [baslik] (13sp),
 * [altBilgi] (13sp ikincil). [zebraIndeksi] verilirse tablo şeridi (çift #33404C / tek #2B2F3A).
 * Min yükseklik: altBilgi varsa 65dp, yoksa 45dp. Tıklanabilirse basma ölçeği (0.97) uygular.
 */
@Composable
fun DudukListeSatiri(
    baslik: String,
    modifier: Modifier = Modifier,
    ustBilgi: String? = null,
    altBilgi: String? = null,
    solIcerik: (@Composable () -> Unit)? = null,
    sagIcerik: (@Composable () -> Unit)? = null,
    zebraIndeksi: Int? = null,
    secili: Boolean = false,
    vurguluBaslik: Boolean = false,
    tiklandi: (() -> Unit)? = null,
) {
    val zemin = when {
        secili -> DudukHltvColors.SelectedRowBg
        zebraIndeksi == null -> Color.Transparent
        zebraIndeksi % 2 == 0 -> DudukHltvColors.RowEven
        else -> DudukHltvColors.RowOdd
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (altBilgi != null || ustBilgi != null) DudukDimens.listRowMatchHeight else DudukDimens.listRowCompactHeight)
            .background(zemin)
            .then(if (tiklandi != null) Modifier.dudukTiklanabilir(tiklandi = tiklandi) else Modifier)
            .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (solIcerik != null) {
            solIcerik()
            Spacer(Modifier.width(DudukSpacing.lg))
        }
        Column(modifier = Modifier.weight(1f)) {
            if (ustBilgi != null) {
                Text(
                    text = ustBilgi,
                    style = DudukHltvType.Caption10.copy(lineHeight = DudukHltvType.Caption10.fontSize * 1.4f),
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = baslik,
                style = if (vurguluBaslik) DudukHltvType.BodyMediumBold13 else DudukHltvType.BodyMedium13,
                color = DudukHltvColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (altBilgi != null) {
                Text(
                    text = altBilgi,
                    style = DudukHltvType.BodyMedium13,
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (sagIcerik != null) {
            Spacer(Modifier.width(DudukSpacing.md))
            sagIcerik()
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Rozet ve çip (t77: Live 26x16dp / Major 36x16dp, 4dp köşe; filtre hapı 32dp, 6dp köşe)
// ---------------------------------------------------------------------------------------------

enum class DudukRozetTuru { CANLI, OZEL, VURGU, BASARI, HATA, NOTR }

@Composable
fun DudukRozet(
    metin: String,
    modifier: Modifier = Modifier,
    tur: DudukRozetTuru = DudukRozetTuru.NOTR,
) {
    val (zemin, yazi) = when (tur) {
        DudukRozetTuru.CANLI -> DudukHltvColors.LiveBadgeBg to DudukHltvColors.TextPureWhite
        DudukRozetTuru.OZEL -> DudukHltvColors.MajorBadgeBg to DudukHltvColors.MajorBadgeText
        DudukRozetTuru.VURGU -> DudukHltvColors.BrandBlue to DudukHltvColors.TextPureWhite
        DudukRozetTuru.BASARI -> DudukHltvColors.WinGreen to DudukHltvColors.TextPureWhite
        DudukRozetTuru.HATA -> DudukHltvColors.LossBarRed to DudukHltvColors.TextPureWhite
        DudukRozetTuru.NOTR -> DudukHltvColors.SurfaceLevel3 to DudukHltvColors.TextPrimary
    }
    Box(
        modifier = modifier
            .then(if (tur == DudukRozetTuru.CANLI) Modifier.canliRozetNabiz() else Modifier)
            .heightIn(min = DudukDimens.badgeHeight)
            .widthIn(min = DudukDimens.liveBadgeWidth)
            .clip(DudukShape.ExtraSmall)
            .background(zemin)
            .padding(horizontal = DudukSpacing.xs, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = metin, style = DudukHltvType.BadgeMicro, color = yazi, maxLines = 1)
    }
}

/** Filtre hapı: seçili → %20 camgöbeği zemin + camgöbeği metin; değil → RowOdd + %20 beyaz kenar. */
@Composable
fun DudukCip(
    metin: String,
    secili: Boolean,
    tiklandi: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val zeminState = animateColorAsState(
        targetValue = if (secili) DudukHltvColors.LinkCyanBg else DudukHltvColors.RowOdd,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
        label = "cipZemin",
    )
    val kenar = if (secili) DudukHltvColors.LinkCyan else DudukHltvColors.BorderSubtle
    val metinRengi = if (secili) DudukHltvColors.LinkCyan else DudukHltvColors.TextPrimary
    Box(
        modifier = modifier
            .height(DudukDimens.chipHeight)
            .clip(DudukShape.Chip)
            .drawBehind { drawRect(color = zeminState.value) }
            .border(
                DudukDimens.cardBorderWidth,
                kenar,
                DudukShape.Chip,
            )
            .dudukTiklanabilir(tiklandi = tiklandi)
            .padding(horizontal = DudukSpacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = metin,
            style = DudukHltvType.BodyMediumBold13,
            fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal,
            color = metinRengi,
            maxLines = 1,
        )
    }
}

/** Yatay kaydırılabilir çip satırı (40dp yükseklik). */
@Composable
fun DudukCipSatiri(
    secenekler: List<String>,
    seciliIndeks: Int?,
    secildi: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(DudukDimens.filterRowHeight)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = DudukSpacing.xl),
        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        secenekler.forEachIndexed { i, s -> DudukCip(metin = s, secili = i == seciliIndeks, tiklandi = { secildi(i) }) }
    }
}

// ---------------------------------------------------------------------------------------------
// Düğme ve durum görünümleri
// ---------------------------------------------------------------------------------------------

/** Birincil eylem düğmesi: 48dp, AccentBlue zemin, 15sp SemiBold beyaz etiket + basma ölçeği. */
@Composable
fun DudukBirincilDugme(
    metin: String,
    tiklandi: () -> Unit,
    modifier: Modifier = Modifier,
    etkin: Boolean = true,
    ikon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .height(DudukDimens.buttonHeight)
            .clip(DudukShape.Small)
            .background(if (etkin) DudukHltvColors.AccentBlue else DudukHltvColors.SurfaceLevel2)
            .then(if (etkin) Modifier.dudukTiklanabilir(tiklandi = tiklandi) else Modifier)
            .padding(horizontal = DudukSpacing.xl),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ikon != null) {
            Icon(ikon, contentDescription = null, tint = DudukHltvColors.TextPureWhite, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(DudukSpacing.md))
        }
        Text(
            text = metin,
            style = DudukHltvType.ButtonLabel,
            color = if (etkin) DudukHltvColors.TextPureWhite else DudukHltvColors.TextSecondary,
            maxLines = 1,
        )
    }
}

/** İkincil (çerçeveli) düğme: 48dp, Level1 zemin + 1dp kenar + basma ölçeği. */
@Composable
fun DudukIkincilDugme(
    metin: String,
    tiklandi: () -> Unit,
    modifier: Modifier = Modifier,
    ikon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .height(DudukDimens.buttonHeight)
            .clip(DudukShape.Small)
            .background(DudukHltvColors.SurfaceLevel1)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Small)
            .dudukTiklanabilir(tiklandi = tiklandi)
            .padding(horizontal = DudukSpacing.xl),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ikon != null) {
            Icon(ikon, contentDescription = null, tint = DudukHltvColors.TextPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(DudukSpacing.md))
        }
        Text(text = metin, style = DudukHltvType.ButtonLabel, color = DudukHltvColors.TextPrimary, maxLines = 1)
    }
}

/** Boş durum: veri yoksa sahte veri yerine bu gösterilir. [eylem] verilirse altta ikincil düğme. */
@Composable
fun DudukBosDurum(
    baslik: String,
    modifier: Modifier = Modifier,
    aciklama: String? = null,
    ikon: ImageVector = Icons.Outlined.Inbox,
    eylemEtiketi: String? = null,
    eylem: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DudukSpacing.xxxl, vertical = DudukSpacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
    ) {
        Icon(ikon, contentDescription = null, tint = DudukHltvColors.TextSecondary, modifier = Modifier.size(40.dp))
        Text(
            text = baslik,
            style = DudukHltvType.SectionTitle16,
            color = DudukHltvColors.TextPrimary,
            textAlign = TextAlign.Center,
        )
        if (aciklama != null) {
            Text(
                text = aciklama,
                style = DudukHltvType.BodyMedium13,
                color = DudukHltvColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
        if (eylemEtiketi != null && eylem != null) {
            Spacer(Modifier.height(DudukSpacing.xs))
            DudukIkincilDugme(metin = eylemEtiketi, tiklandi = eylem)
        }
    }
}

/** Yükleniyor: AccentBlue dairesel gösterge + isteğe bağlı metin. */
@Composable
fun DudukYukleniyor(
    modifier: Modifier = Modifier,
    metin: String? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(DudukSpacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
    ) {
        CircularProgressIndicator(color = DudukHltvColors.AccentBlue, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
        if (metin != null) {
            Text(text = metin, style = DudukHltvType.BodyMedium13, color = DudukHltvColors.TextSecondary)
        }
    }
}

/** Hata durumu: mercan renkli ikon + mesaj; [tekrarDene] verilirse "Tekrar dene" düğmesi. */
@Composable
fun DudukHataDurumu(
    mesaj: String,
    modifier: Modifier = Modifier,
    tekrarDene: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(DudukSpacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
    ) {
        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = DudukHltvColors.AlertCoral, modifier = Modifier.size(40.dp))
        Text(text = mesaj, style = DudukHltvType.BodyMedium13, color = DudukHltvColors.AlertCoral, textAlign = TextAlign.Center)
        if (tekrarDene != null) {
            DudukIkincilDugme(metin = "Tekrar dene", tiklandi = tekrarDene)
        }
    }
}
