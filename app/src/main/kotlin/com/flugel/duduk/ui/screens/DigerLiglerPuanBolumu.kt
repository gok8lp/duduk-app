package com.flugel.duduk.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flugel.duduk.data.model.DigerLigPuanGrubu
import com.flugel.duduk.data.model.DigerLigPuanSatiri
import com.flugel.duduk.data.model.DigerLigYardimcisi
import com.flugel.duduk.data.model.LigDurumu
import com.flugel.duduk.data.model.LigKaydi
import com.flugel.duduk.ui.components.DudukBosDurum
import com.flugel.duduk.ui.components.DudukCamYuzey
import com.flugel.duduk.ui.components.DudukHataDurumu
import com.flugel.duduk.ui.components.DudukRozet
import com.flugel.duduk.ui.components.DudukRozetTuru
import com.flugel.duduk.ui.components.IskeletGorunumu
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
import com.flugel.duduk.ui.theme.DudukTheme

/**
 * Puan Durumu sekmesi altında TBF dışındaki ligler için parametreli bölüm/sekme bileşeni.
 *
 * Tasarım kuralları:
 * - HLTV Ranking satır düzeni (`kullanici-cihaz-gozlem.md §5`):
 *   Sıra no (`#1` altın, `#2` gümüş, `#3` bronz) | Takım logosu | Takım adı + Puan/G-M/O/(A:Y) | Averaj.
 * - Her grup kartının altında gerçek kaynak adı/URL'si (`"Kaynak: …"`) gösterilir.
 * - Doğrulanmış veri kaynağı yoksa uydurma tablo üretilmez; dürüst boş durum
 *   (`"Bu lig için kaynak bulunamadı"`) ve varsa atamalarda görülen TBF-dışı ligler gösterilir.
 */
