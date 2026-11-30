package com.flugel.duduk.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flugel.duduk.domain.AylikGrafikNoktasi
import com.flugel.duduk.domain.BenEkranOzeti
import com.flugel.duduk.domain.BenOzetleri
import com.flugel.duduk.domain.GorevRolu
import com.flugel.duduk.domain.HedefIlerlemesi
import com.flugel.duduk.domain.KazancRaporu
import com.flugel.duduk.domain.KisiselIstatistik
import com.flugel.duduk.domain.PartnerSayisi
import com.flugel.duduk.domain.RolDagilimKalemi
import com.flugel.duduk.domain.TakimSonucOzeti
import com.flugel.duduk.domain.UcretKalemi
import com.flugel.duduk.domain.UcretTablosu
import com.flugel.duduk.ui.components.DudukAyirici
import com.flugel.duduk.ui.components.DudukBirincilDugme
import com.flugel.duduk.ui.components.DudukBosDurum
import com.flugel.duduk.ui.components.DudukCamYuzey
import com.flugel.duduk.ui.components.DudukIkincilDugme
import com.flugel.duduk.ui.components.DudukKaydirmaIzleyici
import com.flugel.duduk.ui.components.DudukRozet
import com.flugel.duduk.ui.components.DudukRozetTuru
import com.flugel.duduk.ui.components.LocalDudukIcerikBoslugu
import com.flugel.duduk.ui.components.android12CamDestegiVarMi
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

private enum class BenIstatistikFiltresi(val etiket: String) {
    TUMU("Genel Bakış"),
    LIG_AY("Lig & Ay"),
    PARTNER_SALON("Partner & Salon"),
    TAKIMLAR("Takımlar"),
}

private enum class UcretTabloFiltresi(val etiket: String) {
    TUMU("Tümü"),
    BOLGE("BÖLGE"),
    OZEL("Özel (AGL/ABL/AA)"),
    OKUL("OKUL"),
    TANIMSIZ("Tanımsızlar"),
}

// ===========================================================================
// 2.A) BenIstatistikScreen — HLTV Oyuncu Profili Düzeni
//      (Cam Başlık Kartı + 2x3 İstatistik Izgarası + Aylık Canvas Grafik +
//       Sezonluk Özetler + İsteğe Bağlı Hedef Halkaları + Rol/Lig Tabloları)
// ===========================================================================
@Composable
fun BenIstatistikScreen(
    istatistik: KisiselIstatistik,
    kazancRaporu: KazancRaporu?,
    kazancEkraninaGit: () -> Unit,
    ayarlarEkraninaGit: () -> Unit,
    modifier: Modifier = Modifier,
    icerikUstBosluk: Dp = LocalDudukIcerikBoslugu.current.calculateTopPadding() + 12.dp,
    icerikAltBosluk: Dp = LocalDudukIcerikBoslugu.current.calculateBottomPadding(),
    partnerSecildiginde: ((String) -> Unit)? = null,
    takimSecildiginde: ((String) -> Unit)? = null,
    sezon: String = "2026-2027",
    hedefAylikMac: Int? = null,
    hedefAylikKazancTl: Int? = null,
    suAnkiAy: String = BenOzetleri.varsayilanBuAy(),
    hedeflerKaydedildiginde: ((Int?, Int?) -> Unit)? = null,
) {
    var seciliFiltreIndex by rememberSaveable { mutableIntStateOf(0) }
    val seciliFiltre = BenIstatistikFiltresi.entries[seciliFiltreIndex]
    var hedefDiyalogAcik by remember { mutableStateOf(false) }

    val ozet = remember(istatistik, kazancRaporu, suAnkiAy, hedefAylikMac, hedefAylikKazancTl) {
        BenOzetleri.hesapla(
            istatistik = istatistik,
            kazancRaporu = kazancRaporu,
            buAy = suAnkiAy,
            hedefAylikMac = hedefAylikMac,
            hedefAylikKazancTl = hedefAylikKazancTl,
        )
    }

    val listeDurumu = rememberLazyListState()
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    DudukKaydirmaIzleyici(listeDurumu)

    LazyColumn(
        state = listeDurumu,
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary),
        contentPadding = PaddingValues(
            top = icerikUstBosluk,
            bottom = icerikAltBosluk,
            start = DudukSpacing.xl,
            end = DudukSpacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
    ) {
        // 1) HLTV Oyuncu Profili Başlık Kartı (ad, sezon, büyük toplam maç / kazanç rakamları)
        item(key = "ben_baslik_karti") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .ilkGirisAnimasyonu(anahtar = "ben_baslik_karti", indeks = 0),
            ) {
                HltvHakemBaslikKarti(
                    hakemAdi = istatistik.hakemAdi,
                    sezon = sezon,
                    toplamGorev = ozet.toplamGorev,
                    toplamHakemMaci = istatistik.toplamHakemMaci,
                    toplamMasaMaci = istatistik.toplamMasaMaci,
                    buAyMacSayisi = ozet.buAyMacSayisi,
                    ligSayisi = istatistik.ligDagilimi.size,
                    kazancRaporu = kazancRaporu,
                    kazancEkraninaGit = kazancEkraninaGit,
                    ayarlarEkraninaGit = ayarlarEkraninaGit,
                )
            }
        }

        // 2) HLTV 2x3 İstatistik Kutucukları (Bu ay maç, bu ay kazanç, ort. ücret, en çok lig/salon/partner)
        item(key = "ben_istatistik_izgara") {
            BenIstatistikIzgaraBolumu(
                istatistik = istatistik,
                ozet = ozet,
                kazancRaporu = kazancRaporu,
                kazancEkraninaGit = kazancEkraninaGit,
                partnerSecildiginde = partnerSecildiginde,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .ilkGirisAnimasyonu(anahtar = "ben_istatistik_izgara", indeks = 1),
            )
        }

        // 3) Sezonluk Kazanç Özeti & Tanımsız Maç Uyarısı (çakışma yok, ağırlıklı düzen)
        if (kazancRaporu != null) {
            item(key = "ben_sezonluk_kazanc_ozeti") {
                SezonlukKazancOzetiKarti(
                    kazancRaporu = kazancRaporu,
                    kazancEkraninaGit = kazancEkraninaGit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "ben_sezonluk_kazanc_ozeti", indeks = 2),
                )
            }
        }

        // 4) Hedefler — her zaman görünür; düzenleme diyaloğu ile aylık maç & kazanç hedefi girilebilir
        item(key = "ben_hedefler") {
            AylikHedeflerKarti(
                ayEtiketi = ozet.buAyEtiketi,
                macHedefi = ozet.aylikMacHedefi,
                kazancHedefi = ozet.aylikKazancHedefi,
                animasyonAcik = animasyonAcik,
                duzenleTiklandiginda = if (hedeflerKaydedildiginde != null) {
                    { hedefDiyalogAcik = true }
                } else {
                    null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .ilkGirisAnimasyonu(anahtar = "ben_hedefler", indeks = 3),
            )
        }

        // 5) HLTV Alt Çizgili Bölüm Filtre Sekmeleri (altın alt çizgi + yay animasyonu)
        item(key = "ben_filtre_sekmeler") {
            BenSekmeSeridi(
                seciliFiltreIndex = seciliFiltreIndex,
                sekmeSecildi = { seciliFiltreIndex = it },
                animasyonAcik = animasyonAcik,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .ilkGirisAnimasyonu(anahtar = "ben_filtre_sekmeler", indeks = 4),
            )
        }

        // 6) Aylık Maç + Kazanç Canvas Grafiği ve Sezonluk Özet / Rol Dağılımı
        if (seciliFiltre == BenIstatistikFiltresi.TUMU || seciliFiltre == BenIstatistikFiltresi.LIG_AY) {
            item(key = "ben_aylik_grafik") {
                AylikMacVeKazancGrafigiKarti(
                    grafik = ozet.aylikGrafik,
                    buAyDonemi = ozet.buAyDonemi,
                    animasyonAcik = animasyonAcik,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "ben_aylik_grafik", indeks = 5),
                )
            }

            item(key = "ben_sezon_ozet_ve_rol") {
                SezonlukOzetVeRolKarti(
                    ozet = ozet,
                    rolDagilimi = ozet.rolDagilimi,
                    kazancRaporu = kazancRaporu,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "ben_sezon_ozet_ve_rol", indeks = 5),
                )
            }

            item(key = "ben_lig_dagilimi") {
                HltvDagilimTablosu(
                    baslik = "Liglere Göre Dağılım",
                    ustSimge = "LİG DAĞILIMI (${istatistik.ligDagilimi.size})",
                    satirlar = istatistik.ligDagilimi.map { it.key to "${it.value} maç" },
                    sayisalDegerler = istatistik.ligDagilimi.values.toList(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "ben_lig_dagilimi", indeks = 5),
                )
            }

            item(key = "ben_ay_dagilimi") {
                HltvDagilimTablosu(
                    baslik = "Aylara Göre Dağılım",
                    ustSimge = "AYLIK YOĞUNLUK (${istatistik.ayDagilimi.size})",
                    satirlar = istatistik.ayDagilimi.map { (ay, sayi) ->
                        BenOzetleri.donemUzunEtiketi(ay) to "$sayi maç"
                    },
                    sayisalDegerler = istatistik.ayDagilimi.values.toList(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "ben_ay_dagilimi", indeks = 5),
                )
            }
        }

        // 7) En Sık Eşleşilen Hakemler & Salon Dağılımı
        if (seciliFiltre == BenIstatistikFiltresi.TUMU || seciliFiltre == BenIstatistikFiltresi.PARTNER_SALON) {
            item(key = "ben_partner_dagilimi") {
                HltvDagilimTablosu(
                    baslik = "En Sık Eşleştiğim Hakemler",
                    ustSimge = "HAKEM PARTNERLERİ (${istatistik.enSikPartnerler.size})",
                    satirlar = istatistik.enSikPartnerler.map { it.hakemAdi to "${it.birlikteMacSayisi} maç" },
                    sayisalDegerler = istatistik.enSikPartnerler.map { it.birlikteMacSayisi },
                    siraRozetiGoster = true,
                    satirTiklandiginda = partnerSecildiginde,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "ben_partner_dagilimi", indeks = 5),
                )
            }

            item(key = "ben_salon_dagilimi") {
                HltvDagilimTablosu(
                    baslik = "Salonlara Göre Dağılım",
                    ustSimge = "SALON DAĞILIMI (${istatistik.salonDagilimi.size})",
                    satirlar = istatistik.salonDagilimi.map { it.key to "${it.value} maç" },
                    sayisalDegerler = istatistik.salonDagilimi.values.toList(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "ben_salon_dagilimi", indeks = 5),
                )
            }
        }

        // 8) Düdük Çaldığım Maçlardaki Takım Sonuçları
        if (seciliFiltre == BenIstatistikFiltresi.TUMU || seciliFiltre == BenIstatistikFiltresi.TAKIMLAR) {
            item(key = "ben_takim_sonuclari") {
                HltvTakimSonuclariTablosu(
                    takimSonuclari = istatistik.takimSonuclari,
                    takimSecildiginde = takimSecildiginde,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "ben_takim_sonuclari", indeks = 5),
                )
            }
        }
    }

    if (hedefDiyalogAcik && hedeflerKaydedildiginde != null) {
        AylikHedefDuzenleDiyalogu(
            ayEtiketi = ozet.buAyEtiketi,
            mevcutMacHedefi = hedefAylikMac,
            mevcutKazancHedefiTl = hedefAylikKazancTl,
            kaydedildiginde = { yeniMac, yeniKazanc ->
                hedeflerKaydedildiginde(yeniMac, yeniKazanc)
                hedefDiyalogAcik = false
            },
            kapatildiginda = { hedefDiyalogAcik = false },
        )
    }
}

