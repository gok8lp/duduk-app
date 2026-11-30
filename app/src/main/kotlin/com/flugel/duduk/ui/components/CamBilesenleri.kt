package com.flugel.duduk.ui.components

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.flugel.duduk.DudukApp
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Salon
import com.flugel.duduk.data.model.TbfPuanSatiri
import com.flugel.duduk.data.repo.SalonBulucu
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.time.Duration
import java.time.LocalDateTime

/*
 * Cam (glassmorphism / frosted glass) bileşenleri ve ortak maç/logo yardımcıları (a17-cam-animasyon, a20-gorsel-duzeltme).
 *
 * Davranış (Haze 2.1.0 gerçek backdrop blur — `dev.chrisbanes.haze:haze-blur:2.1.0`):
 * - HomeScreen arka plan içerik kabına `Modifier.hazeSource(state = hazeState)` uygular ve
 *   `LocalDudukHazeState` ile [HazeState] sağlar.
 * - Cam yüzeyler (`DudukCamYuzey`, `DudukAltCubuk`, `DudukUstCubuk`) `Modifier.hazeBlur(HazeInput.Sources(hazeState), style)`
 *   ile gerçek arka plan içeriğini bulandırır (yarıçap ≤ 20dp, `HazeColorEffect.tint`, `noiseFactor(0f)`).
 * - Android 12 altında (SDK_INT < 31) Haze otomatik olarak yarı saydam `fallbackColorEffect` yedeğine düşer;
 *   `hazeState == null` olduğunda (test iskeleti veya ayrı pencere) yarı saydam yüzey rengi + kenarlık kullanılır.
 */

/** Cihazın Android 12+ (API 31 / S) gerçek cam bulanıklığını destekleyip desteklemediğini döndürür. */
fun android12CamDestegiVarMi(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * HomeScreen'de üretilip alt/üst çubuklara aktarılan ortak [HazeState] (a20-gorsel-duzeltme).
 * `null` ise bileşenler yüksek alfalı yarı saydam yüzey yedeğine düşer.
 */
val LocalDudukHazeState = compositionLocalOf<HazeState?> { null }

/**
 * Özelleştirilebilir iOS tarzı buzlu cam (glass) yüzey kapsayıcısı.
 * [hazeState] mevcut olduğunda Haze 2.1.0 `Modifier.hazeBlur` ile gerçek arka plan bulanıklığı uygular;
 * [hazeState] `null` ise (testler veya ModalBottomSheet/AlertDialog gibi ayrı pencereler) yarı saydam yüzey çizer.
 */
@Composable
fun DudukCamYuzey(
    modifier: Modifier = Modifier,
    sekil: Shape = DudukShape.Small,
    secili: Boolean = false,
    golgeYuksekligi: Dp = 0.dp,
    bulanikYaricap: Dp = DudukDimens.glassBlurRadius,
    hazeState: HazeState? = LocalDudukHazeState.current,
    zeminRengiAndroid12: Color = if (secili) DudukHltvColors.GlassSurfaceSelectedAndroid12 else DudukHltvColors.GlassSurfaceAndroid12,
    zeminRengiEski: Color = if (secili) DudukHltvColors.GlassSurfaceSelectedLegacy else DudukHltvColors.GlassSurfaceLegacy,
    kenarRengiAndroid12: Color = if (secili) DudukHltvColors.GlassBorderStrong else DudukHltvColors.GlassBorderLight,
    kenarRengiEski: Color = if (secili) DudukHltvColors.BorderLevel2 else DudukHltvColors.BorderLevel1,
    icerik: @Composable BoxScope.() -> Unit,
) {
    val android12 = android12CamDestegiVarMi()
    val etkinBulanik = bulanikYaricap.coerceAtMost(24.dp)
    val zeminRengi = if (android12 && hazeState != null) zeminRengiAndroid12 else zeminRengiEski
    val kenarRengi = if (android12) kenarRengiAndroid12 else kenarRengiEski

    Box(
        modifier = modifier
            .then(if (golgeYuksekligi > 0.dp) Modifier.shadow(golgeYuksekligi, sekil, clip = false) else Modifier)
            .clip(sekil),
    ) {
        if (hazeState != null) {
            val camStili = remember(etkinBulanik, zeminRengi, zeminRengiEski) {
                HazeBlurStyle {
                    blurRadius(etkinBulanik)
                    backgroundColor(DudukHltvColors.BgPrimary)
                    colorEffects(listOf(HazeColorEffect.tint(zeminRengi)))
                    fallbackColorEffect(HazeColorEffect.tint(zeminRengiEski))
                    noiseFactor(0f)
                }
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .hazeBlur(
                        HazeInput.Sources(hazeState),
                        camStili,
                    )
                    .then(
                        if (android12) {
                            Modifier.background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        DudukHltvColors.GlassHighlightTop,
                                        DudukHltvColors.GlassHighlightMid,
                                        Color.Transparent,
                                    ),
                                ),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .border(width = DudukDimens.glassBorderWidth, color = kenarRengi, shape = sekil),
            )
        } else {
            // Yedek (hazeState == null veya ayrı pencere): yüksek alfalı yarı saydam yüzey + kenarlık
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(zeminRengi)
                    .then(
                        if (android12) {
                            Modifier.background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        DudukHltvColors.GlassHighlightTop,
                                        Color.Transparent,
                                    ),
                                ),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .border(width = DudukDimens.cardBorderWidth, color = kenarRengi, shape = sekil),
            )
        }
        icerik()
    }
}

