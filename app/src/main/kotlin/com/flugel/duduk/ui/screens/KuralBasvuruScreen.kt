package com.flugel.duduk.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.flugel.duduk.domain.KuralAramaSonucu
import com.flugel.duduk.domain.KuralBasvuru
import com.flugel.duduk.domain.KuralKategorisi
import com.flugel.duduk.domain.KuralKonusu
import com.flugel.duduk.ui.components.DudukAyirici
import com.flugel.duduk.ui.components.DudukBosDurum
import com.flugel.duduk.ui.components.DudukCip
import com.flugel.duduk.ui.components.DudukKart
import com.flugel.duduk.ui.components.DudukKaydirmaIzleyici
import com.flugel.duduk.ui.components.DudukRozet
import com.flugel.duduk.ui.components.DudukRozetTuru
import com.flugel.duduk.ui.components.IskeletGorunumu
import com.flugel.duduk.ui.components.ListeGirisHafizasiSaglayici
import com.flugel.duduk.ui.components.basmaOlcegi
import com.flugel.duduk.ui.components.dudukListeDolgusu
import com.flugel.duduk.ui.components.dudukTiklanabilir
import com.flugel.duduk.ui.components.ilkGirisAnimasyonu
import com.flugel.duduk.ui.components.rememberAnimasyonlarAcikMi
import com.flugel.duduk.ui.components.yildizFiltreOlcegi
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHareket
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukMotion
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import com.flugel.duduk.ui.theme.DudukTheme

/**
 * [KuralBasvuruScreen] için yerel ekran durumu tutucusu (arama sorgusu, kategori süzgeci,
 * yalnızca favoriler anahtarı ve açık satır kimlikleri).
 */
@Stable
class KuralBasvuruDurumu(
    baslangicSorgu: String = "",
    baslangicKategori: KuralKategorisi? = null,
    baslangicYalnizFavoriler: Boolean = false,
    baslangicAcikIdler: Set<String> = emptySet(),
) {
    var sorgu: String by mutableStateOf(baslangicSorgu)
    var seciliKategori: KuralKategorisi? by mutableStateOf(baslangicKategori)
    var yalnizFavoriler: Boolean by mutableStateOf(baslangicYalnizFavoriler)
    var acikKuralIdleri: Set<String> by mutableStateOf(baslangicAcikIdler)
        private set

    val filtreAktif: Boolean
        get() = sorgu.isNotBlank() || seciliKategori != null || yalnizFavoriler

    fun tumunuSec() {
        seciliKategori = null
        yalnizFavoriler = false
    }

    fun favoriFiltresiniDegistir() {
        yalnizFavoriler = !yalnizFavoriler
        if (yalnizFavoriler && seciliKategori != null) {
            seciliKategori = null
        }
    }

    fun kategoriSec(kategori: KuralKategorisi) {
        seciliKategori = if (seciliKategori == kategori) null else kategori
        if (seciliKategori != null) {
            yalnizFavoriler = false
        }
    }

    fun satirAcKapat(id: String) {
        acikKuralIdleri = if (id in acikKuralIdleri) {
            acikKuralIdleri - id
        } else {
            acikKuralIdleri + id
        }
    }

    fun temizle() {
        sorgu = ""
        seciliKategori = null
        yalnizFavoriler = false
    }

    companion object {
        val Saver: Saver<KuralBasvuruDurumu, Any> = listSaver(
            save = { d ->
                listOf(
                    d.sorgu,
                    d.seciliKategori?.name.orEmpty(),
                    if (d.yalnizFavoriler) "1" else "0",
                    d.acikKuralIdleri.joinToString("\n"),
                )
            },
            restore = { liste ->
                val sorgu = liste.getOrNull(0) as? String ?: ""
                val katAdi = (liste.getOrNull(1) as? String).orEmpty()
                val kategori = KuralKategorisi.entries.firstOrNull { it.name == katAdi }
                val favoriler = (liste.getOrNull(2) as? String) == "1"
                val aciklar = (liste.getOrNull(3) as? String)
                    ?.split('\n')
                    ?.filter { it.isNotBlank() }
                    ?.toSet()
                    ?: emptySet()
                KuralBasvuruDurumu(
                    baslangicSorgu = sorgu,
                    baslangicKategori = kategori,
                    baslangicYalnizFavoriler = favoriler,
                    baslangicAcikIdler = aciklar,
                )
            },
        )
    }
}