@Composable
private fun HltvHakemBaslikKarti(
    hakemAdi: String,
    sezon: String,
    toplamGorev: Int,
    toplamHakemMaci: Int,
    toplamMasaMaci: Int,
    buAyMacSayisi: Int,
    ligSayisi: Int,
    kazancRaporu: KazancRaporu?,
    kazancEkraninaGit: () -> Unit,
    ayarlarEkraninaGit: () -> Unit,
) {
    val basHarfler = remember(hakemAdi) {
        hakemAdi.split(' ')
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.take(1) }
            .ifEmpty { "HK" }
            .uppercase()
    }

    DudukCamYuzey(
        modifier = Modifier.fillMaxWidth(),
        sekil = DudukShape.Small,
        secili = true,
        hazeState = null,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(DudukHltvColors.BrandBlue, DudukHltvColors.StarGold),
                        ),
                    ),
            )

            Column(modifier = Modifier.padding(DudukSpacing.xl)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(DudukHltvColors.SurfaceLevel2)
                            .border(1.5.dp, DudukHltvColors.BrandBlue, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = basHarfler,
                            style = DudukHltvType.HeaderSubtitle19,
                            fontWeight = FontWeight.Bold,
                            color = DudukHltvColors.TextPureWhite,
                        )
                    }

                    Spacer(Modifier.width(DudukSpacing.lg))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                        ) {
                            DudukRozet(
                                metin = "TR · ANKARA",
                                tur = DudukRozetTuru.VURGU,
                            )
                            DudukRozet(
                                metin = sezon,
                                tur = DudukRozetTuru.OZEL,
                            )
                        }
                        Spacer(Modifier.height(DudukSpacing.xs))
                        Text(
                            text = hakemAdi,
                            style = DudukHltvType.HeaderSubtitle19.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 23.sp,
                            ),
                            color = DudukHltvColors.TextPureWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "TBF İl Hakemi · $toplamHakemMaci Hakem, $toplamMasaMaci Masa",
                            style = DudukHltvType.Overline11.copy(
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                            ),
                            color = DudukHltvColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(Modifier.height(DudukSpacing.lg))
                DudukAyirici()
                Spacer(Modifier.height(DudukSpacing.lg))

                // HLTV Rating tarzı büyük iki ana gösterge: Toplam Maç | Toplam Kazanç
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TOPLAM GÖREV",
                            style = DudukHltvType.Overline11,
                            color = DudukHltvColors.TextSecondary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "$toplamGorev",
                            style = DudukHltvType.DisplayStat28,
                            color = DudukHltvColors.TextPureWhite,
                            maxLines = 1,
                        )
                        Text(
                            text = "$buAyMacSayisi bu ay · $ligSayisi farklı lig",
                            style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                            color = DudukHltvColors.LinkCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(DudukDimens.dividerThickness)
                            .height(52.dp)
                            .background(DudukHltvColors.ListDivider),
                    )

                    Spacer(Modifier.width(DudukSpacing.lg))

                    val sz = kazancRaporu?.sezonOzeti
                    Column(
                        modifier = Modifier
                            .weight(1.25f)
                            .clip(DudukShape.Small)
                            .dudukTiklanabilir(tiklandi = kazancEkraninaGit)
                            .padding(vertical = DudukSpacing.xxs),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                        ) {
                            Text(
                                text = "TOPLAM KAZANÇ",
                                style = DudukHltvType.Overline11,
                                color = DudukHltvColors.TextSecondary,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = DudukHltvColors.StarGold,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = sz?.let { "${BenOzetleri.tlBicimle(it.kesinToplamTl)} TL" } ?: "—",
                            style = DudukHltvType.DisplayStat28,
                            color = DudukHltvColors.StarGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val altKazancMetni = when {
                            sz == null -> "Ücret verisi yok"
                            sz.tanimsizMacSayisi > 0 -> "${sz.tanimliMacSayisi} tanımlı · +${sz.tanimsizMacSayisi} tanımsız"
                            else -> "${sz.tanimliMacSayisi} tanımlı maç"
                        }
                        val altKazancRenk = when {
                            sz == null -> DudukHltvColors.TextSecondary
                            sz.tanimsizMacSayisi > 0 -> DudukHltvColors.AlertCoral
                            else -> DudukHltvColors.WinBarGreen
                        }
                        Text(
                            text = altKazancMetni,
                            style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                            color = altKazancRenk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(Modifier.height(DudukSpacing.lg))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                ) {
                    DudukBirincilDugme(
                        metin = "Kazanç & Ücretler",
                        tiklandi = kazancEkraninaGit,
                        ikon = Icons.Outlined.AccountBalanceWallet,
                        modifier = Modifier.weight(1.35f),
                    )
                    DudukIkincilDugme(
                        metin = "Ayarlar",
                        tiklandi = ayarlarEkraninaGit,
                        ikon = Icons.Outlined.Settings,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

}

@Composable
private fun BenIstatistikIzgaraBolumu(
    istatistik: KisiselIstatistik,
    ozet: BenEkranOzeti,
    kazancRaporu: KazancRaporu?,
    kazancEkraninaGit: () -> Unit,
    partnerSecildiginde: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val maxAylikMac = remember(ozet.aylikGrafik) {
        (ozet.aylikGrafik.maxOfOrNull { it.toplamMac } ?: 1).coerceAtLeast(1)
    }
    val sezonToplamTl = kazancRaporu?.sezonOzeti?.kesinToplamTl ?: 0
    val tanimliMacSayisi = kazancRaporu?.sezonOzeti?.tanimliMacSayisi ?: 0
    val hakemPayda = istatistik.toplamHakemMaci.coerceAtLeast(1)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
    ) {
        HltvStatBolumBasligi("BU AY & ÖNE ÇIKAN İSTATİSTİKLER")

        // Satır 1: Bu Ay Maç | Bu Ay Kazanç
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            val buAyAlt = if (ozet.buAyMacSayisi > 0) {
                "${ozet.buAyEtiketi} · ${ozet.buAyHakemMaci}H/${ozet.buAyMasaMaci}M"
            } else {
                "${ozet.buAyEtiketi} · Görev yok"
            }
            val macHedefPayda = ozet.aylikMacHedefi?.hedef ?: maxAylikMac
            HltvIstatistikKutu(
                modifier = Modifier.weight(1f),
                etiket = "BU AY MAÇ",
                deger = "${ozet.buAyMacSayisi}",
                altBilgi = buAyAlt,
                oran = if (macHedefPayda > 0) ozet.buAyMacSayisi.toFloat() / macHedefPayda else 0f,
                cubukRengi = DudukHltvColors.BrandBlue,
            )

            val buAyKazancDeger = ozet.buAyKazancTl?.let { "${BenOzetleri.tlBicimle(it)} TL" } ?: "—"
            val buAyKazancAlt = when {
                ozet.buAyKazancTl == null -> "Ücret tablosunu aç"
                ozet.buAyTanimsizMacSayisi > 0 -> "${ozet.buAyTanimliMacSayisi} ücretli · +${ozet.buAyTanimsizMacSayisi} tanımsız"
                else -> "${ozet.buAyTanimliMacSayisi} ücretli maç"
            }
            val kazancPayda = ozet.aylikKazancHedefi?.hedef ?: sezonToplamTl.coerceAtLeast(1)
            HltvIstatistikKutu(
                modifier = Modifier.weight(1f),
                etiket = "BU AY KAZANÇ",
                deger = buAyKazancDeger,
                altBilgi = buAyKazancAlt,
                oran = if (ozet.buAyKazancTl != null && kazancPayda > 0) {
                    ozet.buAyKazancTl.toFloat() / kazancPayda
                } else {
                    0f
                },
                cubukRengi = DudukHltvColors.StarGold,
                tiklandiginda = kazancEkraninaGit,
            )
        }

        // Satır 2: Ortalama Ücret | En Çok Lig
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            val ortDeger = ozet.ortalamaUcretTl?.let { "${BenOzetleri.tlBicimle(it)} TL" } ?: "—"
            val ortAlt = if (ozet.ortalamaUcretTl != null) {
                "$tanimliMacSayisi tanımlı maç ort."
            } else {
                "Tanımlı ücret yok"
            }
            val enYuksekPayda = (ozet.enYuksekMacUcretiTl ?: 1).coerceAtLeast(1)
            HltvIstatistikKutu(
                modifier = Modifier.weight(1f),
                etiket = "ORTALAMA ÜCRET",
                deger = ortDeger,
                altBilgi = ortAlt,
                oran = if (ozet.ortalamaUcretTl != null) ozet.ortalamaUcretTl.toFloat() / enYuksekPayda else 0f,
                cubukRengi = DudukHltvColors.WinBarGreen,
                tiklandiginda = kazancEkraninaGit,
            )

            val enCokLig = ozet.enCokLig
            HltvIstatistikKutu(
                modifier = Modifier.weight(1f),
                etiket = "EN ÇOK LİG",
                deger = enCokLig?.first ?: "—",
                altBilgi = enCokLig?.let { "${it.second} maç (%${(it.second * 100) / hakemPayda})" } ?: "Henüz lig yok",
                oran = if (enCokLig != null && istatistik.toplamHakemMaci > 0) {
                    enCokLig.second.toFloat() / hakemPayda
                } else {
                    0f
                },
                cubukRengi = DudukHltvColors.LinkCyan,
                kompaktBaslik = true,
            )
        }

        // Satır 3: En Çok Salon | En Çok Partner
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
        ) {
            val enCokSalon = ozet.enCokSalon
            HltvIstatistikKutu(
                modifier = Modifier.weight(1f),
                etiket = "EN ÇOK SALON",
                deger = enCokSalon?.first ?: "—",
                altBilgi = enCokSalon?.let { "${it.second} maç (%${(it.second * 100) / hakemPayda})" } ?: "Henüz salon yok",
                oran = if (enCokSalon != null && istatistik.toplamHakemMaci > 0) {
                    enCokSalon.second.toFloat() / hakemPayda
                } else {
                    0f
                },
                cubukRengi = DudukHltvColors.AccentBlue,
                kompaktBaslik = true,
            )

            val enCokPartner = ozet.enCokPartner
            val partnerTikla = if (enCokPartner != null && partnerSecildiginde != null) {
                { partnerSecildiginde(enCokPartner.hakemAdi) }
            } else {
                null
            }
            HltvIstatistikKutu(
                modifier = Modifier.weight(1f),
                etiket = "EN ÇOK PARTNER",
                deger = enCokPartner?.hakemAdi ?: "—",
                altBilgi = enCokPartner?.let { "${it.birlikteMacSayisi} maç birlikte" } ?: "Henüz partner yok",
                oran = if (enCokPartner != null && istatistik.toplamHakemMaci > 0) {
                    enCokPartner.birlikteMacSayisi.toFloat() / hakemPayda
                } else {
                    0f
                },
                cubukRengi = DudukHltvColors.FeaturedGold,
                kompaktBaslik = true,
                tiklandiginda = partnerTikla,
            )
        }
    }

}

