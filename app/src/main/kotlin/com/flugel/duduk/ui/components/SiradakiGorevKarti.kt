package com.flugel.duduk.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.domain.SiradakiGorev
import com.flugel.duduk.domain.SiradakiGorevHesaplayici
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukMotion
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import kotlinx.coroutines.delay
import java.time.LocalDateTime

/**
 * Maçlarım sekmesinin en üstündeki "Sıradaki görev" kahraman kartı.
 *
 * - Üstte tarih etiketi hapı ("Bugün", "Yarın", ...) ve dakikada bir yalnız kendi metin düğümünü
 *   yenileyen canlı geri sayım sayacı ([CanliGeriSayimHapi]).
 * - İki takım ([TakimLogosu] ile ayrılmış alan), saat/tarih, salon/lig/rol ve aynı gün çoklu görev özeti.
 * - Üç eylem düğmesi: "Yol tarifi", "Takvime ekle", "Ayrıntı"; basma ölçeği ([dudukTiklanabilir]) ve
 *   zıplamasız minimum yükseklik ([DudukDimens] + [DudukSpacing]).
 * - [yukleniyor] true ve [gorev] null ise iskelet, [gorev] null ise kompakt boş durum gösterir.
 */
@Composable
fun SiradakiGorevKarti(
    gorev: SiradakiGorev?,
    takimLogolari: Map<String, String>,
    yukleniyor: Boolean,
    yolTarifiTiklandi: (ArsivMaci) -> Unit,
    takvimeEkleTiklandi: (ArsivMaci) -> Unit,
    ayrintiTiklandi: (ArsivMaci) -> Unit,
    modifier: Modifier = Modifier,
) {
    val kartMinYukseklik =
        DudukDimens.featuredCardHeight + DudukDimens.featuredCardHeight + DudukSpacing.xxxl

    when {
        yukleniyor && gorev == null -> {
            SiradakiGorevIskeleti(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = kartMinYukseklik),
            )
        }
        gorev == null -> {
            SiradakiGorevBosDurum(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = DudukDimens.listRowMatchHeight),
            )
        }
        else -> {
            SiradakiGorevDoluKart(
                gorev = gorev,
                takimLogolari = takimLogolari,
                yolTarifiTiklandi = yolTarifiTiklandi,
                takvimeEkleTiklandi = takvimeEkleTiklandi,
                ayrintiTiklandi = ayrintiTiklandi,
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = kartMinYukseklik),
            )
        }
    }
}