@Composable
fun rememberKuralBasvuruDurumu(
    baslangicSorgu: String = "",
    baslangicKategori: KuralKategorisi? = null,
): KuralBasvuruDurumu = rememberSaveable(saver = KuralBasvuruDurumu.Saver) {
    KuralBasvuruDurumu(
        baslangicSorgu = baslangicSorgu,
        baslangicKategori = baslangicKategori,
    )
}

@Immutable
private sealed interface KuralFiltreCipi {
    val anahtar: String
    val etiket: String

    data object Tumu : KuralFiltreCipi {
        override val anahtar: String = "cip_tumu"
        override val etiket: String = "Tümü"
    }

    data class Favoriler(val sayi: Int) : KuralFiltreCipi {
        override val anahtar: String = "cip_favoriler"
        override val etiket: String = if (sayi > 0) "Favoriler ($sayi)" else "Favoriler"
    }

    data class Kategori(val kategori: KuralKategorisi) : KuralFiltreCipi {
        override val anahtar: String = "cip_${kategori.name}"
        override val etiket: String = kategori.etiket
    }
}

/**
 * Hakem kural ve işaret hızlı başvuru ekranı.
 * ViewModel'e bağımlı değildir; kural listesi, favori kimlik kümesi ve durum geri çağrılarıyla çalışır.
 */
