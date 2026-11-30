package com.flugel.duduk.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import com.flugel.duduk.data.model.TbfFaaliyet
import com.flugel.duduk.data.model.TbfMac
import com.flugel.duduk.domain.LigFiksturHaftasi
import com.flugel.duduk.domain.LigFiksturuHesaplayici
import com.flugel.duduk.domain.TakvimHesaplayici
import com.flugel.duduk.ui.components.DudukBosDurum
import com.flugel.duduk.ui.components.DudukCip
import com.flugel.duduk.ui.components.IskeletGorunumu
import com.flugel.duduk.ui.components.TakimLogosu
import com.flugel.duduk.ui.components.dudukTiklanabilir
import com.flugel.duduk.ui.components.ilkGirisAnimasyonu
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import java.time.LocalDate

/** Fikstür yükleme durumu (ekran içi). */
private sealed interface FiksturDurumu {
    data object Yukleniyor : FiksturDurumu
    data class Hazir(val haftalar: List<LigFiksturHaftasi>) : FiksturDurumu
    data class Hata(val mesaj: String) : FiksturDurumu
}

/**
 * v0.4.0 — Diğer lig fikstürleri: TBF kataloğundaki her lig için hafta hafta fikstür ve skorlar.
 * Ankara fikstürü (Fikstür sekmesi) dışındaki tüm TBF ligleri; veri `fiksturGetir` ile IO'da gelir.
 */
@Composable
fun LigFiksturleriScreen(
    faaliyetler: List<TbfFaaliyet>,
    favoriIdler: Set<Long>,
    onFavoriDegistir: (Long) -> Unit,
    fiksturGetir: suspend (faaliyetId: Long, zorla: Boolean) -> Result<List<TbfMac>>,
    icerikDolgusu: PaddingValues,
    bugun: LocalDate,
    modifier: Modifier = Modifier,
    takimSecildiginde: ((String) -> Unit)? = null,
) {
    var seciliLigId by rememberSaveable { mutableStateOf<Long?>(null) }
    var sorgu by rememberSaveable { mutableStateOf("") }
    BackHandler(enabled = seciliLigId != null) { seciliLigId = null }

    AnimatedContent(
        targetState = seciliLigId,
        transitionSpec = {
            val ileri = targetState != null
            val yay = spring<IntOffset>(dampingRatio = 0.86f, stiffness = 420f)
            (slideInHorizontally(yay) { if (ileri) it / 3 else -it / 3 } + fadeIn()) togetherWith
                (slideOutHorizontally(yay) { if (ileri) -it / 4 else it / 4 } + fadeOut())
        },
        label = "ligFikstur",
        modifier = modifier.fillMaxSize().background(DudukHltvColors.BgPrimary),
    ) { id ->
        if (id == null) {
            LigListesi(
                faaliyetler = faaliyetler,
                favoriIdler = favoriIdler,
                sorgu = sorgu,
                sorguDegisti = { sorgu = it },
                ligSecildi = { seciliLigId = it },
                onFavoriDegistir = onFavoriDegistir,
                icerikDolgusu = icerikDolgusu,
            )
        } else {
            val lig = remember(id, faaliyetler) { faaliyetler.firstOrNull { it.kimlik == id } }
            LigFiksturu(
                faaliyetId = id,
                lig = lig,
                favori = id in favoriIdler,
                onFavoriDegistir = { onFavoriDegistir(id) },
                fiksturGetir = fiksturGetir,
                icerikDolgusu = icerikDolgusu,
                bugun = bugun,
                takimSecildiginde = takimSecildiginde,
            )
        }
    }
}