/**
 * HLTV `id8.o` + `id8.t` oyuncu istatistik kutusu:
 * Cam zemin + ince kenarlık, üstte altın etiket, ortada sayı/değer, altta açıklama ve `3.dp` oran çubuğu.
 */
@Composable
private fun HltvIstatistikKutu(
    modifier: Modifier,
    etiket: String,
    deger: String,
    altBilgi: String,
    oran: Float,
    cubukRengi: Color,
    kompaktBaslik: Boolean = false,
    tiklandiginda: (() -> Unit)? = null,
) {
    DudukCamYuzey(
        modifier = modifier
            .then(if (tiklandiginda != null) Modifier.dudukTiklanabilir(tiklandi = tiklandiginda) else Modifier),
        sekil = DudukShape.Small,
        hazeState = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DudukSpacing.base, vertical = 9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = etiket,
                    style = DudukHltvType.BadgeMicro.copy(letterSpacing = 0.6.sp),
                    color = DudukHltvColors.StarGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (tiklandiginda != null) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = DudukHltvColors.BrandBlue,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Spacer(Modifier.height(DudukSpacing.xxs))
            Text(
                text = deger,
                style = if (kompaktBaslik && deger.length > 9) {
                    DudukHltvType.Numeric16
                } else {
                    DudukHltvType.TitleStat20
                },
                color = DudukHltvColors.TextPureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(DudukSpacing.xxs))
            Text(
                text = altBilgi,
                style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                color = if (tiklandiginda != null) DudukHltvColors.LinkCyan else DudukHltvColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(DudukSpacing.sm))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(DudukShape.ExtraSmall)
                    .background(DudukHltvColors.SurfaceLevel3),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(oran.coerceIn(0f, 1f))
                        .height(3.dp)
                        .clip(DudukShape.ExtraSmall)
                        .background(cubukRengi),
                )
            }
        }
    }

}

@Composable
private fun SezonlukKazancOzetiKarti(
    kazancRaporu: KazancRaporu,
    kazancEkraninaGit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sz = kazancRaporu.sezonOzeti
    val tanimsizVar = sz.tanimsizMacSayisi > 0
    DudukCamYuzey(
        modifier = modifier.dudukTiklanabilir(tiklandi = kazancEkraninaGit),
        sekil = DudukShape.Small,
        hazeState = null,
        kenarRengiAndroid12 = if (tanimsizVar) DudukHltvColors.LossBarRed else DudukHltvColors.GlassBorderLight,
        kenarRengiEski = if (tanimsizVar) DudukHltvColors.LossBarRed else DudukHltvColors.BorderLevel1,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Sezonluk Kazanç Özeti",
                    style = DudukHltvType.BodyMediumBold13,
                    color = DudukHltvColors.TextPureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(DudukSpacing.md))
                Text(
                    text = "${BenOzetleri.tlBicimle(sz.kesinToplamTl)} TL",
                    style = DudukHltvType.Numeric16,
                    color = DudukHltvColors.StarGold,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                )
            }
            Spacer(Modifier.height(DudukSpacing.xxs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Kesinleşen toplam (${sz.tanimliMacSayisi} tanımlı / ${sz.toplamMacSayisi} maç)",
                    style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "Ücret Tablosu →",
                    style = DudukHltvType.Caption10.copy(fontWeight = FontWeight.SemiBold, lineHeight = 14.sp),
                    color = DudukHltvColors.LinkCyan,
                    modifier = Modifier.padding(start = DudukSpacing.md),
                )
            }
            if (tanimsizVar) {
                Spacer(Modifier.height(DudukSpacing.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = DudukHltvColors.AlertCoral,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(DudukSpacing.sm))
                    Text(
                        text = "${sz.tanimsizMacSayisi} maçın ücreti tanımsız (BÖLGE ligi vb. — sıfır sayılmadı). Ücret tablosundan düzenleyebilirsiniz.",
                        style = DudukHltvType.Overline11.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            lineHeight = 15.sp,
                        ),
                        color = DudukHltvColors.AlertCoral,
                    )
                }
            }
        }
    }

}