@Composable
fun DigerLiglerPuanBolumu(
    gruplar: List<DigerLigPuanGrubu>,
    modifier: Modifier = Modifier,
    tbfDisiLigler: List<LigKaydi> = emptyList(),
    yukleniyor: Boolean = false,
    hataMesaji: String? = null,
    yenidenDene: (() -> Unit)? = null,
    kaynakAcildiginde: ((String) -> Unit)? = null,
    takimSecildiginde: ((DigerLigPuanGrubu, DigerLigPuanSatiri) -> Unit)? = null,
) {
    val suzulmusLigler = remember(tbfDisiLigler) {
        DigerLigYardimcisi.tbfDisiLigleriSuz(tbfDisiLigler)
    }
    val benzersizLigler = remember(gruplar) {
        gruplar.map { it.lig }.filter { it.isNotBlank() }.distinct()
    }
    var seciliLig by remember(benzersizLigler) { mutableStateOf<String?>(null) }
    val gosterilenGruplar = remember(gruplar, seciliLig) {
        DigerLigYardimcisi.ligGruplariniSuz(gruplar, seciliLig)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
    ) {
        when {
            yukleniyor && gruplar.isEmpty() -> {
                IskeletGorunumu(satirSayisi = 3)
            }

            hataMesaji != null && gruplar.isEmpty() -> {
                DudukCamYuzey(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ilkGirisAnimasyonu(anahtar = "diger_lig_hata", indeks = 0),
                    sekil = DudukShape.Small,
                ) {
                    DudukHataDurumu(
                        mesaj = hataMesaji,
                        tekrarDene = yenidenDene,
                    )
                }
            }

            gruplar.isEmpty() -> {
                DigerLigKaynakBulunamadiKarti(
                    yenidenDene = yenidenDene,
                    modifier = Modifier.ilkGirisAnimasyonu(anahtar = "diger_lig_bos", indeks = 0),
                )

                if (suzulmusLigler.isNotEmpty()) {
                    AtamalardakiTbfDisiLiglerKarti(
                        ligler = suzulmusLigler,
                        modifier = Modifier.ilkGirisAnimasyonu(anahtar = "diger_lig_kayitlar", indeks = 1),
                    )
                }
            }

            else -> {
                if (benzersizLigler.size > 1) {
                    DigerLigSeciciSeridi(
                        ligler = benzersizLigler,
                        seciliLig = seciliLig,
                        ligSecildiginde = { seciliLig = it },
                    )
                }

                gosterilenGruplar.forEachIndexed { indeks, grup ->
                    DigerLigPuanGrubuKarti(
                        grup = grup,
                        kaynakAcildiginde = kaynakAcildiginde,
                        takimSecildiginde = takimSecildiginde,
                        modifier = Modifier.ilkGirisAnimasyonu(
                            anahtar = "diger_lig_grup_${grup.lig}_${grup.grup.orEmpty()}_$indeks",
                            indeks = indeks,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DigerLigSeciciSeridi(
    ligler: List<String>,
    seciliLig: String?,
    ligSecildiginde: (String?) -> Unit,
) {
    DudukCamYuzey(
        modifier = Modifier.fillMaxWidth(),
        sekil = DudukShape.Small,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            Text(
                text = "TBF DIŞI LİG (${ligler.size})",
                style = DudukHltvType.Overline11,
                color = DudukHltvColors.TextSecondary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
                item(key = "diger_lig_tumu") {
                    DigerLigSecimCipi(
                        etiket = "Tümü (${ligler.size})",
                        secili = seciliLig == null,
                        tiklandiginda = { ligSecildiginde(null) },
                    )
                }
                items(ligler, key = { it }) { ligAdi ->
                    DigerLigSecimCipi(
                        etiket = ligAdi,
                        secili = seciliLig == ligAdi,
                        tiklandiginda = {
                            ligSecildiginde(if (seciliLig == ligAdi) null else ligAdi)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DigerLigKaynakBulunamadiKarti(
    yenidenDene: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    DudukCamYuzey(
        modifier = modifier.fillMaxWidth(),
        sekil = DudukShape.Small,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            DudukBosDurum(
                baslik = "Bu lig için kaynak bulunamadı",
                aciklama = "TBF dışındaki ligler (okul, gelişim, özel turnuva ve diğer iller/ulusal ligler) " +
                    "için doğrulanmış bir puan durumu kaynağı şu an mevcut değil.",
                ikon = Icons.Outlined.EmojiEvents,
                eylemEtiketi = if (yenidenDene != null) "Yeniden dene" else null,
                eylem = yenidenDene,
            )
            HorizontalDivider(
                thickness = DudukDimens.dividerThickness,
                color = DudukHltvColors.ListDivider,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = DudukHltvColors.TextSecondary,
                    modifier = Modifier.size(DudukDimens.rowIcon),
                )
                Text(
                    text = "Kaynak: Bu lig için puan durumu kaynağı yok (sahte veri gösterilmez)",
                    style = DudukHltvType.BodyMedium13,
                    color = DudukHltvColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun AtamalardakiTbfDisiLiglerKarti(
    ligler: List<LigKaydi>,
    modifier: Modifier = Modifier,
) {
    DudukCamYuzey(
        modifier = modifier.fillMaxWidth(),
        sekil = DudukShape.Small,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DudukSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Atamalarda Görülen TBF Dışı Ligler (${ligler.size})",
                    style = DudukHltvType.SectionTitle16,
                    color = DudukHltvColors.TextPureWhite,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(DudukSpacing.md))
                DudukRozet(
                    metin = "Kaynak yok",
                    tur = DudukRozetTuru.NOTR,
                )
            }

            Text(
                text = "Bu ligler arşivdeki maç atamalarından tespit edildi; ancak kamuya açık bir puan tablosu kaynağı bulunamadı.",
                style = DudukHltvType.BodyMedium13,
                color = DudukHltvColors.TextSecondary,
            )

            HorizontalDivider(
                thickness = DudukDimens.dividerThickness,
                color = DudukHltvColors.BorderLevel1,
            )

            Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
                ligler.forEach { kayit ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(DudukShape.Chip)
                            .background(DudukHltvColors.SurfaceLevel2)
                            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Chip)
                            .padding(horizontal = DudukSpacing.base, vertical = DudukSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(DudukSpacing.xxs),
                        ) {
                            Text(
                                text = buildString {
                                    append(kayit.league)
                                    if (!kayit.grup.isNullOrBlank()) append(" · Grup ${kayit.grup}")
                                },
                                style = DudukHltvType.BodyMediumBold13,
                                color = DudukHltvColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${DigerLigYardimcisi.turAciklamasi(kayit.matchType)} · Bu lig için kaynak bulunamadı",
                                style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                                color = DudukHltvColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(DudukSpacing.md))
                        DudukRozet(
                            metin = kayit.matchType.ifBlank { "DİĞER" },
                            tur = if (kayit.durum == LigDurumu.KATALOGDA) DudukRozetTuru.OZEL else DudukRozetTuru.NOTR,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DigerLigPuanGrubuKarti(
    grup: DigerLigPuanGrubu,
    kaynakAcildiginde: ((String) -> Unit)?,
    takimSecildiginde: ((DigerLigPuanGrubu, DigerLigPuanSatiri) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var acikTakimAdi by remember(grup.lig, grup.grup) { mutableStateOf<String?>(null) }
    val baslikMetni = remember(grup.lig, grup.grup) {
        if (grup.grup.isNullOrBlank()) grup.lig else "${grup.lig} · ${grup.grup}"
    }
    val sagCipMetni = remember(grup.hafta, grup.guncellemeMetni) {
        listOfNotNull(
            grup.hafta?.takeIf { it.isNotBlank() },
            grup.guncellemeMetni?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
    ) {
        // HLTV Ranking Bölüm Başlığı + Tarih/Hafta Çipi
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = DudukSpacing.xs, bottom = DudukSpacing.xxs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = DudukSpacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(DudukHltvColors.BrandBlue),
                )
                Text(
                    text = baslikMetni,
                    style = DudukHltvType.SectionTitle16,
                    color = DudukHltvColors.TextPureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (sagCipMetni.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(DudukShape.Chip)
                        .background(DudukHltvColors.SurfaceLevel2)
                        .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Chip)
                        .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.xs),
                ) {
                    Text(
                        text = sagCipMetni,
                        style = DudukHltvType.Overline11,
                        color = DudukHltvColors.TextPrimary,
                        maxLines = 1,
                    )
                }
            }
        }

        // HLTV Sıralama Kartı
        DudukCamYuzey(
            modifier = Modifier.fillMaxWidth(),
            sekil = DudukShape.Small,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (grup.satirlar.isEmpty()) {
                    DudukBosDurum(
                        baslik = "Bu grup için sıralama satırı yok",
                        aciklama = "Kaynak henüz puan tablosu yayınlamamış.",
                        ikon = Icons.Outlined.EmojiEvents,
                    )
                } else {
                    grup.satirlar.forEachIndexed { indeks, satir ->
                        val secili = acikTakimAdi == satir.takimAdi
                        DigerLigSiralamaSatiri(
                            satir = satir,
                            secili = secili,
                            tiklandiginda = {
                                acikTakimAdi = if (secili) null else satir.takimAdi
                                takimSecildiginde?.invoke(grup, satir)
                            },
                        )
                        if (indeks < grup.satirlar.lastIndex) {
                            HorizontalDivider(
                                thickness = DudukDimens.dividerThickness,
                                color = DudukHltvColors.ListDivider,
                            )
                        }
                    }
                }

                // Kaynak adı / URL şeridi
                HorizontalDivider(
                    thickness = DudukDimens.dividerThickness,
                    color = DudukHltvColors.BorderLevel1,
                )
                DigerLigKaynakSeridi(
                    kaynakAdi = grup.kaynakAdi,
                    kaynakUrl = grup.kaynakUrl,
                    kaynakAcildiginde = kaynakAcildiginde,
                )
            }
        }
    }
}

@Composable
private fun DigerLigSiralamaSatiri(
    satir: DigerLigPuanSatiri,
    secili: Boolean,
    tiklandiginda: () -> Unit,
) {
    val siraRengi = siraRengi(satir.sira)
    val avMetin = if (satir.averaj >= 0) "+${satir.averaj}" else "${satir.averaj}"
    val avRengi = when {
        satir.averaj > 0 -> DudukHltvColors.WinBarGreen
        satir.averaj < 0 -> DudukHltvColors.AlertCoral
        else -> DudukHltvColors.TextSecondary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (secili) DudukHltvColors.SelectedRowBg else Color.Transparent)
            .dudukTiklanabilir(tiklandi = tiklandiginda)
            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.width(DudukDimens.rankColumnWidth),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "#${satir.sira}",
                    style = if (satir.sira <= 3) DudukHltvType.Numeric13 else DudukHltvType.BodyMediumBold13,
                    color = siraRengi,
                )
            }

            TakimLogosu(
                takimAdi = satir.takimAdi,
                logoUrl = satir.logoUrl,
                boyut = DudukDimens.teamLogoRanking,
            )

            Spacer(Modifier.width(DudukSpacing.lg))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.xxs),
            ) {
                Text(
                    text = satir.takimAdi,
                    style = DudukHltvType.BodyMediumBold13.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = DudukHltvColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${satir.puan} Puan · ${satir.galibiyet}G-${satir.maglubiyet}M · ${satir.oynanan}O (${satir.atilan}:${satir.yenen})",
                    style = DudukHltvType.BodyMedium13.copy(fontSize = 12.sp),
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(DudukSpacing.md))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = avMetin,
                    style = DudukHltvType.Numeric13.copy(fontSize = 14.sp),
                    color = avRengi,
                )
                Text(
                    text = "AV",
                    style = DudukHltvType.BadgeMicro,
                    color = DudukHltvColors.TextSecondary,
                )
            }
        }

        AnimatedVisibility(
            visible = secili,
            enter = expandVertically(tween(DudukHareket.SURE_HIZLI_MS)) + fadeIn(tween(DudukHareket.SURE_HIZLI_MS)),
            exit = shrinkVertically(tween(DudukHareket.SURE_HIZLI_MS)) + fadeOut(tween(DudukHareket.SURE_HIZLI_MS)),
        ) {
            Column {
                Spacer(Modifier.height(DudukSpacing.md))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DudukShape.Chip)
                        .background(DudukHltvColors.SurfaceLevel2)
                        .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Chip)
                        .padding(horizontal = DudukSpacing.base, vertical = DudukSpacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DigerLigDetayMetrik("Oynanan", "${satir.oynanan}")
                    DigerLigDetayMetrik("Galibiyet", "${satir.galibiyet}")
                    DigerLigDetayMetrik("Mağlubiyet", "${satir.maglubiyet}")
                    DigerLigDetayMetrik("Atılan", "${satir.atilan}")
                    DigerLigDetayMetrik("Yenen", "${satir.yenen}")
                    DigerLigDetayMetrik("Puan", "${satir.puan}")
                }
            }
        }
    }
}

@Composable
private fun DigerLigKaynakSeridi(
    kaynakAdi: String,
    kaynakUrl: String,
    kaynakAcildiginde: ((String) -> Unit)?,
) {
    val acilabilir = kaynakAcildiginde != null && kaynakUrl.isNotBlank()
    val metin = remember(kaynakAdi, kaynakUrl) {
        DigerLigYardimcisi.kaynakGosterimMetni(kaynakAdi, kaynakUrl)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (acilabilir) {
                    Modifier.dudukTiklanabilir { kaynakAcildiginde(kaynakUrl) }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = metin,
            style = DudukHltvType.BodyMedium13.copy(fontSize = 12.sp),
            color = if (acilabilir) DudukHltvColors.LinkCyan else DudukHltvColors.TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (acilabilir) {
            Spacer(Modifier.width(DudukSpacing.md))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = "Kaynağı aç",
                tint = DudukHltvColors.LinkCyan,
                modifier = Modifier.size(DudukDimens.rowIcon),
            )
        }
    }
}

@Composable
private fun DigerLigSecimCipi(
    etiket: String,
    secili: Boolean,
    tiklandiginda: () -> Unit,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val zemin by animateColorAsState(
        targetValue = if (secili) DudukHltvColors.LinkCyanBg else DudukHltvColors.RowOdd,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
        label = "digerLigCipZemin",
    )
    val kenarlik by animateColorAsState(
        targetValue = if (secili) DudukHltvColors.LinkCyan else DudukHltvColors.BorderSubtle,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
        label = "digerLigCipKenar",
    )
    val metinRengi by animateColorAsState(
        targetValue = if (secili) DudukHltvColors.LinkCyan else DudukHltvColors.TextPrimary,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
        label = "digerLigCipMetin",
    )

    Box(
        modifier = Modifier
            .clip(DudukShape.Chip)
            .background(zemin)
            .border(DudukDimens.cardBorderWidth, kenarlik, DudukShape.Chip)
            .dudukTiklanabilir(tiklandi = tiklandiginda)
            .padding(horizontal = DudukSpacing.base, vertical = DudukSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = etiket,
            style = DudukHltvType.BodyMedium13.copy(
                fontSize = 12.sp,
                fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal,
            ),
            color = metinRengi,
            maxLines = 1,
        )
    }
}

@Composable
private fun DigerLigDetayMetrik(etiket: String, deger: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = deger,
            style = DudukHltvType.Numeric13.copy(fontSize = 12.sp),
            color = DudukHltvColors.TextPureWhite,
        )
        Text(
            text = etiket,
            style = DudukHltvType.Caption10.copy(fontSize = 9.sp, lineHeight = 12.sp),
            color = DudukHltvColors.TextSecondary,
        )
    }
}

private fun siraRengi(sira: Int): Color = when (sira) {
    1 -> DudukHltvColors.RankGold
    2 -> DudukHltvColors.RankSilver
    3 -> DudukHltvColors.RankBronze
    else -> DudukHltvColors.TextSecondary
}

@Preview(showBackground = true, backgroundColor = 0xFF1C2229)
@Composable
private fun DigerLiglerPuanBolumuBosPreview() {
    DudukTheme {
        DigerLiglerPuanBolumu(
            gruplar = emptyList(),
            tbfDisiLigler = listOf(
                LigKaydi(matchType = "AGL", league = "U11 PREMİUM", durum = LigDurumu.TANINMAYAN),
                LigKaydi(matchType = "OKUL", league = "GENÇ ERKEKLER A", durum = LigDurumu.TANINMAYAN),
            ),
            modifier = Modifier.padding(DudukSpacing.xl),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1C2229)
@Composable
private fun DigerLiglerPuanBolumuVeriliPreview() {
    DudukTheme {
        DigerLiglerPuanBolumu(
            gruplar = listOf(
                DigerLigPuanGrubu(
                    lig = "Örnek Lig",
                    grup = "A Grubu",
                    kaynakAdi = "Örnek Kaynak",
                    kaynakUrl = "https://example.org",
                    hafta = "3. Hafta",
                    satirlar = listOf(
                        DigerLigPuanSatiri(1, "TAKIM A", 3, 3, 0, 210, 150, 60, 6),
                        DigerLigPuanSatiri(2, "TAKIM B", 3, 2, 1, 185, 170, 15, 5),
                    ),
                ),
            ),
            modifier = Modifier.padding(DudukSpacing.xl),
        )
    }
}
