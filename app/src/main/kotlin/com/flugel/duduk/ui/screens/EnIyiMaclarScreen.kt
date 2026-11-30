package com.flugel.duduk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Salon
import com.flugel.duduk.data.model.TbfPuanSatiri
import com.flugel.duduk.domain.EnIyiMacOgesi
import com.flugel.duduk.domain.MacYildizi
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import com.flugel.duduk.ui.components.DudukBosDurum
import com.flugel.duduk.ui.components.DudukCamYuzey
import com.flugel.duduk.ui.components.DudukCip
import com.flugel.duduk.ui.components.DudukKaydirmaIzleyici
import com.flugel.duduk.ui.components.DudukRozet
import com.flugel.duduk.ui.components.DudukRozetTuru
import com.flugel.duduk.ui.components.IskeletGorunumu
import com.flugel.duduk.ui.components.ListeGirisHafizasiSaglayici
import com.flugel.duduk.ui.components.TakimLogosu
import com.flugel.duduk.ui.components.YildizGostergesi
import com.flugel.duduk.ui.components.dudukListeDolgusu
import com.flugel.duduk.ui.components.dudukTiklanabilir
import com.flugel.duduk.ui.components.geriSayimMetni
import com.flugel.duduk.ui.components.ilkGirisAnimasyonu
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import com.flugel.duduk.ui.theme.DudukTheme
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToInt

private val AY_KISALTMALARI = listOf(
    "Oca", "Şub", "Mar", "Nis", "May", "Haz",
    "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara",
)

/**
 * "Ankara'nın En İyi Maçları" ekranı.
 * Bu hafta / yaklaşan (+7 gün) maçlar içinden yıldız ve yüzdeliğe göre sıralı en çekişmeli maçları
 * HLTV maç satırı düzeni, önem yıldızı ve gerekçe çipleriyle listeler.
 */
