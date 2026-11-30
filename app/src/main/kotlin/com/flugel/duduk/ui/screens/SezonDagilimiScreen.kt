package com.flugel.duduk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.flugel.duduk.domain.BirlikteHakemOzeti
import com.flugel.duduk.domain.DagilimDilimi
import com.flugel.duduk.domain.GunDagilimKalemi
import com.flugel.duduk.domain.SezonAylikSayi
import com.flugel.duduk.domain.SezonDagilimi
import com.flugel.duduk.domain.SezonDagilimiHesaplayici
import com.flugel.duduk.ui.components.DudukAylikSutunGrafik
import com.flugel.duduk.ui.components.DudukAyirici
import com.flugel.duduk.ui.components.DudukBolumBasligi
import com.flugel.duduk.ui.components.DudukBosDurum
import com.flugel.duduk.ui.components.DudukCip
import com.flugel.duduk.ui.components.DudukHalkaGrafik
import com.flugel.duduk.ui.components.DudukKart
import com.flugel.duduk.ui.components.DudukKaydirmaIzleyici
import com.flugel.duduk.ui.components.DudukRozet
import com.flugel.duduk.ui.components.DudukRozetTuru
import com.flugel.duduk.ui.components.DudukUstCubuk
import com.flugel.duduk.ui.components.DudukYatayCubukGrafik
import com.flugel.duduk.ui.components.GrafikCubukVerisi
import com.flugel.duduk.ui.components.GrafikDilimVerisi
import com.flugel.duduk.ui.components.GrafikSutunVerisi
import com.flugel.duduk.ui.components.IskeletGorunumu
import com.flugel.duduk.ui.components.LocalDudukIcerikBoslugu
import com.flugel.duduk.ui.components.dudukTiklanabilir
import com.flugel.duduk.ui.components.ilkGirisAnimasyonu
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import com.flugel.duduk.ui.theme.DudukTheme
import java.time.DayOfWeek

private enum class SezonDagilimIcerikTuru {
    SEZON_SECICI,
    ISKELET,
    BOS_DURUM,
    OZET_KART,
    BOLUM_BASLIGI,
    GRAFIK_KARTI,
    PARTNER_SATIRI,
}

@Immutable
private data class SezonGrafikVeriPaketi(
    val aylikSutunlar: List<GrafikSutunVerisi>,
    val rolDilimleri: List<GrafikDilimVerisi>,
    val ligDilimleri: List<GrafikDilimVerisi>,
    val salonCubuklari: List<GrafikCubukVerisi>,
    val gunSutunlari: List<GrafikSutunVerisi>,
    val enYuksekPartnerMac: Int,
)

/**
 * Sezonluk genişletilmiş istatistik ve Canvas grafik ekranı.
 * ViewModel'e bağlı değildir; tüm verileri ve geri çağrıları düz parametrelerle alır.
 */
