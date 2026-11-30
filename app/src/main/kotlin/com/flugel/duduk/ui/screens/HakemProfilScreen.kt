package com.flugel.duduk.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.domain.AylikMacSayisi
import com.flugel.duduk.domain.HakemMacKaydi
import com.flugel.duduk.domain.HakemProfilHesaplayici
import com.flugel.duduk.ui.components.rememberMacSaati
import com.flugel.duduk.domain.HakemProfili
import com.flugel.duduk.domain.HakemProfiliHesaplayici
import com.flugel.duduk.domain.PartnerSayisi
import com.flugel.duduk.ui.components.DudukAyirici
import com.flugel.duduk.ui.components.DudukBosDurum
import com.flugel.duduk.ui.components.DudukCamYuzey
import com.flugel.duduk.ui.components.DudukCip
import com.flugel.duduk.ui.components.DudukKaydirmaIzleyici
import com.flugel.duduk.ui.components.DudukRozet
import com.flugel.duduk.ui.components.DudukRozetTuru
import com.flugel.duduk.ui.components.DudukUstCubuk
import com.flugel.duduk.ui.components.LocalDudukIcerikBoslugu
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

private enum class HakemProfilSekmesi(val baslik: String) {
    GENEL("Genel"),
    MACLAR("Maçlar"),
    PARTNERLER("Partnerler"),
}

private enum class ProfilMacRolFiltresi(val etiket: String) {
    TUMU("Tümü"),
    BASHAKEM("1. Hakem"),
    YARDIMCI("Yardımcı"),
    MASA("Masa"),
}

/**
 * HLTV Oyuncu Profili karşılığı: Tekil hakem / görevli profil ekranı.
 * - Başlık kartı (ad, toplam maç, birlikte görev sayısı, büyük baş harf avatarı)
 * - 6 küçük istatistik kutucuğu (renkli alt oran çubuklu)
 * - Altın alt çizgili sekmeler: Genel · Maçlar · Partnerler
 * - Genel: Aylık dağılım (Canvas çubuk grafik), Ligler dağılımı, En sık partnerler özeti, Görev bilgileri & salonlar
 * - Maçlar: Hakemin/görevlinin görevli olduğu maç listesi (`onMacSec`)
 * - Partnerler: Birlikte görev aldığı tüm hakemler ve sayıları (`onPartnerSec`)
 */