@Composable
fun EnIyiMaclarScreen(
    maclar: List<EnIyiMacOgesi>,
    yukleniyor: Boolean,
    onMacSec: (String) -> Unit,
    modifier: Modifier = Modifier,
    takimLogolari: Map<String, String> = emptyMap(),
    salonBul: (String) -> Salon? = { null },
    macSiralamasi: (ArsivMaci) -> Pair<TbfPuanSatiri?, TbfPuanSatiri?> = { null to null },
    kullaniciAdi: String = "",
    icerikDolgusu: PaddingValues = dudukListeDolgusu(ekUst = DudukSpacing.md),
    yenile: (() -> Unit)? = null,
) {
    var seciliYildizEsigi by rememberSaveable { mutableIntStateOf(0) } // 0: Tümü, 4: 4★+, 3: 3★+
    val gosterilen = remember(maclar, seciliYildizEsigi) {
        if (seciliYildizEsigi <= 0) maclar else maclar.filter { it.yildiz.yildiz >= seciliYildizEsigi }
    }
    val simdi = remember { LocalDateTime.now(HatirlatmaHesaplayici.TR_SAAT_DILIMI) }
    val listeDurumu = rememberLazyListState()
    DudukKaydirmaIzleyici(listeDurumu)

    ListeGirisHafizasiSaglayici(anahtar = "en_iyi_maclar") {
        LazyColumn(
            state = listeDurumu,
            modifier = modifier
                .fillMaxSize()
                .background(DudukHltvColors.BgPrimary),
            contentPadding = icerikDolgusu,
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.base),
        ) {
            // Üst cam özet ve hızlı yıldız eşiği çipleri
            item(key = "en_iyi_baslik") {
                DudukCamYuzey(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "en_iyi_baslik", indeks = 0),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ankara'nın En İyi Maçları",
                                    style = DudukHltvType.SectionTitle16,
                                    color = DudukHltvColors.TextPureWhite,
                                )
                                Text(
                                    text = "Önümüzdeki 7 gün · ${gosterilen.size} öne çıkan karşılaşma",
                                    style = DudukHltvType.BodyMedium13,
                                    color = DudukHltvColors.TextSecondary,
                                )
                            }
                            DudukRozet(
                                metin = "TOP ${maclar.size}",
                                tur = DudukRozetTuru.OZEL,
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DudukCip(
                                metin = "Tümü (${maclar.size})",
                                secili = seciliYildizEsigi == 0,
                                tiklandi = { seciliYildizEsigi = 0 },
                            )
                            val dortArti = remember(maclar) { maclar.count { it.yildiz.yildiz >= 4 } }
                            DudukCip(
                                metin = "4★+ ($dortArti)",
                                secili = seciliYildizEsigi == 4,
                                tiklandi = { seciliYildizEsigi = if (seciliYildizEsigi == 4) 0 else 4 },
                            )
                            val ucArti = remember(maclar) { maclar.count { it.yildiz.yildiz >= 3 } }
                            DudukCip(
                                metin = "3★+ ($ucArti)",
                                secili = seciliYildizEsigi == 3,
                                tiklandi = { seciliYildizEsigi = if (seciliYildizEsigi == 3) 0 else 3 },
                            )
                        }
                    }
                }
            }

            if (yukleniyor && maclar.isEmpty()) {
                item(key = "en_iyi_iskelet") {
                    IskeletGorunumu(satirSayisi = 5)
                }
            } else if (gosterilen.isEmpty()) {
                item(key = "en_iyi_bos") {
                    DudukCamYuzey(
                        modifier = Modifier.fillMaxWidth(),
                        sekil = DudukShape.Small,
                    ) {
                        DudukBosDurum(
                            baslik = if (seciliYildizEsigi > 0 && maclar.isNotEmpty()) {
                                "${seciliYildizEsigi}★ ve üzeri maç bulunamadı"
                            } else {
                                "Yaklaşan öne çıkan maç yok"
                            },
                            aciklama = if (seciliYildizEsigi > 0 && maclar.isNotEmpty()) {
                                "Daha fazla maç görmek için yıldız süzgecini kaldırabilirsiniz."
                            } else {
                                "Önümüzdeki 7 gün içinde planlanmış fikstür kaydı henüz bulunmuyor."
                            },
                            ikon = Icons.Outlined.EmojiEvents,
                            eylemEtiketi = when {
                                seciliYildizEsigi > 0 && maclar.isNotEmpty() -> "Tümünü göster"
                                yenile != null -> "Yenile"
                                else -> null
                            },
                            eylem = when {
                                seciliYildizEsigi > 0 && maclar.isNotEmpty() -> ({ seciliYildizEsigi = 0 })
                                else -> yenile
                            },
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = gosterilen,
                    key = { _, oge -> oge.mac.anahtar },
                ) { indeks, oge ->
                    val (evSira, depSira) = remember(oge.mac.anahtar, macSiralamasi) {
                        macSiralamasi(oge.mac)
                    }
                    EnIyiMacSatirKarti(
                        oge = oge,
                        evSira = evSira,
                        depSira = depSira,
                        evLogo = takimLogolari[oge.mac.teamA],
                        depLogo = takimLogolari[oge.mac.teamB],
                        salon = salonBul(oge.mac.hall),
                        kullaniciAdi = kullaniciAdi,
                        simdi = simdi,
                        onTiklandi = { onMacSec(oge.mac.anahtar) },
                        modifier = Modifier
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = oge.mac.anahtar, indeks = indeks + 1),
                    )
                }
            }
        }
    }
}

