package com.flugel.duduk.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.flugel.duduk.domain.AverajNoktasi
import com.flugel.duduk.domain.FormMacOgesi
import com.flugel.duduk.domain.MacSonucuTuru
import com.flugel.duduk.domain.PuanSirasiGecmisiNoktasi
import com.flugel.duduk.domain.RakipKarsilasmaOzeti
import com.flugel.duduk.domain.SahaAyrintisi
import com.flugel.duduk.domain.TakimAnalizi
import com.flugel.duduk.domain.TakimMacKaydi
import com.flugel.duduk.ui.components.DudukAyirici
import com.flugel.duduk.ui.components.DudukBosDurum
import com.flugel.duduk.ui.components.DudukCamYuzey
import com.flugel.duduk.ui.components.DudukCip
import com.flugel.duduk.ui.components.DudukGecisler.sekmeGecisi
import com.flugel.duduk.ui.components.DudukKart
import com.flugel.duduk.ui.components.DudukKaydirmaIzleyici
import com.flugel.duduk.ui.components.DudukRozet
import com.flugel.duduk.ui.components.DudukRozetTuru
import com.flugel.duduk.ui.components.DudukSekmeSeridi
import com.flugel.duduk.ui.components.DudukUstCubuk
import com.flugel.duduk.ui.components.DudukUstYazi
import com.flugel.duduk.ui.components.LocalDudukIcerikBoslugu
import com.flugel.duduk.ui.components.TakimLogosu
import com.flugel.duduk.ui.components.dudukTiklanabilir
import com.flugel.duduk.ui.components.ilkGirisAnimasyonu
import com.flugel.duduk.ui.components.rememberAnimasyonlarAcikMi
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHareket
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import java.util.Locale
import kotlin.math.abs

enum class TakimAnalizSekmesi(val baslik: String) {
    GENEL("Genel"),
    MACLAR("Maçlar"),
    ISTATISTIK("İstatistik"),
    HAKEMLI_MACLAR("Hakemli maçlar"),
}

/**
 * HLTV Team / Player profili düzenine karşılık gelen Takım Analiz ekranı:
 * - Başlık kartı: takım adı, logo, lig/küme/grup, puan sırası, G-M ve temel ortalamalar
 * - Alt çizgili HLTV sekmeleri: Genel · Maçlar · İstatistik · Hakemli maçlar
 * - Form (son 5, renkli çipler), Ev/Deplasman ayrımı, Ortalama atılan/yenilen,
 *   Averaj grafiği (Canvas), Rakiplere karşı sonuçlar, Puan sırası geçmişi (veri varsa)
 *   ve kullanıcının hakemlik yaptığı maçlar.
 */