@Composable
fun SezonDagilimiScreen(
    dagilim: SezonDagilimi,
    mevcutSezonlar: List<String>,
    seciliSezon: String,
    sezonSecildi: (String) -> Unit,
    geriDon: () -> Unit,
    modifier: Modifier = Modifier,
    yukleniyor: Boolean = false,
    hakemSecildiginde: ((String) -> Unit)? = null,
    ustCubukGoster: Boolean = false,
    icerikUstBosluk: Dp = if (ustCubukGoster) 0.dp else LocalDudukIcerikBoslugu.current.calculateTopPadding(),
    icerikAltBosluk: Dp = LocalDudukIcerikBoslugu.current.calculateBottomPadding(),
) {
    val listeDurumu = rememberLazyListState()
    DudukKaydirmaIzleyici(listeDurumu)

    val grafikPaketi = remember(dagilim) {
        val rolRenkleri = listOf(
            DudukHltvColors.WinBarGreen,
            DudukHltvColors.LinkCyan,
            DudukHltvColors.StarGold,
            DudukHltvColors.BrandBlue,
        )
        SezonGrafikVeriPaketi(
            aylikSutunlar = dagilim.aylikDagilim.map { ay ->
                GrafikSutunVerisi(
                    anahtar = ay.donem,
                    kisaEtiket = ay.kisaEtiket,
                    uzunEtiket = ay.uzunEtiket,
                    birincilDeger = ay.hakemMaci,
                    ikincilDeger = ay.masaMaci,
                )
            },
            rolDilimleri = dagilim.rolDagilimi.mapIndexed { idx, r ->
                GrafikDilimVerisi(
                    etiket = r.etiket,
                    deger = r.sayi,
                    renk = rolRenkleri.getOrElse(idx) { DudukHltvColors.BrandBlue },
                )
            },
            ligDilimleri = dagilim.ligDagilimi.map { l ->
                GrafikDilimVerisi(
                    etiket = l.etiket,
                    deger = l.sayi,
                    digerMi = l.digerMi,
                )
            },
            salonCubuklari = dagilim.salonDagilimi.map { s ->
                GrafikCubukVerisi(
                    etiket = s.etiket,
                    deger = s.sayi,
                    yuzde = s.yuzde,
                    digerMi = s.digerMi,
                )
            },
            gunSutunlari = dagilim.haftaninGunuDagilimi.map { g ->
                GrafikSutunVerisi(
                    anahtar = g.gun.name,
                    kisaEtiket = g.kisaEtiket,
                    uzunEtiket = g.tamEtiket,
                    birincilDeger = g.hakemMaci,
                    ikincilDeger = g.masaMaci,
                )
            },
            enYuksekPartnerMac = (dagilim.birlikteHakemler.maxOfOrNull { it.birlikteMacSayisi } ?: 1)
                .coerceAtLeast(1),
        )
    }

    val sezonSecenekleri = remember(mevcutSezonlar, seciliSezon) {
        buildList {
            if (seciliSezon.isNotBlank() && seciliSezon !in mevcutSezonlar) add(seciliSezon)
            addAll(mevcutSezonlar)
        }.distinct()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary),
    ) {
        if (ustCubukGoster) {
            DudukUstCubuk(
                baslik = "Sezon Dağılımı",
                geriTiklandi = geriDon,
                yukleniyor = yukleniyor,
            )
        }

        LazyColumn(
            state = listeDurumu,
            modifier = Modifier
                .fillMaxSize()
                .background(DudukHltvColors.BgPrimary),
            contentPadding = PaddingValues(
                top = if (ustCubukGoster) DudukSpacing.lg else icerikUstBosluk + DudukSpacing.lg,
                bottom = icerikAltBosluk + DudukSpacing.xl,
                start = DudukSpacing.xl,
                end = DudukSpacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
        ) {
            if (sezonSecenekleri.size > 1) {
                item(
                    key = "sezon_secici_seridi",
                    contentType = SezonDagilimIcerikTuru.SEZON_SECICI,
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                    ) {
                        items(
                            items = sezonSecenekleri,
                            key = { "sezon_cip_$it" },
                            contentType = { SezonDagilimIcerikTuru.SEZON_SECICI },
                        ) { sezon ->
                            DudukCip(
                                metin = sezon,
                                secili = sezon == seciliSezon,
                                tiklandi = { sezonSecildi(sezon) },
                            )
                        }
                    }
                }
            }

            if (yukleniyor && dagilim.toplamMac == 0) {
                item(
                    key = "sezon_iskelet",
                    contentType = SezonDagilimIcerikTuru.ISKELET,
                ) {
                    IskeletGorunumu(satirSayisi = 5)
                }
            } else if (dagilim.toplamMac == 0) {
                item(
                    key = "sezon_bos_durum",
                    contentType = SezonDagilimIcerikTuru.BOS_DURUM,
                ) {
                    val ilkAlternatifSezon = sezonSecenekleri.firstOrNull { it != seciliSezon }
                    DudukKart(modifier = Modifier.fillMaxWidth()) {
                        DudukBosDurum(
                            baslik = "Bu sezonda görev bulunmuyor",
                            aciklama = "${dagilim.sezonEtiketi} sezonu (Eylül–Haziran) için arşivde size ait maç kaydı yok.",
                            ikon = Icons.Outlined.BarChart,
                            eylemEtiketi = ilkAlternatifSezon?.let { "$it Sezonuna Geç" },
                            eylem = ilkAlternatifSezon?.let { hedef -> { sezonSecildi(hedef) } },
                        )
                    }
                }
            } else {
                // 1) Sezon Özeti Başlık Kartı
                item(
                    key = "sezon_ozet_karti",
                    contentType = SezonDagilimIcerikTuru.OZET_KART,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "sezon_ozet_${dagilim.sezonEtiketi}", indeks = 0),
                    ) {
                        SezonOzetKarti(dagilim = dagilim)
                    }
                }

                // 2) Ay Ay Maç Sayısı (Eylül–Haziran)
                item(
                    key = "baslik_aylik_grafik",
                    contentType = SezonDagilimIcerikTuru.BOLUM_BASLIGI,
                ) {
                    DudukBolumBasligi(
                        baslik = "Aylık Maç Yoğunluğu",
                        sagMetin = dagilim.enYogunAy?.let { "Zirve: ${it.kisaEtiket} (${it.toplamMac})" },
                        modifier = Modifier.padding(horizontal = DudukSpacing.xxs),
                    )
                }
                item(
                    key = "kart_aylik_grafik",
                    contentType = SezonDagilimIcerikTuru.GRAFIK_KARTI,
                ) {
                    DudukKart(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "sezon_aylik_${dagilim.sezonEtiketi}", indeks = 1),
                    ) {
                        Text(
                            text = "Eylül – Haziran Sezon Akışı",
                            style = DudukHltvType.BodyMediumBold13,
                            color = DudukHltvColors.TextPrimary,
                        )
                        Spacer(Modifier.height(DudukSpacing.xs))
                        Text(
                            text = "Bir aya dokunarak hakem ve masa görev dökümünü inceleyin.",
                            style = DudukHltvType.Caption10,
                            color = DudukHltvColors.TextSecondary,
                        )
                        Spacer(Modifier.height(DudukSpacing.lg))
                        DudukAylikSutunGrafik(
                            sutunlar = grafikPaketi.aylikSutunlar,
                            erisimBasligi = "${dagilim.sezonEtiketi} sezonu aylık maç sayısı",
                        )
                    }
                }

                // 3) Rol Dağılımı (Donut Grafik)
                item(
                    key = "baslik_rol_dagilimi",
                    contentType = SezonDagilimIcerikTuru.BOLUM_BASLIGI,
                ) {
                    DudukBolumBasligi(
                        baslik = "Görev Rolü Dağılımı",
                        sagMetin = "${dagilim.toplamMac} görev",
                        modifier = Modifier.padding(horizontal = DudukSpacing.xxs),
                    )
                }
                item(
                    key = "kart_rol_dagilimi",
                    contentType = SezonDagilimIcerikTuru.GRAFIK_KARTI,
                ) {
                    DudukKart(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "sezon_rol_${dagilim.sezonEtiketi}", indeks = 2),
                    ) {
                        DudukHalkaGrafik(
                            dilimler = grafikPaketi.rolDilimleri,
                            erisimBasligi = "Görev rolü dağılımı",
                            merkezAltEtiket = "GÖREV",
                            birimEtiketi = "görev",
                        )
                    }
                }

                // 4) Lig Dağılımı (Donut Grafik)
                item(
                    key = "baslik_lig_dagilimi",
                    contentType = SezonDagilimIcerikTuru.BOLUM_BASLIGI,
                ) {
                    DudukBolumBasligi(
                        baslik = "Lig Dağılımı",
                        sagMetin = "${dagilim.farkliLigSayisi} lig",
                        modifier = Modifier.padding(horizontal = DudukSpacing.xxs),
                    )
                }
                item(
                    key = "kart_lig_dagilimi",
                    contentType = SezonDagilimIcerikTuru.GRAFIK_KARTI,
                ) {
                    DudukKart(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "sezon_lig_${dagilim.sezonEtiketi}", indeks = 3),
                    ) {
                        DudukHalkaGrafik(
                            dilimler = grafikPaketi.ligDilimleri,
                            erisimBasligi = "Lig dağılımı",
                            merkezAltEtiket = "MAÇ",
                            birimEtiketi = "maç",
                        )
                    }
                }

                // 5) Salon Dağılımı (İlk 8 + Diğer — Yatay Çubuk Grafik)
                item(
                    key = "baslik_salon_dagilimi",
                    contentType = SezonDagilimIcerikTuru.BOLUM_BASLIGI,
                ) {
                    val sagEtiket = if (dagilim.farkliSalonSayisi > SezonDagilimiHesaplayici.SALON_UST_SINIRI) {
                        "İlk 8 + Diğer (${dagilim.farkliSalonSayisi})"
                    } else {
                        "${dagilim.farkliSalonSayisi} salon"
                    }
                    DudukBolumBasligi(
                        baslik = "Salon Dağılımı",
                        sagMetin = sagEtiket,
                        modifier = Modifier.padding(horizontal = DudukSpacing.xxs),
                    )
                }
                item(
                    key = "kart_salon_dagilimi",
                    contentType = SezonDagilimIcerikTuru.GRAFIK_KARTI,
                ) {
                    DudukKart(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "sezon_salon_${dagilim.sezonEtiketi}", indeks = 4),
                    ) {
                        DudukYatayCubukGrafik(
                            cubuklar = grafikPaketi.salonCubuklari,
                            erisimBasligi = "Salon dağılımı",
                        )
                    }
                }

                // 6) Haftanın Günü Dağılımı (Sütun Grafik)
                item(
                    key = "baslik_gun_dagilimi",
                    contentType = SezonDagilimIcerikTuru.BOLUM_BASLIGI,
                ) {
                    DudukBolumBasligi(
                        baslik = "Haftanın Günü Dağılımı",
                        sagMetin = dagilim.enYogunGun?.let { "En yoğun: ${it.tamEtiket}" },
                        modifier = Modifier.padding(horizontal = DudukSpacing.xxs),
                    )
                }
                item(
                    key = "kart_gun_dagilimi",
                    contentType = SezonDagilimIcerikTuru.GRAFIK_KARTI,
                ) {
                    DudukKart(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "sezon_gun_${dagilim.sezonEtiketi}", indeks = 5),
                    ) {
                        DudukAylikSutunGrafik(
                            sutunlar = grafikPaketi.gunSutunlari,
                            erisimBasligi = "Haftanın günü dağılımı",
                        )
                    }
                }

                // 7) Birlikte En Çok Görev Yapılan Hakemler Listesi
                item(
                    key = "baslik_birlikte_hakemler",
                    contentType = SezonDagilimIcerikTuru.BOLUM_BASLIGI,
                ) {
                    DudukBolumBasligi(
                        baslik = "Birlikte Görev Yapılan Hakemler",
                        sagMetin = "${dagilim.birlikteHakemler.size} hakem",
                        modifier = Modifier.padding(horizontal = DudukSpacing.xxs),
                    )
                }

                if (dagilim.birlikteHakemler.isEmpty()) {
                    item(
                        key = "bos_birlikte_hakemler",
                        contentType = SezonDagilimIcerikTuru.BOS_DURUM,
                    ) {
                        DudukKart(modifier = Modifier.fillMaxWidth()) {
                            DudukBosDurum(
                                baslik = "Birlikte görev kaydı yok",
                                aciklama = "Bu sezonda sahada birlikte görev yaptığınız başka hakem bulunamadı.",
                                ikon = Icons.Outlined.Groups,
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = dagilim.birlikteHakemler,
                        key = { _, partner -> "partner_${partner.anahtar}" },
                        contentType = { _, _ -> SezonDagilimIcerikTuru.PARTNER_SATIRI },
                    ) { indeks, partner ->
                        BirlikteHakemSatiri(
                            sira = indeks + 1,
                            partner = partner,
                            maksBirlikteMac = grafikPaketi.enYuksekPartnerMac,
                            zebraIndeksi = indeks,
                            tiklandi = hakemSecildiginde?.let { sec -> { sec(partner.hakemAdi) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .ilkGirisAnimasyonu(
                                    anahtar = "sezon_partner_${dagilim.sezonEtiketi}_${partner.anahtar}",
                                    indeks = indeks,
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SezonOzetKarti(dagilim: SezonDagilimi) {
    DudukKart(
        modifier = Modifier.fillMaxWidth(),
        kademe = 1,
        icDolgu = PaddingValues(0.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(DudukSpacing.xs)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(DudukHltvColors.BrandBlue, DudukHltvColors.StarGold),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DudukSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DudukRozet(
                        metin = dagilim.sezonEtiketi,
                        tur = DudukRozetTuru.VURGU,
                    )
                    DudukRozet(
                        metin = "EYL – HAZ",
                        tur = DudukRozetTuru.NOTR,
                    )
                }
                Text(
                    text = dagilim.hakemAdi,
                    style = DudukHltvType.Caption10,
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = DudukSpacing.sm),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(
                        text = "SEZON TOPLAM GÖREV",
                        style = DudukHltvType.Overline11,
                        color = DudukHltvColors.TextSecondary,
                    )
                    Spacer(Modifier.height(DudukSpacing.xxs))
                    Text(
                        text = "${dagilim.toplamMac}",
                        style = DudukHltvType.DisplayStat28,
                        color = DudukHltvColors.TextPureWhite,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xl)) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "HAKEM",
                            style = DudukHltvType.BadgeMicro,
                            color = DudukHltvColors.TextSecondary,
                        )
                        Text(
                            text = "${dagilim.hakemMacSayisi}",
                            style = DudukHltvType.TitleStat20,
                            color = DudukHltvColors.WinText,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "MASA",
                            style = DudukHltvType.BadgeMicro,
                            color = DudukHltvColors.TextSecondary,
                        )
                        Text(
                            text = "${dagilim.masaMacSayisi}",
                            style = DudukHltvType.TitleStat20,
                            color = DudukHltvColors.LinkCyan,
                        )
                    }
                }
            }

            DudukAyirici()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
            ) {
                SezonMiniOzetKutusu(
                    etiket = "Farklı Lig",
                    deger = "${dagilim.farkliLigSayisi}",
                    renk = DudukHltvColors.StarGold,
                    modifier = Modifier.weight(1f),
                )
                SezonMiniOzetKutusu(
                    etiket = "Farklı Salon",
                    deger = "${dagilim.farkliSalonSayisi}",
                    renk = DudukHltvColors.LinkCyan,
                    modifier = Modifier.weight(1f),
                )
                SezonMiniOzetKutusu(
                    etiket = "Partner",
                    deger = "${dagilim.farkliPartnerSayisi}",
                    renk = DudukHltvColors.WinText,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SezonMiniOzetKutusu(
    etiket: String,
    deger: String,
    renk: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(DudukShape.Small)
            .background(DudukHltvColors.SurfaceLevel2)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small)
            .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = deger,
            style = DudukHltvType.Numeric16,
            color = renk,
            maxLines = 1,
        )
        Spacer(Modifier.height(DudukSpacing.xxs))
        Text(
            text = etiket,
            style = DudukHltvType.Caption10,
            color = DudukHltvColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BirlikteHakemSatiri(
    sira: Int,
    partner: BirlikteHakemOzeti,
    maksBirlikteMac: Int,
    zebraIndeksi: Int,
    tiklandi: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val (siraZemin, siraMetin) = when (sira) {
        1 -> DudukHltvColors.RankGold to DudukHltvColors.BgPrimary
        2 -> DudukHltvColors.RankSilver to DudukHltvColors.BgPrimary
        3 -> DudukHltvColors.RankBronze to DudukHltvColors.BgPrimary
        else -> DudukHltvColors.SurfaceLevel3 to DudukHltvColors.TextPrimary
    }
    val zemin = if (zebraIndeksi % 2 == 0) DudukHltvColors.RowEven else DudukHltvColors.RowOdd
    val oran = (partner.birlikteMacSayisi.toFloat() / maksBirlikteMac.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)
    val sonTarih = remember(partner.sonBirlikteMacTarihi) {
        SezonDagilimiHesaplayici.tarihGosterim(partner.sonBirlikteMacTarihi)
    }

    Column(
        modifier = modifier
            .clip(DudukShape.Small)
            .background(zemin)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small)
            .then(if (tiklandi != null) Modifier.dudukTiklanabilir(tiklandi = tiklandi) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = DudukDimens.listRowMatchHeight)
                .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(DudukDimens.rankColumnWidth)
                    .height(DudukDimens.badgeHeight + DudukSpacing.xs)
                    .clip(DudukShape.ExtraSmall)
                    .background(siraZemin),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "#$sira",
                    style = DudukHltvType.Numeric13.copy(fontWeight = FontWeight.Bold),
                    color = siraMetin,
                    maxLines = 1,
                )
            }

            Spacer(Modifier.width(DudukSpacing.base))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.xxs),
            ) {
                Text(
                    text = partner.hakemAdi,
                    style = DudukHltvType.BodyMediumBold13,
                    color = DudukHltvColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Son maç: $sonTarih",
                    style = DudukHltvType.Caption10,
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(DudukSpacing.md))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${partner.birlikteMacSayisi} maç",
                    style = DudukHltvType.Numeric13,
                    color = DudukHltvColors.LinkCyan,
                    maxLines = 1,
                )
                Spacer(Modifier.height(DudukSpacing.xs))
                Box(
                    modifier = Modifier
                        .width(DudukDimens.newsThumb)
                        .height(DudukSpacing.xs)
                        .clip(DudukShape.Pill)
                        .background(DudukHltvColors.SurfaceLevel3),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(oran)
                            .height(DudukSpacing.xs)
                            .clip(DudukShape.Pill)
                            .background(if (sira <= 3) DudukHltvColors.StarGold else DudukHltvColors.BrandBlue),
                    )
                }
            }

            if (tiklandi != null) {
                Spacer(Modifier.width(DudukSpacing.xs))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = DudukHltvColors.TextSecondary,
                    modifier = Modifier.size(DudukDimens.rowIcon),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SezonDagilimiScreenPreview() {
    DudukTheme {
        val ornekDagilim = SezonDagilimi(
            hakemAdi = "AHMET GÖKALP GÖKSU",
            sezonEtiketi = "2026-2027",
            baslangicTarihi = null,
            bitisTarihi = null,
            toplamMac = 24,
            hakemMacSayisi = 20,
            masaMacSayisi = 4,
            farkliLigSayisi = 4,
            farkliSalonSayisi = 9,
            farkliPartnerSayisi = 3,
            ligDagilimi = listOf(
                DagilimDilimi("U 14 ERKEK B", 10, 10f / 24f, 42),
                DagilimDilimi("U 16 ERKEK A", 7, 7f / 24f, 29),
                DagilimDilimi("BÜYÜK ERKEK", 4, 4f / 24f, 17),
                DagilimDilimi("U 12 ELİT", 3, 3f / 24f, 12),
            ),
            salonDagilimi = listOf(
                DagilimDilimi("ANKARA ARENA", 6, 6f / 24f, 25),
                DagilimDilimi("MİLLİ PİYANGO", 4, 4f / 24f, 17),
                DagilimDilimi("TAHA AKGÜL", 3, 3f / 24f, 13),
                DagilimDilimi("YENİMAHALLE", 3, 3f / 24f, 13),
                DagilimDilimi("ETİMESGUT", 2, 2f / 24f, 8),
                DagilimDilimi("KEÇİÖREN", 2, 2f / 24f, 8),
                DagilimDilimi("ALTINDAĞ", 1, 1f / 24f, 4),
                DagilimDilimi("ÇANKAYA", 1, 1f / 24f, 4),
                DagilimDilimi("Diğer", 2, 2f / 24f, 8, digerMi = true),
            ),
            rolDagilimi = listOf(
                DagilimDilimi("1. Hakem", 8, 8f / 24f, 33),
                DagilimDilimi("2. Hakem", 9, 9f / 24f, 38),
                DagilimDilimi("3. Hakem", 3, 3f / 24f, 12),
                DagilimDilimi("Masa Görevlisi", 4, 4f / 24f, 17),
            ),
            haftaninGunuDagilimi = listOf(
                GunDagilimKalemi(DayOfWeek.MONDAY, "Pzt", "Pazartesi", 2, 2, 0, 2f / 24f, 8),
                GunDagilimKalemi(DayOfWeek.TUESDAY, "Sal", "Salı", 1, 1, 0, 1f / 24f, 4),
                GunDagilimKalemi(DayOfWeek.WEDNESDAY, "Çar", "Çarşamba", 3, 3, 0, 3f / 24f, 13),
                GunDagilimKalemi(DayOfWeek.THURSDAY, "Per", "Perşembe", 2, 1, 1, 2f / 24f, 8),
                GunDagilimKalemi(DayOfWeek.FRIDAY, "Cum", "Cuma", 4, 3, 1, 4f / 24f, 17),
                GunDagilimKalemi(DayOfWeek.SATURDAY, "Cmt", "Cumartesi", 7, 6, 1, 7f / 24f, 29),
                GunDagilimKalemi(DayOfWeek.SUNDAY, "Paz", "Pazar", 5, 4, 1, 5f / 24f, 21),
            ),
            aylikDagilim = listOf(
                SezonAylikSayi("2026-09", "Eyl", "Eylül 2026", 2, 2, 0),
                SezonAylikSayi("2026-10", "Eki", "Ekim 2026", 5, 4, 1),
                SezonAylikSayi("2026-11", "Kas", "Kasım 2026", 7, 6, 1),
                SezonAylikSayi("2026-12", "Ara", "Aralık 2026", 4, 3, 1),
                SezonAylikSayi("2027-01", "Oca", "Ocak 2027", 3, 3, 0),
                SezonAylikSayi("2027-02", "Şub", "Şubat 2027", 2, 1, 1),
                SezonAylikSayi("2027-03", "Mar", "Mart 2027", 1, 1, 0),
                SezonAylikSayi("2027-04", "Nis", "Nisan 2027", 0, 0, 0),
                SezonAylikSayi("2027-05", "May", "Mayıs 2027", 0, 0, 0),
                SezonAylikSayi("2027-06", "Haz", "Haziran 2027", 0, 0, 0),
            ),
            birlikteHakemler = listOf(
                BirlikteHakemOzeti("ORNEK HAKEM UC", "ÖRNEK HAKEM ÜÇ", 8, "2026-11-21"),
                BirlikteHakemOzeti("ORNEK HAKEM BIR", "ÖRNEK HAKEM BİR", 6, "2026-11-14"),
                BirlikteHakemOzeti("ÖRNEK HAKEM DÖRT", "ÖRNEK HAKEM DÖRT", 4, "2026-10-28"),
            ),
            enYogunGun = GunDagilimKalemi(DayOfWeek.SATURDAY, "Cmt", "Cumartesi", 7, 6, 1, 7f / 24f, 29),
            enYogunAy = SezonAylikSayi("2026-11", "Kas", "Kasım 2026", 7, 6, 1),
        )
        SezonDagilimiScreen(
            dagilim = ornekDagilim,
            mevcutSezonlar = listOf("2026-2027", "2025-2026"),
            seciliSezon = "2026-2027",
            sezonSecildi = {},
            geriDon = {},
            ustCubukGoster = true,
        )
    }
}