@Composable
fun KuralBasvuruScreen(
    favoriIdler: Set<String>,
    onFavoriDegistir: (String) -> Unit,
    modifier: Modifier = Modifier,
    kurallar: List<KuralKonusu> = KuralBasvuru.tumKurallar,
    yukleniyor: Boolean = false,
    icerikDolgusu: PaddingValues = dudukListeDolgusu(ekUst = DudukSpacing.md),
    durum: KuralBasvuruDurumu = rememberKuralBasvuruDurumu(),
) {
    val klavye = LocalSoftwareKeyboardController.current
    val titresim = LocalHapticFeedback.current
    val yon = LocalLayoutDirection.current
    val listeDurumu = rememberLazyListState()
    DudukKaydirmaIzleyici(listeDurumu)

    val ustBosluk = icerikDolgusu.calculateTopPadding()
    val altBosluk = icerikDolgusu.calculateBottomPadding()
    val baslangicBosluk = icerikDolgusu.calculateStartPadding(yon)
    val bitisBosluk = icerikDolgusu.calculateEndPadding(yon)

    val favoriSayisi = remember(kurallar, favoriIdler) {
        if (favoriIdler.isEmpty()) 0 else kurallar.count { it.id in favoriIdler }
    }

    val filtreCipleri = remember(favoriSayisi) {
        buildList {
            add(KuralFiltreCipi.Tumu)
            add(KuralFiltreCipi.Favoriler(favoriSayisi))
            KuralKategorisi.entries.forEach { add(KuralFiltreCipi.Kategori(it)) }
        }
    }

    val sonuclar: List<KuralAramaSonucu> by remember(kurallar, favoriIdler, durum) {
        derivedStateOf {
            KuralBasvuru.ara(
                sorgu = durum.sorgu,
                kategori = durum.seciliKategori,
                favoriIdler = favoriIdler,
                yalnizFavoriler = durum.yalnizFavoriler,
                kaynak = kurallar,
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary)
            .padding(top = ustBosluk),
    ) {
        // 1. Üst arama alanı
        KuralAramaAlani(
            sorgu = durum.sorgu,
            onSorguDegisti = { durum.sorgu = it },
            onAramaOnayla = { klavye?.hide() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = baslangicBosluk, end = bitisBosluk, bottom = DudukSpacing.sm),
        )

        // 2. Kategori ve favori hapları (yatay LazyRow, key + contentType)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = DudukDimens.filterRowHeight),
            contentPadding = PaddingValues(start = baslangicBosluk, end = bitisBosluk),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(
                items = filtreCipleri,
                key = { it.anahtar },
                contentType = { cip ->
                    when (cip) {
                        KuralFiltreCipi.Tumu -> "cip_tumu"
                        is KuralFiltreCipi.Favoriler -> "cip_favoriler"
                        is KuralFiltreCipi.Kategori -> "cip_kategori"
                    }
                },
            ) { cip ->
                val secili = when (cip) {
                    KuralFiltreCipi.Tumu -> durum.seciliKategori == null && !durum.yalnizFavoriler
                    is KuralFiltreCipi.Favoriler -> durum.yalnizFavoriler
                    is KuralFiltreCipi.Kategori -> durum.seciliKategori == cip.kategori
                }
                DudukCip(
                    metin = cip.etiket,
                    secili = secili,
                    tiklandi = {
                        titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        when (cip) {
                            KuralFiltreCipi.Tumu -> durum.tumunuSec()
                            is KuralFiltreCipi.Favoriler -> durum.favoriFiltresiniDegistir()
                            is KuralFiltreCipi.Kategori -> durum.kategoriSec(cip.kategori)
                        }
                    },
                )
            }
        }

        // 3. Sonuç listesi
        val listeAnahtari = remember(durum.seciliKategori, durum.yalnizFavoriler) {
            "${durum.seciliKategori?.name ?: "TUMU"}_${durum.yalnizFavoriler}"
        }
        ListeGirisHafizasiSaglayici(anahtar = listeAnahtari) {
            LazyColumn(
                state = listeDurumu,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = baslangicBosluk,
                    end = bitisBosluk,
                    top = DudukSpacing.sm,
                    bottom = maxOf(altBosluk, DudukSpacing.xxxl),
                ),
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.base),
            ) {
                if (yukleniyor && kurallar.isEmpty()) {
                    item(key = "kural_iskelet", contentType = "iskelet") {
                        IskeletGorunumu(satirSayisi = 6)
                    }
                } else if (sonuclar.isEmpty()) {
                    item(key = "kural_bos", contentType = "bos_durum") {
                        KuralBosDurumu(
                            yalnizFavoriler = durum.yalnizFavoriler,
                            favoriSayisi = favoriSayisi,
                            sorgu = durum.sorgu,
                            seciliKategori = durum.seciliKategori,
                            onFiltreyiTemizle = { durum.temizle() },
                        )
                    }
                } else {
                    item(key = "kural_sayac", contentType = "liste_baslik") {
                        KuralListeBasligi(
                            sonucSayisi = sonuclar.size,
                            filtreAktif = durum.filtreAktif,
                            onSifirla = { durum.temizle() },
                        )
                    }

                    itemsIndexed(
                        items = sonuclar,
                        key = { _, oge -> oge.konu.id },
                        contentType = { _, _ -> "kural_satiri" },
                    ) { indeks, oge ->
                        val konu = oge.konu
                        val acik = konu.id in durum.acikKuralIdleri
                        val favori = konu.id in favoriIdler
                        KuralSatiri(
                            konu = konu,
                            sorgu = durum.sorgu,
                            acik = acik,
                            favori = favori,
                            onSatirTiklandi = {
                                klavye?.hide()
                                durum.satirAcKapat(konu.id)
                            },
                            onFavoriTiklandi = {
                                titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFavoriDegistir(konu.id)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .ilkGirisAnimasyonu(anahtar = konu.id, indeks = indeks),
                        )
                    }
                    item(key = "kural_uyari", contentType = "dipnot") {
                        Text(
                            text = "Kişisel çalışma notlarıdır; resmî FIBA kural kitabı ve yorumları esastır.",
                            style = MaterialTheme.typography.labelSmall,
                            color = DudukHltvColors.TextSecondary,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.lg),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KuralAramaAlani(
    sorgu: String,
    onSorguDegisti: (String) -> Unit,
    onAramaOnayla: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var odakta by remember { mutableStateOf(false) }
    val kenarRengi = if (odakta || sorgu.isNotEmpty()) {
        DudukHltvColors.FocusRing
    } else {
        DudukHltvColors.BorderLevel1
    }

    Row(
        modifier = modifier
            .heightIn(min = DudukDimens.buttonHeight)
            .clip(DudukShape.Medium)
            .background(DudukHltvColors.SurfaceLevel1)
            .border(
                width = DudukDimens.cardBorderWidth,
                color = kenarRengi,
                shape = DudukShape.Medium,
            )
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
                    text = "Kural, süre, faul veya işaret ara…",
                    style = MaterialTheme.typography.bodySmall,
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = sorgu,
                onValueChange = onSorguDegisti,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    color = DudukHltvColors.TextPrimary,
                ),
                cursorBrush = SolidColor(DudukHltvColors.LinkCyan),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onAramaOnayla() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { odakta = it.isFocused },
            )
        }

        if (sorgu.isNotEmpty()) {
            IconButton(
                onClick = { onSorguDegisti("") },
                modifier = Modifier
                    .size(DudukDimens.topBarTouchTarget)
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

@Composable
private fun KuralListeBasligi(
    sonucSayisi: Int,
    filtreAktif: Boolean,
    onSifirla: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DudukSpacing.xs, vertical = DudukSpacing.xxs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$sonucSayisi kural notu",
            style = MaterialTheme.typography.labelMedium,
            color = DudukHltvColors.TextSecondary,
        )
        if (filtreAktif) {
            Text(
                text = "Sıfırla",
                style = DudukHltvType.BodyMediumBold13,
                color = DudukHltvColors.LinkCyan,
                modifier = Modifier
                    .clip(DudukShape.ExtraSmall)
                    .dudukTiklanabilir(tiklandi = onSifirla)
                    .padding(horizontal = DudukSpacing.sm, vertical = DudukSpacing.xs),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KuralSatiri(
    konu: KuralKonusu,
    sorgu: String,
    acik: Boolean,
    favori: Boolean,
    onSatirTiklandi: () -> Unit,
    onFavoriTiklandi: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val okAcisiState = animateFloatAsState(
        targetValue = if (acik) 180f else 0f,
        animationSpec = if (animasyonAcik) {
            spring(
                dampingRatio = DudukMotion.TabDampingRatio,
                stiffness = DudukMotion.TabStiffness,
            )
        } else {
            snap()
        },
        label = "kuralOkAcisi",
    )

    val baslikVurgulu = remember(konu.baslik, sorgu) {
        vurguluMetin(konu.baslik, sorgu, vurgusuzRenk = DudukHltvColors.TextPrimary)
    }
    val ozetVurgulu = remember(konu.ozet, sorgu) {
        vurguluMetin(konu.ozet, sorgu, vurgusuzRenk = DudukHltvColors.TextPrimary)
    }

    DudukKart(
        modifier = modifier
            .semantics {
                stateDescription = if (acik) "Açık" else "Kapalı"
            },
        kademe = 1,
        secili = acik,
        tiklandi = onSatirTiklandi,
        icDolgu = PaddingValues(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
    ) {
        // Sabit minimum yükseklikli üst başlık satırı (zıplama yok)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = DudukDimens.listRowCompactHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DudukRozet(
                        metin = konu.kategori.etiket,
                        tur = kategoriRozetTuru(konu.kategori),
                    )
                    if (!konu.maddeNo.isNullOrBlank()) {
                        Text(
                            text = konu.maddeNo,
                            style = MaterialTheme.typography.labelSmall,
                            color = DudukHltvColors.TextSecondary,
                            maxLines = 1,
                        )
                    }
                }

                Text(
                    text = baslikVurgulu,
                    style = MaterialTheme.typography.titleMedium,
                    color = DudukHltvColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(DudukSpacing.sm))

            IconButton(
                onClick = onFavoriTiklandi,
                modifier = Modifier
                    .size(DudukDimens.topBarTouchTarget)
                    .yildizFiltreOlcegi(favori)
                    .basmaOlcegi(),
            ) {
                Icon(
                    imageVector = if (favori) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = if (favori) "Favorilerden çıkar" else "Favorilere ekle",
                    tint = if (favori) DudukHltvColors.StarGold else DudukHltvColors.TextSecondary,
                    modifier = Modifier.size(DudukDimens.navIconSize),
                )
            }

            Icon(
                imageVector = Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = if (acik) DudukHltvColors.LinkCyan else DudukHltvColors.TextSecondary,
                modifier = Modifier
                    .size(DudukDimens.navIconSize)
                    .graphicsLayer { rotationZ = okAcisiState.value },
            )
        }

        // Sabit maliyetli AnimatedVisibility ile spring genişleyen özet
        AnimatedVisibility(
            visible = acik,
            enter = if (animasyonAcik) {
                expandVertically(
                    animationSpec = spring(
                        dampingRatio = DudukMotion.SheetDampingRatio,
                        stiffness = DudukMotion.SheetStiffness,
                    ),
                    expandFrom = Alignment.Top,
                ) + fadeIn(
                    animationSpec = tween(durationMillis = DudukHareket.SURE_HIZLI_MS),
                )
            } else {
                EnterTransition.None
            },
            exit = if (animasyonAcik) {
                shrinkVertically(
                    animationSpec = spring(
                        dampingRatio = DudukMotion.SheetDampingRatio,
                        stiffness = DudukMotion.SheetStiffness,
                    ),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(
                    animationSpec = tween(durationMillis = DudukHareket.SURE_HIZLI_MS),
                )
            } else {
                ExitTransition.None
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = DudukSpacing.base),
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
            ) {
                DudukAyirici()
                Text(
                    text = ozetVurgulu,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DudukHltvColors.TextPrimary,
                )
                if (konu.anahtarKelimeler.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                    ) {
                        konu.anahtarKelimeler.forEach { etiket ->
                            Box(
                                modifier = Modifier
                                    .clip(DudukShape.Chip)
                                    .background(DudukHltvColors.SurfaceLevel2)
                                    .padding(horizontal = DudukSpacing.sm, vertical = DudukSpacing.xxs),
                            ) {
                                Text(
                                    text = etiket,
                                    style = MaterialTheme.typography.labelSmall,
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
}

@Composable
private fun KuralBosDurumu(
    yalnizFavoriler: Boolean,
    favoriSayisi: Int,
    sorgu: String,
    seciliKategori: KuralKategorisi?,
    onFiltreyiTemizle: () -> Unit,
) {
    DudukKart(
        modifier = Modifier.fillMaxWidth(),
        kademe = 1,
    ) {
        if (yalnizFavoriler && favoriSayisi == 0 && sorgu.isBlank()) {
            DudukBosDurum(
                baslik = "Henüz favori kural yok",
                aciklama = "Sık başvurduğunuz kural ve işaretlerin yanındaki yıldıza dokunarak burada toplayabilirsiniz.",
                ikon = Icons.Outlined.StarOutline,
                eylemEtiketi = "Tüm kuralları göster",
                eylem = onFiltreyiTemizle,
            )
        } else {
            val detay = when {
                sorgu.isNotBlank() && seciliKategori != null ->
                    "\"$sorgu\" için ${seciliKategori.etiket.lowercase()} kategorisinde eşleşen not bulunamadı."
                sorgu.isNotBlank() ->
                    "\"$sorgu\" ile eşleşen kural veya işaret notu bulunamadı."
                else ->
                    "Seçili süzgeçte gösterilecek kural notu bulunamadı."
            }
            DudukBosDurum(
                baslik = "Eşleşen kural yok",
                aciklama = detay,
                ikon = Icons.Outlined.SearchOff,
                eylemEtiketi = "Filtreleri temizle",
                eylem = onFiltreyiTemizle,
            )
        }
    }
}

private fun kategoriRozetTuru(kategori: KuralKategorisi): DudukRozetTuru = when (kategori) {
    KuralKategorisi.ZAMAN_KURALLARI -> DudukRozetTuru.VURGU
    KuralKategorisi.FAULLER -> DudukRozetTuru.HATA
    KuralKategorisi.IHLALLER -> DudukRozetTuru.OZEL
    KuralKategorisi.HAKEM_ISARETLERI -> DudukRozetTuru.BASARI
    KuralKategorisi.MEKANIK_POZISYON -> DudukRozetTuru.NOTR
    KuralKategorisi.MASA_GOREVLILERI -> DudukRozetTuru.NOTR
}

private fun vurguluMetin(
    metin: String,
    sorgu: String,
    vurgusuzRenk: androidx.compose.ui.graphics.Color,
): AnnotatedString {
    if (sorgu.isBlank()) return AnnotatedString(metin)
    val araliklar = KuralBasvuru.eslesenAraliklar(metin, sorgu)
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
                        color = DudukHltvColors.LinkCyan,
                    ),
                    start = bas,
                    end = bit,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun KuralBasvuruScreenOnizleme() {
    DudukTheme {
        KuralBasvuruScreen(
            favoriIdler = setOf("zaman-sut-saati-24", "faul-sportmenlik-disi"),
            onFavoriDegistir = {},
            icerikDolgusu = PaddingValues(
                start = DudukSpacing.xl,
                end = DudukSpacing.xl,
                top = DudukSpacing.xl,
                bottom = DudukSpacing.xl,
            ),
            durum = KuralBasvuruDurumu(
                baslangicAcikIdler = setOf("zaman-sut-saati-24"),
            ),
        )
    }
}