/**
 * Apple/iOS tarzı cam (glassmorphism) zemin (imza korundu: `uygulama-plani.md §5`).
 * Android 12+ cihazlarda tek katman `BlurEffect` + yarı saydam yüzey + %10 beyaz kenarlık + üst parlama;
 * Android 11 ve altında yarı saydam yüzey rengi kullanır.
 */
@Composable
fun CamYuzey(
    modifier: Modifier = Modifier,
    koseYaricapi: Dp = 8.dp,
    icerik: @Composable () -> Unit,
) {
    DudukCamYuzey(
        modifier = modifier,
        sekil = RoundedCornerShape(koseYaricapi),
    ) {
        icerik()
    }
}

/**
 * Üst başlık çubuğu (imza korundu). HLTV 48dp üst çubuk ölçüleriyle yarı saydam cam yüzey çizer.
 */
@Composable
fun CamUstBaslik(
    baslik: String,
    altBaslik: String? = null,
    sagEylemler: @Composable RowScope.() -> Unit = {},
) {
    val android12 = android12CamDestegiVarMi()
    DudukCamYuzey(
        modifier = Modifier.fillMaxWidth(),
        sekil = DudukShape.None,
        bulanikYaricap = DudukDimens.glassTopBarBlurRadius,
        zeminRengiAndroid12 = DudukHltvColors.GlassTopBarAndroid12,
        zeminRengiEski = DudukHltvColors.GlassTopBarLegacy,
    ) {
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
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 96.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = baslik,
                        style = DudukHltvType.TopBarTitle,
                        color = DudukHltvColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!altBaslik.isNullOrBlank()) {
                        Text(
                            text = altBaslik,
                            style = DudukHltvType.Caption10.copy(lineHeight = DudukHltvType.Caption10.fontSize * 1.3f),
                            color = DudukHltvColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    content = sagEylemler,
                )
            }
            HorizontalDivider(
                thickness = DudukDimens.dividerThickness,
                color = if (android12) DudukHltvColors.GlassBorderLight else DudukHltvColors.BgHeaderDivider,
            )
        }
    }
}

/** Eski alt gezinme imzası; HLTV 56dp yüzen cam kapsülü olarak çizilir. Yeni kod: [DudukAltCubuk]. */
@Composable
fun CamAltGezinmeCubugu(
    modifier: Modifier = Modifier,
    icerik: @Composable RowScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = DudukDimens.bottomBarOuterMargin,
                end = DudukDimens.bottomBarOuterMargin,
                bottom = DudukDimens.bottomBarOuterMargin,
            ),
        contentAlignment = Alignment.Center,
    ) {
        DudukCamYuzey(
            modifier = Modifier
                .fillMaxWidth()
                .height(DudukDimens.bottomBarHeight),
            sekil = DudukShape.Pill,
            golgeYuksekligi = 10.dp,
            bulanikYaricap = DudukDimens.glassBlurRadius,
        ) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = DudukSpacing.md),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                content = icerik,
            )
        }
    }
}