@Composable
private fun LigListesi(
    faaliyetler: List<TbfFaaliyet>,
    favoriIdler: Set<Long>,
    sorgu: String,
    sorguDegisti: (String) -> Unit,
    ligSecildi: (Long) -> Unit,
    onFavoriDegistir: (Long) -> Unit,
    icerikDolgusu: PaddingValues,
) {
    val liste = remember(faaliyetler, favoriIdler, sorgu) { LigFiksturuHesaplayici.ligleriSuz(faaliyetler, sorgu, favoriIdler) }
    val titresim = LocalHapticFeedback.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = icerikDolgusu,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
    ) {
        item(key = "lig_arama", contentType = "arama") {
            AramaAlani(sorgu = sorgu, degisti = sorguDegisti)
        }
        item(key = "lig_aciklama", contentType = "ustyazi") {
            Text(
                text = "TBF'deki tüm ligler: haftalık fikstür ve skorlar. Yıldızladığın ligler en üstte durur.",
                style = DudukHltvType.BodyMedium13,
                color = DudukHltvColors.TextSecondary,
                modifier = Modifier.padding(vertical = DudukSpacing.xs),
            )
        }
        if (faaliyetler.isEmpty()) {
            item(key = "lig_yok", contentType = "bos") {
                DudukBosDurum(
                    baslik = "Lig kataloğu henüz yüklenmedi",
                    aciklama = "İlk senkron tamamlanınca TBF ligleri burada listelenir.",
                    ikon = Icons.Outlined.EmojiEvents,
                )
            }
        } else if (liste.isEmpty()) {
            item(key = "lig_sonuc_yok", contentType = "bos") {
                DudukBosDurum(baslik = "Eşleşen lig yok", aciklama = "Farklı bir ad, yaş grubu ya da il dene.", ikon = Icons.Outlined.Search)
            }
        } else {
            itemsIndexed(liste, key = { _, f -> "lig_${f.kimlik}" }, contentType = { _, _ -> "lig_satiri" }) { i, f ->
                LigSatiri(
                    lig = f,
                    favori = f.kimlik in favoriIdler,
                    tiklandi = { ligSecildi(f.kimlik) },
                    favoriTiklandi = {
                        titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFavoriDegistir(f.kimlik)
                    },
                    modifier = Modifier.animateItem().ilkGirisAnimasyonu(anahtar = "lig_${f.kimlik}", indeks = i),
                )
            }
        }
    }
}