@Composable
fun HakemProfilScreen(
    profil: HakemProfili,
    kullaniciAdi: String,
    onMacSec: (String) -> Unit,
    modifier: Modifier = Modifier,
    onPartnerSec: ((String) -> Unit)? = null,
    geriDon: (() -> Unit)? = null,
    ustCubukGoster: Boolean = false,
    icerikUstBosluk: Dp = LocalDudukIcerikBoslugu.current.calculateTopPadding() + DudukSpacing.lg,
    icerikAltBosluk: Dp = LocalDudukIcerikBoslugu.current.calculateBottomPadding(),
) {
    var seciliSekmeIndeks by rememberSaveable(profil.ad) { mutableIntStateOf(0) }
    var macRolFiltresi by rememberSaveable(profil.ad) { mutableStateOf(ProfilMacRolFiltresi.TUMU) }

    val simdi = rememberMacSaati()
    val zamanProfili = remember(profil.maclar, profil.ad, simdi) {
        HakemProfilHesaplayici.hesapla(profil.maclar.map { it.mac }, profil.ad, simdi)
    }
    var macZamanFiltresi by rememberSaveable(profil.ad) { mutableIntStateOf(0) }
    val zamanMacAnahtarlari = remember(zamanProfili, macZamanFiltresi) {
        when (macZamanFiltresi) {
            1 -> zamanProfili.gecmis.map { it.anahtar }.toSet()
            2 -> zamanProfili.gelecek.map { it.anahtar }.toSet()
            else -> null
        }
    }

    val seciliSekme = HakemProfilSekmesi.entries[seciliSekmeIndeks.coerceIn(0, HakemProfilSekmesi.entries.lastIndex)]
    val benMiyim = remember(kullaniciAdi, profil.ad) {
        AdKarsilastirma.ayniKisi(kullaniciAdi, profil.ad)
    }

    val suzulmusMaclar = remember(profil.maclar, macRolFiltresi, zamanMacAnahtarlari, macZamanFiltresi) {
        val rolMaclari = when (macRolFiltresi) {
            ProfilMacRolFiltresi.TUMU -> profil.maclar
            ProfilMacRolFiltresi.BASHAKEM -> profil.maclar.filter { it.birinciHakemMi }
            ProfilMacRolFiltresi.YARDIMCI -> profil.maclar.filter { it.yardimciHakemMi }
            ProfilMacRolFiltresi.MASA -> profil.maclar.filter { it.masadaMi }
        }
        val zamanMaclari = rolMaclari.filter { zamanMacAnahtarlari == null || it.mac.anahtar in zamanMacAnahtarlari }
        if (macZamanFiltresi == 2) zamanMaclari.sortedBy { it.mac.date + " " + it.mac.time }
        else zamanMaclari
    }

    val listeDurumu = rememberLazyListState()
    DudukKaydirmaIzleyici(listeDurumu)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary),
    ) {
        if (ustCubukGoster) {
            DudukUstCubuk(
                baslik = "Hakem Profili",
                geriTiklandi = geriDon,
            )
        }

        LazyColumn(
            state = listeDurumu,
            modifier = Modifier
                .fillMaxSize()
                .background(DudukHltvColors.BgPrimary),
            contentPadding = PaddingValues(
                top = if (ustCubukGoster) DudukSpacing.lg else icerikUstBosluk,
                bottom = icerikAltBosluk,
                start = DudukSpacing.xl,
                end = DudukSpacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
        ) {
            // 1. HLTV Oyuncu Profili Başlık Kartı
            item(key = "profil_baslik") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "profil_baslik_${profil.ad}", indeks = 0),
                ) {
                    HakemProfilBaslikKarti(
                        profil = profil,
                        benMiyim = benMiyim,
                    )
                }
            }

            // 2. HLTV 6 Küçük İstatistik Kutucuğu (2x3 Izgara)
            item(key = "profil_istatistik_izgara") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "profil_izgara_${profil.ad}", indeks = 1),
                ) {
                    HakemProfilIstatistikIzgarasi(profil = profil)
                }
            }

            // 3. Altın Alt Çizgili Sekme Çubuğu: Genel · Maçlar · Partnerler
            item(key = "profil_sekmeler") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "profil_sekmeler_${profil.ad}", indeks = 2),
                ) {
                    HakemProfilSekmeCubugu(
                        sekmeler = listOf(
                            "Genel",
                            "Maçlar (${profil.maclar.size})",
                            "Partnerler (${profil.partnerler.size})",
                        ),
                        seciliIndeks = seciliSekmeIndeks,
                        sekmeSecildiginde = { seciliSekmeIndeks = it },
                    )
                }
            }

            when (seciliSekme) {
                HakemProfilSekmesi.GENEL -> {
                    // Aylık Dağılım (Canvas Çubuk Grafik)
                    item(key = "profil_aylik_grafik") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .ilkGirisAnimasyonu(anahtar = "profil_aylik_${profil.ad}", indeks = 3),
                        ) {
                            AylikDagilimGrafikKarti(aylikDagilim = profil.aylikDagilim)
                        }
                    }

                    // Ligler Dağılımı
                    item(key = "profil_ligler") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .ilkGirisAnimasyonu(anahtar = "profil_ligler_${profil.ad}", indeks = 4),
                        ) {
                            ProfilDagilimKarti(
                                ustBaslik = "LİG DAĞILIMI (${profil.ligDagilimi.size})",
                                kartBasligi = "Ligler",
                                sagEtiket = "MAÇ",
                                satirlar = profil.ligDagilimi.entries.map { it.key to it.value },
                                toplamPayda = profil.toplamMac,
                                bosMesaj = "Bu görevli için henüz lig kaydı bulunmuyor.",
                                cubukRengi = DudukHltvColors.BrandBlue,
                            )
                        }
                    }

                    // Öne Çıkan Partnerler Özeti
                    if (profil.partnerler.isNotEmpty()) {
                        item(key = "profil_partner_ozet") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .ilkGirisAnimasyonu(anahtar = "profil_partner_ozet_${profil.ad}", indeks = 5),
                            ) {
                                ProfilPartnerOzetKarti(
                                    partnerler = profil.partnerler.take(5),
                                    toplamPartnerSayisi = profil.partnerler.size,
                                    kullaniciAdi = kullaniciAdi,
                                    onPartnerSec = onPartnerSec,
                                    tumunuGorTiklandi = { seciliSekmeIndeks = HakemProfilSekmesi.PARTNERLER.ordinal },
                                )
                            }
                        }
                    }

                    // Temel Bilgiler (HLTV Basic Info 2 sütun kutucuk düzeni)
                    item(key = "profil_temel_bilgiler") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .ilkGirisAnimasyonu(anahtar = "profil_bilgi_${profil.ad}", indeks = 6),
                        ) {
                            HakemTemelBilgiKarti(profil = profil, benMiyim = benMiyim)
                        }
                    }

                    // Salon Dağılımı (varsa)
                    if (profil.salonDagilimi.isNotEmpty()) {
                        item(key = "profil_salonlar") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .ilkGirisAnimasyonu(anahtar = "profil_salon_${profil.ad}", indeks = 7),
                            ) {
                                ProfilDagilimKarti(
                                    ustBaslik = "SALON DAĞILIMI (${profil.salonDagilimi.size})",
                                    kartBasligi = "Görev Yapılan Salonlar",
                                    sagEtiket = "MAÇ",
                                    satirlar = profil.salonDagilimi.entries.map { it.key to it.value },
                                    toplamPayda = profil.toplamMac,
                                    bosMesaj = "Salon kaydı yok.",
                                    cubukRengi = DudukHltvColors.LinkCyan,
                                )
                            }
                        }
                    }
                }

                HakemProfilSekmesi.MACLAR -> {
                    item(key = "profil_mac_zaman_filtre") {
                        Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
                                items(listOf(
                                    "Tümü (${profil.maclar.size})",
                                    "Geçmiş (${zamanProfili.gecmis.size})",
                                    "Gelecek (${zamanProfili.gelecek.size})",
                                ).withIndex().toList(), key = { it.index }) { (indeks, etiket) ->
                                    DudukCip(
                                        metin = etiket,
                                        secili = macZamanFiltresi == indeks,
                                        tiklandi = { macZamanFiltresi = indeks },
                                    )
                                }
                            }
                            Text(
                                "Yalnızca biriktirilen arşiv gösterilir. Skoru olmayan geçmiş maçlar sonuç bekliyor.",
                                color = DudukHltvColors.TextSecondary,
                                style = DudukHltvType.Caption10,
                            )
                        }
                    }
                    val mevcutMacRolleri = buildList {
                        add(ProfilMacRolFiltresi.TUMU)
                        if (profil.birinciHakemSayisi > 0) add(ProfilMacRolFiltresi.BASHAKEM)
                        if (profil.ikinciHakemSayisi + profil.ucuncuHakemSayisi > 0) add(ProfilMacRolFiltresi.YARDIMCI)
                        if (profil.masaMacSayisi > 0) add(ProfilMacRolFiltresi.MASA)
                    }
                    if (mevcutMacRolleri.size > 2) {
                        item(key = "profil_mac_rol_filtre") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
                                items(mevcutMacRolleri, key = { it.name }) { rol ->
                                    DudukCip(
                                        metin = rol.etiket,
                                        secili = macRolFiltresi == rol,
                                        tiklandi = { macRolFiltresi = rol },
                                    )
                                }
                            }
                        }
                    }

                    if (suzulmusMaclar.isEmpty()) {
                        item(key = "profil_mac_bos") {
                            DudukCamYuzey(sekil = DudukShape.Small, modifier = Modifier.fillMaxWidth()) {
                                DudukBosDurum(
                                    baslik = "Gösterilecek maç kaydı yok",
                                    aciklama = if (macRolFiltresi != ProfilMacRolFiltresi.TUMU) {
                                        "${macRolFiltresi.etiket} rolünde maç bulunamadı."
                                    } else {
                                        "Arşivde bu görevli için maç ayrıntısı henüz yüklenmemiş."
                                    },
                                    ikon = Icons.Outlined.CalendarMonth,
                                )
                            }
                        }
                    } else {
                        itemsIndexed(suzulmusMaclar, key = { _, k -> k.mac.anahtar }) { indeks, kayit ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .ilkGirisAnimasyonu(
                                        anahtar = "profil_mac_${profil.ad}_${kayit.mac.anahtar}",
                                        indeks = indeks,
                                    ),
                            ) {
                                HakemProfilMacSatiri(
                                    kayit = kayit,
                                    tiklandiginda = { onMacSec(kayit.mac.anahtar) },
                                )
                            }
                        }
                    }
                }

                HakemProfilSekmesi.PARTNERLER -> {
                    if (profil.partnerler.isEmpty()) {
                        item(key = "profil_partner_bos") {
                            DudukCamYuzey(sekil = DudukShape.Small, modifier = Modifier.fillMaxWidth()) {
                                DudukBosDurum(
                                    baslik = "Birlikte görev kaydı yok",
                                    aciklama = "Bu görevlinin maçlarında eşleşen başka bir hakem veya masa görevlisi kaydı bulunamadı.",
                                    ikon = Icons.Outlined.Groups,
                                )
                            }
                        }
                    } else {
                        item(key = "profil_partner_baslik") {
                            ProfilBolumBasligi(
                                baslik = "BİRLİKTE GÖREV ALINAN HAKEMLER (${profil.partnerler.size})",
                            )
                        }
                        val enCokBirlikte = profil.partnerler.maxOfOrNull { it.birlikteMacSayisi }?.coerceAtLeast(1) ?: 1
                        itemsIndexed(profil.partnerler, key = { _, p -> p.hakemAdi }) { indeks, partner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .ilkGirisAnimasyonu(
                                        anahtar = "profil_partner_${profil.ad}_${partner.hakemAdi}",
                                        indeks = indeks,
                                    ),
                            ) {
                                HakemPartnerSatiri(
                                    sira = indeks + 1,
                                    partner = partner,
                                    enCokBirlikte = enCokBirlikte,
                                    benMiyim = AdKarsilastirma.ayniKisi(kullaniciAdi, partner.hakemAdi),
                                    tiklandiginda = onPartnerSec?.let { sec -> { sec(partner.hakemAdi) } },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HakemProfilBaslikKarti(
    profil: HakemProfili,
    benMiyim: Boolean,
) {
    val basHarfler = remember(profil.ad) { HakemProfiliHesaplayici.basHarflerRozeti(profil.ad) }
    val rolEtiketi = remember(profil) {
        when {
            profil.hakemMacSayisi > 0 && profil.masaMacSayisi > 0 -> "Hakem & Masa Görevlisi"
            profil.masaMacSayisi > 0 && profil.hakemMacSayisi == 0 -> "Masa Görevlisi"
            else -> "TBF İl Hakemi"
        }
    }

    DudukCamYuzey(
        modifier = Modifier.fillMaxWidth(),
        sekil = DudukShape.Small,
        secili = benMiyim,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(if (benMiyim) DudukHltvColors.LinkCyan else DudukHltvColors.BrandBlue),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DudukSpacing.xl),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Sol: Rozetler, Ad ve Özet (HLTV Oyuncu Profili sol taraf)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                    ) {
                        DudukRozet(
                            metin = "TR · ANKARA",
                            tur = DudukRozetTuru.VURGU,
                        )
                        if (benMiyim) {
                            DudukRozet(
                                metin = "SİZ",
                                tur = DudukRozetTuru.BASARI,
                            )
                        }
                        Text(
                            text = rolEtiketi,
                            style = DudukHltvType.Overline11.copy(letterSpacing = 0.sp),
                            color = DudukHltvColors.LinkCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = profil.ad,
                        style = DudukHltvType.ScreenTitle22,
                        fontWeight = FontWeight.Bold,
                        color = DudukHltvColors.TextPureWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = "${profil.toplamMac} Maç · ${profil.birlikteGorevSayisi} Birlikte Görev (${profil.benzersizPartnerSayisi} Partner)",
                        style = DudukHltvType.BodyMedium13,
                        color = DudukHltvColors.TextSecondary,
                    )

                    if (!benMiyim && profil.kullaniciIleBirlikteMacSayisi > 0) {
                        Row(
                            modifier = Modifier
                                .padding(top = DudukSpacing.xxs)
                                .clip(DudukShape.Chip)
                                .background(DudukHltvColors.LinkCyanBg)
                                .border(DudukDimens.cardBorderWidth, DudukHltvColors.LinkCyan, DudukShape.Chip)
                                .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.xxs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Groups,
                                contentDescription = null,
                                tint = DudukHltvColors.LinkCyan,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Seninle ${profil.kullaniciIleBirlikteMacSayisi} ortak maç",
                                style = DudukHltvType.Overline11.copy(letterSpacing = 0.sp),
                                color = DudukHltvColors.LinkCyan,
                            )
                        }
                    }
                }

                Spacer(Modifier.width(DudukSpacing.lg))

                // Sağ: Büyük Baş Harf Avatarı + Büyük Sayı Göstergesi (HLTV Rating 3.0 yerleşimi)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(if (benMiyim) DudukHltvColors.BrandBlue else DudukHltvColors.SurfaceLevel2)
                            .border(
                                width = DudukDimens.selectedBorderWidth,
                                color = if (benMiyim) DudukHltvColors.LinkCyan else DudukHltvColors.StarGold,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = basHarfler,
                            style = DudukHltvType.TitleStat20,
                            color = DudukHltvColors.TextPureWhite,
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${profil.toplamMac}",
                            style = DudukHltvType.DisplayStat28,
                            color = DudukHltvColors.TextPureWhite,
                        )
                        Text(
                            text = "TOPLAM MAÇ",
                            style = DudukHltvType.BadgeMicro,
                            color = DudukHltvColors.StarGold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HakemProfilIstatistikIzgarasi(profil: HakemProfili) {
    val hakemPayda = profil.hakemMacSayisi.coerceAtLeast(1)
    val toplamPayda = profil.toplamMac.coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.md)) {
        ProfilBolumBasligi("GÖREV & POZİSYON İSTATİSTİKLERİ")

        // Satır 1: 1. Hakem | 2. Hakem | 3. Hakem
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            val p1Oran = if (profil.hakemMacSayisi > 0) profil.birinciHakemSayisi.toFloat() / hakemPayda else 0f
            val p2Oran = if (profil.hakemMacSayisi > 0) profil.ikinciHakemSayisi.toFloat() / hakemPayda else 0f
            val p3Oran = if (profil.hakemMacSayisi > 0) profil.ucuncuHakemSayisi.toFloat() / hakemPayda else 0f

            ProfilIstatistikKutu(
                modifier = Modifier.weight(1f),
                etiket = "1. HAKEM",
                deger = "${profil.birinciHakemSayisi}",
                altBilgi = "%${(p1Oran * 100).toInt()} başhakem",
                oran = p1Oran,
                cubukRengi = DudukHltvColors.WinBarGreen,
            )
            ProfilIstatistikKutu(
                modifier = Modifier.weight(1f),
                etiket = "2. HAKEM",
                deger = "${profil.ikinciHakemSayisi}",
                altBilgi = "%${(p2Oran * 100).toInt()} yardımcı",
                oran = p2Oran,
                cubukRengi = DudukHltvColors.LinkCyan,
            )
            ProfilIstatistikKutu(
                modifier = Modifier.weight(1f),
                etiket = "3. HAKEM",
                deger = "${profil.ucuncuHakemSayisi}",
                altBilgi = "%${(p3Oran * 100).toInt()} yardımcı",
                oran = p3Oran,
                cubukRengi = DudukHltvColors.StarGold,
            )
        }

        // Satır 2: Masa | Birlikte Görev | Lig Çeşidi
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            val masaOran = if (profil.toplamMac > 0) profil.masaMacSayisi.toFloat() / toplamPayda else 0f
            val birlikteOran = if (profil.toplamMac > 0) {
                (profil.birlikteGorevSayisi.toFloat() / (profil.toplamMac * 2f)).coerceIn(0f, 1f)
            } else {
                0f
            }
            val ligOran = (profil.ligDagilimi.size.toFloat() / 6f).coerceIn(0f, 1f)

            ProfilIstatistikKutu(
                modifier = Modifier.weight(1f),
                etiket = "MASA",
                deger = "${profil.masaMacSayisi}",
                altBilgi = "Masa görevi",
                oran = masaOran,
                cubukRengi = DudukHltvColors.AccentBlue,
            )
            ProfilIstatistikKutu(
                modifier = Modifier.weight(1f),
                etiket = "BİRLİKTELİK",
                deger = "${profil.birlikteGorevSayisi}",
                altBilgi = "${profil.benzersizPartnerSayisi} partner",
                oran = birlikteOran,
                cubukRengi = DudukHltvColors.BrandBlue,
            )
            ProfilIstatistikKutu(
                modifier = Modifier.weight(1f),
                etiket = "LİG SAYISI",
                deger = "${profil.ligDagilimi.size}",
                altBilgi = "Farklı lig",
                oran = ligOran,
                cubukRengi = DudukHltvColors.FeaturedGold,
            )
        }
    }
}

