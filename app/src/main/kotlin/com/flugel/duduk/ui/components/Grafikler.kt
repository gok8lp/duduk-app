package com.flugel.duduk.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukMotion
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Düdük grafik renk paleti: tüm renkler doğrudan [DudukHltvColors] token'larından gelir.
 */
object DudukGrafikPaleti {
    val seriRenkleri: List<Color> = listOf(
        DudukHltvColors.BrandBlue,
        DudukHltvColors.LinkCyan,
        DudukHltvColors.StarGold,
        DudukHltvColors.WinBarGreen,
        DudukHltvColors.LossRed,
        DudukHltvColors.MajorBadgeText,
        DudukHltvColors.RankBronze,
        DudukHltvColors.RankSilver,
    )

    val digerRengi: Color = DudukHltvColors.SurfaceMuted

    fun renkAl(indeks: Int, digerMi: Boolean = false): Color =
        if (digerMi) digerRengi else seriRenkleri[indeks % seriRenkleri.size]
}

@Immutable
data class GrafikDilimVerisi(
    val etiket: String,
    val deger: Int,
    val renk: Color? = null,
    val altEtiket: String? = null,
    val digerMi: Boolean = false,
)

@Immutable
data class GrafikCubukVerisi(
    val etiket: String,
    val deger: Int,
    val yuzde: Int,
    val renk: Color? = null,
    val digerMi: Boolean = false,
)

@Immutable
data class GrafikSutunVerisi(
    val anahtar: String,
    val kisaEtiket: String,
    val uzunEtiket: String,
    val birincilDeger: Int,
    val ikincilDeger: Int = 0,
    val birincilEtiket: String = "Hakem",
    val ikincilEtiket: String = "Masa",
) {
    val toplam: Int get() = birincilDeger + ikincilDeger
}

@Composable
private fun rememberGrafikBuyumeAnimasyonu(anahtar: Any?): Animatable<Float, AnimationVector1D> {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val buyume = remember { Animatable(if (animasyonAcik) 0f else 1f) }
    LaunchedEffect(anahtar, animasyonAcik) {
        if (!animasyonAcik) {
            buyume.snapTo(1f)
        } else {
            buyume.snapTo(0f)
            buyume.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = DudukMotion.TabDampingRatio,
                    stiffness = DudukMotion.NavigationStiffness,
                ),
            )
        }
    }
    return buyume
}

// ===========================================================================
// 1) Halka (Donut) Grafik
// ===========================================================================

private data class HesapliDilim(
    val indeks: Int,
    val veri: GrafikDilimVerisi,
    val renk: Color,
    val baslangicAcisi: Float,
    val taramaAcisi: Float,
    val yuzde: Int,
)