@Composable
fun TakimAnalizScreen(
    durum: TakimAnalizi,
    onMacSec: (String) -> Unit,
    onGeri: () -> Unit,
    modifier: Modifier = Modifier,
    ustCubukGoster: Boolean = false,
    icerikUstBosluk: Dp = if (ustCubukGoster) 0.dp else LocalDudukIcerikBoslugu.current.calculateTopPadding(),
    icerikAltBosluk: Dp = LocalDudukIcerikBoslugu.current.calculateBottomPadding(),
    seciliLigDegistiginde: ((String?) -> Unit)? = null,
    onRakipSec: ((String) -> Unit)? = null,
) {
    var seciliSekmeIndex by rememberSaveable(durum.takimAdi) { mutableIntStateOf(0) }
    val seciliSekme = TakimAnalizSekmesi.entries[seciliSekmeIndex.coerceIn(0, TakimAnalizSekmesi.entries.lastIndex)]
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val listeDurumu = rememberLazyListState()
    DudukKaydirmaIzleyici(listeDurumu)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary)
            .then(if (ustCubukGoster) Modifier.statusBarsPadding() else Modifier),
    ) {
        if (ustCubukGoster) {
            DudukUstCubuk(
                baslik = durum.takimAdi.ifBlank { "Takım Analizi" },
                geriTiklandi = onGeri,
            )
        }

        LazyColumn(
            state = listeDurumu,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = icerikUstBosluk + DudukSpacing.lg,
                bottom = icerikAltBosluk + DudukSpacing.xl,
                start = DudukSpacing.xl,
                end = DudukSpacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
        ) {
            item(key = "takim_baslik_${durum.takimAdi}") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "takim_baslik_${durum.takimAdi}", indeks = 0),
                ) {
                    TakimBaslikKarti(
                        durum = durum,
                        seciliLigDegistiginde = seciliLigDegistiginde,
                    )
                }
            }

            item(key = "takim_sekmeler_${durum.takimAdi}") {
                DudukCamYuzey(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "takim_sekmeler_${durum.takimAdi}", indeks = 1),
                    sekil = DudukShape.Small,
                ) {
                    DudukSekmeSeridi(
                        sekmeler = TakimAnalizSekmesi.entries.map { it.baslik },
                        seciliIndeks = seciliSekmeIndex,
                        sekmeSecildi = { seciliSekmeIndex = it },
                    )
                }
            }

            item(key = "takim_icerik_${durum.takimAdi}") {
                AnimatedContent(
                    targetState = seciliSekme,
                    transitionSpec = {
                        sekmeGecisi(
                            ileri = targetState.ordinal >= initialState.ordinal,
                            animasyonAcik = animasyonAcik,
                        )
                    },
                    label = "takimAnalizSekmeGecisi",
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "takim_icerik_${durum.takimAdi}", indeks = 2),
                ) { aktifSekme ->
                    when (aktifSekme) {
                        TakimAnalizSekmesi.GENEL -> TakimGenelSekmesi(
                            durum = durum,
                            onMacSec = onMacSec,
                            hakemliSekmesineGit = { seciliSekmeIndex = TakimAnalizSekmesi.HAKEMLI_MACLAR.ordinal },
                        )
                        TakimAnalizSekmesi.MACLAR -> TakimMaclarSekmesi(
                            durum = durum,
                            onMacSec = onMacSec,
                        )
                        TakimAnalizSekmesi.ISTATISTIK -> TakimIstatistikSekmesi(
                            durum = durum,
                            onMacSec = onMacSec,
                            onRakipSec = onRakipSec,
                        )
                        TakimAnalizSekmesi.HAKEMLI_MACLAR -> TakimHakemliMaclarSekmesi(
                            durum = durum,
                            onMacSec = onMacSec,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TakimBaslikKarti(
    durum: TakimAnalizi,
    seciliLigDegistiginde: ((String?) -> Unit)?,
) {
    val puan = durum.puanBilgisi
    val siraRengi = when (puan?.sira) {
        1 -> DudukHltvColors.RankGold
        2 -> DudukHltvColors.RankSilver
        3 -> DudukHltvColors.RankBronze
        else -> DudukHltvColors.BrandBlue
    }
    val gmMetni = "${durum.gosterilenGalibiyet}G - ${durum.gosterilenMaglubiyet}M"
    val avDegeri = puan?.averaj ?: durum.genelIstatistik.averaj
    val avMetni = if (avDegeri >= 0) "+$avDegeri" else "$avDegeri"
    val avRengi = when {
        avDegeri > 0 -> DudukHltvColors.WinBarGreen
        avDegeri < 0 -> DudukHltvColors.AlertCoral
        else -> DudukHltvColors.TextSecondary
    }

    DudukCamYuzey(
        modifier = Modifier.fillMaxWidth(),
        sekil = DudukShape.Medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // HLTV takım/sıralama üst vurgu çizgisi
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DudukSpacing.xs)
                    .background(siraRengi),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DudukSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TakimLogosu(
                        takimAdi = durum.takimAdi,
                        logoUrl = durum.logoUrl,
                        boyut = DudukDimens.teamLogoDetail,
                    )
                    Spacer(Modifier.width(DudukSpacing.lg))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                    ) {
                        Text(
                            text = durum.takimAdi.ifBlank { "Takım" },
                            style = DudukHltvType.HeaderSubtitle19,
                            color = DudukHltvColors.TextPureWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val altBilgi = listOfNotNull(
                            durum.ligAdi?.takeIf { it.isNotBlank() },
                            durum.kume?.takeIf { it.isNotBlank() },
                            durum.grupAdi?.takeIf { it.isNotBlank() }?.let { g ->
                                if (g.length <= 2) "Grup $g" else g.removePrefix("ANKARA ")
                            },
                        ).distinct().joinToString(" · ")
                        if (altBilgi.isNotBlank()) {
                            Text(
                                text = altBilgi,
                                style = DudukHltvType.BodyMedium13,
                                color = DudukHltvColors.TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(Modifier.width(DudukSpacing.md))

                    Column(horizontalAlignment = Alignment.End) {
                        if (puan != null) {
                            Text(
                                text = "#${puan.sira}",
                                style = DudukHltvType.DisplayStat28,
                                color = siraRengi,
                            )
                            Text(
                                text = "${puan.puan} Puan · ${puan.gruptakiTakimSayisi} takım",
                                style = DudukHltvType.Caption10,
                                color = DudukHltvColors.TextSecondary,
                            )
                        } else {
                            DudukRozet(metin = gmMetni, tur = DudukRozetTuru.VURGU)
                        }
                    }
                }

                // 4 özet metrik kutusu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                ) {
                    BaslikMetrikKutusu(
                        etiket = "G - M",
                        deger = gmMetni,
                        degerRengi = DudukHltvColors.TextPureWhite,
                        modifier = Modifier.weight(1f),
                    )
                    BaslikMetrikKutusu(
                        etiket = "ATILAN",
                        deger = ondalikBicimle(durum.gosterilenOrtAtilan),
                        degerRengi = DudukHltvColors.TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    BaslikMetrikKutusu(
                        etiket = "YENİLEN",
                        deger = ondalikBicimle(durum.gosterilenOrtYenen),
                        degerRengi = DudukHltvColors.TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    BaslikMetrikKutusu(
                        etiket = "AVERAJ",
                        deger = avMetni,
                        degerRengi = avRengi,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Çoklu ligde oynayan kulüp takımları için lig seçici çipler
                if (durum.mevcutLigler.size > 1 && seciliLigDegistiginde != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                    ) {
                        DudukCip(
                            metin = "Tümü (${durum.mevcutLigler.size})",
                            secili = durum.seciliLigFiltresi == null,
                            tiklandi = { seciliLigDegistiginde(null) },
                        )
                        durum.mevcutLigler.forEach { lig ->
                            DudukCip(
                                metin = lig,
                                secili = durum.seciliLigFiltresi == lig,
                                tiklandi = { seciliLigDegistiginde(lig) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BaslikMetrikKutusu(
    etiket: String,
    deger: String,
    degerRengi: Color,
    modifier: Modifier = Modifier,
) {
    DudukKart(
        modifier = modifier,
        kademe = 2,
        icDolgu = PaddingValues(horizontal = DudukSpacing.md, vertical = DudukSpacing.md),
    ) {
        Text(
            text = etiket,
            style = DudukHltvType.BadgeMicro,
            color = DudukHltvColors.TextSecondary,
            maxLines = 1,
        )
        Spacer(Modifier.height(DudukSpacing.xxs))
        Text(
            text = deger,
            style = DudukHltvType.Numeric16,
            color = degerRengi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TakimGenelSekmesi(
    durum: TakimAnalizi,
    onMacSec: (String) -> Unit,
    hakemliSekmesineGit: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg)) {
        FormKarti(form = durum.form, onMacSec = onMacSec)

        EvDeplasmanKarti(
            ev = durum.evIstatistik,
            deplasman = durum.deplasmanIstatistik,
        )

        AverajGrafigiKarti(averajGecmisi = durum.averajGecmisi)

        if (durum.hakemliMaclar.isNotEmpty()) {
            DudukCamYuzey(modifier = Modifier.fillMaxWidth(), sekil = DudukShape.Small) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sports,
                            contentDescription = null,
                            tint = DudukHltvColors.MajorBadgeText,
                            modifier = Modifier.size(DudukDimens.rowIcon),
                        )
                        Spacer(Modifier.width(DudukSpacing.md))
                        Text(
                            text = "Hakemlik Yaptığım Maçlar (${durum.hakemliMaclar.size})",
                            style = DudukHltvType.SectionTitle16,
                            color = DudukHltvColors.TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Tümü",
                            style = DudukHltvType.BodyMediumBold13,
                            color = DudukHltvColors.LinkCyan,
                            modifier = Modifier
                                .clip(DudukShape.ExtraSmall)
                                .dudukTiklanabilir(tiklandi = hakemliSekmesineGit)
                                .padding(DudukSpacing.xs),
                        )
                    }
                    DudukAyirici()
                    durum.hakemliMaclar.take(3).forEachIndexed { idx, kayit ->
                        TakimMacSatiri(kayit = kayit, onMacSec = onMacSec)
                        if (idx < minOf(2, durum.hakemliMaclar.lastIndex)) DudukAyirici()
                    }
                }
            }
        }
    }
}

@Composable
private fun FormKarti(
    form: List<FormMacOgesi>,
    onMacSec: (String) -> Unit,
) {
    DudukCamYuzey(modifier = Modifier.fillMaxWidth(), sekil = DudukShape.Small) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Form (Son ${form.size.coerceAtLeast(5).coerceAtMost(5)})",
                    style = DudukHltvType.SectionTitle16,
                    color = DudukHltvColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (form.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs)) {
                        form.forEach { oge ->
                            FormSonucCipi(sonuc = oge.sonuc)
                        }
                    }
                }
            }
            DudukAyirici()
            if (form.isEmpty()) {
                DudukBosDurum(
                    baslik = "Form verisi henüz yok",
                    aciklama = "Arşivde bu takımın oynanmış (skorlu) maçı bulunmuyor.",
                )
            } else {
                // Listede en yeni maç üstte görünür (HLTV Form satırı düzeni)
                val sirali = remember(form) { form.asReversed() }
                sirali.forEachIndexed { indeks, oge ->
                    FormMacSatiri(oge = oge, onMacSec = onMacSec)
                    if (indeks < sirali.lastIndex) DudukAyirici()
                }
            }
        }
    }
}

@Composable
private fun FormSonucCipi(sonuc: MacSonucuTuru) {
    val (etiket, zemin) = when (sonuc) {
        MacSonucuTuru.GALIBIYET -> "G" to DudukHltvColors.WinBarGreen
        MacSonucuTuru.MAGLUBIYET -> "M" to DudukHltvColors.LossBarRed
        MacSonucuTuru.BERABERLIK -> "B" to DudukHltvColors.SurfaceLevel3
    }
    Box(
        modifier = Modifier
            .size(width = DudukDimens.liveBadgeWidth, height = DudukDimens.rowIcon + DudukSpacing.sm)
            .clip(DudukShape.ExtraSmall)
            .background(zemin),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = etiket,
            style = DudukHltvType.BadgeMicro,
            color = DudukHltvColors.TextPureWhite,
        )
    }
}

@Composable
private fun FormMacSatiri(
    oge: FormMacOgesi,
    onMacSec: (String) -> Unit,
) {
    val skorZemini = when (oge.sonuc) {
        MacSonucuTuru.GALIBIYET -> DudukHltvColors.WinBarGreen
        MacSonucuTuru.MAGLUBIYET -> DudukHltvColors.LossBarRed
        MacSonucuTuru.BERABERLIK -> DudukHltvColors.SurfaceLevel3
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .dudukTiklanabilir { onMacSec(oge.macAnahtari) }
            .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(DudukShape.ExtraSmall)
                .background(if (oge.evSahibiMi) DudukHltvColors.HomeSideBlue.copy(alpha = 0.22f) else DudukHltvColors.AwaySideGold.copy(alpha = 0.22f))
                .padding(horizontal = DudukSpacing.sm, vertical = DudukSpacing.xxs),
        ) {
            Text(
                text = if (oge.evSahibiMi) "EV" else "DEP",
                style = DudukHltvType.BadgeMicro,
                color = if (oge.evSahibiMi) DudukHltvColors.HomeSideBlue else DudukHltvColors.AwaySideGold,
            )
        }
        Spacer(Modifier.width(DudukSpacing.md))
        TakimLogosu(takimAdi = oge.rakipAdi, logoUrl = oge.rakipLogo, boyut = DudukDimens.teamLogoList)
        Spacer(Modifier.width(DudukSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = oge.rakipAdi.ifBlank { "—" },
                style = DudukHltvType.BodyMediumBold13,
                color = DudukHltvColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (oge.hukmen) "${oge.tarih} · Hükmen" else oge.tarih,
                style = DudukHltvType.Caption10,
                color = DudukHltvColors.TextSecondary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(DudukSpacing.md))
        Box(
            modifier = Modifier
                .clip(DudukShape.Chip)
                .background(skorZemini)
                .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.xs),
        ) {
            Text(
                text = "${oge.takimSkoru} - ${oge.rakipSkoru}",
                style = DudukHltvType.Numeric13,
                color = DudukHltvColors.TextPureWhite,
            )
        }
    }
}

@Composable
private fun EvDeplasmanKarti(
    ev: SahaAyrintisi,
    deplasman: SahaAyrintisi,
) {
    DudukCamYuzey(modifier = Modifier.fillMaxWidth(), sekil = DudukShape.Small) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DudukSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Home,
                    contentDescription = null,
                    tint = DudukHltvColors.LinkCyan,
                    modifier = Modifier.size(DudukDimens.rowIcon),
                )
                Spacer(Modifier.width(DudukSpacing.md))
                Text(
                    text = "Ev / Deplasman Ayrımı",
                    style = DudukHltvType.SectionTitle16,
                    color = DudukHltvColors.TextPrimary,
                )
            }

            if (ev.oynananMac == 0 && deplasman.oynananMac == 0) {
                Text(
                    text = "Arşivde skorlu iç saha veya deplasman maçı bulunmuyor.",
                    style = DudukHltvType.BodyMedium13,
                    color = DudukHltvColors.TextSecondary,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                ) {
                    SahaOzetKutusu(
                        baslik = "İÇ SAHA (EV)",
                        vurguRengi = DudukHltvColors.HomeSideBlue,
                        istatistik = ev,
                        modifier = Modifier.weight(1f),
                    )
                    SahaOzetKutusu(
                        baslik = "DEPLASMAN",
                        vurguRengi = DudukHltvColors.AwaySideGold,
                        istatistik = deplasman,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SahaOzetKutusu(
    baslik: String,
    vurguRengi: Color,
    istatistik: SahaAyrintisi,
    modifier: Modifier = Modifier,
) {
    DudukKart(
        modifier = modifier,
        kademe = 2,
        icDolgu = PaddingValues(DudukSpacing.lg),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(DudukSpacing.xs)
                    .height(DudukSpacing.lg)
                    .clip(DudukShape.Micro)
                    .background(vurguRengi),
            )
            Spacer(Modifier.width(DudukSpacing.sm))
            Text(
                text = baslik,
                style = DudukHltvType.BadgeMicro,
                color = vurguRengi,
            )
        }
        Spacer(Modifier.height(DudukSpacing.md))
        if (istatistik.oynananMac == 0) {
            Text(
                text = "Skorlu maç yok",
                style = DudukHltvType.BodyMedium13,
                color = DudukHltvColors.TextSecondary,
            )
        } else {
            Text(
                text = "${istatistik.galibiyet}G - ${istatistik.maglubiyet}M",
                style = DudukHltvType.TitleStat20,
                color = DudukHltvColors.TextPureWhite,
            )
            Text(
                text = "${istatistik.oynananMac} maç · %${istatistik.galibiyetYuzdesi.toInt()}",
                style = DudukHltvType.Caption10,
                color = DudukHltvColors.TextSecondary,
            )
            Spacer(Modifier.height(DudukSpacing.sm))
            // Galibiyet oranı çubuğu
            val oran = (istatistik.galibiyetYuzdesi / 100.0).toFloat().coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DudukSpacing.xs)
                    .clip(DudukShape.Micro)
                    .background(DudukHltvColors.SurfaceLevel3),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(oran)
                        .fillMaxHeight()
                        .background(vurguRengi),
                )
            }
            Spacer(Modifier.height(DudukSpacing.md))
            Text(
                text = "Ort: ${ondalikBicimle(istatistik.ortalamaAtilan)} - ${ondalikBicimle(istatistik.ortalamaYenen)}",
                style = DudukHltvType.BodyMedium13,
                color = DudukHltvColors.TextPrimary,
            )
            val av = istatistik.averaj
            Text(
                text = "Averaj: ${if (av >= 0) "+$av" else "$av"}",
                style = DudukHltvType.Numeric13,
                color = when {
                    av > 0 -> DudukHltvColors.WinBarGreen
                    av < 0 -> DudukHltvColors.AlertCoral
                    else -> DudukHltvColors.TextSecondary
                },
            )
        }
    }
}