@Composable
private fun ProfilIstatistikKutu(
    modifier: Modifier,
    etiket: String,
    deger: String,
    altBilgi: String,
    oran: Float,
    cubukRengi: Color,
) {
    DudukCamYuzey(
        modifier = modifier,
        sekil = DudukShape.Small,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DudukSpacing.base, vertical = DudukSpacing.base),
        ) {
            Text(
                text = etiket,
                style = DudukHltvType.BadgeMicro,
                color = DudukHltvColors.StarGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(DudukSpacing.xxs))
            Text(
                text = deger,
                style = DudukHltvType.TitleStat20,
                color = DudukHltvColors.TextPureWhite,
                maxLines = 1,
            )
            Text(
                text = altBilgi,
                style = DudukHltvType.Caption10.copy(lineHeight = 13.sp),
                color = DudukHltvColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(DudukSpacing.sm))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(DudukShape.Pill)
                    .background(DudukHltvColors.SurfaceLevel3),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(oran.coerceIn(0f, 1f))
                        .height(3.dp)
                        .clip(DudukShape.Pill)
                        .background(cubukRengi),
                )
            }
        }
    }
}

/** HLTV Oyuncu Profili alt çizgili sekme çubuğu (altın vurgu çizgisi: `kullanici-cihaz-gozlem.md §7`). */
@Composable
private fun HakemProfilSekmeCubugu(
    sekmeler: List<String>,
    seciliIndeks: Int,
    sekmeSecildiginde: (Int) -> Unit,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val guvenliIndeks = seciliIndeks.coerceIn(0, (sekmeler.size - 1).coerceAtLeast(0))

    DudukCamYuzey(
        modifier = Modifier.fillMaxWidth(),
        sekil = DudukShape.Small,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sekmeSayisi = sekmeler.size.coerceAtLeast(1)
            val sekmeGenisligi = maxWidth / sekmeSayisi
            val gostergeOfsetState = animateDpAsState(
                targetValue = sekmeGenisligi * guvenliIndeks,
                animationSpec = if (animasyonAcik) DudukHareket.yaySekmeDp() else snap(),
                label = "hakemProfilSekmeOfset",
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                sekmeler.forEachIndexed { indeks, baslik ->
                    val secili = indeks == guvenliIndeks
                    val metinRengi by animateColorAsState(
                        targetValue = if (secili) DudukHltvColors.TextPureWhite else DudukHltvColors.TextSecondary,
                        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                        label = "hakemProfilSekmeRenk",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .dudukTiklanabilir { sekmeSecildiginde(indeks) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = baslik,
                            style = DudukHltvType.BodyMediumBold13,
                            fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal,
                            color = metinRengi,
                            modifier = Modifier.padding(vertical = DudukSpacing.lg, horizontal = DudukSpacing.sm),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.5.dp))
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
                        .background(DudukHltvColors.StarGold),
                )
            }
        }
    }
}