@Composable
private fun EnIyiMacSatirKarti(
    oge: EnIyiMacOgesi,
    evSira: TbfPuanSatiri?,
    depSira: TbfPuanSatiri?,
    evLogo: String?,
    depLogo: String?,
    @Suppress("UNUSED_PARAMETER") salon: Salon?,
    kullaniciAdi: String,
    simdi: LocalDateTime,
    onTiklandi: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mac = oge.mac
    val gorevliyim = remember(mac, kullaniciAdi) {
        kullaniciAdi.isNotBlank() && mac.gorevliMi(kullaniciAdi)
    }
    val geriSayim = remember(mac.date, mac.time, simdi) {
        geriSayimMetni(mac, simdi)
    }
    val kisaTarih = remember(mac.date) {
        runCatching {
            val d = LocalDate.parse(mac.date.trim())
            "${d.dayOfMonth} ${AY_KISALTMALARI[d.monthValue - 1]}"
        }.getOrDefault(mac.date)
    }

    val siraRengi = when (oge.sira) {
        1 -> DudukHltvColors.RankGold
        2 -> DudukHltvColors.RankSilver
        3 -> DudukHltvColors.RankBronze
        else -> DudukHltvColors.SurfaceLevel3
    }

    DudukCamYuzey(
        modifier = modifier
            .fillMaxWidth()
            .dudukTiklanabilir(tiklandi = onTiklandi),
        sekil = DudukShape.Small,
        secili = gorevliyim,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
        ) {
            // 1. Üst şerit: Sıra rozeti + Lig/Grup + Geri sayım + Yıldızlar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = DudukSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(DudukShape.ExtraSmall)
                            .background(siraRengi)
                            .padding(horizontal = DudukSpacing.sm, vertical = DudukSpacing.xxs),
                    ) {
                        Text(
                            text = "#${oge.sira}",
                            style = DudukHltvType.BadgeMicro,
                            color = DudukHltvColors.TextPureWhite,
                        )
                    }
                    val ligBaslik = buildString {
                        append(mac.league.ifBlank { mac.matchType })
                        if (!mac.grup.isNullOrBlank()) append(" · Grup ${mac.grup}")
                    }
                    Text(
                        text = ligBaslik,
                        style = DudukHltvType.Caption10,
                        fontWeight = FontWeight.SemiBold,
                        color = DudukHltvColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (gorevliyim) {
                        DudukRozet(metin = "GÖREVİM", tur = DudukRozetTuru.OZEL)
                    }
                    if (geriSayim != null) {
                        DudukRozet(metin = geriSayim, tur = DudukRozetTuru.NOTR)
                    }
                    YildizGostergesi(
                        macYildizi = oge.yildiz,
                        renk = DudukHltvColors.StarGold,
                    )
                }
            }

            // 2. HLTV maç satırı gövdesi: Tarih/Saat solda | İki takım | Yüzdelik/Güven sağda
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.width(52.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = mac.time.ifBlank { "--:--" },
                        style = DudukHltvType.Numeric13,
                        color = DudukHltvColors.TextPureWhite,
                    )
                    Text(
                        text = kisaTarih,
                        style = DudukHltvType.Caption10,
                        color = DudukHltvColors.TextSecondary,
                        maxLines = 1,
                    )
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = DudukSpacing.md)
                        .width(DudukDimens.dividerThickness)
                        .fillMaxHeight()
                        .background(DudukHltvColors.BorderLevel2),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                ) {
                    EnIyiTakimSatiri(
                        takimAdi = mac.teamA,
                        logoUrl = evLogo ?: evSira?.teamLogo?.takeIf { it.isNotBlank() },
                        puanSatiri = evSira,
                    )
                    EnIyiTakimSatiri(
                        takimAdi = mac.teamB,
                        logoUrl = depLogo ?: depSira?.teamLogo?.takeIf { it.isNotBlank() },
                        puanSatiri = depSira,
                    )
                }

                Column(
                    modifier = Modifier.padding(start = DudukSpacing.md),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "P${oge.yildiz.puan.roundToInt()}",
                        style = DudukHltvType.Numeric13,
                        color = DudukHltvColors.StarGold,
                    )
                    Text(
                        text = "%${oge.yildiz.yuzdelik.roundToInt()}",
                        style = DudukHltvType.Caption10,
                        color = DudukHltvColors.TextSecondary,
                    )
                }
            }

            // 3. Gerekçe çipleri
            if (oge.oneCikanGerekceler.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                ) {
                    oge.oneCikanGerekceler.forEach { gerekce ->
                        Box(
                            modifier = Modifier
                                .clip(DudukShape.Chip)
                                .background(DudukHltvColors.LinkCyanBg)
                                .border(
                                    width = DudukDimens.cardBorderWidth,
                                    color = DudukHltvColors.BorderSubtle,
                                    shape = DudukShape.Chip,
                                )
                                .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.xs),
                        ) {
                            Text(
                                text = gerekce,
                                style = DudukHltvType.Caption10,
                                fontWeight = FontWeight.SemiBold,
                                color = DudukHltvColors.LinkCyan,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // 4. Alt şerit: Salon ve hakemler
            if (mac.hall.isNotBlank() || mac.hakemListesi.isNotEmpty()) {
                HorizontalDivider(
                    thickness = DudukDimens.dividerThickness,
                    color = DudukHltvColors.ListDivider,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (mac.hall.isNotBlank()) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = DudukHltvColors.TextSecondary,
                                modifier = Modifier.size(DudukDimens.rowIcon),
                            )
                            Spacer(Modifier.width(DudukSpacing.xs))
                            Text(
                                text = mac.hall,
                                style = DudukHltvType.Caption10,
                                color = DudukHltvColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (mac.hakemListesi.isNotEmpty()) {
                        Row(
                            modifier = Modifier.padding(start = DudukSpacing.md),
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
                                text = mac.hakemListesi.joinToString(" · ") { it.split(' ').lastOrNull() ?: it },
                                style = DudukHltvType.Caption10,
                                color = DudukHltvColors.TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnIyiTakimSatiri(
    takimAdi: String,
    logoUrl: String?,
    puanSatiri: TbfPuanSatiri?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
    ) {
        TakimLogosu(
            takimAdi = takimAdi,
            logoUrl = logoUrl,
            boyut = DudukDimens.teamLogoList,
        )
        Text(
            text = takimAdi,
            style = DudukHltvType.BodyMediumBold13,
            color = DudukHltvColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (puanSatiri != null) {
            Text(
                text = "#${puanSatiri.sira} (${puanSatiri.g}-${puanSatiri.m})",
                style = DudukHltvType.Caption10,
                color = DudukHltvColors.TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EnIyiMaclarScreenOnizleme() {
    val ornekMac = ArsivMaci(
        anahtar = "ANK-ABEL-A-2026-099|2026-11-24|19:30",
        matchNumber = "ANK-ABEL-A-2026-099",
        matchType = "BÖLGE",
        date = "2026-11-24",
        time = "19:30",
        hall = "ANKARA SPOR SALONU KÜÇÜK",
        league = "BÜYÜK ERKEK A",
        grup = "A",
        teamA = "ANKARA DSİ SK",
        teamB = "TÜRK TELEKOM",
        hakemler = listOf("HAKEM 015", "HAKEM 013"),
    )
    DudukTheme {
        EnIyiMaclarScreen(
            maclar = listOf(
                EnIyiMacOgesi(
                    mac = ornekMac,
                    yildiz = MacYildizi(
                        yildiz = 5,
                        puan = 81.2,
                        yuzdelik = 96.4,
                        guven = 0.90,
                        gerekceler = listOf("Büyükler A kümesi", "İlk 2 takım (#1 vs #2)", "Son maç 3 sayı fark"),
                    ),
                    sira = 1,
                    ozetNeden = "Büyükler A kümesi · İlk 2 takım (#1 vs #2)",
                    oneCikanGerekceler = listOf("Büyükler A kümesi", "İlk 2 takım (#1 vs #2)", "Son maç 3 sayı fark"),
                ),
            ),
            yukleniyor = false,
            onMacSec = {},
        )
    }
}