@Composable
private fun AramaAlani(sorgu: String, degisti: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(DudukDimens.buttonHeight)
            .background(DudukHltvColors.SurfaceLevel1, DudukShape.Medium)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Medium)
            .padding(horizontal = DudukSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = DudukHltvColors.TextSecondary)
        Spacer(Modifier.width(DudukSpacing.md))
        Box(Modifier.weight(1f)) {
            if (sorgu.isEmpty()) {
                Text("Lig, yaş grubu ya da il ara", style = DudukHltvType.BodyLarge16, color = DudukHltvColors.TextSecondary)
            }
            BasicTextField(
                value = sorgu,
                onValueChange = degisti,
                singleLine = true,
                textStyle = DudukHltvType.BodyLarge16.copy(color = DudukHltvColors.TextPrimary),
                cursorBrush = SolidColor(DudukHltvColors.LinkCyan),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (sorgu.isNotEmpty()) {
            IconButton(onClick = { degisti("") }) {
                Icon(Icons.Outlined.Clear, contentDescription = "Aramayı temizle", tint = DudukHltvColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun LigSatiri(
    lig: TbfFaaliyet,
    favori: Boolean,
    tiklandi: () -> Unit,
    favoriTiklandi: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val altBaslik = remember(lig) { LigFiksturuHesaplayici.ligAltBasligi(lig) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = DudukDimens.listRowMatchHeight)
            .background(DudukHltvColors.SurfaceLevel1, DudukShape.Small)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small)
            .dudukTiklanabilir(tiklandi = tiklandi)
            .padding(start = DudukSpacing.lg, end = DudukSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = DudukSpacing.md)) {
            Text(
                text = lig.faaliyetAdi,
                style = DudukHltvType.BodyMediumBold13,
                color = DudukHltvColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (altBaslik.isNotEmpty()) {
                Text(text = altBaslik, style = DudukHltvType.Caption10, color = DudukHltvColors.TextSecondary, maxLines = 1)
            }
        }
        IconButton(onClick = favoriTiklandi) {
            Icon(
                imageVector = if (favori) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = if (favori) "Favorilerden çıkar" else "Favorilere ekle",
                tint = if (favori) DudukHltvColors.StarGold else DudukHltvColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun LigFiksturu(
    faaliyetId: Long,
    lig: TbfFaaliyet?,
    favori: Boolean,
    onFavoriDegistir: () -> Unit,
    fiksturGetir: suspend (Long, Boolean) -> Result<List<TbfMac>>,
    icerikDolgusu: PaddingValues,
    bugun: LocalDate,
    takimSecildiginde: ((String) -> Unit)?,
) {
    var yenileme by remember { mutableIntStateOf(0) }
    val durum by produceState<FiksturDurumu>(FiksturDurumu.Yukleniyor, faaliyetId, yenileme) {
        value = FiksturDurumu.Yukleniyor
        value = fiksturGetir(faaliyetId, yenileme > 0).fold(
            onSuccess = { FiksturDurumu.Hazir(LigFiksturuHesaplayici.haftalaraBol(it)) },
            onFailure = { FiksturDurumu.Hata(it.message ?: it.javaClass.simpleName) },
        )
    }
    var seciliHafta by rememberSaveable(faaliyetId) { mutableStateOf<String?>(null) }
    val haftalar = (durum as? FiksturDurumu.Hazir)?.haftalar.orEmpty()
    val seciliIndeks = remember(haftalar, seciliHafta, bugun) {
        haftalar.indexOfFirst { it.anahtar == seciliHafta }.takeIf { it >= 0 }
            ?: LigFiksturuHesaplayici.varsayilanHaftaIndeksi(haftalar, bugun)
    }
    val haftaSeridi = rememberLazyListState()
    LaunchedEffect(seciliIndeks, haftalar.size) {
        if (haftalar.isNotEmpty()) haftaSeridi.animateScrollToItem((seciliIndeks - 1).coerceAtLeast(0))
    }
    val hafta = haftalar.getOrNull(seciliIndeks)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = icerikDolgusu,
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
    ) {
        item(key = "fk_baslik", contentType = "baslik") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = lig?.faaliyetAdi ?: "Lig #$faaliyetId",
                        style = DudukHltvType.SectionTitle16,
                        color = DudukHltvColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    lig?.let { LigFiksturuHesaplayici.ligAltBasligi(it) }?.takeIf { it.isNotEmpty() }?.let {
                        Text(it, style = DudukHltvType.Caption10, color = DudukHltvColors.TextSecondary)
                    }
                }
                IconButton(onClick = onFavoriDegistir) {
                    Icon(
                        imageVector = if (favori) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = if (favori) "Favorilerden çıkar" else "Favorilere ekle",
                        tint = if (favori) DudukHltvColors.StarGold else DudukHltvColors.TextSecondary,
                    )
                }
            }
        }
        when (val d = durum) {
            FiksturDurumu.Yukleniyor -> item(key = "fk_iskelet", contentType = "iskelet") { IskeletGorunumu(5) }
            is FiksturDurumu.Hata -> item(key = "fk_hata", contentType = "bos") {
                DudukBosDurum(
                    baslik = "Fikstür alınamadı",
                    aciklama = d.mesaj,
                    eylemEtiketi = "Tekrar dene",
                    eylem = { yenileme++ },
                )
            }
            is FiksturDurumu.Hazir -> if (d.haftalar.isEmpty()) {
                item(key = "fk_bos", contentType = "bos") {
                    DudukBosDurum(baslik = "Bu ligde henüz maç yok", aciklama = "Fikstür yayımlandığında burada görünür.")
                }
            } else {
                item(key = "fk_haftalar", contentType = "hafta_seridi") {
                    LazyRow(
                        state = haftaSeridi,
                        horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                        modifier = Modifier.fillMaxWidth().height(DudukDimens.filterRowHeight),
                    ) {
                        itemsIndexed(d.haftalar, key = { _, h -> "h_${h.anahtar}" }, contentType = { _, _ -> "hafta_cipi" }) { i, h ->
                            DudukCip(metin = h.etiket, secili = i == seciliIndeks, tiklandi = { seciliHafta = h.anahtar })
                        }
                    }
                }
                if (hafta != null) {
                    item(key = "fk_hafta_ozet_${hafta.anahtar}", contentType = "ustyazi") {
                        val aralik = listOfNotNull(hafta.ilkTarih, hafta.sonTarih).distinct()
                            .joinToString(" – ") { TakvimHesaplayici.tarihKisa(it) }
                        Text(
                            text = listOf(hafta.etiket, aralik, "${hafta.oynananSayisi}/${hafta.maclar.size} oynandı")
                                .filter { it.isNotBlank() }.joinToString(" · ").uppercase(),
                            style = DudukHltvType.SectionOverline,
                            color = DudukHltvColors.TextSecondary,
                            modifier = Modifier.padding(vertical = DudukSpacing.xs),
                        )
                    }
                    items(hafta.maclar, key = { "fm_${it.kimlik}" }, contentType = { "fikstur_mac" }) { mac ->
                        LigMacSatiri(mac = mac, takimSecildiginde = takimSecildiginde, modifier = Modifier.animateItem())
                    }
                }
            }
        }
    }
}

@Composable
private fun LigMacSatiri(mac: TbfMac, takimSecildiginde: ((String) -> Unit)?, modifier: Modifier = Modifier) {
    val oynandi = mac.oynandi
    val evKazandi = oynandi && (mac.homeTeam.skor ?: 0) > (mac.awayTeam.skor ?: 0)
    val depKazandi = oynandi && (mac.awayTeam.skor ?: 0) > (mac.homeTeam.skor ?: 0)
    val altSatir = remember(mac) {
        listOfNotNull(
            mac.tarih?.let { TakvimHesaplayici.tarihKisa(it) },
            mac.salonAdi.trim().takeIf { it.isNotEmpty() },
        ).joinToString(" · ")
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(DudukHltvColors.SurfaceLevel1, DudukShape.Small)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small)
            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(DudukDimens.teamLogoRow)) {
            TakimHucresi(
                ad = mac.homeTeam.name,
                logo = mac.homeTeam.logoUrl,
                kazandi = evKazandi,
                hizalama = TextAlign.End,
                tiklandi = takimSecildiginde?.let { cb -> { cb(mac.homeTeam.name) } },
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.width(DudukDimens.rankColumnWidth * 2), contentAlignment = Alignment.Center) {
                Text(
                    text = LigFiksturuHesaplayici.skorVeyaSaat(mac),
                    style = if (oynandi) DudukHltvType.Numeric16 else DudukHltvType.Numeric13,
                    color = if (oynandi) DudukHltvColors.TextPrimary else DudukHltvColors.LinkCyan,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
            TakimHucresi(
                ad = mac.awayTeam.name,
                logo = mac.awayTeam.logoUrl,
                kazandi = depKazandi,
                hizalama = TextAlign.Start,
                tiklandi = takimSecildiginde?.let { cb -> { cb(mac.awayTeam.name) } },
                modifier = Modifier.weight(1f),
            )
        }
        if (altSatir.isNotEmpty()) {
            Text(
                text = altSatir,
                style = DudukHltvType.Caption10,
                color = DudukHltvColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = DudukSpacing.xs),
            )
        }
    }
}

@Composable
private fun TakimHucresi(
    ad: String,
    logo: String,
    kazandi: Boolean,
    hizalama: TextAlign,
    tiklandi: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val logoIlk = hizalama == TextAlign.Start
    Row(
        modifier = modifier.then(if (tiklandi != null) Modifier.dudukTiklanabilir(tiklandi = tiklandi) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (logoIlk) Arrangement.Start else Arrangement.End,
    ) {
        if (logoIlk) {
            TakimLogosu(takimAdi = ad, logoUrl = logo.ifBlank { null }, boyut = DudukDimens.teamLogoList)
            Spacer(Modifier.size(DudukSpacing.sm))
        }
        Text(
            text = ad,
            style = if (kazandi) DudukHltvType.BodyMediumBold13 else DudukHltvType.BodyMedium13,
            color = if (kazandi) DudukHltvColors.TextPrimary else DudukHltvColors.TextFadedLevel1,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = hizalama,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (!logoIlk) {
            Spacer(Modifier.size(DudukSpacing.sm))
            TakimLogosu(takimAdi = ad, logoUrl = logo.ifBlank { null }, boyut = DudukDimens.teamLogoList)
        }
    }
}