/** Aylık dağılım Canvas çubuk grafiği (yeni kütüphane bağımlılığı olmadan). */
@Composable
private fun AylikDagilimGrafikKarti(aylikDagilim: List<AylikMacSayisi>) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    var gorundu by remember(aylikDagilim) { mutableStateOf(!animasyonAcik) }
    LaunchedEffect(aylikDagilim, animasyonAcik) {
        gorundu = true
    }
    val yukseklikCarpani by animateFloatAsState(
        targetValue = if (gorundu) 1f else 0f,
        animationSpec = if (animasyonAcik) {
            tween(durationMillis = DudukHareket.SURE_EKRAN_MS, easing = DudukHareket.EgriIos)
        } else {
            snap()
        },
        label = "aylikCubukAnim",
    )

    val maxMac = remember(aylikDagilim) { (aylikDagilim.maxOfOrNull { it.macSayisi } ?: 1).coerceAtLeast(1) }
    val toplamMac = remember(aylikDagilim) { aylikDagilim.sumOf { it.macSayisi } }
    val textMeasurer = rememberTextMeasurer()

    Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
        ProfilBolumBasligi("AYLIK GÖREV YOĞUNLUĞU (${aylikDagilim.size} AY)")

        DudukCamYuzey(
            modifier = Modifier.fillMaxWidth(),
            sekil = DudukShape.Small,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DudukHltvColors.SurfaceLevel2)
                        .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BarChart,
                            contentDescription = null,
                            tint = DudukHltvColors.LinkCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Aylık Dağılım",
                            style = DudukHltvType.BodyMediumBold13,
                            color = DudukHltvColors.TextPureWhite,
                        )
                    }
                    Text(
                        text = "$toplamMac Toplam",
                        style = DudukHltvType.Overline11.copy(letterSpacing = 0.sp),
                        color = DudukHltvColors.LinkCyan,
                    )
                }

                HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)

                if (aylikDagilim.isEmpty()) {
                    Column(modifier = Modifier.padding(DudukSpacing.xl)) {
                        Text(
                            text = "Tarihli aylık görev verisi bulunmuyor.",
                            style = DudukHltvType.BodyMedium13,
                            color = DudukHltvColors.TextSecondary,
                        )
                    }
                } else {
                    val yatayKaydirma = aylikDagilim.size > 6
                    val sutunGenisligi = 48.dp
                    val grafikIcerikMod = if (yatayKaydirma) {
                        Modifier.width((sutunGenisligi * aylikDagilim.size) + DudukSpacing.xl)
                    } else {
                        Modifier.fillMaxWidth()
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (yatayKaydirma) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.lg),
                    ) {
                        val sayiStili = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DudukHltvColors.TextPureWhite,
                        )
                        val gridRenk = DudukHltvColors.ListDivider
                        val tabanRenk = DudukHltvColors.BorderLevel2
                        val normalCubukRenk = DudukHltvColors.BrandBlue
                        val zirveCubukRenk = DudukHltvColors.LinkCyan
                        val masaSegmentRenk = DudukHltvColors.StarGold

                        Canvas(
                            modifier = grafikIcerikMod.height(136.dp),
                        ) {
                            val ustYaziBoslugu = 20.dp.toPx()
                            val tabanCizgiY = size.height - 2.dp.toPx()
                            val kullanilabilirYukseklik = (tabanCizgiY - ustYaziBoslugu).coerceAtLeast(10f)

                            // 3 yatay kılavuz çizgisi
                            for (adim in 1..3) {
                                val y = tabanCizgiY - (kullanilabilirYukseklik * (adim / 3f))
                                drawLine(
                                    color = gridRenk,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx(),
                                )
                            }
                            drawLine(
                                color = tabanRenk,
                                start = Offset(0f, tabanCizgiY),
                                end = Offset(size.width, tabanCizgiY),
                                strokeWidth = 1.dp.toPx(),
                            )

                            val adet = aylikDagilim.size
                            val slotGenislik = size.width / adet
                            val cubukGenislik = minOf(28.dp.toPx(), slotGenislik * 0.56f)
                            val kose = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                            aylikDagilim.forEachIndexed { idx, ay ->
                                val merkezX = slotGenislik * idx + slotGenislik / 2f
                                val solX = merkezX - cubukGenislik / 2f
                                val oran = (ay.macSayisi.toFloat() / maxMac).coerceIn(0f, 1f)
                                val cubukYuksekligi = (kullanilabilirYukseklik * oran * yukseklikCarpani)
                                    .coerceAtLeast(if (ay.macSayisi > 0) 4.dp.toPx() else 0f)
                                val ustY = tabanCizgiY - cubukYuksekligi
                                val zirveMi = ay.macSayisi == maxMac

                                drawRoundRect(
                                    color = if (zirveMi) zirveCubukRenk else normalCubukRenk,
                                    topLeft = Offset(solX, ustY),
                                    size = Size(cubukGenislik, cubukYuksekligi),
                                    cornerRadius = kose,
                                )

                                // Yalnız masa görevi varsa üstte altın şerit göstergesi
                                if (ay.masaSayisi > 0 && ay.macSayisi > 0) {
                                    val masaOran = ay.masaSayisi.toFloat() / ay.macSayisi.toFloat()
                                    val masaYuk = (cubukYuksekligi * masaOran).coerceAtLeast(3.dp.toPx())
                                    drawRoundRect(
                                        color = masaSegmentRenk,
                                        topLeft = Offset(solX, ustY),
                                        size = Size(cubukGenislik, masaYuk),
                                        cornerRadius = kose,
                                    )
                                }

                                val olculen = textMeasurer.measure(
                                    text = "${ay.macSayisi}",
                                    style = sayiStili,
                                )
                                drawText(
                                    textLayoutResult = olculen,
                                    topLeft = Offset(
                                        x = (merkezX - olculen.size.width / 2f).coerceIn(0f, (size.width - olculen.size.width).coerceAtLeast(0f)),
                                        y = (ustY - olculen.size.height - 3.dp.toPx()).coerceAtLeast(0f),
                                    ),
                                )
                            }
                        }

                        Spacer(Modifier.height(DudukSpacing.xs))

                        Row(modifier = grafikIcerikMod) {
                            aylikDagilim.forEach { ay ->
                                val zirveMi = ay.macSayisi == maxMac
                                Text(
                                    text = ay.kisaEtiket,
                                    style = DudukHltvType.Caption10.copy(lineHeight = 13.sp),
                                    fontWeight = if (zirveMi) FontWeight.Bold else FontWeight.Normal,
                                    color = if (zirveMi) DudukHltvColors.LinkCyan else DudukHltvColors.TextSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        if (aylikDagilim.any { it.masaSayisi > 0 }) {
                            Spacer(Modifier.height(DudukSpacing.md))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GrafikAciklamaOgesi(renk = DudukHltvColors.BrandBlue, etiket = "Hakem")
                                GrafikAciklamaOgesi(renk = DudukHltvColors.LinkCyan, etiket = "En Yoğun Ay")
                                GrafikAciklamaOgesi(renk = DudukHltvColors.StarGold, etiket = "Masa")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GrafikAciklamaOgesi(renk: Color, etiket: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(DudukShape.Micro)
                .background(renk),
        )
        Text(
            text = etiket,
            style = DudukHltvType.Caption10.copy(lineHeight = 12.sp),
            color = DudukHltvColors.TextSecondary,
        )
    }
}

@Composable
private fun ProfilDagilimKarti(
    ustBaslik: String,
    kartBasligi: String,
    sagEtiket: String,
    satirlar: List<Pair<String, Int>>,
    toplamPayda: Int,
    bosMesaj: String,
    cubukRengi: Color,
) {
    val maksimum = remember(satirlar) { (satirlar.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1) }
    val payda = toplamPayda.coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
        ProfilBolumBasligi(ustBaslik)

        DudukCamYuzey(
            modifier = Modifier.fillMaxWidth(),
            sekil = DudukShape.Small,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DudukHltvColors.SurfaceLevel2)
                        .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = kartBasligi,
                        style = DudukHltvType.BodyMediumBold13,
                        color = DudukHltvColors.TextPureWhite,
                    )
                    Text(
                        text = sagEtiket,
                        style = DudukHltvType.BadgeMicro,
                        color = DudukHltvColors.TextSecondary,
                    )
                }

                HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)

                if (satirlar.isEmpty()) {
                    Column(modifier = Modifier.padding(DudukSpacing.xl)) {
                        Text(
                            text = bosMesaj,
                            style = DudukHltvType.BodyMedium13,
                            color = DudukHltvColors.TextSecondary,
                        )
                    }
                } else {
                    satirlar.forEachIndexed { idx, (ad, adet) ->
                        val oran = (adet.toFloat() / maksimum).coerceIn(0f, 1f)
                        val yuzde = (adet * 100) / payda
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (idx % 2 == 0) DudukHltvColors.RowEven else DudukHltvColors.RowOdd)
                                .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = ad,
                                    style = DudukHltvType.BodyMediumBold13,
                                    color = DudukHltvColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(DudukSpacing.md))
                                Text(
                                    text = "$adet maç (%$yuzde)",
                                    style = DudukHltvType.Numeric13,
                                    color = DudukHltvColors.LinkCyan,
                                )
                            }
                            Spacer(Modifier.height(DudukSpacing.xs))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(DudukShape.Pill)
                                    .background(DudukHltvColors.SurfaceLevel1),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(oran)
                                        .height(3.dp)
                                        .clip(DudukShape.Pill)
                                        .background(cubukRengi),
                                )
                            }
                        }
                        if (idx < satirlar.lastIndex) {
                            DudukAyirici()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilPartnerOzetKarti(
    partnerler: List<PartnerSayisi>,
    toplamPartnerSayisi: Int,
    kullaniciAdi: String,
    onPartnerSec: ((String) -> Unit)?,
    tumunuGorTiklandi: () -> Unit,
) {
    val maksimum = remember(partnerler) { (partnerler.maxOfOrNull { it.birlikteMacSayisi } ?: 1).coerceAtLeast(1) }

    Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfilBolumBasligi("EN SIK PARTNERLER ($toplamPartnerSayisi)")
            if (toplamPartnerSayisi > partnerler.size) {
                Text(
                    text = "Tümü →",
                    style = DudukHltvType.BodyMediumBold13,
                    color = DudukHltvColors.LinkCyan,
                    modifier = Modifier
                        .clip(DudukShape.ExtraSmall)
                        .dudukTiklanabilir(tiklandi = tumunuGorTiklandi)
                        .padding(horizontal = DudukSpacing.xs, vertical = DudukSpacing.xxs),
                )
            }
        }

        DudukCamYuzey(
            modifier = Modifier.fillMaxWidth(),
            sekil = DudukShape.Small,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                partnerler.forEachIndexed { idx, p ->
                    val benMiyim = AdKarsilastirma.ayniKisi(kullaniciAdi, p.hakemAdi)
                    val siraRengi = when (idx) {
                        0 -> DudukHltvColors.RankGold
                        1 -> DudukHltvColors.RankSilver
                        2 -> DudukHltvColors.RankBronze
                        else -> DudukHltvColors.SurfaceLevel3
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (benMiyim) DudukHltvColors.SelectedRowBg else Color.Transparent)
                            .then(
                                if (onPartnerSec != null) {
                                    Modifier.dudukTiklanabilir { onPartnerSec(p.hakemAdi) }
                                } else {
                                    Modifier
                                },
                            )
                            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = DudukShape.ExtraSmall,
                            color = siraRengi,
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                style = DudukHltvType.BadgeMicro,
                                color = DudukHltvColors.TextPureWhite,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                        Spacer(Modifier.width(DudukSpacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                            ) {
                                Text(
                                    text = p.hakemAdi,
                                    style = DudukHltvType.BodyMediumBold13,
                                    color = DudukHltvColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (benMiyim) {
                                    DudukRozet(metin = "SİZ", tur = DudukRozetTuru.VURGU)
                                }
                            }
                            Spacer(Modifier.height(DudukSpacing.xs))
                            val oran = (p.birlikteMacSayisi.toFloat() / maksimum).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .clip(DudukShape.Pill)
                                    .background(DudukHltvColors.SurfaceLevel3),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(oran)
                                        .height(2.dp)
                                        .clip(DudukShape.Pill)
                                        .background(DudukHltvColors.BrandBlue),
                                )
                            }
                        }
                        Spacer(Modifier.width(DudukSpacing.md))
                        Text(
                            text = "${p.birlikteMacSayisi} maç",
                            style = DudukHltvType.Numeric13,
                            color = DudukHltvColors.LinkCyan,
                        )
                        if (onPartnerSec != null) {
                            Spacer(Modifier.width(DudukSpacing.xs))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = DudukHltvColors.TextSecondary,
                                modifier = Modifier.size(DudukDimens.rowIcon),
                            )
                        }
                    }
                    if (idx < partnerler.lastIndex) {
                        DudukAyirici()
                    }
                }
            }
        }
    }
}