/**
 * Ölçümü [drawWithCache] ile önbelleklenen, tek [Animatable] spring animasyonlu halka (donut) grafiği.
 * Dilimlere veya aşağıdaki etiketlere dokunulduğunda ilgili dilim vurgulanır ve değer etiketi gösterilir.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DudukHalkaGrafik(
    dilimler: List<GrafikDilimVerisi>,
    erisimBasligi: String,
    modifier: Modifier = Modifier,
    merkezAltEtiket: String = "TOPLAM",
    halkaBoyutu: Dp = 176.dp,
    halkaKalinligi: Dp = 24.dp,
    birimEtiketi: String = "maç",
) {
    val gecerliDilimler = remember(dilimler) { dilimler.filter { it.deger > 0 } }
    val toplam = remember(gecerliDilimler) { gecerliDilimler.sumOf { it.deger } }
    var seciliIndeks by remember(gecerliDilimler) { mutableStateOf<Int?>(null) }

    val buyume = rememberGrafikBuyumeAnimasyonu(gecerliDilimler)

    val hesapliDilimler = remember(gecerliDilimler, toplam) {
        if (toplam <= 0) {
            emptyList()
        } else {
            var mevcutAci = -90f
            gecerliDilimler.mapIndexed { idx, d ->
                val oran = d.deger.toFloat() / toplam.toFloat()
                val tarama = 360f * oran
                val renk = d.renk ?: DudukGrafikPaleti.renkAl(idx, d.digerMi)
                val yuzde = ((d.deger * 100f) / toplam.toFloat()).roundToInt()
                HesapliDilim(
                    indeks = idx,
                    veri = d,
                    renk = renk,
                    baslangicAcisi = mevcutAci,
                    taramaAcisi = tarama,
                    yuzde = yuzde,
                ).also {
                    mevcutAci += tarama
                }
            }
        }
    }

    val seciliDilim = seciliIndeks?.let { hesapliDilimler.getOrNull(it) }
    val erisimOzeti = remember(erisimBasligi, hesapliDilimler, toplam, seciliDilim, birimEtiketi) {
        if (hesapliDilimler.isEmpty()) {
            "$erisimBasligi: veri yok."
        } else {
            val parcaMetni = hesapliDilimler.joinToString(", ") {
                "${it.veri.etiket} ${it.veri.deger} $birimEtiketi (%${it.yuzde})"
            }
            val secimNotu = seciliDilim?.let {
                " Seçili: ${it.veri.etiket}, ${it.veri.deger} $birimEtiketi (%${it.yuzde})."
            }.orEmpty()
            "$erisimBasligi, toplam $toplam $birimEtiketi: $parcaMetni.$secimNotu"
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
    ) {
        Box(
            modifier = Modifier
                .size(halkaBoyutu)
                .semantics {
                    role = Role.Image
                    contentDescription = erisimOzeti
                }
                .pointerInput(hesapliDilimler) {
                    if (hesapliDilimler.isEmpty()) return@pointerInput
                    detectTapGestures { dokunma ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = dokunma.x - cx
                        val dy = dokunma.y - cy
                        val mesafe = hypot(dx, dy)
                        val enKucuk = minOf(size.width, size.height).toFloat()
                        val kalinlikPx = halkaKalinligi.toPx()
                        val disYaricap = (enKucuk / 2f)
                        val icYaricap = (disYaricap - kalinlikPx * 1.4f).coerceAtLeast(0f)
                        if (mesafe < icYaricap * 0.65f || mesafe > disYaricap) {
                            seciliIndeks = null
                            return@detectTapGestures
                        }
                        var aci = (atan2(dy.toDouble(), dx.toDouble()) * (180.0 / PI)).toFloat() + 90f
                        if (aci < 0f) aci += 360f
                        val hedefAci = -90f + aci
                        val bulunan = hesapliDilimler.firstOrNull { d ->
                            hedefAci >= d.baslangicAcisi && hedefAci <= d.baslangicAcisi + d.taramaAcisi
                        }?.indeks
                        seciliIndeks = if (bulunan != null && seciliIndeks == bulunan) null else bulunan
                    }
                }
                .drawWithCache {
                    val normalKalinlik = halkaKalinligi.toPx()
                    val vurguKalinlik = normalKalinlik + DudukSpacing.xs.toPx()
                    val disBosluk = DudukSpacing.sm.toPx()
                    val cap = (minOf(size.width, size.height) - disBosluk * 2f - DudukSpacing.xs.toPx()).coerceAtLeast(16f)
                    val solUst = Offset((size.width - cap) / 2f, (size.height - cap) / 2f)
                    val yayBoyutu = Size(cap, cap)
                    val normalStroke = Stroke(width = normalKalinlik, cap = StrokeCap.Butt)
                    val vurguStroke = Stroke(width = vurguKalinlik, cap = StrokeCap.Butt)
                    val vurguKayma = DudukSpacing.xs.toPx()
                    val zeminRenk = DudukHltvColors.SurfaceLevel3
                    val ayiriciRenk = DudukHltvColors.SurfaceLevel1
                    val boslukPayi = if (hesapliDilimler.size > 1) 1.5f else 0f

                    onDrawBehind {
                        val p = buyume.value.coerceIn(0f, 1f)
                        drawArc(
                            color = zeminRenk,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = solUst,
                            size = yayBoyutu,
                            style = normalStroke,
                        )
                        val secimVar = seciliIndeks != null
                        for (dilim in hesapliDilimler) {
                            val tarama = ((dilim.taramaAcisi - boslukPayi).coerceAtLeast(0.8f)) * p
                            if (tarama <= 0f) continue
                            val secili = seciliIndeks == dilim.indeks
                            val cizimRengi = if (secimVar && !secili) dilim.renk.copy(alpha = 0.35f) else dilim.renk
                            val ortaRadyan = ((dilim.baslangicAcisi + dilim.taramaAcisi / 2f) * PI / 180.0)
                            val kaymaOfset = if (secili) {
                                Offset(
                                    x = (cos(ortaRadyan) * vurguKayma).toFloat(),
                                    y = (sin(ortaRadyan) * vurguKayma).toFloat(),
                                )
                            } else {
                                Offset.Zero
                            }
                            drawArc(
                                color = cizimRengi,
                                startAngle = dilim.baslangicAcisi + boslukPayi / 2f,
                                sweepAngle = tarama,
                                useCenter = false,
                                topLeft = solUst + kaymaOfset,
                                size = yayBoyutu,
                                style = if (secili) vurguStroke else normalStroke,
                            )
                            if (secili && p > 0.85f) {
                                drawArc(
                                    color = ayiriciRenk.copy(alpha = 0.2f),
                                    startAngle = dilim.baslangicAcisi,
                                    sweepAngle = 0.5f,
                                    useCenter = false,
                                    topLeft = solUst,
                                    size = yayBoyutu,
                                    style = normalStroke,
                                )
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = halkaKalinligi + DudukSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (seciliDilim != null) {
                    Text(
                        text = "${seciliDilim.veri.deger}",
                        style = DudukHltvType.DisplayStat28,
                        color = seciliDilim.renk,
                        maxLines = 1,
                    )
                    Text(
                        text = "%${seciliDilim.yuzde} · ${seciliDilim.veri.etiket}",
                        style = DudukHltvType.Caption10,
                        color = DudukHltvColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Text(
                        text = "$toplam",
                        style = DudukHltvType.DisplayStat28,
                        color = DudukHltvColors.TextPureWhite,
                        maxLines = 1,
                    )
                    Text(
                        text = merkezAltEtiket,
                        style = DudukHltvType.BadgeMicro,
                        color = DudukHltvColors.TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }

        if (seciliDilim != null) {
            GrafikSecimBilgiSeridi(
                baslik = seciliDilim.veri.etiket,
                deger = "${seciliDilim.veri.deger} $birimEtiketi (%${seciliDilim.yuzde})",
                renk = seciliDilim.renk,
                altAciklama = seciliDilim.veri.altEtiket,
            )
        }

        if (hesapliDilimler.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
            ) {
                hesapliDilimler.forEach { dilim ->
                    val secili = seciliIndeks == dilim.indeks
                    Row(
                        modifier = Modifier
                            .clip(DudukShape.Chip)
                            .background(if (secili) DudukHltvColors.SelectedRowBg else DudukHltvColors.SurfaceLevel2)
                            .border(
                                width = if (secili) DudukDimens.selectedBorderWidth else DudukDimens.cardBorderWidth,
                                color = if (secili) dilim.renk else DudukHltvColors.BorderLevel1,
                                shape = DudukShape.Chip,
                            )
                            .dudukTiklanabilir {
                                seciliIndeks = if (secili) null else dilim.indeks
                            }
                            .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(DudukSpacing.sm)
                                .clip(DudukShape.Pill)
                                .background(dilim.renk),
                        )
                        Text(
                            text = "${dilim.veri.etiket} (${dilim.veri.deger})",
                            style = DudukHltvType.Caption10.copy(
                                fontWeight = if (secili) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (secili) DudukHltvColors.TextPureWhite else DudukHltvColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// ===========================================================================
// 2) Yatay Çubuk Grafik
// ===========================================================================

private data class YatayCubukOlcumu(
    val indeks: Int,
    val veri: GrafikCubukVerisi,
    val renk: Color,
    val oran: Float,
    val etiketSonucu: TextLayoutResult,
    val degerSonucu: TextLayoutResult,
    val satirUstY: Float,
    val satirYuksekligi: Float,
    val cubukSolX: Float,
    val cubukUstY: Float,
    val cubukMaksGenislik: Float,
    val cubukYuksekligi: Float,
)

/**
 * Ölçümü [drawWithCache] ile önbelleklenen, tek [Animatable] spring animasyonlu yatay çubuk grafiği.
 * Herhangi bir çubuk satırına dokunulduğunda satır vurgulanır ve tam etiket/değer özeti gösterilir.
 */