/**
 * Yüklenirken gösterilen yüksek kontrastlı iskelet görünüm (HLTV 65dp satır, 8dp köşe, Level2/Level3 tonları).
 * Sistemde animasyonlar kapalıysa sonsuz animasyon çalıştırmaz, sabit alfa kullanır (a20: DÜŞÜK-4).
 */
@Composable
fun IskeletGorunumu(satirSayisi: Int = 4) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val alfaState = if (animasyonAcik) {
        val gecis = rememberInfiniteTransition(label = "iskelet")
        gecis.animateFloat(
            initialValue = 0.65f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "iskeletAlfa",
        )
    } else {
        remember { mutableStateOf(0.85f) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.md),
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
    ) {
        repeat(satirSayisi) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DudukDimens.listRowMatchHeight)
                    .graphicsLayer { alpha = alfaState.value }
                    .clip(DudukShape.Small)
                    .background(DudukHltvColors.SurfaceLevel2)
                    .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Small)
                    .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.42f)
                        .height(10.dp)
                        .clip(DudukShape.ExtraSmall)
                        .background(DudukHltvColors.SurfaceLevel3),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .height(14.dp)
                        .clip(DudukShape.ExtraSmall)
                        .background(DudukHltvColors.SurfaceLevel3),
                )
            }
        }
    }
}

private object LogoOnbellegi {
    val bellek = LruCache<String, ImageBitmap>(80)
}

/**
 * Performans (v0.4.0): logolar en çok 48dp çizilir (~170px @xxxhdpi). Kaynak görseller çok daha büyük olabildiği için
 * tam boyut çözmek bellek ve her karede GPU ölçekleme maliyeti getiriyordu; 2'nin kuvveti örnekleme ile
 * [LOGO_HEDEF_PX] altına inmeden küçültülür (görünür kalite değişmez).
 */
private const val LOGO_HEDEF_PX = 192

private fun logoCoz(baytlar: ByteArray): android.graphics.Bitmap? {
    val sinir = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(baytlar, 0, baytlar.size, sinir)
    var ornek = 1
    if (sinir.outWidth > 0 && sinir.outHeight > 0) {
        while (sinir.outWidth / (ornek * 2) >= LOGO_HEDEF_PX && sinir.outHeight / (ornek * 2) >= LOGO_HEDEF_PX) ornek *= 2
    }
    return BitmapFactory.decodeByteArray(baytlar, 0, baytlar.size, BitmapFactory.Options().apply { inSampleSize = ornek })
}

/**
 * Takım logosunu asenkron indirip bellek + disk önbelleğinde saklar;
 * logo yoksa ya da yüklenemediyse takımın baş harflerinden oluşan rozet çizer.
 * (Önbellek dizini `cacheDir/takim_logolari` ve dosya adı kuralı değişmedi.)
 */
@Composable
fun TakimLogosu(
    takimAdi: String,
    logoUrl: String?,
    boyut: Dp = 42.dp,
) {
    val context = LocalContext.current
    var gorsel by remember(logoUrl) {
        mutableStateOf(logoUrl?.let { LogoOnbellegi.bellek.get(it) })
    }

    LaunchedEffect(logoUrl) {
        val url = logoUrl?.trim()?.takeIf { it.startsWith("http") } ?: return@LaunchedEffect
        if (gorsel != null) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            runCatching {
                val diskKlasoru = File(context.cacheDir, "takim_logolari").also { it.mkdirs() }
                val dosyaAdi = url.hashCode().toUInt().toString(16) + ".img"
                val dosya = File(diskKlasoru, dosyaAdi)
                val baytlar = if (dosya.exists() && dosya.length() > 0L) {
                    dosya.readBytes()
                } else {
                    val app = context.applicationContext as? DudukApp ?: return@withContext
                    val kodlanmisUrl = url.replace(" ", "%20")
                    val istek = Request.Builder().url(kodlanmisUrl).build()
                    app.httpIstemcisi.newCall(istek).execute().use { yanit ->
                        if (!yanit.isSuccessful) return@withContext
                        yanit.body.bytes().also { dosya.writeBytes(it) }
                    }
                }
                val bmp = logoCoz(baytlar)?.asImageBitmap()
                if (bmp != null) {
                    LogoOnbellegi.bellek.put(url, bmp)
                    gorsel = bmp
                }
            }
        }
    }

    val basHarfler = remember(takimAdi) {
        takimAdi.split(' ')
            .filter { it.isNotBlank() && it.uppercase() !in setOf("SK", "SPOR", "(A)", "(B)", "KULÜBÜ") }
            .take(2)
            .joinToString("") { it.take(1) }
            .ifEmpty { takimAdi.take(2) }
            .uppercase()
    }

    Surface(
        modifier = Modifier.size(boyut),
        shape = CircleShape,
        color = DudukHltvColors.SurfaceLevel2,
    ) {
        val bmp = gorsel
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = takimAdi,
                contentScale = ContentScale.Fit,
                modifier = Modifier.padding(4.dp),
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = basHarfler,
                    style = DudukHltvType.Numeric13,
                    color = DudukHltvColors.TextPrimary,
                )
            }
        }
    }
}