@Composable
private fun HakemTemelBilgiKarti(
    profil: HakemProfili,
    benMiyim: Boolean,
) {
    val enSikSalon = profil.salonDagilimi.entries.firstOrNull()?.let { "${it.key} (${it.value})" } ?: "—"
    val enSikLig = profil.ligDagilimi.entries.firstOrNull()?.let { "${it.key} (${it.value})" } ?: "—"

    Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
        ProfilBolumBasligi("GÖREV BİLGİLERİ")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            TemelBilgiKutusu(
                modifier = Modifier.weight(1f),
                etiket = "İLK MAÇ",
                deger = HakemProfiliHesaplayici.tarihGosterim(profil.ilkMacTarihi),
            )
            TemelBilgiKutusu(
                modifier = Modifier.weight(1f),
                etiket = "SON MAÇ",
                deger = HakemProfiliHesaplayici.tarihGosterim(profil.sonMacTarihi),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            TemelBilgiKutusu(
                modifier = Modifier.weight(1f),
                etiket = "EN SIK SALON",
                deger = enSikSalon,
            )
            TemelBilgiKutusu(
                modifier = Modifier.weight(1f),
                etiket = if (benMiyim) "EN SIK LİG" else "SENİNLE ORTAK",
                deger = if (benMiyim) enSikLig else "${profil.kullaniciIleBirlikteMacSayisi} maç",
            )
        }
    }
}

