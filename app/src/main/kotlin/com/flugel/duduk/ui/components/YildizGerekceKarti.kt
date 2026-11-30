package com.flugel.duduk.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.flugel.duduk.domain.MacYildizi
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHareket
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import com.flugel.duduk.ui.theme.DudukTheme
import kotlin.math.roundToInt

/**
 * Maç ayrıntı ekranında "Neden N yıldız?" açıklamasını gösteren buzlu cam kart.
 * Yıldız göstergesi, yüzdelik dilim, veri güven çubuğu ve kısa gerekçe maddelerini içerir.
 */
@Composable
fun YildizGerekceKarti(
    macYildizi: MacYildizi,
    modifier: Modifier = Modifier,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val guvenOrani = macYildizi.guven.toFloat().coerceIn(0f, 1f)
    val guvenAnimasyonu by animateFloatAsState(
        targetValue = guvenOrani,
        animationSpec = if (animasyonAcik) {
            tween(durationMillis = DudukHareket.SURE_EKRAN_MS, easing = DudukHareket.EgriIos)
        } else {
            snap()
        },
        label = "yildizGuvenCubugu",
    )

    val guvenRengi = when {
        guvenOrani >= 0.65f -> DudukHltvColors.WinBarGreen
        guvenOrani >= 0.35f -> DudukHltvColors.StarGold
        else -> DudukHltvColors.AlertCoral
    }
    val baslikMetni = if (macYildizi.yildiz > 0) {
        "Neden ${macYildizi.yildiz} yıldız?"
    } else {
        "Neden yıldız yok?"
    }
    val yuzdeMetni = "Dilim %${macYildizi.yuzdelik.roundToInt()}"
    val puanMetni = "Puan ${macYildizi.puan.roundToInt()}/100"
    val guvenYuzdesi = (guvenOrani * 100f).roundToInt()

    DudukCamYuzey(
        modifier = modifier.fillMaxWidth(),
        sekil = DudukShape.Small,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DudukSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.base),
        ) {
            // Üst satır: Başlık + Yıldızlar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = baslikMetni,
                    style = DudukHltvType.SectionTitle16,
                    color = DudukHltvColors.TextPureWhite,
                )
                YildizGostergesi(
                    macYildizi = macYildizi,
                    renk = DudukHltvColors.StarGold,
                    boyut = 14.dp,
                    aralik = DudukSpacing.xxs,
                    bosYildizlariGoster = true,
                )
            }

            // Puan ve yüzdelik özet hapları
            Row(
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DudukRozet(
                    metin = yuzdeMetni,
                    tur = if (macYildizi.yildiz >= 4) DudukRozetTuru.OZEL else DudukRozetTuru.VURGU,
                )
                DudukRozet(
                    metin = puanMetni,
                    tur = DudukRozetTuru.NOTR,
                )
            }

            // Veri güven çubuğu
            Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Veri güveni",
                        style = DudukHltvType.BodyMedium13,
                        color = DudukHltvColors.TextSecondary,
                    )
                    Text(
                        text = "%$guvenYuzdesi",
                        style = DudukHltvType.Numeric13,
                        color = guvenRengi,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(DudukSpacing.sm)
                        .clip(DudukShape.Pill)
                        .background(DudukHltvColors.SurfaceMuted),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(guvenAnimasyonu.coerceAtLeast(0.03f))
                            .fillMaxHeight()
                            .clip(DudukShape.Pill)
                            .background(guvenRengi),
                    )
                }
            }

            HorizontalDivider(
                thickness = DudukDimens.dividerThickness,
                color = DudukHltvColors.GlassBorderLight,
            )

            // Gerekçe listesi
            val maddeler = macYildizi.gerekceler.ifEmpty {
                listOf("Temel lig ve maç bilgileri kullanıldı")
            }
            Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
                maddeler.forEach { gerekce ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(DudukSpacing.sm)
                                .clip(CircleShape)
                                .background(DudukHltvColors.LinkCyan),
                        )
                        Spacer(Modifier.width(DudukSpacing.md))
                        Text(
                            text = gerekce,
                            style = DudukHltvType.BodyMedium13,
                            fontWeight = FontWeight.Medium,
                            color = DudukHltvColors.TextPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun YildizGerekceKartiOnizleme() {
    DudukTheme {
        Box(
            modifier = Modifier
                .background(DudukHltvColors.BgPrimary)
                .padding(DudukSpacing.xl),
        ) {
            YildizGerekceKarti(
                macYildizi = MacYildizi(
                    yildiz = 4,
                    puan = 68.5,
                    yuzdelik = 86.0,
                    guven = 0.85,
                    gerekceler = listOf(
                        "Büyükler A kümesi",
                        "İlk 2 takım (#1 vs #2)",
                        "Son maç 3 sayı fark (71-68)",
                        "Play-Off",
                    ),
                    puanDurumuKullanildi = true,
                    sonKarsilasmaKullanildi = true,
                ),
            )
        }
    }
}