@Composable
private fun SiradakiGorevDoluKart(
    gorev: SiradakiGorev,
    takimLogolari: Map<String, String>,
    yolTarifiTiklandi: (ArsivMaci) -> Unit,
    takvimeEkleTiklandi: (ArsivMaci) -> Unit,
    ayrintiTiklandi: (ArsivMaci) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mac = gorev.mac
    val bugunMu = gorev.kalanGun == 0

    Column(
        modifier = modifier
            .clip(DudukShape.Medium)
            .background(DudukHltvColors.SurfaceLevel1)
            .border(
                width = if (bugunMu || gorev.suruyorMu) DudukDimens.selectedBorderWidth else DudukDimens.cardBorderWidth,
                color = if (bugunMu || gorev.suruyorMu) DudukHltvColors.BrandBlue else DudukHltvColors.BorderLevel1,
                shape = DudukShape.Medium,
            )
            .dudukTiklanabilir { ayrintiTiklandi(mac) }
            .padding(DudukSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.base),
    ) {
        // 1. Üst satır: Sıradaki görev tarih etiketi hapı + çoklu görev bilgisi + canlı geri sayım
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SiradakiDurumHapi(
                    metin = gorev.tarihEtiketi,
                    zeminRengi = if (bugunMu) DudukHltvColors.BrandBlue else DudukHltvColors.LinkCyanBg,
                    metinRengi = if (bugunMu) DudukHltvColors.TextPureWhite else DudukHltvColors.LinkCyan,
                )
                if (gorev.gununToplamGorevSayisi > 1) {
                    SiradakiDurumHapi(
                        metin = "${gorev.gununToplamGorevSayisi} görev",
                        zeminRengi = DudukHltvColors.MajorBadgeBg,
                        metinRengi = DudukHltvColors.MajorBadgeText,
                    )
                }
            }

            Spacer(Modifier.width(DudukSpacing.sm))

            CanliGeriSayimHapi(
                macZamani = gorev.macZamani,
                yedekMetin = gorev.geriSayimMetni,
            )
        }

        // 2. Orta blok: Ev sahibi — Saat/Maç türü — Deplasman
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TakimKahramanSutunu(
                takimAdi = mac.teamA,
                logoUrl = takimLogolari[mac.teamA],
                hiza = Alignment.Start,
                modifier = Modifier.weight(1f),
            )

            Column(
                modifier = Modifier.padding(horizontal = DudukSpacing.base),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = mac.time.ifBlank { "--:--" },
                    style = DudukHltvType.TitleStat20,
                    color = DudukHltvColors.TextPureWhite,
                    maxLines = 1,
                )
                Spacer(Modifier.height(DudukSpacing.xxs))
                Text(
                    text = kisaTarih(mac.date),
                    style = MaterialTheme.typography.labelSmall,
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                )
            }

            TakimKahramanSutunu(
                takimAdi = mac.teamB,
                logoUrl = takimLogolari[mac.teamB],
                hiza = Alignment.End,
                modifier = Modifier.weight(1f),
            )
        }

        HorizontalDivider(
            thickness = DudukDimens.dividerThickness,
            color = DudukHltvColors.ListDivider,
        )

        // 3. Alt bilgi: Salon + Rol rozeti ve Lig/Grup + aynı gün diğer saatler
        Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = DudukHltvColors.LinkCyan,
                        modifier = Modifier.size(DudukDimens.rowIcon),
                    )
                    Spacer(Modifier.width(DudukSpacing.xs))
                    Text(
                        text = mac.hall.ifBlank { "Salon belirtilmedi" },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = DudukHltvColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.width(DudukSpacing.sm))

                Box(
                    modifier = Modifier
                        .clip(DudukShape.ExtraSmall)
                        .background(DudukHltvColors.MajorBadgeBg)
                        .padding(horizontal = DudukSpacing.sm, vertical = DudukSpacing.xxs),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = gorev.rolEtiketi,
                        style = DudukHltvType.BadgeMicro,
                        color = DudukHltvColors.MajorBadgeText,
                        maxLines = 1,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val ligMetni = buildString {
                    append(mac.league.ifBlank { mac.matchType }.ifBlank { "Ankara Basketbol" })
                    if (!mac.grup.isNullOrBlank()) append(" · Grup ${mac.grup}")
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sports,
                        contentDescription = null,
                        tint = DudukHltvColors.TextSecondary,
                        modifier = Modifier.size(DudukDimens.rowIcon),
                    )
                    Spacer(Modifier.width(DudukSpacing.xs))
                    Text(
                        text = ligMetni,
                        style = MaterialTheme.typography.labelMedium,
                        color = DudukHltvColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (gorev.ayniGunkuDigerMaclar.isNotEmpty()) {
                    val digerSaatler = gorev.ayniGunkuDigerMaclar
                        .mapNotNull { it.time.takeIf(String::isNotBlank) }
                        .joinToString(", ")
                    if (digerSaatler.isNotEmpty()) {
                        Spacer(Modifier.width(DudukSpacing.sm))
                        Text(
                            text = "Diğer: $digerSaatler",
                            style = DudukHltvType.Numeric13,
                            color = DudukHltvColors.LinkCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // 4. Eylem düğmeleri: Yol tarifi · Takvime ekle · Ayrıntı
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KahramanEylemDugmesi(
                etiket = "Yol tarifi",
                ikon = Icons.Outlined.Directions,
                birincil = false,
                tiklandi = { yolTarifiTiklandi(mac) },
                modifier = Modifier.weight(1.05f),
            )
            KahramanEylemDugmesi(
                etiket = "Takvime ekle",
                ikon = Icons.Outlined.EventAvailable,
                birincil = false,
                tiklandi = { takvimeEkleTiklandi(mac) },
                modifier = Modifier.weight(1.25f),
            )
            KahramanEylemDugmesi(
                etiket = "Ayrıntı",
                ikon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                birincil = true,
                tiklandi = { ayrintiTiklandi(mac) },
                modifier = Modifier.weight(0.90f),
            )
        }
    }
}

/**
 * Dakikada bir güncellenen geri sayım hapı.
 * [produceState] yalnızca bu küçük @Composable içinde okunduğu için saniye/dakika tiklerinde
 * kahraman kartının geri kalanı yeniden compose edilmez.
 */
@Composable
private fun CanliGeriSayimHapi(
    macZamani: LocalDateTime,
    yedekMetin: String,
    modifier: Modifier = Modifier,
) {
    val simdiDakika by produceState(
        initialValue = LocalDateTime.now(SiradakiGorevHesaplayici.TR_SAAT_DILIMI),
        key1 = macZamani,
    ) {
        while (true) {
            val suAn = LocalDateTime.now(SiradakiGorevHesaplayici.TR_SAAT_DILIMI)
            value = suAn
            val sonrakiDakikaSaniye = (60 - suAn.second).coerceIn(1, 60)
            delay(sonrakiDakikaSaniye * 1000L)
        }
    }

    val metin = SiradakiGorevHesaplayici.geriSayimMetni(macZamani, simdiDakika) ?: yedekMetin
    val suruyorMu = !simdiDakika.isBefore(macZamani)
    val zeminRengi = if (suruyorMu) DudukHltvColors.LiveBadgeBg else DudukHltvColors.SurfaceLevel3
    val metinRengi = if (suruyorMu) DudukHltvColors.TextPureWhite else DudukHltvColors.LinkCyan

    Row(
        modifier = modifier
            .then(if (suruyorMu) Modifier.canliRozetNabiz() else Modifier)
            .heightIn(min = DudukDimens.badgeHeight)
            .clip(DudukShape.Chip)
            .background(zeminRengi)
            .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
    ) {
        Icon(
            imageVector = Icons.Outlined.Schedule,
            contentDescription = null,
            tint = metinRengi,
            modifier = Modifier.size(DudukDimens.rowIcon),
        )
        Text(
            text = metin,
            style = DudukHltvType.Overline11,
            color = metinRengi,
            maxLines = 1,
        )
    }
}

@Composable
private fun SiradakiDurumHapi(
    metin: String,
    zeminRengi: Color,
    metinRengi: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = DudukDimens.badgeHeight)
            .clip(DudukShape.Chip)
            .background(zeminRengi)
            .padding(horizontal = DudukSpacing.base, vertical = DudukSpacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = metin,
            style = DudukHltvType.BadgeMicro,
            color = metinRengi,
            maxLines = 1,
        )
    }
}

