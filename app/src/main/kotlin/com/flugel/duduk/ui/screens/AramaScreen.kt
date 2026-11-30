package com.flugel.duduk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.flugel.duduk.domain.AramaMotoru
import com.flugel.duduk.domain.AramaSekmesi
import com.flugel.duduk.domain.AramaSonucu
import com.flugel.duduk.domain.AramaSonucTuru
import com.flugel.duduk.ui.components.DudukAyirici
import com.flugel.duduk.ui.components.DudukBolumBasligi
import com.flugel.duduk.ui.components.DudukBosDurum
import com.flugel.duduk.ui.components.DudukCamYuzey
import com.flugel.duduk.ui.components.DudukKaydirmaIzleyici
import com.flugel.duduk.ui.components.DudukRozet
import com.flugel.duduk.ui.components.DudukRozetTuru
import com.flugel.duduk.ui.components.DudukSekmeSeridi
import com.flugel.duduk.ui.components.ListeGirisHafizasiSaglayici
import com.flugel.duduk.ui.components.basmaOlcegi
import com.flugel.duduk.ui.components.dudukTiklanabilir
import com.flugel.duduk.ui.components.ilkGirisAnimasyonu
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import com.flugel.duduk.ui.theme.DudukTheme

/**
 * HLTV `Search` ekranının Düdük karşılığı (Talimat 0712 madde 3, `arama-ayarlar.md` §2.1):
 * - Üstte cam arama çubuğu (otomatik odak, geri düğmesi, temizle düğmesi)
 * - Alt çizgili kayan göstergeli tür sekmeleri (`Tümü · Takım · Hakem · Salon · Lig · Maç`)
 * - Sorgu boşken son aramalar çipleri (silinebilir)
 * - Sorgu doluyken gruplu sonuç listesi (eşleşen kısımlar kalın vurgulu) veya `"Sonuç yok"` boş durumu.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AramaScreen(
    sorgu: String,
    onSorguDegisti: (String) -> Unit,
    sonuclar: List<AramaSonucu>,
    sonAramalar: List<String>,
    onSonucSec: (AramaSonucu) -> Unit,
    onSonAramaSil: (String) -> Unit,
    onGeri: () -> Unit,
    modifier: Modifier = Modifier,
    onSonAramaSec: (String) -> Unit = onSorguDegisti,
    onSonAramalariTemizle: (() -> Unit)? = null,
    seciliSekme: AramaSekmesi? = null,
    onSekmeDegisti: ((AramaSekmesi) -> Unit)? = null,
    otomatikOdak: Boolean = true,
    icerikDolgusu: PaddingValues = PaddingValues(0.dp),
) {
    var icSekme by rememberSaveable { mutableStateOf(AramaSekmesi.TUMU) }
    val etkinSekme = seciliSekme ?: icSekme
    val sekmeDegistir: (AramaSekmesi) -> Unit = { yeni ->
        if (onSekmeDegisti != null) onSekmeDegisti(yeni) else icSekme = yeni
    }

    val suzulmusSonuclar = remember(sonuclar, etkinSekme) {
        val hedefTur = etkinSekme.tur
        if (hedefTur == null) sonuclar else sonuclar.filter { it.tur == hedefTur }
    }
    val grupluSonuclar = remember(suzulmusSonuclar, etkinSekme) {
        val turler = etkinSekme.tur?.let { listOf(it) } ?: AramaSonucTuru.entries
        turler.mapNotNull { tur ->
            val liste = suzulmusSonuclar.filter { it.tur == tur }
            if (liste.isEmpty()) null else tur to liste
        }
    }

    val odakIsteyici = remember { FocusRequester() }
    val klavye = LocalSoftwareKeyboardController.current
    var odakta by remember { mutableStateOf(false) }

    LaunchedEffect(otomatikOdak) {
        if (otomatikOdak) {
            runCatching { odakIsteyici.requestFocus() }
        }
    }

    val listeDurumu = rememberLazyListState()
    DudukKaydirmaIzleyici(listeDurumu)

    val ustPadding = icerikDolgusu.calculateTopPadding()
    val altPadding = icerikDolgusu.calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary)
            .then(if (ustPadding == 0.dp) Modifier.statusBarsPadding() else Modifier.padding(top = ustPadding)),
    ) {
        // 1. Cam arama üst çubuğu (geri düğmesi + otomatik odaklı cam alan + temizle düğmesi)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DudukSpacing.md, vertical = DudukSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    klavye?.hide()
                    onGeri()
                },
                modifier = Modifier
                    .size(DudukDimens.topBarTouchTarget)
                    .basmaOlcegi(),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Geri",
                    tint = DudukHltvColors.TextPrimary,
                    modifier = Modifier.size(DudukDimens.topBarBackIcon),
                )
            }

            DudukCamYuzey(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = DudukDimens.topBarHeight),
                sekil = DudukShape.Medium,
                secili = odakta || sorgu.isNotEmpty(),
                bulanikYaricap = DudukDimens.glassTopBarBlurRadius,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = DudukDimens.topBarHeight)
                        .padding(horizontal = DudukSpacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = if (odakta) DudukHltvColors.LinkCyan else DudukHltvColors.TextSecondary,
                        modifier = Modifier.size(DudukDimens.navIconSize),
                    )
                    Spacer(Modifier.width(DudukSpacing.md))

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (sorgu.isEmpty()) {
                            Text(
                                text = "Takım, hakem, salon, lig veya maç ara…",
                                style = DudukHltvType.BodyMedium13,
                                color = DudukHltvColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = sorgu,
                            onValueChange = onSorguDegisti,
                            singleLine = true,
                            textStyle = DudukHltvType.BodyMedium13.copy(color = DudukHltvColors.TextPureWhite),
                            cursorBrush = SolidColor(DudukHltvColors.LinkCyan),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    klavye?.hide()
                                    val ilk = suzulmusSonuclar.firstOrNull()
                                    if (ilk != null) onSonucSec(ilk)
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(odakIsteyici)
                                .onFocusChanged { odakta = it.isFocused },
                        )
                    }

                    if (sorgu.isNotEmpty()) {
                        Spacer(Modifier.width(DudukSpacing.xs))
                        IconButton(
                            onClick = { onSorguDegisti("") },
                            modifier = Modifier
                                .size(DudukDimens.chipHeight)
                                .basmaOlcegi(),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = "Aramayı temizle",
                                tint = DudukHltvColors.TextSecondary,
                                modifier = Modifier.size(DudukDimens.rowIcon),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(DudukSpacing.sm))
        }

        // 2. Alt çizgili tür sekmeleri (Tümü · Takım · Hakem · Salon · Lig · Maç)
        DudukSekmeSeridi(
            sekmeler = AramaSekmesi.entries.map { it.etiket },
            seciliIndeks = AramaSekmesi.entries.indexOf(etkinSekme),
            sekmeSecildi = { indeks ->
                AramaSekmesi.entries.getOrNull(indeks)?.let(sekmeDegistir)
            },
        )

        // 3. İçerik: Boş sorguda son aramalar çipleri; sorgu varken gruplu sonuçlar ya da "Sonuç yok"
        ListeGirisHafizasiSaglayici(anahtar = etkinSekme) {
            LazyColumn(
                state = listeDurumu,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = DudukSpacing.xl,
                    end = DudukSpacing.xl,
                    top = DudukSpacing.lg,
                    bottom = if (altPadding > 0.dp) altPadding else DudukSpacing.xxxl,
                ),
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
            ) {
                if (sorgu.isBlank()) {
                    if (sonAramalar.isNotEmpty()) {
                        item(key = "son_aramalar_karti") {
                            DudukCamYuzey(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .ilkGirisAnimasyonu(anahtar = "son_aramalar_karti", indeks = 0),
                                sekil = DudukShape.Small,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = DudukSpacing.lg),
                                ) {
                                    DudukBolumBasligi(
                                        baslik = "Son Aramalar",
                                        sagMetin = if (onSonAramalariTemizle != null) "Temizle" else null,
                                        sagTiklandi = onSonAramalariTemizle,
                                    )
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = DudukSpacing.xl),
                                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                                        verticalArrangement = Arrangement.spacedBy(DudukSpacing.md),
                                    ) {
                                        sonAramalar.forEach { terim ->
                                            SonAramaCipi(
                                                metin = terim,
                                                secildi = { onSonAramaSec(terim) },
                                                silindi = { onSonAramaSil(terim) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "arama_baslangic_bos") {
                            DudukCamYuzey(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .ilkGirisAnimasyonu(anahtar = "arama_baslangic_bos", indeks = 0),
                                sekil = DudukShape.Small,
                            ) {
                                DudukBosDurum(
                                    baslik = "Aramak için yazın",
                                    aciklama = "Takım, hakem, salon, lig veya maç koduyla hızlıca arama yapabilirsiniz.",
                                    ikon = Icons.Outlined.Search,
                                )
                            }
                        }
                    }
                } else if (grupluSonuclar.isEmpty()) {
                    item(key = "arama_sonuc_yok") {
                        DudukCamYuzey(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .ilkGirisAnimasyonu(anahtar = "arama_sonuc_yok", indeks = 0),
                            sekil = DudukShape.Small,
                        ) {
                            DudukBosDurum(
                                baslik = "Sonuç yok",
                                aciklama = "\"$sorgu\" için ${etkinSekme.etiket.lowercase()} kategorisinde eşleşen kayıt bulunamadı.",
                                ikon = Icons.Outlined.SearchOff,
                                eylemEtiketi = if (etkinSekme != AramaSekmesi.TUMU) "Tüm kategorilerde ara" else "Aramayı temizle",
                                eylem = {
                                    if (etkinSekme != AramaSekmesi.TUMU) {
                                        sekmeDegistir(AramaSekmesi.TUMU)
                                    } else {
                                        onSorguDegisti("")
                                    }
                                },
                            )
                        }
                    }
                } else {
                    grupluSonuclar.forEachIndexed { grupIndeksi, (tur, liste) ->
                        item(key = "baslik_${tur.name}") {
                            DudukBolumBasligi(
                                baslik = "${tur.cogulEtiket} (${liste.size})",
                                sagMetin = if (etkinSekme == AramaSekmesi.TUMU) "Tümü" else null,
                                sagTiklandi = if (etkinSekme == AramaSekmesi.TUMU) {
                                    {
                                        AramaSekmesi.entries.firstOrNull { it.tur == tur }?.let(sekmeDegistir)
                                    }
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .animateItem()
                                    .padding(horizontal = 0.dp),
                            )
                        }

                        item(key = "grup_${tur.name}") {
                            DudukCamYuzey(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .ilkGirisAnimasyonu(anahtar = "grup_${tur.name}", indeks = grupIndeksi),
                                sekil = DudukShape.Small,
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    liste.forEachIndexed { indeks, sonuc ->
                                        AramaSonucSatiri(
                                            sonuc = sonuc,
                                            sorgu = sorgu,
                                            tiklandi = {
                                                klavye?.hide()
                                                onSonucSec(sonuc)
                                            },
                                        )
                                        if (indeks < liste.lastIndex) {
                                            DudukAyirici()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (altPadding == 0.dp) {
                    item(key = "alt_bosluk") {
                        Spacer(Modifier.navigationBarsPadding())
                    }
                }
            }
        }
    }
}

@Composable
private fun SonAramaCipi(
    metin: String,
    secildi: () -> Unit,
    silindi: () -> Unit,
) {
    Row(
        modifier = Modifier
            .heightIn(min = DudukDimens.chipHeight)
            .clip(DudukShape.Chip)
            .background(DudukHltvColors.SurfaceLevel2)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Chip)
            .dudukTiklanabilir(tiklandi = secildi)
            .padding(start = DudukSpacing.base, end = DudukSpacing.xs, top = DudukSpacing.xs, bottom = DudukSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = null,
            tint = DudukHltvColors.TextSecondary,
            modifier = Modifier.size(DudukDimens.rowIcon),
        )
        Spacer(Modifier.width(DudukSpacing.sm))
        Text(
            text = metin,
            style = DudukHltvType.BodyMedium13,
            color = DudukHltvColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(DudukSpacing.xs))
        IconButton(
            onClick = silindi,
            modifier = Modifier
                .size(28.dp)
                .basmaOlcegi(),
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "$metin aramasını sil",
                tint = DudukHltvColors.TextSecondary,
                modifier = Modifier.size(DudukDimens.rowIcon),
            )
        }
    }
}

@Composable
private fun AramaSonucSatiri(
    sonuc: AramaSonucu,
    sorgu: String,
    tiklandi: () -> Unit,
) {
    val baslikVurgulu = remember(sonuc.baslik, sorgu) {
        vurguluMetin(sonuc.baslik, sorgu, vurgusuzRenk = DudukHltvColors.TextPrimary)
    }
    val altBaslikVurgulu = remember(sonuc.altBaslik, sorgu) {
        vurguluMetin(sonuc.altBaslik, sorgu, vurgusuzRenk = DudukHltvColors.TextSecondary)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = DudukDimens.listRowMatchHeight)
            .dudukTiklanabilir(tiklandi = tiklandi)
            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(DudukDimens.teamLogoRanking)
                .clip(CircleShape)
                .background(DudukHltvColors.SurfaceLevel2)
                .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = turIkonu(sonuc.tur),
                contentDescription = null,
                tint = DudukHltvColors.LinkCyan,
                modifier = Modifier.size(DudukDimens.topBarBackIcon),
            )
        }

        Spacer(Modifier.width(DudukSpacing.lg))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(DudukSpacing.xxs),
        ) {
            Text(
                text = baslikVurgulu,
                style = DudukHltvType.BodyMedium13,
                color = DudukHltvColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = altBaslikVurgulu,
                style = DudukHltvType.Caption10.copy(lineHeight = DudukHltvType.Caption10.fontSize * 1.4f),
                color = DudukHltvColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(DudukSpacing.md))

        DudukRozet(
            metin = sonuc.tur.etiket,
            tur = turRozeti(sonuc.tur),
        )
        Spacer(Modifier.width(DudukSpacing.xs))
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = DudukHltvColors.TextSecondary,
            modifier = Modifier.size(DudukDimens.rowIcon),
        )
    }
}

private fun vurguluMetin(
    metin: String,
    sorgu: String,
    vurgusuzRenk: androidx.compose.ui.graphics.Color,
): AnnotatedString {
    val araliklar = AramaMotoru.eslesenAraliklar(metin, sorgu)
    if (araliklar.isEmpty()) return AnnotatedString(metin)
    return buildAnnotatedString {
        append(metin)
        addStyle(
            style = SpanStyle(color = vurgusuzRenk),
            start = 0,
            end = metin.length,
        )
        for (aralik in araliklar) {
            val bas = aralik.first.coerceIn(0, metin.length)
            val bit = (aralik.last + 1).coerceIn(bas, metin.length)
            if (bit > bas) {
                addStyle(
                    style = SpanStyle(
                        fontWeight = FontWeight.Bold,
                        color = DudukHltvColors.TextPureWhite,
                    ),
                    start = bas,
                    end = bit,
                )
            }
        }
    }
}

private fun turIkonu(tur: AramaSonucTuru): ImageVector = when (tur) {
    AramaSonucTuru.TAKIM -> Icons.Outlined.Groups
    AramaSonucTuru.HAKEM -> Icons.Outlined.Sports
    AramaSonucTuru.SALON -> Icons.Outlined.LocationOn
    AramaSonucTuru.LIG -> Icons.Outlined.EmojiEvents
    AramaSonucTuru.MAC -> Icons.Outlined.SportsBasketball
}

private fun turRozeti(tur: AramaSonucTuru): DudukRozetTuru = when (tur) {
    AramaSonucTuru.TAKIM -> DudukRozetTuru.VURGU
    AramaSonucTuru.HAKEM -> DudukRozetTuru.BASARI
    AramaSonucTuru.SALON -> DudukRozetTuru.OZEL
    AramaSonucTuru.LIG -> DudukRozetTuru.NOTR
    AramaSonucTuru.MAC -> DudukRozetTuru.NOTR
}

@Preview(showBackground = true)
@Composable
private fun AramaScreenSonuclarPreview() {
    DudukTheme {
        AramaScreen(
            sorgu = "cankaya",
            onSorguDegisti = {},
            sonuclar = listOf(
                AramaSonucu(
                    tur = AramaSonucTuru.TAKIM,
                    baslik = "ÇANKAYA ÜNİVERSİTESİ",
                    altBaslik = "#2 · 7G/1M · Av +64 · U 14 ERKEK B",
                    anahtar = "ÇANKAYA ÜNİVERSİTESİ",
                ),
                AramaSonucu(
                    tur = AramaSonucTuru.SALON,
                    baslik = "ÇANKAYA SPOR SALONU",
                    altBaslik = "4 maç · Konum kayıtlı",
                    anahtar = "ÇANKAYA SPOR SALONU",
                ),
                AramaSonucu(
                    tur = AramaSonucTuru.MAC,
                    baslik = "ÇANKAYA ÜNİVERSİTESİ - TED ANKARA",
                    altBaslik = "2026-11-15 18:30 · U 14 ERKEK B · TAHA AKGÜL SPOR SALONU",
                    anahtar = "ANK-1|2026-11-15|18:30",
                ),
            ),
            sonAramalar = listOf("TED Ankara", "Örnek Hakem", "U14"),
            onSonucSec = {},
            onSonAramaSil = {},
            onGeri = {},
            otomatikOdak = false,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AramaScreenSonAramalarPreview() {
    DudukTheme {
        AramaScreen(
            sorgu = "",
            onSorguDegisti = {},
            sonuclar = emptyList(),
            sonAramalar = listOf("Çankaya", "Örnek Hakem", "Ahmet Gökalp", "U 14 Erkek"),
            onSonucSec = {},
            onSonAramaSil = {},
            onGeri = {},
            onSonAramalariTemizle = {},
            otomatikOdak = false,
        )
    }
}