@Composable
fun DudukYatayCubukGrafik(
    cubuklar: List<GrafikCubukVerisi>,
    erisimBasligi: String,
    modifier: Modifier = Modifier,
    birimEtiketi: String = "maç",
) {
    val gecerliCubuklar = remember(cubuklar) { cubuklar.filter { it.deger > 0 } }
    if (gecerliCubuklar.isEmpty()) return

    val maksDeger = remember(gecerliCubuklar) {
        (gecerliCubuklar.maxOfOrNull { it.deger } ?: 1).coerceAtLeast(1)
    }
    var seciliIndeks by remember(gecerliCubuklar) { mutableStateOf<Int?>(null) }
    val buyume = rememberGrafikBuyumeAnimasyonu(gecerliCubuklar)
    val textMeasurer = rememberTextMeasurer()

    val yaziOlcegi = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val satirYuksekligiDp = remember(yaziOlcegi) { (48f * yaziOlcegi.coerceAtMost(1.5f)).dp }
    val toplamYukseklikDp = satirYuksekligiDp * gecerliCubuklar.size

    val seciliCubuk = seciliIndeks?.let { gecerliCubuklar.getOrNull(it) }
    val erisimOzeti = remember(erisimBasligi, gecerliCubuklar, seciliCubuk, birimEtiketi) {
        val detay = gecerliCubuklar.joinToString(", ") {
            "${it.etiket}: ${it.deger} $birimEtiketi (%${it.yuzde})"
        }
        val secim = seciliCubuk?.let {
            " Seçili: ${it.etiket}, ${it.deger} $birimEtiketi (%${it.yuzde})."
        }.orEmpty()
        "$erisimBasligi: $detay.$secim"
    }

    val etiketStili = DudukHltvType.BodyMediumBold13
    val degerStili = DudukHltvType.Numeric13

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(toplamYukseklikDp)
                .semantics {
                    role = Role.Image
                    contentDescription = erisimOzeti
                }
                .pointerInput(gecerliCubuklar, satirYuksekligiDp) {
                    detectTapGestures { dokunma ->
                        val satirPx = satirYuksekligiDp.toPx().coerceAtLeast(1f)
                        val indeks = (dokunma.y / satirPx).toInt().coerceIn(0, gecerliCubuklar.lastIndex)
                        seciliIndeks = if (seciliIndeks == indeks) null else indeks
                    }
                }
                .drawWithCache {
                    val satirPx = size.height / gecerliCubuklar.size.coerceAtLeast(1)
                    val yatayIcBosluk = DudukSpacing.sm.toPx()
                    val cubukYukPx = 8.dp.toPx()
                    val kose = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    val satirKose = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    val degerBosluk = DudukSpacing.md.toPx()
                    val seciliZemin = DudukHltvColors.SelectedRowBg
                    val izZemin = DudukHltvColors.SurfaceLevel3
                    val birincilMetin = DudukHltvColors.TextPrimary
                    val ikincilMetin = DudukHltvColors.LinkCyan
                    val safBeyaz = DudukHltvColors.TextPureWhite
                    val ayiriciRenk = DudukHltvColors.ListDivider

                    val olcumler = gecerliCubuklar.mapIndexed { idx, veri ->
                        val degerMetni = "${veri.deger} (%${veri.yuzde})"
                        val degerSonucu = textMeasurer.measure(
                            text = degerMetni,
                            style = degerStili,
                            maxLines = 1,
                        )
                        val etiketMaksGen = (size.width - yatayIcBosluk * 2f - degerSonucu.size.width - degerBosluk)
                            .roundToInt()
                            .coerceAtLeast(24)
                        val etiketSonucu = textMeasurer.measure(
                            text = veri.etiket,
                            style = etiketStili,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            constraints = Constraints(maxWidth = etiketMaksGen),
                        )
                        val ustY = idx * satirPx
                        val icerikYuk = etiketSonucu.size.height + 6.dp.toPx() + cubukYukPx
                        val baslangicY = ustY + ((satirPx - icerikYuk) / 2f).coerceAtLeast(2.dp.toPx())
                        val renk = veri.renk ?: DudukGrafikPaleti.renkAl(idx, veri.digerMi)
                        val oran = (veri.deger.toFloat() / maksDeger.toFloat()).coerceIn(0f, 1f)

                        YatayCubukOlcumu(
                            indeks = idx,
                            veri = veri,
                            renk = renk,
                            oran = oran,
                            etiketSonucu = etiketSonucu,
                            degerSonucu = degerSonucu,
                            satirUstY = ustY,
                            satirYuksekligi = satirPx,
                            cubukSolX = yatayIcBosluk,
                            cubukUstY = baslangicY + etiketSonucu.size.height + 6.dp.toPx(),
                            cubukMaksGenislik = (size.width - yatayIcBosluk * 2f).coerceAtLeast(8f),
                            cubukYuksekligi = cubukYukPx,
                        )
                    }

                    onDrawBehind {
                        val p = buyume.value.coerceIn(0f, 1f)
                        val secimVar = seciliIndeks != null

                        for (o in olcumler) {
                            val secili = seciliIndeks == o.indeks
                            if (secili) {
                                drawRoundRect(
                                    color = seciliZemin,
                                    topLeft = Offset(0f, o.satirUstY + 1.dp.toPx()),
                                    size = Size(size.width, (o.satirYuksekligi - 2.dp.toPx()).coerceAtLeast(1f)),
                                    cornerRadius = satirKose,
                                )
                            }

                            val metinY = o.cubukUstY - o.etiketSonucu.size.height - 6.dp.toPx()
                            val yaziAlfa = if (secimVar && !secili) 0.65f else 1f
                            drawText(
                                textLayoutResult = o.etiketSonucu,
                                color = (if (secili) safBeyaz else birincilMetin).copy(alpha = yaziAlfa),
                                topLeft = Offset(o.cubukSolX, metinY),
                            )
                            drawText(
                                textLayoutResult = o.degerSonucu,
                                color = (if (secili) DudukHltvColors.StarGold else ikincilMetin).copy(alpha = yaziAlfa),
                                topLeft = Offset(
                                    x = size.width - o.cubukSolX - o.degerSonucu.size.width,
                                    y = metinY + (o.etiketSonucu.size.height - o.degerSonucu.size.height) / 2f,
                                ),
                            )

                            drawRoundRect(
                                color = izZemin,
                                topLeft = Offset(o.cubukSolX, o.cubukUstY),
                                size = Size(o.cubukMaksGenislik, o.cubukYuksekligi),
                                cornerRadius = kose,
                            )

                            val dolguGen = (o.cubukMaksGenislik * o.oran * p)
                                .coerceAtLeast(if (o.veri.deger > 0 && p > 0f) 4.dp.toPx() * p else 0f)
                            if (dolguGen > 0f) {
                                val cubukRengi = if (secimVar && !secili) o.renk.copy(alpha = 0.4f) else o.renk
                                drawRoundRect(
                                    color = cubukRengi,
                                    topLeft = Offset(o.cubukSolX, o.cubukUstY),
                                    size = Size(dolguGen, o.cubukYuksekligi),
                                    cornerRadius = kose,
                                )
                            }

                            if (o.indeks < olcumler.lastIndex) {
                                val ayiriciY = o.satirUstY + o.satirYuksekligi
                                drawLine(
                                    color = ayiriciRenk,
                                    start = Offset(o.cubukSolX, ayiriciY),
                                    end = Offset(size.width - o.cubukSolX, ayiriciY),
                                    strokeWidth = 1.dp.toPx(),
                                )
                            }
                        }
                    }
                },
        )

        val aktifSeciliIndeks = seciliIndeks
        if (seciliCubuk != null && aktifSeciliIndeks != null) {
            val renk = seciliCubuk.renk ?: DudukGrafikPaleti.renkAl(aktifSeciliIndeks, seciliCubuk.digerMi)
            GrafikSecimBilgiSeridi(
                baslik = seciliCubuk.etiket,
                deger = "${seciliCubuk.deger} $birimEtiketi (%${seciliCubuk.yuzde})",
                renk = renk,
                altAciklama = if (seciliCubuk.digerMi) "İlk 8 dışındaki salonların toplamı" else null,
            )
        }
    }
}