/**
 * Canvas ile basit averaj çubuk + trend çizgi grafiği (yeni bağımlılık yok).
 */
@Composable
private fun AverajGrafigiKarti(averajGecmisi: List<AverajNoktasi>) {
    DudukCamYuzey(modifier = Modifier.fillMaxWidth(), sekil = DudukShape.Small) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DudukSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Timeline,
                    contentDescription = null,
                    tint = DudukHltvColors.LinkCyan,
                    modifier = Modifier.size(DudukDimens.rowIcon),
                )
                Spacer(Modifier.width(DudukSpacing.md))
                Text(
                    text = "Averaj Grafiği",
                    style = DudukHltvType.SectionTitle16,
                    color = DudukHltvColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (averajGecmisi.isNotEmpty()) {
                    val toplamAv = averajGecmisi.last().kumulatifAveraj
                    DudukRozet(
                        metin = "Toplam ${if (toplamAv >= 0) "+$toplamAv" else "$toplamAv"}",
                        tur = when {
                            toplamAv > 0 -> DudukRozetTuru.BASARI
                            toplamAv < 0 -> DudukRozetTuru.HATA
                            else -> DudukRozetTuru.NOTR
                        },
                    )
                }
            }

            if (averajGecmisi.isEmpty()) {
                DudukBosDurum(
                    baslik = "Averaj grafiği için veri yok",
                    aciklama = "Arşivde skorlu maç kaydı olduğunda maç başı sayı farkı burada çizilir.",
                )
            } else {
                val gosterilen = averajGecmisi.takeLast(12)
                val pozitifRenk = DudukHltvColors.WinBarGreen
                val negatifRenk = DudukHltvColors.AlertCoral
                val cizgiRenk = DudukHltvColors.LinkCyan
                val eksenRenk = DudukHltvColors.BorderLevel3

                DudukKart(
                    modifier = Modifier.fillMaxWidth(),
                    kademe = 2,
                    icDolgu = PaddingValues(DudukSpacing.lg),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(DudukDimens.featuredCardHeight + DudukSpacing.xxxl),
                    ) {
                        val maksMutlak = gosterilen.maxOf { abs(it.sayiFarki) }.coerceAtLeast(1)
                        val ortaY = size.height / 2f
                        val kullanilabilirYariYukseklik = (size.height / 2f) - 10.dp.toPx()

                        // Sıfır referans çizgisi
                        drawLine(
                            color = eksenRenk,
                            start = Offset(0f, ortaY),
                            end = Offset(size.width, ortaY),
                            strokeWidth = 1.dp.toPx(),
                        )

                        val adet = gosterilen.size
                        val slotGenislik = size.width / adet
                        val cubukGenislik = (slotGenislik * 0.56f).coerceIn(8.dp.toPx(), 28.dp.toPx())
                        val kose = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        val trendYolu = Path()

                        gosterilen.forEachIndexed { idx, nokta ->
                            val merkezX = slotGenislik * idx + slotGenislik / 2f
                            val oran = nokta.sayiFarki.toFloat() / maksMutlak.toFloat()
                            val yukseklik = abs(oran) * kullanilabilirYariYukseklik
                            val ustY = if (nokta.sayiFarki >= 0) ortaY - yukseklik else ortaY
                            val cubukRengi = when {
                                nokta.sayiFarki > 0 -> pozitifRenk
                                nokta.sayiFarki < 0 -> negatifRenk
                                else -> eksenRenk
                            }
                            drawRoundRect(
                                color = cubukRengi,
                                topLeft = Offset(merkezX - cubukGenislik / 2f, ustY),
                                size = Size(cubukGenislik, yukseklik.coerceAtLeast(2.dp.toPx())),
                                cornerRadius = kose,
                            )

                            val noktaY = ortaY - (oran * kullanilabilirYariYukseklik)
                            if (idx == 0) trendYolu.moveTo(merkezX, noktaY) else trendYolu.lineTo(merkezX, noktaY)
                        }

                        if (gosterilen.size >= 2) {
                            drawPath(
                                path = trendYolu,
                                color = cizgiRenk.copy(alpha = 0.75f),
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                        }
                    }

                    Spacer(Modifier.height(DudukSpacing.sm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        gosterilen.forEach { n ->
                            Text(
                                text = if (n.sayiFarki >= 0) "+${n.sayiFarki}" else "${n.sayiFarki}",
                                style = DudukHltvType.BadgeMicro,
                                color = if (n.sayiFarki >= 0) DudukHltvColors.WinBarGreen else DudukHltvColors.AlertCoral,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.height(DudukSpacing.xs))
                    val enIyi = gosterilen.maxByOrNull { it.sayiFarki }
                    val enKotu = gosterilen.minByOrNull { it.sayiFarki }
                    Text(
                        text = buildString {
                            append("Son ${gosterilen.size} skorlu maç")
                            if (enIyi != null) append(" · En iyi: ${if (enIyi.sayiFarki >= 0) "+${enIyi.sayiFarki}" else "${enIyi.sayiFarki}"}")
                            if (enKotu != null && enKotu != enIyi) append(" · En düşük: ${if (enKotu.sayiFarki >= 0) "+${enKotu.sayiFarki}" else "${enKotu.sayiFarki}"}")
                        },
                        style = DudukHltvType.Caption10,
                        color = DudukHltvColors.TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun TakimMaclarSekmesi(
    durum: TakimAnalizi,
    onMacSec: (String) -> Unit,
) {
    var filtre by rememberSaveable(durum.takimAdi) { mutableIntStateOf(0) } // 0: Tümü, 1: Oynanan, 2: Gelecek
    val gosterilen = when (filtre) {
        1 -> durum.gecmisMaclar
        2 -> durum.gelecekMaclar
        else -> durum.tumMaclar
    }

    Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
        ) {
            DudukCip(metin = "Tümü (${durum.tumMaclar.size})", secili = filtre == 0, tiklandi = { filtre = 0 })
            DudukCip(metin = "Geçmiş (${durum.gecmisMaclar.size})", secili = filtre == 1, tiklandi = { filtre = 1 })
            DudukCip(metin = "Gelecek (${durum.gelecekMaclar.size})", secili = filtre == 2, tiklandi = { filtre = 2 })
        }

        DudukCamYuzey(modifier = Modifier.fillMaxWidth(), sekil = DudukShape.Small) {
            if (gosterilen.isEmpty()) {
                DudukBosDurum(
                    baslik = "Maç bulunamadı",
                    aciklama = "Bu filtre için arşivde veya fikstürde kayıtlı maç yok.",
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    gosterilen.forEachIndexed { indeks, kayit ->
                        TakimMacSatiri(kayit = kayit, onMacSec = onMacSec)
                        if (indeks < gosterilen.lastIndex) DudukAyirici()
                    }
                }
            }
        }
    }
}

@Composable
private fun TakimMacSatiri(
    kayit: TakimMacKaydi,
    onMacSec: (String) -> Unit,
) {
    val mac = kayit.mac
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .dudukTiklanabilir { onMacSec(mac.anahtar) }
            .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.width(DudukDimens.teamLogoDetail + DudukSpacing.sm),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = mac.date.takeLast(5).replace('-', '.'),
                style = DudukHltvType.Numeric13,
                color = DudukHltvColors.TextPrimary,
            )
            Text(
                text = mac.time.ifBlank { "--:--" },
                style = DudukHltvType.Caption10,
                color = DudukHltvColors.TextSecondary,
            )
        }

        Spacer(Modifier.width(DudukSpacing.sm))
        TakimLogosu(takimAdi = kayit.rakipAdi, logoUrl = kayit.rakipLogo, boyut = DudukDimens.teamLogoList)
        Spacer(Modifier.width(DudukSpacing.md))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
            ) {
                Text(
                    text = if (kayit.evSahibiMi) "vs" else "@",
                    style = DudukHltvType.BadgeMicro,
                    color = if (kayit.evSahibiMi) DudukHltvColors.HomeSideBlue else DudukHltvColors.AwaySideGold,
                )
                Text(
                    text = kayit.rakipAdi.ifBlank { "—" },
                    style = DudukHltvType.BodyMediumBold13,
                    color = DudukHltvColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val meta = listOfNotNull(
                mac.league.ifBlank { mac.matchType }.takeIf { it.isNotBlank() },
                mac.hall.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = DudukHltvType.Caption10,
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (kayit.kullaniciRolEtiketi != null) {
                Spacer(Modifier.height(DudukSpacing.xxs))
                DudukRozet(metin = kayit.kullaniciRolEtiketi, tur = DudukRozetTuru.OZEL)
            }
        }

        Spacer(Modifier.width(DudukSpacing.md))

        if (kayit.oynandi) {
            val rozetZemin = when (kayit.sonuc) {
                MacSonucuTuru.GALIBIYET -> DudukHltvColors.WinBarGreen
                MacSonucuTuru.MAGLUBIYET -> DudukHltvColors.LossBarRed
                else -> DudukHltvColors.SurfaceLevel3
            }
            Box(
                modifier = Modifier
                    .clip(DudukShape.Chip)
                    .background(rozetZemin)
                    .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.xs),
            ) {
                Text(
                    text = "${kayit.takimSkoru}-${kayit.rakipSkoru}",
                    style = DudukHltvType.Numeric13,
                    color = DudukHltvColors.TextPureWhite,
                )
            }
        } else {
            DudukRozet(
                metin = mac.matchNumber.ifBlank { "FİKSTÜR" }.take(10),
                tur = DudukRozetTuru.NOTR,
            )
        }
    }
}

@Composable
private fun TakimIstatistikSekmesi(
    durum: TakimAnalizi,
    onMacSec: (String) -> Unit,
    onRakipSec: ((String) -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg)) {
        // 1. Ortalama atılan / yenilen ve sezon özeti
        AtilanYenilenKarti(durum = durum)

        // 2. Ev / Deplasman ayrımı
        EvDeplasmanKarti(
            ev = durum.evIstatistik,
            deplasman = durum.deplasmanIstatistik,
        )

        // 3. Averaj grafiği (Canvas)
        AverajGrafigiKarti(averajGecmisi = durum.averajGecmisi)

        // 4. Rakiplere karşı sonuçlar
        RakiplereKarsiSonuclarKarti(
            rakipler = durum.rakipSonuclari,
            onMacSec = onMacSec,
            onRakipSec = onRakipSec,
        )

        // 5. Puan sırası geçmişi (veri varsa; yoksa boş durum)
        PuanSirasiGecmisiKarti(
            durum = durum,
        )
    }
}

