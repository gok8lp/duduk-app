package com.flugel.duduk.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.domain.PaylasimKarti
import com.flugel.duduk.domain.PaylasimKartiOlusturucu
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import com.flugel.duduk.ui.theme.DudukTheme
import com.flugel.duduk.ui.theme.DudukType

const val PAYLASIM_KARTI_EN_PX = 1080
const val PAYLASIM_KARTI_BOY_PX = 1350
const val PAYLASIM_KARTI_ORANI = PAYLASIM_KARTI_EN_PX.toFloat() / PAYLASIM_KARTI_BOY_PX.toFloat()

/**
 * 1080×1350 (4:5 Instagram) oranında maç paylaşım kartı.
 * Tüm renk, ölçü, şekil ve tipografi [com.flugel.duduk.ui.theme] token'larından okunur.
 */
@Composable
fun PaylasimKartiGorunumu(
    kart: PaylasimKarti,
    modifier: Modifier = Modifier,
    takimLogosu: @Composable (takimAdi: String, logoUrl: String?, boyut: Dp) -> Unit = { takimAdi, logoUrl, boyut ->
        TakimLogosu(takimAdi = takimAdi, logoUrl = logoUrl, boyut = boyut)
    },
) {
    val kartZemini = Brush.linearGradient(
        colors = listOf(
            DudukHltvColors.SelectedRowBg,
            DudukHltvColors.BgPrimary,
            DudukHltvColors.BgHeaderDivider,
        ),
    )
    val ustSeritGradyani = Brush.horizontalGradient(
        colors = listOf(
            DudukHltvColors.BrandBlue,
            DudukHltvColors.LinkCyan,
            DudukHltvColors.StarGold,
        ),
    )
    val sahaCizgiRengi = DudukHltvColors.GlassBorderLight
    val sahaParlamaRengi = DudukHltvColors.LinkCyan.copy(alpha = 0.08f)

    Box(
        modifier = modifier
            .aspectRatio(PAYLASIM_KARTI_ORANI)
            .clip(DudukShape.Medium)
            .background(kartZemini)
            .border(
                width = DudukDimens.cardBorderWidth,
                color = DudukHltvColors.GlassBorderStrong,
                shape = DudukShape.Medium,
            )
            .drawBehind {
                val cizgiKalinligi = DudukDimens.dividerThickness.toPx()
                val merkez = Offset(size.width / 2f, size.height * 0.44f)
                drawCircle(
                    color = sahaParlamaRengi,
                    radius = size.width * 0.48f,
                    center = Offset(size.width * 0.5f, size.height * 0.34f),
                )
                drawCircle(
                    color = sahaCizgiRengi,
                    radius = size.width * 0.30f,
                    center = merkez,
                    style = Stroke(width = cizgiKalinligi),
                )
                drawLine(
                    color = sahaCizgiRengi,
                    start = Offset(0f, merkez.y),
                    end = Offset(size.width, merkez.y),
                    strokeWidth = cizgiKalinligi,
                )
            },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Üst vurgu şeridi
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DudukSpacing.xs)
                    .background(ustSeritGradyani),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = DudukSpacing.xxl, vertical = DudukSpacing.xl),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // 1. Üst bilgi: Başlık rozeti + Rol rozeti + Lig
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DudukRozet(
                            metin = kart.baslik,
                            tur = if (kart.skorVarMi) DudukRozetTuru.BASARI else DudukRozetTuru.VURGU,
                        )
                        if (!kart.rol.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .clip(DudukShape.ExtraSmall)
                                    .background(DudukHltvColors.MajorBadgeBg)
                                    .border(
                                        width = DudukDimens.cardBorderWidth,
                                        color = DudukHltvColors.MajorBadgeText.copy(alpha = 0.35f),
                                        shape = DudukShape.ExtraSmall,
                                    )
                                    .padding(horizontal = DudukSpacing.sm, vertical = DudukSpacing.xxs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Sports,
                                    contentDescription = null,
                                    tint = DudukHltvColors.MajorBadgeText,
                                    modifier = Modifier.size(DudukDimens.rowIcon),
                                )
                                Text(
                                    text = kart.rol,
                                    style = DudukHltvType.BadgeMicro,
                                    color = DudukHltvColors.MajorBadgeText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (kart.lig.isNotBlank()) {
                        Text(
                            text = kart.lig,
                            style = DudukType.Subhead.copy(fontWeight = FontWeight.SemiBold),
                            color = DudukHltvColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // 2. Orta alan: Takımlar + Büyük Tabular Skor / Saat
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DudukShape.Medium)
                        .background(DudukHltvColors.SurfaceLevel1.copy(alpha = 0.84f))
                        .border(
                            width = DudukDimens.cardBorderWidth,
                            color = DudukHltvColors.BorderLevel2,
                            shape = DudukShape.Medium,
                        )
                        .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                        verticalAlignment = Alignment.Top,
                    ) {
                        PaylasimTakimBloku(
                            takimAdi = kart.evTakim,
                            logoUrl = kart.evLogoUrl,
                            siraBilgisi = kart.evSiraBilgisi,
                            tarafEtiketi = "EV",
                            tarafRengi = DudukHltvColors.HomeSideBlue,
                            takimLogosu = takimLogosu,
                            modifier = Modifier.weight(1f),
                        )

                        Box(
                            modifier = Modifier
                                .padding(top = DudukSpacing.xl)
                                .clip(DudukShape.Pill)
                                .background(DudukHltvColors.SurfaceLevel3)
                                .padding(horizontal = DudukSpacing.sm, vertical = DudukSpacing.xxs),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "VS",
                                style = DudukHltvType.BadgeMicro,
                                color = DudukHltvColors.TextSecondary,
                            )
                        }

                        PaylasimTakimBloku(
                            takimAdi = kart.deplasmanTakim,
                            logoUrl = kart.deplasmanLogoUrl,
                            siraBilgisi = kart.deplasmanSiraBilgisi,
                            tarafEtiketi = "DEP",
                            tarafRengi = DudukHltvColors.AwaySideGold,
                            takimLogosu = takimLogosu,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    DudukAyirici(renk = DudukHltvColors.ListDivider)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                    ) {
                        Text(
                            text = kart.ortaDegerMetni,
                            style = DudukHltvType.DisplayStat44,
                            color = if (kart.skorVarMi) DudukHltvColors.TextPureWhite else DudukHltvColors.LinkCyan,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                        )

                        val altDurum = kart.durumEtiketi ?: "HAVA ATIŞI"
                        DudukRozet(
                            metin = altDurum,
                            tur = when {
                                kart.hukmen -> DudukRozetTuru.OZEL
                                kart.skorVarMi -> DudukRozetTuru.NOTR
                                else -> DudukRozetTuru.VURGU
                            },
                        )
                    }
                }

                // 3. Alt bilgi: Tarih, saat, salon ve Düdük imzası
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(DudukSpacing.base),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(DudukShape.Small)
                            .background(DudukHltvColors.SurfaceLevel2.copy(alpha = 0.72f))
                            .border(
                                width = DudukDimens.cardBorderWidth,
                                color = DudukHltvColors.BorderLevel1,
                                shape = DudukShape.Small,
                            )
                            .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
                        verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                    ) {
                        if (kart.tarihMetni.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = DudukHltvColors.LinkCyan,
                                    modifier = Modifier.size(DudukDimens.rowIcon),
                                )
                                Text(
                                    text = kart.tarihMetni,
                                    style = DudukType.Footnote.copy(fontWeight = FontWeight.SemiBold),
                                    color = DudukHltvColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (kart.skorVarMi && kart.saat.isNotBlank()) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccessTime,
                                        contentDescription = null,
                                        tint = DudukHltvColors.TextSecondary,
                                        modifier = Modifier.size(DudukDimens.rowIcon),
                                    )
                                    Text(
                                        text = kart.saat,
                                        style = DudukHltvType.Numeric13,
                                        color = DudukHltvColors.TextSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        if (kart.salon.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = DudukHltvColors.StarGold,
                                    modifier = Modifier.size(DudukDimens.rowIcon),
                                )
                                Text(
                                    text = kart.salon,
                                    style = DudukType.Footnote,
                                    color = DudukHltvColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    DudukAyirici(renk = DudukHltvColors.BorderSubtle)

                    // Düdük imzası + hashtag
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(DudukDimens.navIconSize)
                                    .clip(DudukShape.ExtraSmall)
                                    .background(DudukHltvColors.BrandBlue),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SportsBasketball,
                                    contentDescription = null,
                                    tint = DudukHltvColors.TextPureWhite,
                                    modifier = Modifier.size(DudukDimens.rowIcon),
                                )
                            }
                            Text(
                                text = "Düdük",
                                style = DudukType.Headline,
                                color = DudukHltvColors.TextPureWhite,
                                maxLines = 1,
                            )
                        }

                        Spacer(Modifier.width(DudukSpacing.sm))

                        Text(
                            text = kart.altMetin,
                            style = DudukType.Caption2,
                            color = DudukHltvColors.LinkCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaylasimTakimBloku(
    takimAdi: String,
    logoUrl: String?,
    siraBilgisi: String?,
    tarafEtiketi: String,
    tarafRengi: androidx.compose.ui.graphics.Color,
    takimLogosu: @Composable (takimAdi: String, logoUrl: String?, boyut: Dp) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
    ) {
        Box(
            modifier = Modifier
                .clip(DudukShape.ExtraSmall)
                .background(tarafRengi.copy(alpha = 0.18f))
                .padding(horizontal = DudukSpacing.sm, vertical = DudukSpacing.xxs),
        ) {
            Text(
                text = tarafEtiketi,
                style = DudukHltvType.BadgeMicro,
                color = tarafRengi,
                maxLines = 1,
            )
        }

        takimLogosu(takimAdi, logoUrl, DudukDimens.teamLogoDetail)

        Text(
            text = takimAdi,
            style = DudukType.Subhead.copy(fontWeight = FontWeight.SemiBold),
            color = DudukHltvColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )

        if (!siraBilgisi.isNullOrBlank()) {
            Text(
                text = siraBilgisi,
                style = DudukHltvType.Numeric13,
                color = DudukHltvColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PaylasimKartiSkorluOnizleme() {
    val ornekMac = ArsivMaci(
        anahtar = "ANK-ABEL-2026-099|2026-11-23|19:30",
        matchNumber = "ANK-ABEL-2026-099",
        matchType = "BÖLGE",
        date = "2026-11-23",
        time = "19:30",
        hall = "ANKARA SPOR SALONU KÜÇÜK",
        league = "BÜYÜK ERKEK A",
        grup = "A",
        teamA = "ÇANKAYA ÜNİVERSİTESİ SK",
        teamB = "ANKARA DSİ SK",
        hakemler = listOf("AHMET GÖKALP GÖKSU", "HAKEM 001"),
        skor = Skor(ev = 78, deplasman = 72, kaynak = "tbf"),
    )
    val kart = PaylasimKartiOlusturucu.olustur(
        mac = ornekMac,
        kullaniciAdi = "AHMET GÖKALP GÖKSU",
    )
    DudukTheme {
        Box(
            modifier = Modifier
                .background(DudukHltvColors.BgPrimary)
                .padding(DudukSpacing.xl),
        ) {
            PaylasimKartiGorunumu(
                kart = kart,
                modifier = Modifier.widthIn(max = DudukDimens.dialogMaxWidth).fillMaxWidth(),
            )
        }
    }
}