@Composable
private fun TakimKahramanSutunu(
    takimAdi: String,
    logoUrl: String?,
    hiza: Alignment.Horizontal,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = hiza,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
    ) {
        TakimLogosu(
            takimAdi = takimAdi,
            logoUrl = logoUrl,
            boyut = DudukDimens.teamLogoRow,
        )
        Text(
            text = takimAdi.ifBlank { "—" },
            style = DudukHltvType.BodyMediumBold13,
            color = DudukHltvColors.TextPrimary,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (hiza == Alignment.End) TextAlign.End else TextAlign.Start,
        )
    }
}

@Composable
private fun KahramanEylemDugmesi(
    etiket: String,
    ikon: ImageVector,
    birincil: Boolean,
    tiklandi: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val zemin = if (birincil) DudukHltvColors.AccentBlue else DudukHltvColors.SurfaceLevel2
    val kenar = if (birincil) DudukHltvColors.BrandBlue else DudukHltvColors.BorderLevel2
    val yaziRengi = if (birincil) DudukHltvColors.TextPureWhite else DudukHltvColors.TextPrimary

    Row(
        modifier = modifier
            .height(DudukDimens.buttonHeight)
            .clip(DudukShape.Small)
            .background(zemin)
            .border(DudukDimens.cardBorderWidth, kenar, DudukShape.Small)
            .dudukTiklanabilir(tiklandi = tiklandi)
            .padding(horizontal = DudukSpacing.xs),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = ikon,
            contentDescription = null,
            tint = yaziRengi,
            modifier = Modifier.size(DudukDimens.rowIcon),
        )
        Spacer(Modifier.width(DudukSpacing.xs))
        Text(
            text = etiket,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = yaziRengi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SiradakiGorevBosDurum(
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(DudukShape.Medium)
            .background(DudukHltvColors.SurfaceLevel1)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Medium)
            .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.base),
    ) {
        Box(
            modifier = Modifier
                .size(DudukDimens.teamLogoRow)
                .clip(CircleShape)
                .background(DudukHltvColors.SurfaceLevel2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.SportsBasketball,
                contentDescription = null,
                tint = DudukHltvColors.TextSecondary,
                modifier = Modifier.size(DudukDimens.navIconSize),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.xxs),
        ) {
            Text(
                text = "Yaklaşan görev yok",
                style = MaterialTheme.typography.titleSmall,
                color = DudukHltvColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Yeni bir atama geldiğinde sıradaki göreviniz burada görünecek.",
                style = MaterialTheme.typography.bodySmall,
                color = DudukHltvColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SiradakiGorevIskeleti(
    modifier: Modifier = Modifier,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val fazState: State<Float> = if (animasyonAcik) {
        val gecis = rememberInfiniteTransition(label = "siradakiIskelet")
        gecis.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = DudukMotion.ShimmerDurationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "siradakiShimmerFaz",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val pariltiMod = Modifier.drawBehind {
        drawRect(color = DudukHltvColors.SkeletonBase)
        if (animasyonAcik && size.width > 0f) {
            val faz = fazState.value
            val bant = size.width * 0.45f
            val bas = -bant + (size.width + bant * 2f) * faz
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        DudukHltvColors.SkeletonHighlight,
                        Color.Transparent,
                    ),
                    start = Offset(bas, 0f),
                    end = Offset(bas + bant, size.height),
                ),
            )
        }
    }

    Column(
        modifier = modifier
            .clip(DudukShape.Medium)
            .background(DudukHltvColors.SurfaceLevel1)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Medium)
            .padding(DudukSpacing.xl),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.28f)
                    .height(DudukDimens.badgeHeight)
                    .clip(DudukShape.Chip)
                    .then(pariltiMod),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.32f)
                    .height(DudukDimens.badgeHeight)
                    .clip(DudukShape.Chip)
                    .then(pariltiMod),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
            ) {
                Box(
                    modifier = Modifier
                        .size(DudukDimens.teamLogoRow)
                        .clip(CircleShape)
                        .then(pariltiMod),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(DudukSpacing.xl)
                        .clip(DudukShape.Micro)
                        .then(pariltiMod),
                )
            }
            Box(
                modifier = Modifier
                    .width(DudukDimens.teamLogoDetail)
                    .height(DudukSpacing.xxxl)
                    .clip(DudukShape.ExtraSmall)
                    .then(pariltiMod),
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
            ) {
                Box(
                    modifier = Modifier
                        .size(DudukDimens.teamLogoRow)
                        .clip(CircleShape)
                        .then(pariltiMod),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(DudukSpacing.xl)
                        .clip(DudukShape.Micro)
                        .then(pariltiMod),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .height(DudukSpacing.xl)
                .clip(DudukShape.Micro)
                .then(pariltiMod),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(DudukDimens.buttonHeight)
                        .clip(DudukShape.Small)
                        .then(pariltiMod),
                )
            }
        }
    }
}