@Composable
private fun AtilanYenilenKarti(durum: TakimAnalizi) {
    val genel = durum.genelIstatistik
    val puan = durum.puanBilgisi

    DudukCamYuzey(modifier = Modifier.fillMaxWidth(), sekil = DudukShape.Small) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DudukSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Analytics,
                    contentDescription = null,
                    tint = DudukHltvColors.LinkCyan,
                    modifier = Modifier.size(DudukDimens.rowIcon),
                )
                Spacer(Modifier.width(DudukSpacing.md))
                Text(
                    text = "Ortalama Atılan / Yenilen",
                    style = DudukHltvType.SectionTitle16,
                    color = DudukHltvColors.TextPrimary,
                )
            }

            if (genel.oynananMac == 0 && (puan == null || puan.oynanan == 0)) {
                Text(
                    text = "Sayı istatistiği için henüz oynanmış maç bulunmuyor.",
                    style = DudukHltvType.BodyMedium13,
                    color = DudukHltvColors.TextSecondary,
                )
            } else {
                if (puan != null && puan.oynanan > 0) {
                    DudukUstYazi("TBF Sezon Puan Tablosu (${puan.oynanan} Maç)", modifier = Modifier.padding(horizontal = 0.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                    ) {
                        BaslikMetrikKutusu("ORT. ATILAN", ondalikBicimle(puan.ortalamaAtilan), DudukHltvColors.WinBarGreen, Modifier.weight(1f))
                        BaslikMetrikKutusu("ORT. YENİLEN", ondalikBicimle(puan.ortalamaYenen), DudukHltvColors.AlertCoral, Modifier.weight(1f))
                        BaslikMetrikKutusu("TOPLAM A:Y", "${puan.atilan}:${puan.yenen}", DudukHltvColors.TextPrimary, Modifier.weight(1f))
                    }
                }
                if (genel.oynananMac > 0) {
                    DudukUstYazi("Arşivdeki Skorlu Maçlar (${genel.oynananMac} Maç)", modifier = Modifier.padding(horizontal = 0.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                    ) {
                        BaslikMetrikKutusu("ORT. ATILAN", ondalikBicimle(genel.ortalamaAtilan), DudukHltvColors.WinBarGreen, Modifier.weight(1f))
                        BaslikMetrikKutusu("ORT. YENİLEN", ondalikBicimle(genel.ortalamaYenen), DudukHltvColors.AlertCoral, Modifier.weight(1f))
                        BaslikMetrikKutusu(
                            "EN YÜKSEK",
                            durum.enYuksekAtilan?.toString() ?: "—",
                            DudukHltvColors.StarGold,
                            Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                    ) {
                        BaslikMetrikKutusu(
                            "ORT. FARK",
                            ondalikIsaretliBicimle(genel.ortalamaAveraj),
                            if (genel.ortalamaAveraj >= 0) DudukHltvColors.WinBarGreen else DudukHltvColors.AlertCoral,
                            Modifier.weight(1f),
                        )
                        BaslikMetrikKutusu(
                            "EN DÜŞÜK AT.",
                            durum.enDusukAtilan?.toString() ?: "—",
                            DudukHltvColors.TextPrimary,
                            Modifier.weight(1f),
                        )
                        BaslikMetrikKutusu(
                            "MAKS. YENİLEN",
                            durum.enYuksekYenen?.toString() ?: "—",
                            DudukHltvColors.AlertCoral,
                            Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RakiplereKarsiSonuclarKarti(
    rakipler: List<RakipKarsilasmaOzeti>,
    onMacSec: (String) -> Unit,
    onRakipSec: ((String) -> Unit)?,
) {
    var acikRakip by remember { mutableStateOf<String?>(null) }

    DudukCamYuzey(modifier = Modifier.fillMaxWidth(), sekil = DudukShape.Small) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Rakiplere Karşı Sonuçlar (${rakipler.size})",
                    style = DudukHltvType.SectionTitle16,
                    color = DudukHltvColors.TextPrimary,
                )
            }
            DudukAyirici()

            if (rakipler.isEmpty()) {
                DudukBosDurum(
                    baslik = "Rakip kaydı yok",
                    aciklama = "Arşivde bu takımın oynadığı veya fikstürde yer aldığı maç bulunmuyor.",
                )
            } else {
                rakipler.forEachIndexed { indeks, r ->
                    val acik = acikRakip == r.rakipAdi
                    val zemin = if (indeks % 2 == 0) DudukHltvColors.RowEven else DudukHltvColors.RowOdd
                    val av = r.averaj
                    val avRenk = when {
                        r.oynananMac == 0 -> DudukHltvColors.TextSecondary
                        av > 0 -> DudukHltvColors.WinBarGreen
                        av < 0 -> DudukHltvColors.AlertCoral
                        else -> DudukHltvColors.TextPrimary
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(zemin),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .dudukTiklanabilir { acikRakip = if (acik) null else r.rakipAdi }
                                .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TakimLogosu(
                                takimAdi = r.rakipAdi,
                                logoUrl = r.rakipLogo,
                                boyut = DudukDimens.teamLogoList,
                            )
                            Spacer(Modifier.width(DudukSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = r.rakipAdi,
                                    style = DudukHltvType.BodyMediumBold13,
                                    color = DudukHltvColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val alt = if (r.oynananMac > 0) {
                                    "${r.oynananMac}M · ${r.galibiyet}G-${r.maglubiyet}M · ${r.atilanToplam}:${r.yenenToplam}"
                                } else {
                                    "${r.toplamMac} fikstür maçı (skor yok)"
                                }
                                Text(
                                    text = alt,
                                    style = DudukHltvType.Caption10,
                                    color = DudukHltvColors.TextSecondary,
                                    maxLines = 1,
                                )
                            }
                            if (r.oynananMac > 0) {
                                Text(
                                    text = if (av >= 0) "+$av" else "$av",
                                    style = DudukHltvType.Numeric13,
                                    color = avRenk,
                                )
                                Spacer(Modifier.width(DudukSpacing.sm))
                            }
                            Icon(
                                imageVector = if (acik) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = DudukHltvColors.TextSecondary,
                                modifier = Modifier.size(DudukDimens.rowIcon),
                            )
                        }

                        AnimatedVisibility(
                            visible = acik,
                            enter = expandVertically(tween(DudukHareket.SURE_HIZLI_MS)) + fadeIn(tween(DudukHareket.SURE_HIZLI_MS)),
                            exit = shrinkVertically(tween(DudukHareket.SURE_HIZLI_MS)) + fadeOut(tween(DudukHareket.SURE_HIZLI_MS)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DudukHltvColors.BgPrimary.copy(alpha = 0.45f)),
                            ) {
                                if (onRakipSec != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .dudukTiklanabilir { onRakipSec(r.rakipAdi) }
                                            .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.sm),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        Text(
                                            text = "Rakip analizini aç →",
                                            style = DudukHltvType.BodyMediumBold13,
                                            color = DudukHltvColors.LinkCyan,
                                        )
                                    }
                                }
                                r.maclar.forEach { m ->
                                    TakimMacSatiri(kayit = m, onMacSec = onMacSec)
                                }
                            }
                        }
                    }
                    if (indeks < rakipler.lastIndex) DudukAyirici()
                }
            }
        }
    }
}