@Composable
private fun AylikHedeflerKarti(
    ayEtiketi: String,
    macHedefi: HedefIlerlemesi?,
    kazancHedefi: HedefIlerlemesi?,
    animasyonAcik: Boolean,
    duzenleTiklandiginda: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val hedefVar = macHedefi != null || kazancHedefi != null
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                HltvStatBolumBasligi("AYLIK HEDEFLER · ${ayEtiketi.uppercase()}")
            }
            if (duzenleTiklandiginda != null) {
                Row(
                    modifier = Modifier
                        .clip(DudukShape.Chip)
                        .dudukTiklanabilir(tiklandi = duzenleTiklandiginda)
                        .padding(horizontal = DudukSpacing.sm, vertical = DudukSpacing.xxs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xxs),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = DudukHltvColors.LinkCyan,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "Düzenle",
                        style = DudukHltvType.Caption10.copy(fontWeight = FontWeight.SemiBold),
                        color = DudukHltvColors.LinkCyan,
                    )
                }
            }
        }
        DudukCamYuzey(
            modifier = Modifier.fillMaxWidth(),
            sekil = DudukShape.Small,
            hazeState = null,
        ) {
            if (!hedefVar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(DudukSpacing.lg),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Aylık hedef belirlenmedi",
                            style = DudukHltvType.BodyMediumBold13,
                            color = DudukHltvColors.TextPureWhite,
                        )
                        Spacer(Modifier.height(DudukSpacing.xxs))
                        Text(
                            text = "Aylık maç sayısı veya kazanç hedefi ekleyerek ilerlemenizi takip edin.",
                            style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                            color = DudukHltvColors.TextSecondary,
                        )
                    }
                    if (duzenleTiklandiginda != null) {
                        Spacer(Modifier.width(DudukSpacing.md))
                        Button(
                            onClick = duzenleTiklandiginda,
                            shape = DudukShape.Small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DudukHltvColors.AccentBlue,
                                contentColor = DudukHltvColors.TextPureWhite,
                            ),
                            contentPadding = PaddingValues(horizontal = DudukSpacing.md, vertical = DudukSpacing.xs),
                        ) {
                            Text(
                                text = "Düzenle",
                                style = DudukHltvType.Caption10.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(DudukSpacing.xl),
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (macHedefi != null) {
                        HedefIlerlemeHalkasi(
                            baslik = "Aylık Maç Hedefi",
                            altYazi = "${macHedefi.mevcut} / ${macHedefi.hedef} maç",
                            ilerleme = macHedefi,
                            halkaRengi = if (macHedefi.tamamlandi) DudukHltvColors.WinBarGreen else DudukHltvColors.BrandBlue,
                            animasyonAcik = animasyonAcik,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (kazancHedefi != null) {
                        HedefIlerlemeHalkasi(
                            baslik = "Aylık Kazanç Hedefi",
                            altYazi = "${BenOzetleri.tlBicimle(kazancHedefi.mevcut)} / ${BenOzetleri.tlBicimle(kazancHedefi.hedef)} TL",
                            ilerleme = kazancHedefi,
                            halkaRengi = if (kazancHedefi.tamamlandi) DudukHltvColors.WinBarGreen else DudukHltvColors.StarGold,
                            animasyonAcik = animasyonAcik,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AylikHedefDuzenleDiyalogu(
    ayEtiketi: String,
    mevcutMacHedefi: Int?,
    mevcutKazancHedefiTl: Int?,
    kaydedildiginde: (Int?, Int?) -> Unit,
    kapatildiginda: () -> Unit,
) {
    var macMetni by remember(mevcutMacHedefi) {
        mutableStateOf(mevcutMacHedefi?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var kazancMetni by remember(mevcutKazancHedefiTl) {
        mutableStateOf(mevcutKazancHedefiTl?.takeIf { it > 0 }?.toString().orEmpty())
    }
    val android12 = android12CamDestegiVarMi()
    val diyalogSekil = DudukShape.Large
    val alanRenkleri = OutlinedTextFieldDefaults.colors(
        focusedTextColor = DudukHltvColors.TextPureWhite,
        unfocusedTextColor = DudukHltvColors.TextPrimary,
        focusedContainerColor = DudukHltvColors.RowOdd,
        unfocusedContainerColor = DudukHltvColors.RowOdd,
        focusedBorderColor = DudukHltvColors.BrandBlue,
        unfocusedBorderColor = DudukHltvColors.BorderLevel2,
        focusedLabelColor = DudukHltvColors.LinkCyan,
        unfocusedLabelColor = DudukHltvColors.TextSecondary,
        cursorColor = DudukHltvColors.BrandBlue,
    )

    AlertDialog(
        onDismissRequest = kapatildiginda,
        containerColor = DudukHltvColors.GlassSheetLegacy,
        titleContentColor = DudukHltvColors.TextPureWhite,
        textContentColor = DudukHltvColors.TextPrimary,
        shape = diyalogSekil,
        modifier = Modifier.border(
            width = DudukDimens.glassBorderWidth,
            color = if (android12) DudukHltvColors.GlassBorderStrong else DudukHltvColors.BorderLevel1,
            shape = diyalogSekil,
        ),
        title = {
            Text(
                text = "Aylık Hedefler ($ayEtiketi)",
                style = DudukHltvType.SectionTitle16.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.md)) {
                Text(
                    text = "Boş bırakılan alan için hedef kaldırılır.",
                    style = DudukHltvType.BodyMedium13.copy(fontSize = 12.sp),
                    color = DudukHltvColors.TextSecondary,
                )
                OutlinedTextField(
                    value = macMetni,
                    onValueChange = { macMetni = it.filter(Char::isDigit).take(4) },
                    label = { Text("Aylık Maç Hedefi (ör. 12)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = alanRenkleri,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = kazancMetni,
                    onValueChange = { kazancMetni = it.filter(Char::isDigit).take(7) },
                    label = { Text("Aylık Kazanç Hedefi (TL, ör. 15000)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = alanRenkleri,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mac = macMetni.trim().toIntOrNull()?.takeIf { it > 0 }
                    val kazanc = kazancMetni.trim().toIntOrNull()?.takeIf { it > 0 }
                    kaydedildiginde(mac, kazanc)
                },
                shape = DudukShape.Small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DudukHltvColors.AccentBlue,
                    contentColor = DudukHltvColors.TextPureWhite,
                ),
            ) {
                Text("Kaydet", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = kapatildiginda) {
                Text("İptal", color = DudukHltvColors.TextSecondary, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
private fun HedefIlerlemeHalkasi(
    baslik: String,
    altYazi: String,
    ilerleme: HedefIlerlemesi,
    halkaRengi: Color,
    animasyonAcik: Boolean,
    modifier: Modifier = Modifier,
) {
    val animasyonOran = remember(ilerleme.oran) { Animatable(if (animasyonAcik) 0f else ilerleme.oran) }
    LaunchedEffect(ilerleme.oran, animasyonAcik) {
        if (!animasyonAcik) {
            animasyonOran.snapTo(ilerleme.oran)
        } else {
            animasyonOran.animateTo(
                targetValue = ilerleme.oran,
                animationSpec = tween(durationMillis = DudukHareket.SURE_EKRAN_MS, easing = DudukHareket.EgriIos),
            )
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(84.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val kalinlik = 8.dp.toPx()
                val yarim = kalinlik / 2f
                val yayBoyutu = Size(size.width - kalinlik, size.height - kalinlik)
                val solUst = Offset(yarim, yarim)
                drawArc(
                    color = DudukHltvColors.SurfaceLevel3,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = solUst,
                    size = yayBoyutu,
                    style = Stroke(width = kalinlik, cap = StrokeCap.Round),
                )
                val aci = 360f * animasyonOran.value.coerceIn(0f, 1f)
                if (aci > 0f) {
                    drawArc(
                        color = halkaRengi,
                        startAngle = -90f,
                        sweepAngle = aci,
                        useCenter = false,
                        topLeft = solUst,
                        size = yayBoyutu,
                        style = Stroke(width = kalinlik, cap = StrokeCap.Round),
                    )
                }
            }
            Text(
                text = "%${ilerleme.gercekYuzde}",
                style = DudukHltvType.Numeric16,
                color = if (ilerleme.tamamlandi) DudukHltvColors.WinBarGreen else DudukHltvColors.TextPureWhite,
            )
        }
        Spacer(Modifier.height(DudukSpacing.md))
        Text(
            text = baslik,
            style = DudukHltvType.BodyMediumBold13,
            color = DudukHltvColors.TextPureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = altYazi,
            style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
            color = DudukHltvColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun BenSekmeSeridi(
    seciliFiltreIndex: Int,
    sekmeSecildi: (Int) -> Unit,
    animasyonAcik: Boolean,
    modifier: Modifier = Modifier,
) {
    DudukCamYuzey(
        modifier = modifier,
        sekil = DudukShape.Small,
        hazeState = null,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(DudukDimens.filterRowHeight),
        ) {
            val sekmeSayisi = BenIstatistikFiltresi.entries.size.coerceAtLeast(1)
            val sekmeGenisligi = maxWidth / sekmeSayisi
            val gostergeOfsetState = animateDpAsState(
                targetValue = sekmeGenisligi * seciliFiltreIndex,
                animationSpec = if (animasyonAcik) DudukHareket.yaySekmeDp() else snap(),
                label = "benSekmeOfset",
            )

            Row(modifier = Modifier.fillMaxSize()) {
                BenIstatistikFiltresi.entries.forEachIndexed { idx, filtre ->
                    val secili = idx == seciliFiltreIndex
                    val metinRengi by animateColorAsState(
                        targetValue = if (secili) DudukHltvColors.TextPureWhite else DudukHltvColors.TextSecondary,
                        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                        label = "benSekmeMetinRengi",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .dudukTiklanabilir { sekmeSecildi(idx) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = filtre.etiket,
                            style = DudukHltvType.BodyMedium13.copy(
                                fontSize = 12.sp,
                                fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = metinRengi,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // HLTV Oyuncu Profili altın alt çizgi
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

@Composable
private fun AylikMacVeKazancGrafigiKarti(
    grafik: List<AylikGrafikNoktasi>,
    buAyDonemi: String,
    animasyonAcik: Boolean,
    modifier: Modifier = Modifier,
) {
    val gosterilenler = remember(grafik) { grafik.takeLast(8) }
    var seciliDonem by remember(gosterilenler, buAyDonemi) {
        mutableStateOf(
            gosterilenler.firstOrNull { it.donem == buAyDonemi }?.donem
                ?: gosterilenler.lastOrNull()?.donem,
        )
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
    ) {
        HltvStatBolumBasligi("AYLIK MAÇ & KAZANÇ GRAFİĞİ")

        DudukCamYuzey(
            modifier = Modifier.fillMaxWidth(),
            sekil = DudukShape.Small,
            hazeState = null,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DudukHltvColors.SurfaceLevel2)
                        .padding(horizontal = DudukSpacing.lg, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (grafik.size > gosterilenler.size) {
                            "Son ${gosterilenler.size} Ay Performansı"
                        } else {
                            "Aylık Performans"
                        },
                        style = DudukHltvType.BodyMediumBold13,
                        color = DudukHltvColors.TextPureWhite,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GrafikAciklamaOgesi(renk = DudukHltvColors.BrandBlue, etiket = "Maç")
                        GrafikAciklamaOgesi(renk = DudukHltvColors.StarGold, etiket = "Kazanç")
                    }
                }
                HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)

                if (gosterilenler.isEmpty()) {
                    DudukBosDurum(
                        baslik = "Henüz aylık veri yok",
                        aciklama = "Arşive maç eklendikçe aylık maç ve kazanç çubukları burada çizilir.",
                        ikon = Icons.Outlined.BarChart,
                    )
                } else {
                    val maxMac = remember(gosterilenler) {
                        (gosterilenler.maxOfOrNull { it.toplamMac } ?: 1).coerceAtLeast(1)
                    }
                    val maxKazanc = remember(gosterilenler) {
                        (gosterilenler.maxOfOrNull { it.kesinToplamTl } ?: 1).coerceAtLeast(1)
                    }
                    val buyume = remember(gosterilenler) { Animatable(if (animasyonAcik) 0f else 1f) }
                    LaunchedEffect(gosterilenler, animasyonAcik) {
                        if (!animasyonAcik) {
                            buyume.snapTo(1f)
                        } else {
                            buyume.snapTo(0f)
                            buyume.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = DudukHareket.SURE_EKRAN_MS,
                                    easing = DudukHareket.EgriIos,
                                ),
                            )
                        }
                    }

                    val metinOlcer = rememberTextMeasurer()
                    val degerStili = DudukHltvType.BadgeMicro.copy(fontSize = 9.sp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.lg),
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp),
                        ) {
                            val ustBosluk = 18.dp.toPx()
                            val tabanY = size.height - 2.dp.toPx()
                            val grafikYuksekligi = (tabanY - ustBosluk).coerceAtLeast(1f)

                            // 3 yatay kılavuz çizgisi
                            for (i in 0..2) {
                                val y = ustBosluk + (grafikYuksekligi * i / 2f)
                                drawLine(
                                    color = DudukHltvColors.ListDivider,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx(),
                                )
                            }

                            val grupGenisligi = size.width / gosterilenler.size.coerceAtLeast(1)
                            val cubukGenisligi = (grupGenisligi * 0.28f).coerceIn(8.dp.toPx(), 18.dp.toPx())
                            val aralik = 3.dp.toPx()
                            val kose = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            val ilerleme = buyume.value

                            gosterilenler.forEachIndexed { idx, nokta ->
                                val secili = nokta.donem == seciliDonem
                                val merkezX = grupGenisligi * idx + grupGenisligi / 2f

                                if (secili) {
                                    drawRoundRect(
                                        color = DudukHltvColors.SelectedRowBg,
                                        topLeft = Offset(grupGenisligi * idx + 2.dp.toPx(), 0f),
                                        size = Size((grupGenisligi - 4.dp.toPx()).coerceAtLeast(1f), size.height),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                    )
                                }

                                // Sol çubuk: Maç sayısı
                                val macOran = (nokta.toplamMac.toFloat() / maxMac.toFloat()).coerceIn(0f, 1f)
                                val macYuk = (grafikYuksekligi * macOran * ilerleme)
                                    .let { if (nokta.toplamMac > 0) maxOf(it, 4.dp.toPx()) else 0f }
                                val solX = merkezX - cubukGenisligi - aralik / 2f
                                if (macYuk > 0f) {
                                    drawRoundRect(
                                        color = if (secili) DudukHltvColors.LinkCyan else DudukHltvColors.BrandBlue,
                                        topLeft = Offset(solX, tabanY - macYuk),
                                        size = Size(cubukGenisligi, macYuk),
                                        cornerRadius = kose,
                                    )
                                    if (ilerleme > 0.7f) {
                                        val olcum = metinOlcer.measure(
                                            text = "${nokta.toplamMac}",
                                            style = degerStili.copy(color = DudukHltvColors.TextPrimary),
                                        )
                                        drawText(
                                            textLayoutResult = olcum,
                                            topLeft = Offset(
                                                x = solX + (cubukGenisligi - olcum.size.width) / 2f,
                                                y = (tabanY - macYuk - olcum.size.height - 2.dp.toPx()).coerceAtLeast(0f),
                                            ),
                                        )
                                    }
                                }

                                // Sağ çubuk: Kazanç (TL) — tanımsız ise sıfır gibi çizilmez, ince mercan çerçeve gösterilir
                                val sagX = merkezX + aralik / 2f
                                if (nokta.kesinToplamTl > 0) {
                                    val kazancOran = (nokta.kesinToplamTl.toFloat() / maxKazanc.toFloat()).coerceIn(0f, 1f)
                                    val kazancYuk = maxOf(grafikYuksekligi * kazancOran * ilerleme, 4.dp.toPx())
                                    drawRoundRect(
                                        color = if (secili) DudukHltvColors.FeaturedGold else DudukHltvColors.StarGold,
                                        topLeft = Offset(sagX, tabanY - kazancYuk),
                                        size = Size(cubukGenisligi, kazancYuk),
                                        cornerRadius = kose,
                                    )
                                    if (ilerleme > 0.7f) {
                                        val olcum = metinOlcer.measure(
                                            text = BenOzetleri.kisaTlBicimle(nokta.kesinToplamTl),
                                            style = degerStili.copy(color = DudukHltvColors.StarGold),
                                        )
                                        drawText(
                                            textLayoutResult = olcum,
                                            topLeft = Offset(
                                                x = (sagX + (cubukGenisligi - olcum.size.width) / 2f)
                                                    .coerceIn(0f, size.width - olcum.size.width),
                                                y = (tabanY - kazancYuk - olcum.size.height - 2.dp.toPx()).coerceAtLeast(0f),
                                            ),
                                        )
                                    }
                                } else if (nokta.tanimsizMac > 0) {
                                    val minYuk = 10.dp.toPx() * ilerleme
                                    drawRoundRect(
                                        color = DudukHltvColors.AlertCoral,
                                        topLeft = Offset(sagX, tabanY - minYuk),
                                        size = Size(cubukGenisligi, minYuk),
                                        cornerRadius = kose,
                                        style = Stroke(width = 1.dp.toPx()),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(DudukSpacing.xs))

                        // Tıklanabilir ay etiketleri
                        Row(modifier = Modifier.fillMaxWidth()) {
                            gosterilenler.forEach { nokta ->
                                val secili = nokta.donem == seciliDonem
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(DudukShape.ExtraSmall)
                                        .dudukTiklanabilir { seciliDonem = nokta.donem }
                                        .padding(vertical = DudukSpacing.xs),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = nokta.kisaEtiket,
                                        style = DudukHltvType.Caption10.copy(
                                            fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal,
                                            lineHeight = 14.sp,
                                        ),
                                        color = if (secili) DudukHltvColors.StarGold else DudukHltvColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        val seciliNokta = gosterilenler.firstOrNull { it.donem == seciliDonem }
                        if (seciliNokta != null) {
                            Spacer(Modifier.height(DudukSpacing.md))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = DudukShape.Chip,
                                color = DudukHltvColors.SurfaceLevel2,
                                border = BorderStroke(1.dp, DudukHltvColors.BorderLevel2),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.md),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = seciliNokta.uzunEtiket,
                                            style = DudukHltvType.BodyMediumBold13,
                                            color = DudukHltvColors.TextPureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${seciliNokta.toplamMac} maç (${seciliNokta.hakemMaci} hakem · ${seciliNokta.masaMaci} masa)",
                                            style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                                            color = DudukHltvColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.width(DudukSpacing.md))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${BenOzetleri.tlBicimle(seciliNokta.kesinToplamTl)} TL",
                                            style = DudukHltvType.Numeric13,
                                            color = DudukHltvColors.StarGold,
                                        )
                                        if (seciliNokta.tanimsizMac > 0) {
                                            Text(
                                                text = "+${seciliNokta.tanimsizMac} tanımsız",
                                                style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                                                color = DudukHltvColors.AlertCoral,
                                            )
                                        }
                                    }
                                }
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
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(DudukShape.Micro)
                .background(renk),
        )
        Spacer(Modifier.width(DudukSpacing.xs))
        Text(
            text = etiket,
            style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
            color = DudukHltvColors.TextSecondary,
        )
    }
}

@Composable
private fun SezonlukOzetVeRolKarti(
    ozet: BenEkranOzeti,
    rolDagilimi: List<RolDagilimKalemi>,
    kazancRaporu: KazancRaporu?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
    ) {
        HltvStatBolumBasligi("SEZONLUK ÖZET & ROL DAĞILIMI")

        DudukCamYuzey(
            modifier = Modifier.fillMaxWidth(),
            sekil = DudukShape.Small,
            hazeState = null,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DudukSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
            ) {
                // 3'lü Sezonluk Özet Şeridi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                ) {
                    HltvMiniSayacKutu(
                        modifier = Modifier.weight(1f),
                        etiket = "Aktif Ay",
                        deger = "${ozet.aylikGrafik.size}",
                        degerRengi = DudukHltvColors.TextPureWhite,
                    )
                    HltvMiniSayacKutu(
                        modifier = Modifier.weight(1f),
                        etiket = "En Yoğun Ay",
                        deger = ozet.enYogunAy?.let { "${it.kisaEtiket} (${it.toplamMac})" } ?: "—",
                        degerRengi = DudukHltvColors.LinkCyan,
                    )
                    val enYuksekTl = ozet.enYuksekMacUcretiTl
                    HltvMiniSayacKutu(
                        modifier = Modifier.weight(1f),
                        etiket = "En Yüksek Ücret",
                        deger = enYuksekTl?.let { "${BenOzetleri.tlBicimle(it)} TL" } ?: "—",
                        degerRengi = DudukHltvColors.StarGold,
                    )
                }

                // Rol bazlı sezonluk kazanç kartları
                val dagilim = ozet.sezonKazancDagilimi
                if (kazancRaporu != null && dagilim != null && (dagilim.hakemMacSayisi > 0 || dagilim.masaMacSayisi > 0)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                    ) {
                        HltvMiniSayacKutu(
                            modifier = Modifier.weight(1f),
                            etiket = "Hakem (${dagilim.hakemMacSayisi} maç)",
                            deger = "${BenOzetleri.tlBicimle(dagilim.hakemToplamTl)} TL",
                            degerRengi = DudukHltvColors.WinBarGreen,
                        )
                        HltvMiniSayacKutu(
                            modifier = Modifier.weight(1f),
                            etiket = "Masa (${dagilim.masaMacSayisi} maç)",
                            deger = "${BenOzetleri.tlBicimle(dagilim.masaToplamTl)} TL",
                            degerRengi = DudukHltvColors.AccentBlue,
                        )
                    }
                }

                DudukAyirici()

                // Rol Dağılımı Oran Çubukları
                Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.base)) {
                    Text(
                        text = "Görev Rolü Dağılımı",
                        style = DudukHltvType.BodyMediumBold13,
                        color = DudukHltvColors.TextPureWhite,
                    )
                    val rolRenkleri = listOf(
                        DudukHltvColors.WinBarGreen,
                        DudukHltvColors.LinkCyan,
                        DudukHltvColors.StarGold,
                        DudukHltvColors.AccentBlue,
                    )
                    rolDagilimi.forEachIndexed { idx, rol ->
                        val renk = rolRenkleri.getOrElse(idx) { DudukHltvColors.BrandBlue }
                        Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = rol.etiket,
                                    style = DudukHltvType.BodyMedium13,
                                    color = DudukHltvColors.TextPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${rol.sayi} maç (%${rol.yuzde})",
                                    style = DudukHltvType.Numeric13,
                                    color = renk,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(DudukShape.ExtraSmall)
                                    .background(DudukHltvColors.SurfaceLevel3),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(rol.oran.coerceIn(0f, 1f))
                                        .height(5.dp)
                                        .clip(DudukShape.ExtraSmall)
                                        .background(renk),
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
private fun HltvDagilimTablosu(
    baslik: String,
    ustSimge: String,
    satirlar: List<Pair<String, String>>,
    sayisalDegerler: List<Int> = emptyList(),
    siraRozetiGoster: Boolean = false,
    satirTiklandiginda: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val maksimum = remember(sayisalDegerler) { (sayisalDegerler.maxOrNull() ?: 1).coerceAtLeast(1) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
    ) {
        HltvStatBolumBasligi(ustSimge)
        DudukCamYuzey(
            modifier = Modifier.fillMaxWidth(),
            sekil = DudukShape.Small,
            hazeState = null,
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DudukHltvColors.SurfaceLevel2)
                        .padding(horizontal = DudukSpacing.lg, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = baslik,
                        style = DudukHltvType.BodyMediumBold13,
                        color = DudukHltvColors.TextPureWhite,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "MAÇ",
                        style = DudukHltvType.BadgeMicro,
                        color = DudukHltvColors.TextSecondary,
                    )
                }
                HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)

                if (satirlar.isEmpty()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Veri yok",
                            style = DudukHltvType.BodyMedium13,
                            color = DudukHltvColors.TextSecondary,
                        )
                    }
                } else {
                    satirlar.forEachIndexed { idx, (sol, sag) ->
                        val deger = sayisalDegerler.getOrNull(idx) ?: 0
                        val oran = (deger.toFloat() / maksimum).coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (idx % 2 == 0) DudukHltvColors.RowEven else DudukHltvColors.RowOdd)
                                .then(
                                    if (satirTiklandiginda != null) {
                                        Modifier.dudukTiklanabilir { satirTiklandiginda(sol) }
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(horizontal = DudukSpacing.lg, vertical = 9.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (siraRozetiGoster) {
                                        val siraRengi = when (idx) {
                                            0 -> DudukHltvColors.RankGold
                                            1 -> DudukHltvColors.RankSilver
                                            2 -> DudukHltvColors.RankBronze
                                            else -> DudukHltvColors.SurfaceLevel3
                                        }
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
                                    }
                                    Text(
                                        text = sol,
                                        style = DudukHltvType.BodyMediumBold13.copy(fontWeight = FontWeight.SemiBold),
                                        color = DudukHltvColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(DudukSpacing.md))
                                Text(
                                    text = sag,
                                    style = DudukHltvType.Numeric13,
                                    color = DudukHltvColors.LinkCyan,
                                )
                            }

                            if (sayisalDegerler.isNotEmpty()) {
                                Spacer(Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .clip(DudukShape.Micro)
                                        .background(DudukHltvColors.SurfaceLevel1),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(oran)
                                            .height(2.dp)
                                            .clip(DudukShape.Micro)
                                            .background(DudukHltvColors.BrandBlue),
                                    )
                                }
                            }
                        }
                        HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)
                    }
                }
            }
        }
    }

}

@Composable
private fun HltvTakimSonuclariTablosu(
    takimSonuclari: List<TakimSonucOzeti>,
    takimSecildiginde: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
    ) {
        HltvStatBolumBasligi("YÖNETİLEN MAÇLARDA TAKIM SONUÇLARI (${takimSonuclari.size})")
        DudukCamYuzey(
            modifier = Modifier.fillMaxWidth(),
            sekil = DudukShape.Small,
            hazeState = null,
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DudukHltvColors.SurfaceLevel2)
                        .padding(horizontal = DudukSpacing.lg, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Düdük Çaldığım Maçlardaki Takım Sonuçları",
                        style = DudukHltvType.BodyMediumBold13,
                        color = DudukHltvColors.TextPureWhite,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(DudukSpacing.md))
                    Text(
                        text = "M · G/M · A-Y",
                        style = DudukHltvType.BadgeMicro,
                        color = DudukHltvColors.TextSecondary,
                    )
                }
                HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)

                if (takimSonuclari.isEmpty()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Henüz arşivde maç kaydınız bulunmuyor.",
                            style = DudukHltvType.BodyMedium13,
                            color = DudukHltvColors.TextSecondary,
                        )
                    }
                } else {
                    takimSonuclari.forEachIndexed { idx, t ->
                        val oynandi = t.galibiyet + t.maglubiyet > 0
                        val skorBilgisi = if (oynandi) {
                            "${t.macSayisi}M · ${t.galibiyet}G/${t.maglubiyet}M · ${t.atilanSayi}-${t.yenenSayi}"
                        } else {
                            "${t.macSayisi} maç (henüz oynanmadı)"
                        }
                        val avRenk = when {
                            !oynandi -> DudukHltvColors.TextSecondary
                            t.averaj > 0 -> DudukHltvColors.WinBarGreen
                            t.averaj < 0 -> DudukHltvColors.AlertCoral
                            else -> DudukHltvColors.LinkCyan
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(DudukDimens.listRowCompactHeight)
                                .background(if (idx % 2 == 0) DudukHltvColors.RowEven else DudukHltvColors.RowOdd)
                                .then(
                                    if (takimSecildiginde != null) {
                                        Modifier.dudukTiklanabilir { takimSecildiginde(t.takimAdi) }
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(horizontal = DudukSpacing.lg),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = t.takimAdi,
                                modifier = Modifier.weight(1f),
                                style = DudukHltvType.BodyMediumBold13.copy(fontWeight = FontWeight.SemiBold),
                                color = DudukHltvColors.TextPureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(DudukSpacing.md))
                            Text(
                                text = skorBilgisi,
                                style = DudukHltvType.Numeric13.copy(fontSize = 12.sp),
                                color = avRenk,
                            )
                        }
                        HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)
                    }
                }
            }
        }
    }

}

// ===========================================================================
// 2.B) KazancVeUcretScreen — HLTV Player Earnings & Düzenlenebilir Ücret Tablosu
// ===========================================================================
@Composable
fun KazancVeUcretScreen(
    rapor: KazancRaporu?,
    ucretTablosu: UcretTablosu,
    kalemGuncelle: (String, Int?) -> Unit,
    varsayilanaSifirla: () -> Unit,
    geriDon: () -> Unit,
    modifier: Modifier = Modifier,
    ustCubukGoster: Boolean = false,
    icerikUstBosluk: Dp = if (ustCubukGoster) 0.dp else LocalDudukIcerikBoslugu.current.calculateTopPadding(),
    icerikAltBosluk: Dp = LocalDudukIcerikBoslugu.current.calculateBottomPadding(),
) {
    var duzenlenenKalem by remember { mutableStateOf<UcretKalemi?>(null) }
    var girilenMetin by remember { mutableStateOf("") }
    var seciliFiltre by rememberSaveable { mutableStateOf(UcretTabloFiltresi.TUMU) }
    val listeDurumu = rememberLazyListState()
    val android12 = android12CamDestegiVarMi()
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    DudukKaydirmaIzleyici(listeDurumu)

    val diyalogArkaPlanBulanikState = animateDpAsState(
        targetValue = if (duzenlenenKalem != null && android12) DudukDimens.glassSheetBackdropBlurRadius else 0.dp,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_ORTA_MS) else snap(),
        label = "diyalogArkaPlanBulanik",
    )

    val suzulmusKalemler = remember(ucretTablosu.kalemler, seciliFiltre) {
        ucretTablosu.kalemler.filter { k ->
            when (seciliFiltre) {
                UcretTabloFiltresi.TUMU -> true
                UcretTabloFiltresi.BOLGE -> k.matchType == "BÖLGE"
                UcretTabloFiltresi.OZEL -> k.matchType in setOf("AGL", "ABL", "AA")
                UcretTabloFiltresi.OKUL -> k.matchType == "OKUL"
                UcretTabloFiltresi.TANIMSIZ -> k.tanimsiz
            }
        }
    }

    if (duzenlenenKalem != null) {
        val kalem = duzenlenenKalem!!
        val diyalogSekil = DudukShape.Large
        AlertDialog(
            onDismissRequest = { duzenlenenKalem = null },
            containerColor = DudukHltvColors.GlassSheetLegacy,
            titleContentColor = DudukHltvColors.TextPureWhite,
            textContentColor = DudukHltvColors.TextPrimary,
            shape = diyalogSekil,
            modifier = Modifier.border(
                width = DudukDimens.glassBorderWidth,
                color = if (android12) DudukHltvColors.GlassBorderStrong else DudukHltvColors.BorderLevel1,
                shape = diyalogSekil,
            ),
            title = {
                Text(
                    text = kalem.baslik,
                    style = DudukHltvType.SectionTitle16.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Column {
                    Text(
                        text = kalem.aciklama,
                        style = DudukHltvType.BodyMedium13.copy(fontSize = 12.sp),
                        color = DudukHltvColors.TextSecondary,
                    )
                    Spacer(Modifier.height(DudukSpacing.lg))
                    OutlinedTextField(
                        value = girilenMetin,
                        onValueChange = { girilenMetin = it.filter(Char::isDigit) },
                        label = { Text("Maç Başı Ücret (TL — boş bırakılırsa 'ücret tanımsız')") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = DudukHltvColors.TextPureWhite,
                            unfocusedTextColor = DudukHltvColors.TextPrimary,
                            focusedContainerColor = DudukHltvColors.RowOdd,
                            unfocusedContainerColor = DudukHltvColors.RowOdd,
                            focusedBorderColor = DudukHltvColors.BrandBlue,
                            unfocusedBorderColor = DudukHltvColors.BorderLevel2,
                            focusedLabelColor = DudukHltvColors.LinkCyan,
                            unfocusedLabelColor = DudukHltvColors.TextSecondary,
                            cursorColor = DudukHltvColors.BrandBlue,
                        ),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val tutar = girilenMetin.trim().toIntOrNull()
                        kalemGuncelle(kalem.kod, tutar)
                        duzenlenenKalem = null
                    },
                    shape = DudukShape.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DudukHltvColors.AccentBlue,
                        contentColor = DudukHltvColors.TextPureWhite,
                    ),
                ) {
                    Text("Kaydet", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        kalemGuncelle(kalem.kod, null)
                        duzenlenenKalem = null
                    },
                ) {
                    Text("Tanımsız Yap", color = DudukHltvColors.AlertCoral, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary)
            .graphicsLayer {
                if (android12) {
                    val rPx = diyalogArkaPlanBulanikState.value.toPx()
                    renderEffect = if (rPx > 0.5f) BlurEffect(rPx, rPx, TileMode.Clamp) else null
                }
            }
            .then(if (ustCubukGoster) Modifier.statusBarsPadding() else Modifier),
    ) {
        if (ustCubukGoster) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DudukHltvColors.BgPrimary),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(DudukDimens.topBarHeight)
                        .padding(horizontal = DudukSpacing.xs),
                ) {
                    IconButton(
                        onClick = geriDon,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(DudukDimens.topBarTouchTarget),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Geri",
                            tint = DudukHltvColors.TextPrimary,
                            modifier = Modifier.size(DudukDimens.topBarBackIcon),
                        )
                    }

                    Text(
                        text = "Kazanç & Ücret Tablosu",
                        modifier = Modifier.align(Alignment.Center),
                        style = DudukHltvType.TopBarTitle,
                        color = DudukHltvColors.TextPureWhite,
                    )

                    TextButton(
                        onClick = varsayilanaSifirla,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = "Başlangıç Tarifesine Dön",
                            tint = DudukHltvColors.LinkCyan,
                            modifier = Modifier.size(DudukDimens.rowIcon),
                        )
                        Spacer(Modifier.width(DudukSpacing.xs))
                        Text(
                            text = "Sıfırla",
                            style = DudukHltvType.BodyMediumBold13.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = DudukHltvColors.LinkCyan,
                        )
                    }
                }
                HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BgHeaderDivider)
            }
        }

        LazyColumn(
            state = listeDurumu,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = icerikUstBosluk + DudukSpacing.lg,
                bottom = icerikAltBosluk,
                start = DudukSpacing.xl,
                end = DudukSpacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
        ) {
            // 1) Sezonluk Toplamlar & Aylık Dağılım Başlık Kartı
            if (rapor != null) {
                item(key = "kazanc_sezon_ozet") {
                    val sz = rapor.sezonOzeti
                    DudukCamYuzey(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "kazanc_sezon_ozet", indeks = 0),
                        sekil = DudukShape.Small,
                        hazeState = null,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(DudukHltvColors.StarGold),
                            )

                            Column(modifier = Modifier.padding(DudukSpacing.xl)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "SEZONLUK TOPLAM KAZANÇ",
                                            style = DudukHltvType.Overline11.copy(fontWeight = FontWeight.Bold),
                                            color = DudukHltvColors.TextSecondary,
                                        )
                                        Spacer(Modifier.height(DudukSpacing.xs))
                                        Text(
                                            text = "${BenOzetleri.tlBicimle(sz.kesinToplamTl)} TL",
                                            style = DudukHltvType.DisplayStat28,
                                            color = DudukHltvColors.StarGold,
                                        )
                                    }

                                    Surface(
                                        shape = DudukShape.Chip,
                                        color = DudukHltvColors.SurfaceLevel2,
                                        border = BorderStroke(1.dp, DudukHltvColors.BorderLevel2),
                                        modifier = Modifier
                                            .clip(DudukShape.Chip)
                                            .dudukTiklanabilir(tiklandi = varsayilanaSifirla),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = DudukSpacing.base, vertical = DudukSpacing.sm),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.RestartAlt,
                                                contentDescription = null,
                                                tint = DudukHltvColors.LinkCyan,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(Modifier.width(DudukSpacing.xs))
                                            Text(
                                                text = "Başlangıç Tarifesine Dön",
                                                style = DudukHltvType.Overline11.copy(letterSpacing = 0.sp),
                                                color = DudukHltvColors.LinkCyan,
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(DudukSpacing.base))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                                ) {
                                    HltvMiniSayacKutu(
                                        modifier = Modifier.weight(1f),
                                        etiket = "Toplam Maç",
                                        deger = "${sz.toplamMacSayisi}",
                                        degerRengi = DudukHltvColors.TextPureWhite,
                                    )
                                    HltvMiniSayacKutu(
                                        modifier = Modifier.weight(1f),
                                        etiket = "Ücreti Tanımlı",
                                        deger = "${sz.tanimliMacSayisi}",
                                        degerRengi = DudukHltvColors.WinBarGreen,
                                    )
                                    HltvMiniSayacKutu(
                                        modifier = Modifier.weight(1f),
                                        etiket = "Ücret Tanımsız",
                                        deger = "${sz.tanimsizMacSayisi}",
                                        degerRengi = if (sz.tanimsizMacSayisi > 0) DudukHltvColors.AlertCoral else DudukHltvColors.TextSecondary,
                                    )
                                }
                            }

                            if (rapor.aylikOzetler.isNotEmpty()) {
                                HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DudukHltvColors.SurfaceLevel2)
                                        .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.md),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "AYLIK DAĞILIM",
                                        style = DudukHltvType.Overline11.copy(fontWeight = FontWeight.Bold),
                                        color = DudukHltvColors.TextSecondary,
                                    )
                                    Text(
                                        text = "TUTAR",
                                        style = DudukHltvType.Overline11.copy(fontWeight = FontWeight.Bold),
                                        color = DudukHltvColors.TextSecondary,
                                    )
                                }
                                HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)

                                rapor.aylikOzetler.forEachIndexed { idx, ay ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(DudukDimens.listRowCompactHeight)
                                            .background(if (idx % 2 == 0) DudukHltvColors.RowEven else DudukHltvColors.RowOdd)
                                            .padding(horizontal = DudukSpacing.lg),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = ay.donem,
                                                style = DudukHltvType.BodyMediumBold13,
                                                color = DudukHltvColors.TextPureWhite,
                                            )
                                            Spacer(Modifier.width(DudukSpacing.md))
                                            Text(
                                                text = "(${ay.tanimliMacSayisi} maç)",
                                                style = DudukHltvType.BodyMedium13.copy(fontSize = 12.sp),
                                                color = DudukHltvColors.TextSecondary,
                                            )
                                            if (ay.tanimsizMacSayisi > 0) {
                                                Spacer(Modifier.width(DudukSpacing.sm))
                                                Surface(
                                                    shape = DudukShape.ExtraSmall,
                                                    color = DudukHltvColors.LossBarRed.copy(alpha = 0.45f),
                                                ) {
                                                    Text(
                                                        text = "+${ay.tanimsizMacSayisi} tanımsız",
                                                        style = DudukHltvType.BadgeMicro.copy(fontWeight = FontWeight.SemiBold),
                                                        color = DudukHltvColors.AlertCoral,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${BenOzetleri.tlBicimle(ay.kesinToplamTl)} TL",
                                            style = DudukHltvType.Numeric13.copy(fontSize = 14.sp),
                                            color = DudukHltvColors.StarGold,
                                        )
                                    }
                                    HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)
                                }
                            }
                        }
                    }
                }
            }

            // 2) Düzenlenebilir Görevli Ücret Tablosu Başlığı & Filtre Çipleri
            item(key = "kazanc_tablo_baslik") {
                Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.md)) {
                    Text(
                        text = "Düzenlenebilir Görevli Ücret Tablosu (2026-2027)",
                        style = DudukHltvType.SectionTitle16.copy(fontWeight = FontWeight.Bold),
                        color = DudukHltvColors.TextPureWhite,
                    )
                    Text(
                        text = "BÖLGE yerel lig ücreti resmî açık kaynaklarda bulunamadığı için 'ücret tanımsız' başlar ve sıfır sayılmaz. Kaleme dokunarak kendi bordro tutarınızı girebilirsiniz.",
                        style = DudukHltvType.BodyMedium13.copy(fontSize = 12.sp, lineHeight = 17.sp),
                        color = DudukHltvColors.TextSecondary,
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
                        items(UcretTabloFiltresi.entries) { filtre ->
                            val secili = filtre == seciliFiltre
                            Surface(
                                modifier = Modifier
                                    .height(DudukDimens.chipHeight)
                                    .clip(DudukShape.Chip)
                                    .dudukTiklanabilir { seciliFiltre = filtre },
                                shape = DudukShape.Chip,
                                color = if (secili) DudukHltvColors.LinkCyanBg else DudukHltvColors.RowOdd,
                                border = BorderStroke(
                                    width = if (secili) DudukDimens.selectedBorderWidth else DudukDimens.cardBorderWidth,
                                    color = if (secili) DudukHltvColors.LinkCyan else DudukHltvColors.BorderLevel1,
                                ),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = DudukSpacing.lg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = filtre.etiket,
                                        style = DudukHltvType.BodyMedium13.copy(
                                            fontSize = 12.sp,
                                            fontWeight = if (secili) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (secili) DudukHltvColors.TextPureWhite else DudukHltvColors.TextPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3) 12 Kalemlik Ücret Tablosu Satırları
            itemsIndexed(suzulmusKalemler, key = { _, it -> it.kod }) { indeks, kalem ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .ilkGirisAnimasyonu(anahtar = "ucret_kalem_${kalem.kod}", indeks = indeks)
                        .clip(DudukShape.Small)
                        .dudukTiklanabilir {
                            duzenlenenKalem = kalem
                            girilenMetin = kalem.tutarTl?.toString().orEmpty()
                        },
                    shape = DudukShape.Small,
                    color = DudukHltvColors.SurfaceLevel1,
                    border = BorderStroke(
                        width = DudukDimens.cardBorderWidth,
                        color = if (kalem.tanimsiz) DudukHltvColors.LossBarRed.copy(alpha = 0.65f) else DudukHltvColors.BorderLevel1,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                            ) {
                                Surface(
                                    shape = DudukShape.ExtraSmall,
                                    color = if (kalem.rol == GorevRolu.HAKEM) DudukHltvColors.AccentBlue else DudukHltvColors.SurfaceLevel3,
                                ) {
                                    Text(
                                        text = "${kalem.matchType} · ${kalem.rol.name}",
                                        style = DudukHltvType.BadgeMicro.copy(fontSize = 9.sp),
                                        color = DudukHltvColors.TextPureWhite,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(DudukSpacing.xs))
                            Text(
                                text = kalem.baslik,
                                style = DudukHltvType.BodyMediumBold13.copy(fontSize = 14.sp),
                                color = DudukHltvColors.TextPureWhite,
                            )
                            Spacer(Modifier.height(DudukSpacing.xxs))
                            Text(
                                text = kalem.aciklama,
                                style = DudukHltvType.Overline11.copy(
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    lineHeight = 15.sp,
                                ),
                                color = DudukHltvColors.TextSecondary,
                            )
                        }

                        Spacer(Modifier.width(DudukSpacing.md))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = DudukShape.Chip,
                                color = if (kalem.tanimsiz) {
                                    DudukHltvColors.LossBarRed.copy(alpha = 0.35f)
                                } else {
                                    DudukHltvColors.AccentBlue.copy(alpha = 0.35f)
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (kalem.tanimsiz) DudukHltvColors.AlertCoral else DudukHltvColors.BrandBlue,
                                ),
                            ) {
                                Text(
                                    text = if (kalem.tanimsiz) "Ücret tanımsız" else "${BenOzetleri.tlBicimle(kalem.tutarTl ?: 0)} TL",
                                    style = DudukHltvType.Numeric13.copy(fontSize = 12.sp),
                                    color = if (kalem.tanimsiz) DudukHltvColors.AlertCoral else DudukHltvColors.TextPureWhite,
                                    modifier = Modifier.padding(horizontal = DudukSpacing.base, vertical = DudukSpacing.sm),
                                )
                            }
                            IconButton(
                                onClick = {
                                    duzenlenenKalem = kalem
                                    girilenMetin = kalem.tutarTl?.toString().orEmpty()
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Düzenle",
                                    tint = DudukHltvColors.LinkCyan,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 4) Görevli Olunan Maçların Kazanç Dökümü Tablosu
            if (rapor != null && rapor.macKayitlari.isNotEmpty()) {
                item(key = "kazanc_mac_dokumu") {
                    Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
                        HltvStatBolumBasligi("MAÇ BAZLI GÖREV & ÜCRET DÖKÜMÜ (${rapor.macKayitlari.size})")
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = DudukShape.Small,
                            color = DudukHltvColors.SurfaceLevel1,
                            border = BorderStroke(1.dp, DudukHltvColors.BorderLevel1),
                        ) {
                            Column {
                                rapor.macKayitlari.take(25).forEachIndexed { idx, kayit ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (idx % 2 == 0) DudukHltvColors.RowEven else DudukHltvColors.RowOdd)
                                            .padding(horizontal = DudukSpacing.lg, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${kayit.mac.teamA} - ${kayit.mac.teamB}",
                                                style = DudukHltvType.BodyMediumBold13.copy(fontSize = 12.sp),
                                                color = DudukHltvColors.TextPureWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${kayit.mac.date} · ${kayit.mac.league.ifBlank { kayit.mac.matchType }} · ${kayit.rol.name}",
                                                style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                                                color = DudukHltvColors.TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(Modifier.width(DudukSpacing.md))
                                        Text(
                                            text = kayit.tutarTl?.let { "${BenOzetleri.tlBicimle(it)} TL" } ?: "Ücret tanımsız",
                                            style = DudukHltvType.Numeric13.copy(fontSize = 12.sp),
                                            color = if (kayit.ucretTanimsiz) DudukHltvColors.AlertCoral else DudukHltvColors.StarGold,
                                        )
                                    }
                                    HorizontalDivider(thickness = DudukDimens.dividerThickness, color = DudukHltvColors.BorderLevel1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

}

@Composable
private fun HltvMiniSayacKutu(
    modifier: Modifier,
    etiket: String,
    deger: String,
    degerRengi: Color,
) {
    Surface(
        modifier = modifier,
        shape = DudukShape.Chip,
        color = DudukHltvColors.SurfaceLevel2,
        border = BorderStroke(1.dp, DudukHltvColors.BorderLevel2),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = deger,
                style = DudukHltvType.Numeric16,
                color = degerRengi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = etiket,
                style = DudukHltvType.Caption10.copy(lineHeight = 14.sp),
                color = DudukHltvColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

}

@Composable
private fun HltvStatBolumBasligi(baslik: String) {
    Text(
        text = baslik,
        style = DudukHltvType.Overline11.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.0.sp,
        ),
        color = DudukHltvColors.TextSecondary,
        modifier = Modifier.padding(horizontal = DudukSpacing.xxs),
    )
}

@Preview(showBackground = true)
@Composable
private fun BenIstatistikScreenPreview() {
    DudukTheme {
        BenIstatistikScreen(
            istatistik = KisiselIstatistik(
                hakemAdi = "AHMET GÖKALP GÖKSU",
                toplamHakemMaci = 12,
                toplamMasaMaci = 3,
                birinciHakemMaci = 5,
                ikinciHakemMaci = 5,
                ucuncuHakemMaci = 2,
                ligDagilimi = mapOf("U 14 ERKEK B" to 6, "U 18 ERKEK A" to 4, "BÜYÜK ERKEK" to 2),
                ayDagilimi = mapOf("2026-09" to 2, "2026-10" to 5, "2026-11" to 5),
                salonDagilimi = mapOf("ANKARA ARENA" to 7, "MİLLİ PİYANGO" to 5),
                enSikPartnerler = listOf(PartnerSayisi("ÖRNEK HAKEM BİR", 4), PartnerSayisi("ÖRNEK HAKEM İKİ", 3)),
                takimSonuclari = listOf(TakimSonucOzeti("TED ANKARA KOLEJLİLER", 3, 2, 1, 210, 198)),
            ),
            kazancRaporu = null,
            kazancEkraninaGit = {},
            ayarlarEkraninaGit = {},
            hedefAylikMac = 8,
            hedefAylikKazancTl = 12000,
            suAnkiAy = "2026-11",
        )
    }
}