/** Gelecek maçlar için okunaklı geri sayım metni (ör. "1g 4s kaldı", "3s 20dk kaldı"). */
fun geriSayimMetni(mac: ArsivMaci, simdi: LocalDateTime): String? {
    val mz = HatirlatmaHesaplayici.macZamani(mac) ?: return null
    val dk = Duration.between(simdi, mz).toMinutes()
    if (dk <= 0) return null
    val gun = dk / (24 * 60)
    val saat = (dk % (24 * 60)) / 60
    val dakika = dk % 60
    return when {
        gun > 0 -> "${gun}g ${saat}s kaldı"
        saat > 0 -> "${saat}s ${dakika}dk kaldı"
        else -> "${dakika}dk kaldı"
    }
}

/**
 * Maç kartı (imza korunur). HLTV maç kartı görünümü + yaylı basma ölçeği geri bildirimi (0.97).
 */
@Composable
fun MacKarti(
    mac: ArsivMaci,
    kullaniciAdi: String,
    evSirasi: TbfPuanSatiri?,
    depSirasi: TbfPuanSatiri?,
    evLogo: String?,
    depLogo: String?,
    salon: Salon?,
    simdi: LocalDateTime,
    tiklandiginda: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val benimPozisyon = mac.hakemPozisyonu(kullaniciAdi)
    val masadayim = mac.masadaMi(kullaniciAdi)
    val gorevim = benimPozisyon != null || masadayim
    val geriSayim = remember(mac.date, mac.time, simdi) {
        if (mac.skor == null) geriSayimMetni(mac, simdi) else null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(DudukShape.Small)
            .background(if (gorevim) DudukHltvColors.SurfaceLevel2 else DudukHltvColors.SurfaceLevel1)
            .border(
                width = if (gorevim) DudukDimens.selectedBorderWidth else DudukDimens.cardBorderWidth,
                color = if (gorevim) DudukHltvColors.BrandBlue else DudukHltvColors.BorderLevel1,
                shape = DudukShape.Small,
            )
            .dudukTiklanabilir(tiklandi = tiklandiginda)
            .padding(DudukSpacing.lg),
    ) {
        // Üst satır: Lig/Grup + Rol rozeti + Geri sayım
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val ligMetni = buildString {
                append(mac.league.ifBlank { mac.matchType })
                if (!mac.grup.isNullOrBlank()) append(" · Grup ${mac.grup}")
            }
            Text(
                text = ligMetni,
                style = DudukHltvType.Caption10.copy(lineHeight = DudukHltvType.Caption10.fontSize * 1.4f),
                fontWeight = FontWeight.SemiBold,
                color = DudukHltvColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                if (gorevim) {
                    DudukRozet(
                        metin = if (benimPozisyon != null) "$benimPozisyon. Hakem" else "Masa",
                        tur = DudukRozetTuru.VURGU,
                    )
                }
                if (geriSayim != null) {
                    Row(
                        modifier = Modifier
                            .clip(DudukShape.ExtraSmall)
                            .background(DudukHltvColors.SurfaceLevel3)
                            .padding(horizontal = DudukSpacing.xs, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(11.dp),
                            tint = DudukHltvColors.TextPrimary,
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = geriSayim,
                            style = DudukHltvType.BadgeMicro,
                            color = DudukHltvColors.TextPrimary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(DudukSpacing.base))

        // Orta satır: Takım A — Skor / Saat — Takım B
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TakimSutunu(
                modifier = Modifier.weight(1f),
                takimAdi = mac.teamA,
                logoUrl = evLogo ?: evSirasi?.teamLogo?.takeIf { it.isNotBlank() },
                puanSatiri = evSirasi,
                hiza = Alignment.Start,
            )

            Column(
                modifier = Modifier.padding(horizontal = DudukSpacing.base),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val skor = mac.skor
                if (skor != null) {
                    Text(
                        text = "${skor.ev} - ${skor.deplasman}",
                        style = DudukHltvType.TitleStat20,
                        color = DudukHltvColors.TextPureWhite,
                    )
                    Text(
                        text = if (skor.hukmen) "Hükmen · ${mac.date}" else mac.date,
                        style = DudukHltvType.Caption10.copy(lineHeight = DudukHltvType.Caption10.fontSize * 1.4f),
                        color = DudukHltvColors.TextSecondary,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                } else {
                    Text(
                        text = mac.time.ifBlank { "--:--" },
                        style = DudukHltvType.TitleStat20,
                        color = DudukHltvColors.TextPrimary,
                    )
                    Text(
                        text = mac.date,
                        style = DudukHltvType.Caption10.copy(lineHeight = DudukHltvType.Caption10.fontSize * 1.4f),
                        color = DudukHltvColors.TextSecondary,
                    )
                }
            }

            TakimSutunu(
                modifier = Modifier.weight(1f),
                takimAdi = mac.teamB,
                logoUrl = depLogo ?: depSirasi?.teamLogo?.takeIf { it.isNotBlank() },
                puanSatiri = depSirasi,
                hiza = Alignment.End,
            )
        }

        Spacer(Modifier.height(DudukSpacing.base))

        // Alt satır: Salon (harita bağlantılı) ve hakemler
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (mac.hall.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(DudukShape.ExtraSmall)
                        .dudukTiklanabilir {
                            val uri = Uri.parse(SalonBulucu.haritaUri(mac.hall, salon))
                            val intent = Intent(Intent.ACTION_VIEW, uri)
                            runCatching { context.startActivity(intent) }.onFailure {
                                val web = Intent(Intent.ACTION_VIEW, Uri.parse(SalonBulucu.webHaritaUrl(mac.hall, salon)))
                                runCatching { context.startActivity(web) }
                            }
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = "Haritada aç",
                        modifier = Modifier.size(14.dp),
                        tint = DudukHltvColors.LinkCyan,
                    )
                    Spacer(Modifier.width(DudukSpacing.xs))
                    Text(
                        text = mac.hall,
                        style = DudukHltvType.BodyMedium13,
                        color = DudukHltvColors.LinkCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (mac.hakemListesi.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = DudukSpacing.md),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sports,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = DudukHltvColors.TextSecondary,
                    )
                    Spacer(Modifier.width(DudukSpacing.xs))
                    Text(
                        text = mac.hakemListesi.joinToString(" · ") { it.split(' ').lastOrNull() ?: it },
                        style = DudukHltvType.Caption10.copy(lineHeight = DudukHltvType.Caption10.fontSize * 1.4f),
                        color = DudukHltvColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TakimSutunu(
    modifier: Modifier,
    takimAdi: String,
    logoUrl: String?,
    puanSatiri: TbfPuanSatiri?,
    hiza: Alignment.Horizontal,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = hiza,
    ) {
        TakimLogosu(takimAdi = takimAdi, logoUrl = logoUrl, boyut = DudukDimens.teamLogoRow)
        Spacer(Modifier.height(DudukSpacing.sm))
        Text(
            text = takimAdi,
            style = DudukHltvType.BodyMediumBold13,
            color = DudukHltvColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (hiza == Alignment.End) TextAlign.End else TextAlign.Start,
        )
        if (puanSatiri != null) {
            val av = if (puanSatiri.averaj >= 0) "+${puanSatiri.averaj}" else "${puanSatiri.averaj}"
            Text(
                text = "#${puanSatiri.sira} · ${puanSatiri.g}G/${puanSatiri.m}M · Av $av",
                style = DudukHltvType.Caption10.copy(lineHeight = DudukHltvType.Caption10.fontSize * 1.4f),
                color = DudukHltvColors.TextSecondary,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