// ===========================================================================
// 3) Aylık (ve Günlük) Sütun Grafik
// ===========================================================================

private data class SutunOlcumu(
    val indeks: Int,
    val veri: GrafikSutunVerisi,
    val slotSolX: Float,
    val slotGenislik: Float,
    val cubukSolX: Float,
    val cubukGenislik: Float,
    val oran: Float,
    val ikincilOran: Float,
    val kisaEtiketSonucu: TextLayoutResult,
    val degerSonucu: TextLayoutResult?,
)

/**
 * Ölçümü [drawWithCache] ile önbelleklenen, tek [Animatable] spring animasyonlu dikey sütun grafiği.
 * Sezon aylık dağılımı (Eylül–Haziran) ve haftanın günü dağılımı için ortak bileşen olarak çalışır.
 * Sütuna dokunulduğunda sütun vurgulanır ve değer etiketi kartı açılır.
 */
@Composable
fun DudukAylikSutunGrafik(
    sutunlar: List<GrafikSutunVerisi>,
    erisimBasligi: String,
    modifier: Modifier = Modifier,
    grafikYuksekligi: Dp = 168.dp,
    birimEtiketi: String = "maç",
    ikincilSeriGoster: Boolean = true,
) {
    if (sutunlar.isEmpty()) return

    val maksDeger = remember(sutunlar) {
        (sutunlar.maxOfOrNull { it.toplam } ?: 1).coerceAtLeast(1)
    }
    val enYogunIndeks = remember(sutunlar) {
        val enYuksek = sutunlar.maxOfOrNull { it.toplam } ?: 0
        if (enYuksek > 0) sutunlar.indexOfFirst { it.toplam == enYuksek } else -1
    }
    var seciliIndeks by remember(sutunlar) { mutableStateOf<Int?>(null) }
    val buyume = rememberGrafikBuyumeAnimasyonu(sutunlar)
    val textMeasurer = rememberTextMeasurer()

    val seciliSutun = seciliIndeks?.let { sutunlar.getOrNull(it) }
    val erisimOzeti = remember(erisimBasligi, sutunlar, seciliSutun, birimEtiketi) {
        val ozet = sutunlar.joinToString(", ") { "${it.uzunEtiket}: ${it.toplam} $birimEtiketi" }
        val secim = seciliSutun?.let {
            " Seçili: ${it.uzunEtiket}, ${it.toplam} $birimEtiketi."
        }.orEmpty()
        "$erisimBasligi: $ozet.$secim"
    }

    val degerStili = DudukHltvType.BadgeMicro
    val eksenStili = DudukHltvType.Caption10

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(grafikYuksekligi)
                .semantics {
                    role = Role.Image
                    contentDescription = erisimOzeti
                }
                .pointerInput(sutunlar) {
                    detectTapGestures { dokunma ->
                        val solPay = 4.dp.toPx()
                        val sagPay = 4.dp.toPx()
                        val icGen = (size.width - solPay - sagPay).coerceAtLeast(1f)
                        val slot = icGen / sutunlar.size.coerceAtLeast(1)
                        val indeks = ((dokunma.x - solPay) / slot).toInt().coerceIn(0, sutunlar.lastIndex)
                        seciliIndeks = if (seciliIndeks == indeks) null else indeks
                    }
                }
                .drawWithCache {
                    val ustBosluk = 22.dp.toPx()
                    val altEtiketBosluk = 24.dp.toPx()
                    val tabanY = (size.height - altEtiketBosluk).coerceAtLeast(ustBosluk + 10f)
                    val kullanilabilirYuk = (tabanY - ustBosluk).coerceAtLeast(8f)
                    val solPay = 4.dp.toPx()
                    val sagPay = 4.dp.toPx()
                    val icGen = (size.width - solPay - sagPay).coerceAtLeast(1f)
                    val slotGen = icGen / sutunlar.size.coerceAtLeast(1)
                    val cubukGen = (slotGen * 0.54f).coerceIn(8.dp.toPx(), 26.dp.toPx())
                    val kose = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    val secimKose = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                    val gridRenk = DudukHltvColors.ListDivider
                    val tabanRenk = DudukHltvColors.BorderLevel2
                    val seciliZemin = DudukHltvColors.SelectedRowBg
                    val normalRenk = DudukHltvColors.BrandBlue
                    val zirveRenk = DudukHltvColors.LinkCyan
                    val ikincilRenk = DudukHltvColors.StarGold
                    val safBeyaz = DudukHltvColors.TextPureWhite
                    val ikincilMetin = DudukHltvColors.TextSecondary

                    val gridYs = (1..2).map { adim ->
                        tabanY - kullanilabilirYuk * (adim / 2f)
                    }

                    val olcumler = sutunlar.mapIndexed { idx, veri ->
                        val slotSol = solPay + slotGen * idx
                        val cubukSol = slotSol + (slotGen - cubukGen) / 2f
                        val oran = (veri.toplam.toFloat() / maksDeger.toFloat()).coerceIn(0f, 1f)
                        val ikincilOran = if (veri.toplam > 0) {
                            (veri.ikincilDeger.toFloat() / veri.toplam.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        val kisaSonuc = textMeasurer.measure(
                            text = veri.kisaEtiket,
                            style = eksenStili,
                            maxLines = 1,
                        )
                        val degerSonuc = if (veri.toplam > 0) {
                            textMeasurer.measure(
                                text = "${veri.toplam}",
                                style = degerStili,
                                maxLines = 1,
                            )
                        } else {
                            null
                        }
                        SutunOlcumu(
                            indeks = idx,
                            veri = veri,
                            slotSolX = slotSol,
                            slotGenislik = slotGen,
                            cubukSolX = cubukSol,
                            cubukGenislik = cubukGen,
                            oran = oran,
                            ikincilOran = ikincilOran,
                            kisaEtiketSonucu = kisaSonuc,
                            degerSonucu = degerSonuc,
                        )
                    }

                    onDrawBehind {
                        val p = buyume.value.coerceIn(0f, 1f)
                        val secimVar = seciliIndeks != null

                        for (gy in gridYs) {
                            drawLine(
                                color = gridRenk,
                                start = Offset(solPay, gy),
                                end = Offset(size.width - sagPay, gy),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                        drawLine(
                            color = tabanRenk,
                            start = Offset(solPay, tabanY),
                            end = Offset(size.width - sagPay, tabanY),
                            strokeWidth = 1.dp.toPx(),
                        )

                        val degerAlfa = ((p - 0.6f) / 0.4f).coerceIn(0f, 1f)

                        for (o in olcumler) {
                            val secili = seciliIndeks == o.indeks
                            val zirve = o.indeks == enYogunIndeks

                            if (secili) {
                                drawRoundRect(
                                    color = seciliZemin,
                                    topLeft = Offset(o.slotSolX + 1.dp.toPx(), 0f),
                                    size = Size((o.slotGenislik - 2.dp.toPx()).coerceAtLeast(1f), size.height),
                                    cornerRadius = secimKose,
                                )
                            }

                            val yukseklik = if (o.veri.toplam > 0) {
                                (kullanilabilirYuk * o.oran * p).coerceAtLeast(4.dp.toPx() * p)
                            } else {
                                0f
                            }
                            val cubukUstY = tabanY - yukseklik
                            val alfa = if (secimVar && !secili) 0.40f else 1f

                            if (yukseklik > 0f) {
                                val anaRenk = if (secili || zirve) zirveRenk else normalRenk
                                drawRoundRect(
                                    color = anaRenk.copy(alpha = alfa),
                                    topLeft = Offset(o.cubukSolX, cubukUstY),
                                    size = Size(o.cubukGenislik, yukseklik),
                                    cornerRadius = kose,
                                )

                                if (ikincilSeriGoster && o.veri.ikincilDeger > 0) {
                                    val ikincilYuk = (yukseklik * o.ikincilOran).coerceAtLeast(3.dp.toPx() * p)
                                    drawRoundRect(
                                        color = ikincilRenk.copy(alpha = alfa),
                                        topLeft = Offset(o.cubukSolX, cubukUstY),
                                        size = Size(o.cubukGenislik, ikincilYuk),
                                        cornerRadius = kose,
                                    )
                                }
                            }

                            val degerSonuc = o.degerSonucu
                            if (degerSonuc != null && (degerAlfa > 0.01f || secili)) {
                                val etiketAlfa = if (secili) maxOf(degerAlfa, 0.85f) else degerAlfa * alfa
                                val x = (o.slotSolX + (o.slotGenislik - degerSonuc.size.width) / 2f)
                                    .coerceIn(0f, (size.width - degerSonuc.size.width).coerceAtLeast(0f))
                                val y = (cubukUstY - degerSonuc.size.height - 3.dp.toPx()).coerceAtLeast(0f)
                                drawText(
                                    textLayoutResult = degerSonuc,
                                    color = (if (secili) ikincilRenk else safBeyaz).copy(alpha = etiketAlfa),
                                    topLeft = Offset(x, y),
                                )
                            }

                            val eksenX = (o.slotSolX + (o.slotGenislik - o.kisaEtiketSonucu.size.width) / 2f)
                                .coerceIn(0f, (size.width - o.kisaEtiketSonucu.size.width).coerceAtLeast(0f))
                            val eksenY = tabanY + 5.dp.toPx()
                            val eksenRenk = when {
                                secili -> ikincilRenk
                                zirve -> zirveRenk
                                else -> ikincilMetin
                            }
                            drawText(
                                textLayoutResult = o.kisaEtiketSonucu,
                                color = eksenRenk,
                                topLeft = Offset(eksenX, eksenY),
                            )
                        }
                    }
                },
        )

        val gosterilecekSutun = seciliSutun ?: sutunlar.getOrNull(enYogunIndeks)
        if (gosterilecekSutun != null) {
            val secimModu = seciliSutun != null
            val altMetin = if (ikincilSeriGoster && (gosterilecekSutun.birincilDeger > 0 || gosterilecekSutun.ikincilDeger > 0)) {
                "${gosterilecekSutun.birincilDeger} ${gosterilecekSutun.birincilEtiket} · ${gosterilecekSutun.ikincilDeger} ${gosterilecekSutun.ikincilEtiket}"
            } else {
                if (secimModu) "Seçili dönem" else "En yoğun dönem"
            }
            GrafikSecimBilgiSeridi(
                baslik = gosterilecekSutun.uzunEtiket,
                deger = "${gosterilecekSutun.toplam} $birimEtiketi",
                renk = if (secimModu) DudukHltvColors.StarGold else DudukHltvColors.LinkCyan,
                altAciklama = altMetin,
            )
        }

        if (ikincilSeriGoster && sutunlar.any { it.ikincilDeger > 0 }) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xl),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GrafikRenkAciklamasi(renk = DudukHltvColors.BrandBlue, etiket = "Hakem")
                GrafikRenkAciklamasi(renk = DudukHltvColors.StarGold, etiket = "Masa")
                GrafikRenkAciklamasi(renk = DudukHltvColors.LinkCyan, etiket = "En Yoğun")
            }
        }
    }
}

@Composable
private fun GrafikSecimBilgiSeridi(
    baslik: String,
    deger: String,
    renk: Color,
    altAciklama: String? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = DudukShape.Small,
        color = DudukHltvColors.SurfaceLevel2,
        border = BorderStroke(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
            ) {
                Box(
                    modifier = Modifier
                        .size(DudukSpacing.sm)
                        .clip(DudukShape.Pill)
                        .background(renk),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = baslik,
                        style = DudukHltvType.BodyMediumBold13,
                        color = DudukHltvColors.TextPureWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!altAciklama.isNullOrBlank()) {
                        Text(
                            text = altAciklama,
                            style = DudukHltvType.Caption10,
                            color = DudukHltvColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.width(DudukSpacing.md))
            Text(
                text = deger,
                style = DudukHltvType.Numeric13,
                color = renk,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun GrafikRenkAciklamasi(renk: Color, etiket: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
    ) {
        Box(
            modifier = Modifier
                .size(DudukSpacing.sm)
                .clip(DudukShape.Micro)
                .background(renk),
        )
        Text(
            text = etiket,
            style = DudukHltvType.Caption10,
            color = DudukHltvColors.TextSecondary,
        )
    }
}