@Composable
private fun TemelBilgiKutusu(
    modifier: Modifier,
    etiket: String,
    deger: String,
) {
    DudukCamYuzey(
        modifier = modifier,
        sekil = DudukShape.Small,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.xxs),
        ) {
            Text(
                text = etiket,
                style = DudukHltvType.BadgeMicro,
                color = DudukHltvColors.TextSecondary,
                maxLines = 1,
            )
            Text(
                text = deger,
                style = DudukHltvType.BodyMediumBold13,
                color = DudukHltvColors.TextPureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HakemProfilMacSatiri(
    kayit: HakemMacKaydi,
    tiklandiginda: () -> Unit,
) {
    val m = kayit.mac
    val ligMetni = buildString {
        append(m.league.ifBlank { m.matchType })
        if (!m.grup.isNullOrBlank()) append(" · Grup ${m.grup}")
    }
    val rozetTuru = when {
        kayit.birinciHakemMi -> DudukRozetTuru.VURGU
        kayit.masadaMi && !kayit.yardimciHakemMi -> DudukRozetTuru.OZEL
        else -> DudukRozetTuru.NOTR
    }

    DudukCamYuzey(
        modifier = Modifier
            .fillMaxWidth()
            .dudukTiklanabilir(tiklandi = tiklandiginda),
        sekil = DudukShape.Small,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DudukSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
        ) {
            // Üst satır: Tarih + Saat | Lig | Rol Rozeti
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${HakemProfiliHesaplayici.tarihGosterim(m.date)} · ${m.time.ifBlank { "--:--" }} · $ligMetni",
                    style = DudukHltvType.Overline11.copy(letterSpacing = 0.sp),
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(DudukSpacing.sm))
                DudukRozet(
                    metin = kayit.rolOzeti,
                    tur = rozetTuru,
                )
            }

            // Orta satır: Takımlar ve Skor / Saat
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = m.teamA.ifBlank { "Ev Sahibi" },
                    style = DudukHltvType.BodyMediumBold13,
                    color = DudukHltvColors.TextPureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                val skor = m.skor
                Box(
                    modifier = Modifier
                        .padding(horizontal = DudukSpacing.md)
                        .clip(DudukShape.Chip)
                        .background(DudukHltvColors.SurfaceLevel2)
                        .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Chip)
                        .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.xxs),
                ) {
                    Text(
                        text = if (skor != null) "${skor.ev} - ${skor.deplasman}" else m.time.ifBlank { "—" },
                        style = DudukHltvType.Numeric13,
                        color = if (skor != null) DudukHltvColors.TextPureWhite else DudukHltvColors.TextSecondary,
                    )
                }
                Text(
                    text = m.teamB.ifBlank { "Deplasman" },
                    style = DudukHltvType.BodyMediumBold13,
                    color = DudukHltvColors.TextPureWhite,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            // Alt satır: Salon ve Partnerler
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (m.hall.isNotBlank()) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = DudukHltvColors.LinkCyan,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = m.hall,
                            style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                            color = DudukHltvColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (kayit.partnerler.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                        modifier = Modifier.padding(start = DudukSpacing.sm),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sports,
                            contentDescription = null,
                            tint = DudukHltvColors.TextSecondary,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = kayit.partnerler.joinToString(" · "),
                            style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                            color = DudukHltvColors.LinkCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HakemPartnerSatiri(
    sira: Int,
    partner: PartnerSayisi,
    enCokBirlikte: Int,
    benMiyim: Boolean,
    tiklandiginda: (() -> Unit)?,
) {
    val basHarfler = remember(partner.hakemAdi) { HakemProfiliHesaplayici.basHarflerRozeti(partner.hakemAdi) }
    val siraRengi = when (sira) {
        1 -> DudukHltvColors.RankGold
        2 -> DudukHltvColors.RankSilver
        3 -> DudukHltvColors.RankBronze
        else -> DudukHltvColors.TextSecondary
    }
    val oran = (partner.birlikteMacSayisi.toFloat() / enCokBirlikte.coerceAtLeast(1)).coerceIn(0f, 1f)

    DudukCamYuzey(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (tiklandiginda != null) Modifier.dudukTiklanabilir(tiklandi = tiklandiginda) else Modifier),
        sekil = DudukShape.Small,
        secili = benMiyim,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.width(32.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "#$sira",
                    style = DudukHltvType.Numeric13,
                    color = siraRengi,
                )
            }

            Box(
                modifier = Modifier
                    .size(DudukDimens.teamLogoRanking)
                    .clip(CircleShape)
                    .background(if (benMiyim) DudukHltvColors.BrandBlue else DudukHltvColors.SurfaceLevel2)
                    .border(
                        width = DudukDimens.cardBorderWidth,
                        color = if (benMiyim) DudukHltvColors.LinkCyan else DudukHltvColors.BorderLevel2,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = basHarfler,
                    style = DudukHltvType.BodyMediumBold13,
                    color = DudukHltvColors.TextPureWhite,
                )
            }

            Spacer(Modifier.width(DudukSpacing.lg))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                ) {
                    Text(
                        text = partner.hakemAdi,
                        style = DudukHltvType.BodyMediumBold13,
                        color = DudukHltvColors.TextPureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (benMiyim) {
                        DudukRozet(metin = "SİZ", tur = DudukRozetTuru.VURGU)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(DudukShape.Pill)
                        .background(DudukHltvColors.SurfaceLevel3),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(oran)
                            .height(3.dp)
                            .clip(DudukShape.Pill)
                            .background(DudukHltvColors.BrandBlue),
                    )
                }
            }

            Spacer(Modifier.width(DudukSpacing.md))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${partner.birlikteMacSayisi}",
                    style = DudukHltvType.Numeric16,
                    color = DudukHltvColors.LinkCyan,
                )
                Text(
                    text = "Maç",
                    style = DudukHltvType.BadgeMicro,
                    color = DudukHltvColors.TextSecondary,
                )
            }

            if (tiklandiginda != null) {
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

@Composable
private fun ProfilBolumBasligi(baslik: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(14.dp)
                .clip(DudukShape.Pill)
                .background(DudukHltvColors.BrandBlue),
        )
        Text(
            text = baslik,
            style = DudukHltvType.Overline11,
            color = DudukHltvColors.TextSecondary,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1C2229)
@Composable
private fun HakemProfilScreenPreview() {
    val ornekMaclar = listOf(
        ArsivMaci(
            anahtar = "ANK-U16E-A-2026-011|2026-11-12|18:30",
            matchNumber = "ANK-U16E-A-2026-011",
            matchType = "BÖLGE",
            date = "2026-11-12",
            time = "18:30",
            hall = "ANKARA SPOR SALONU KÜÇÜK",
            league = "U 16 ERKEK A",
            grup = "A",
            teamA = "TED ANKARA KOLEJLİLER",
            teamB = "TÜRK TELEKOM",
            hakemler = listOf("HAKEM 015", "AHMET GÖKALP GÖKSU", ""),
            skor = Skor(72, 68, false, "tbf"),
        ),
        ArsivMaci(
            anahtar = "ANK-ABEL-A-2026-058|2026-10-28|19:30",
            matchNumber = "ANK-ABEL-A-2026-058",
            matchType = "BÖLGE",
            date = "2026-10-28",
            time = "19:30",
            hall = "ALTINDAĞ SPOR SALONU",
            league = "BÜYÜK ERKEK A",
            grup = "A",
            teamA = "ODTÜ SK",
            teamB = "ETİMESGUT BELEDİYESİ",
            hakemler = listOf("HAKEM 015", "HAKEM 016", ""),
        ),
    )
    val profil = HakemProfiliHesaplayici.profilHesapla(
        maclar = ornekMaclar,
        hakemAdi = "HAKEM 015",
        kullaniciAdi = "AHMET GÖKALP GÖKSU",
    )
    DudukTheme {
        HakemProfilScreen(
            profil = profil,
            kullaniciAdi = "AHMET GÖKALP GÖKSU",
            onMacSec = {},
            onPartnerSec = {},
            ustCubukGoster = true,
            geriDon = {},
        )
    }
}