@Composable
private fun PuanSirasiGecmisiKarti(durum: TakimAnalizi) {
    val gecmis = durum.puanSirasiGecmisi
    val puan = durum.puanBilgisi

    DudukCamYuzey(modifier = Modifier.fillMaxWidth(), sekil = DudukShape.Small) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DudukSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Leaderboard,
                    contentDescription = null,
                    tint = DudukHltvColors.StarGold,
                    modifier = Modifier.size(DudukDimens.rowIcon),
                )
                Spacer(Modifier.width(DudukSpacing.md))
                Text(
                    text = "Puan Sırası Geçmişi",
                    style = DudukHltvType.SectionTitle16,
                    color = DudukHltvColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (puan != null && puan.hafta > 0) {
                    DudukRozet(metin = "${puan.hafta}. Hafta: #${puan.sira}", tur = DudukRozetTuru.VURGU)
                }
            }

            if (gecmis.isEmpty()) {
                val aciklama = if (puan != null) {
                    "Güncel sıra #${puan.sira} (${puan.puan} puan). Çoklu haftalık puan sırası geçmişi henüz yerel önbellekte saklanmadığı için haftalık trend grafiği çizilemiyor."
                } else {
                    "Bu takım veya lig için önbellekte haftalık puan sırası geçmişi bulunmuyor."
                }
                DudukBosDurum(
                    baslik = "Puan sırası geçmişi yok",
                    aciklama = aciklama,
                )
            } else {
                PuanSiraCanvasGrafigi(gecmis = gecmis)
                DudukAyirici()
                gecmis.asReversed().forEach { n ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = DudukSpacing.xs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${n.hafta}. Hafta",
                            style = DudukHltvType.BodyMediumBold13,
                            color = DudukHltvColors.TextPrimary,
                        )
                        Text(
                            text = "${n.puan} P · ${n.galibiyet}G-${n.maglubiyet}M · Av ${if (n.averaj >= 0) "+${n.averaj}" else "${n.averaj}"}",
                            style = DudukHltvType.BodyMedium13,
                            color = DudukHltvColors.TextSecondary,
                        )
                        Text(
                            text = "#${n.sira}",
                            style = DudukHltvType.Numeric13,
                            color = when (n.sira) {
                                1 -> DudukHltvColors.RankGold
                                2 -> DudukHltvColors.RankSilver
                                3 -> DudukHltvColors.RankBronze
                                else -> DudukHltvColors.LinkCyan
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PuanSiraCanvasGrafigi(gecmis: List<PuanSirasiGecmisiNoktasi>) {
    val cizgiRenk = DudukHltvColors.BrandBlue
    val noktaRenk = DudukHltvColors.LinkCyan
    val izgaraRenk = DudukHltvColors.BorderLevel2

    DudukKart(
        modifier = Modifier.fillMaxWidth(),
        kademe = 2,
        icDolgu = PaddingValues(DudukSpacing.lg),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(DudukDimens.featuredCardHeight + DudukSpacing.xl),
        ) {
            val maksTakim = gecmis.maxOf { maxOf(it.takimSayisi, it.sira) }.coerceAtLeast(2)
            val ustBosluk = 8.dp.toPx()
            val altBosluk = 8.dp.toPx()
            val kullanilabilirH = (size.height - ustBosluk - altBosluk).coerceAtLeast(1f)
            val yatayAdim = if (gecmis.size > 1) size.width / (gecmis.size - 1) else size.width / 2f

            // Üst (1. sıra) ve alt (son sıra) kılavuz çizgileri
            drawLine(izgaraRenk, Offset(0f, ustBosluk), Offset(size.width, ustBosluk), strokeWidth = 1.dp.toPx())
            drawLine(izgaraRenk, Offset(0f, size.height - altBosluk), Offset(size.width, size.height - altBosluk), strokeWidth = 1.dp.toPx())

            val yol = Path()
            val noktalar = gecmis.mapIndexed { idx, n ->
                val x = if (gecmis.size > 1) idx * yatayAdim else size.width / 2f
                val oran = ((n.sira - 1).toFloat() / (maksTakim - 1).toFloat()).coerceIn(0f, 1f)
                val y = ustBosluk + oran * kullanilabilirH
                Offset(x, y)
            }
            noktalar.forEachIndexed { idx, pt ->
                if (idx == 0) yol.moveTo(pt.x, pt.y) else yol.lineTo(pt.x, pt.y)
            }
            if (noktalar.size >= 2) {
                drawPath(
                    path = yol,
                    color = cizgiRenk,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            noktalar.forEach { pt ->
                drawCircle(color = noktaRenk, radius = 4.dp.toPx(), center = pt)
            }
        }
        Spacer(Modifier.height(DudukSpacing.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            gecmis.forEach { n ->
                Text(
                    text = "H${n.hafta}:#${n.sira}",
                    style = DudukHltvType.BadgeMicro,
                    color = DudukHltvColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun TakimHakemliMaclarSekmesi(
    durum: TakimAnalizi,
    onMacSec: (String) -> Unit,
) {
    val hakemli = durum.hakemliMaclar
    val hakemSayisi = remember(hakemli) { hakemli.count { it.kullaniciRolEtiketi != "MASA" } }
    val masaSayisi = remember(hakemli) { hakemli.count { it.kullaniciRolEtiketi == "MASA" } }

    Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg)) {
        if (hakemli.isNotEmpty()) {
            DudukCamYuzey(modifier = Modifier.fillMaxWidth(), sekil = DudukShape.Small) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(DudukSpacing.xl),
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                ) {
                    BaslikMetrikKutusu("TOPLAM GÖREV", "${hakemli.size}", DudukHltvColors.StarGold, Modifier.weight(1f))
                    BaslikMetrikKutusu("HAKEM", "$hakemSayisi", DudukHltvColors.BrandBlue, Modifier.weight(1f))
                    BaslikMetrikKutusu("MASA", "$masaSayisi", DudukHltvColors.LinkCyan, Modifier.weight(1f))
                }
            }
        }

        DudukCamYuzey(modifier = Modifier.fillMaxWidth(), sekil = DudukShape.Small) {
            if (hakemli.isEmpty()) {
                DudukBosDurum(
                    baslik = "Hakemli maç bulunmuyor",
                    aciklama = "Bu takımın arşivdeki maçlarında henüz görev kaydınız yer almıyor.",
                    ikon = Icons.Outlined.Sports,
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    hakemli.forEachIndexed { indeks, kayit ->
                        TakimMacSatiri(kayit = kayit, onMacSec = onMacSec)
                        if (kayit.mac.hakemListesi.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = DudukSpacing.xl,
                                        end = DudukSpacing.xl,
                                        bottom = DudukSpacing.base,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = DudukHltvColors.TextSecondary,
                                    modifier = Modifier.size(DudukSpacing.lg),
                                )
                                Spacer(Modifier.width(DudukSpacing.xs))
                                Text(
                                    text = kayit.mac.hakemListesi.joinToString(" · "),
                                    style = DudukHltvType.Caption10,
                                    color = DudukHltvColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (indeks < hakemli.lastIndex) DudukAyirici()
                    }
                }
            }
        }
    }
}

private fun ondalikBicimle(deger: Double): String = String.format(Locale.US, "%.1f", deger)

private fun ondalikIsaretliBicimle(deger: Double): String =
    if (deger >= 0.0) "+${ondalikBicimle(deger)}" else ondalikBicimle(deger)
