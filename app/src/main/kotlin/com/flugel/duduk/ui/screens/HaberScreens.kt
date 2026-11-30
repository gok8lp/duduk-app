package com.flugel.duduk.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flugel.duduk.data.model.Haber
import com.flugel.duduk.ui.components.DudukKaydirmaIzleyici
import com.flugel.duduk.ui.components.basmaOlcegi
import com.flugel.duduk.ui.components.dudukListeDolgusu
import com.flugel.duduk.ui.components.dudukTiklanabilir
import com.flugel.duduk.ui.components.ilkGirisAnimasyonu
import com.flugel.duduk.ui.components.rememberAnimasyonlarAcikMi
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing

// Renk/ölçü değerleri ui/theme tokenlarından gelir (a14: private Hltv* sabitleri DudukHltvColors /
// DudukDimens / DudukShape'e taşındı, uygulama-plani.md §2.5).

/**
 * HLTV Home (`Frontpage` — `HLTV-HABER-01`) haber akışı karşılığı tam ekran liste Composable'ı.
 *
 * Düzen:
 * - Üstte bölüm başlığı ("HABERLER & DUYURULAR") + sağda "Tüm Haberler" ve "Yenile" eylemleri
 * - Öne çıkan haber için 16:9 görsel yer tutucu + kalın başlık + özet + tarih/kategori kartı (`xf6.q` karşılığı)
 * - Altında yoğun liste satırları: sol tarih/kategori kutusu + sağda küçük üst bilgi satırı ve başlık (`cc8` / `am6.c` karşılığı)
 * - Boş, yükleniyor ve hata durumları.
 */
@Composable
fun HaberListesi(
    haberler: List<Haber>,
    yukleniyor: Boolean = false,
    hataMesaji: String? = null,
    haberSecildiginde: (Haber) -> Unit,
    yenileTiklandiginda: (() -> Unit)? = null,
    tumHaberleriAcTiklandiginda: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    icerikDolgusu: PaddingValues = dudukListeDolgusu(ekUst = DudukSpacing.lg),
) {
    val listeDurumu = rememberLazyListState()
    DudukKaydirmaIzleyici(listeDurumu)

    LazyColumn(
        state = listeDurumu,
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary),
        contentPadding = icerikDolgusu,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "haber_bolumu") {
            HaberBolumu(
                haberler = haberler,
                yukleniyor = yukleniyor,
                hataMesaji = hataMesaji,
                haberSecildiginde = haberSecildiginde,
                yenileTiklandiginda = yenileTiklandiginda,
                tumHaberleriAcTiklandiginda = tumHaberleriAcTiklandiginda,
                modifier = Modifier
                    .animateItem()
                    .ilkGirisAnimasyonu(anahtar = "haber_bolumu", indeks = 0),
            )
        }
    }
}

/**
 * Diğer `*Screen` adlandırmalarıyla uyumluluk için [HaberListesi] sarmalayıcısı.
 */
@Composable
fun HaberListesiScreen(
    haberler: List<Haber>,
    yukleniyor: Boolean = false,
    hataMesaji: String? = null,
    haberSecildiginde: (Haber) -> Unit,
    yenileTiklandiginda: (() -> Unit)? = null,
    tumHaberleriAcTiklandiginda: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    icerikDolgusu: PaddingValues = dudukListeDolgusu(ekUst = DudukSpacing.lg),
) {
    HaberListesi(
        haberler = haberler,
        yukleniyor = yukleniyor,
        hataMesaji = hataMesaji,
        haberSecildiginde = haberSecildiginde,
        yenileTiklandiginda = yenileTiklandiginda,
        tumHaberleriAcTiklandiginda = tumHaberleriAcTiklandiginda,
        modifier = modifier,
        icerikDolgusu = icerikDolgusu,
    )
}

/**
 * HLTV `HomeScreen` içindeki bir `LazyColumn` öğesine doğrudan gömülebilen (iç içe kaydırma hatası üretmeyen)
 * `Column` tabanlı haber bölümü bileşeni.
 */
@Composable
fun HaberBolumu(
    haberler: List<Haber>,
    yukleniyor: Boolean = false,
    hataMesaji: String? = null,
    haberSecildiginde: (Haber) -> Unit,
    yenileTiklandiginda: (() -> Unit)? = null,
    tumHaberleriAcTiklandiginda: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val (oneCikan, listeHaberleri) = remember(haberler) {
        if (haberler.isEmpty()) {
            null to emptyList()
        } else {
            val secilenOneCikan = haberler.firstOrNull { it.oneCikan } ?: haberler.first()
            secilenOneCikan to haberler.filterNot { it === secilenOneCikan }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Bölüm üst başlık satırı
        HaberBolumBasligi(
            yenileTiklandiginda = yenileTiklandiginda,
            tumHaberleriAcTiklandiginda = tumHaberleriAcTiklandiginda,
        )

        when {
            yukleniyor && haberler.isEmpty() -> {
                HaberIskeletGorunumu()
            }

            !hataMesaji.isNullOrBlank() && haberler.isEmpty() -> {
                HaberHataKarti(
                    hataMesaji = hataMesaji,
                    yenidenDene = yenileTiklandiginda,
                )
            }

            haberler.isEmpty() -> {
                HaberBosDurumKarti(
                    baslik = "Güncel duyuru bulunmuyor",
                    aciklama = "Ankara Basketbol İl Temsilciliği (ankarabasket.org.tr) ana sayfasında yayınlanan duyurular burada görüntülenir.",
                    yenile = yenileTiklandiginda,
                )
            }

            else -> {
                if (!hataMesaji.isNullOrBlank()) {
                    HaberUyariSeridi(
                        hataMesaji = hataMesaji,
                        yenidenDene = yenileTiklandiginda,
                    )
                }

                if (oneCikan != null) {
                    OneCikanHaberKarti(
                        haber = oneCikan,
                        tiklandiginda = { haberSecildiginde(oneCikan) },
                    )
                }

                if (listeHaberleri.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small),
                        shape = DudukShape.Small,
                        color = DudukHltvColors.SurfaceLevel1,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            listeHaberleri.forEachIndexed { index, haber ->
                                HaberListeSatiri(
                                    haber = haber,
                                    tiklandiginda = { haberSecildiginde(haber) },
                                )
                                if (index < listeHaberleri.lastIndex) {
                                    HorizontalDivider(
                                        thickness = DudukDimens.dividerThickness,
                                        color = DudukHltvColors.BorderLevel1,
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

@Composable
private fun HaberBolumBasligi(
    yenileTiklandiginda: (() -> Unit)?,
    tumHaberleriAcTiklandiginda: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Newspaper,
                contentDescription = null,
                tint = DudukHltvColors.BrandBlue,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "HABERLER & DUYURULAR",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = DudukHltvColors.TextPrimary,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (tumHaberleriAcTiklandiginda != null) {
                Row(
                    modifier = Modifier
                        .clip(DudukShape.ExtraSmall)
                        .clickable(onClick = tumHaberleriAcTiklandiginda)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Tüm Haberler",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DudukHltvColors.LinkCyan,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = "Tüm haberleri aç",
                        tint = DudukHltvColors.LinkCyan,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            if (yenileTiklandiginda != null) {
                IconButton(
                    onClick = yenileTiklandiginda,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Duyuruları yenile",
                        tint = DudukHltvColors.TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * HLTV Frontpage büyük üst haber kartı (`xf6.q` — `xf6.java:1410-1505`) karşılığı:
 * - Üstte 16:9 görsel yer tutucu alanı (`aspectRatio(16f / 9f)`)
 * - Altında `22.sp` kalın başlık, kısa özet ve `10.sp`/`11.sp` meta satırı (kategori • tarih).
 */
@Composable
fun OneCikanHaberKarti(
    haber: Haber,
    tiklandiginda: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .ilkGirisAnimasyonu(anahtar = "one_cikan_${haber.baglanti.ifBlank { haber.baslik }}", indeks = 0)
            .clip(DudukShape.Small)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small)
            .dudukTiklanabilir(tiklandi = tiklandiginda),
        shape = DudukShape.Small,
        color = DudukHltvColors.SurfaceLevel1,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HaberGorselYerTutucu(
                gorselUrl = haber.gorselUrl,
                kategori = haber.kategori,
                oneCikan = true,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Küçük üst bilgi satırı (Kategori • Tarih)
                HaberMetaSatiri(
                    kategori = haber.kategori,
                    tarih = haber.tarih,
                    oneCikan = true,
                )

                // Kalın manşet başlığı (HLTV kic.b: 22.sp, lineHeight 28.sp, Bold)
                Text(
                    text = haber.baslik,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = DudukHltvColors.TextPureWhite,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )

                if (haber.ozet.isNotBlank()) {
                    Text(
                        text = haber.ozet,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Normal,
                        color = DudukHltvColors.TextFadedLevel1,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * HLTV kompakt haber satırı (`cc8.java:47-143`, `am6.c`) karşılığı:
 * - Solda kompakt tarih/ikon kutusu (`56.dp x 56.dp`, `4.dp` köşe)
 * - Sağda küçük üst bilgi satırı (`kategori • tarih`, `10.sp`/`11.sp`) + altında başlık (`15.sp`/`16.sp` SemiBold).
 */
@Composable
fun HaberListeSatiri(
    haber: Haber,
    tiklandiginda: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .ilkGirisAnimasyonu(anahtar = "haber_satir_${haber.baglanti.ifBlank { haber.baslik }}", indeks = 1)
            .dudukTiklanabilir(tiklandi = tiklandiginda)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HaberKompaktKutu(
            tarih = haber.tarih,
            gorselUrl = haber.gorselUrl,
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            HaberMetaSatiri(
                kategori = haber.kategori,
                tarih = haber.tarih,
                oneCikan = false,
            )

            Text(
                text = haber.baslik,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = DudukHltvColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (haber.ozet.isNotBlank()) {
                Text(
                    text = haber.ozet,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Normal,
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HaberMetaSatiri(
    kategori: String,
    tarih: String,
    oneCikan: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (kategori.isNotBlank()) {
            Surface(
                shape = DudukShape.ExtraSmall,
                color = if (oneCikan) DudukHltvColors.BrandBlue.copy(alpha = 0.25f) else DudukHltvColors.LinkCyanBg,
            ) {
                Text(
                    text = kategori.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = if (oneCikan) DudukHltvColors.LinkCyan else DudukHltvColors.LinkCyan,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        if (kategori.isNotBlank() && tarih.isNotBlank()) {
            Text(
                text = "•",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = DudukHltvColors.TextSecondary,
            )
        }

        if (tarih.isNotBlank()) {
            Text(
                text = tarih,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = DudukHltvColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Kompakt liste satırının solundaki `56.dp x 56.dp` (`4.dp` köşe) tarih veya görsel yer tutucu kutusu.
 */
@Composable
private fun HaberKompaktKutu(
    tarih: String,
    gorselUrl: String?,
) {
    val parcalar = remember(tarih) {
        tarih.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    }

    Box(
        modifier = Modifier
            .size(DudukDimens.newsThumb)
            .clip(DudukShape.ExtraSmall)
            .background(DudukHltvColors.SurfaceLevel2)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.ExtraSmall),
        contentAlignment = Alignment.Center,
    ) {
        if (parcalar.size == 2 && parcalar[0].length <= 2 && parcalar[1].length <= 4) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = parcalar[0],
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = DudukHltvColors.TextPureWhite,
                    lineHeight = 18.sp,
                )
                Text(
                    text = parcalar[1].uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = DudukHltvColors.LinkCyan,
                    lineHeight = 12.sp,
                )
            }
        } else {
            Icon(
                imageVector = if (gorselUrl != null) Icons.Outlined.Image else Icons.Outlined.Campaign,
                contentDescription = null,
                tint = DudukHltvColors.LinkCyan,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Görsel yükleme kütüphanesi (Coil/Glide) projede bulunmadığı ve bağımlılık eklenmemesi kuralı
 * geçerli olduğu için kullanılan 16:9 HLTV koyu katmanlı görsel yer tutucusu.
 */
@Composable
private fun HaberGorselYerTutucu(
    gorselUrl: String?,
    kategori: String,
    oneCikan: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(DudukDimens.featuredAspectRatio)
            .background(
                Brush.verticalGradient(
                    colors = listOf(DudukHltvColors.SurfaceLevel2, DudukHltvColors.SurfaceLevel1),
                ),
            ),
    ) {
        // Sol üstte öne çıkan rozeti
        if (oneCikan) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                shape = DudukShape.ExtraSmall,
                color = DudukHltvColors.BrandBlue,
            ) {
                Text(
                    text = "ÖNE ÇIKAN DUYURU",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = DudukHltvColors.TextPureWhite,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        // Merkez görsel yer tutucu içeriği (a20 DÜŞÜK-1: ham dosya adı kaldırıldı, yalnız ikon + kategori)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = DudukShape.Chip,
                color = DudukHltvColors.SurfaceLevel3.copy(alpha = 0.75f),
                modifier = Modifier.border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel2, DudukShape.Chip),
            ) {
                Icon(
                    imageVector = if (gorselUrl != null) Icons.Outlined.Image else Icons.Outlined.Campaign,
                    contentDescription = null,
                    tint = DudukHltvColors.LinkCyan,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(28.dp),
                )
            }

            Text(
                text = kategori.ifBlank { "DUYURU" }.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = DudukHltvColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
        }

        HorizontalDivider(
            modifier = Modifier.align(Alignment.BottomCenter),
            thickness = DudukDimens.dividerThickness,
            color = DudukHltvColors.BorderLevel1,
        )
    }
}

/**
 * HLTV Makale Detayı (`NewsArticle` — `HLTV-HABER-03`) karşılığı haber ayrıntı Composable'ı.
 *
 * Gösterilen alanlar ve kontroller:
 * - Üst çubuk: Geri düğmesi (`geriDon`) ve dış bağlantı ikonu (`sitedeAc`)
 * - Kategori rozeti ve yayın tarihi (`haber.kategori`, `haber.tarih`)
 * - Büyük makale başlığı (`haber.baslik`)
 * - Görsel alanı yer tutucusu (`haber.gorselUrl`)
 * - Özet / duyuru metni (`haber.ozet`)
 * - 'Sitede aç' birincil CTA düğmesi (`sitedeAc(haber.baglanti)`)
 * - Boş, yükleniyor ve hata durumları.
 */
@Composable
fun HaberAyrinti(
    haber: Haber?,
    geriDon: () -> Unit,
    sitedeAc: (String) -> Unit,
    yukleniyor: Boolean = false,
    hataMesaji: String? = null,
    yenidenDene: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    icerikDolgusu: PaddingValues = dudukListeDolgusu(ekUst = DudukSpacing.lg),
    ustCubukGoster: Boolean = false,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary),
    ) {
        // HLTV 48.dp sabit üst çubuk + 1.dp #19191C ayırıcı (yd6.java:1331-1355).
        // a14: HomeScreen DudukUstCubuk'u çizdiği için varsayılan olarak gizli.
        if (ustCubukGoster) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(DudukDimens.topBarHeight)
                .background(DudukHltvColors.BgPrimary)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = geriDon,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Geri dön",
                    tint = DudukHltvColors.TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Text(
                text = "Duyuru Ayrıntısı",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = DudukHltvColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )

            if (haber != null && haber.baglanti.isNotBlank()) {
                IconButton(
                    onClick = { sitedeAc(haber.baglanti) },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = "Sitede aç",
                        tint = DudukHltvColors.TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }

        HorizontalDivider(
            thickness = DudukDimens.dividerThickness,
            color = DudukHltvColors.BgHeaderDivider,
        )
        }

        val listeDurumu = rememberLazyListState()
        DudukKaydirmaIzleyici(listeDurumu)

        LazyColumn(
            state = listeDurumu,
            modifier = Modifier
                .fillMaxSize()
                .background(DudukHltvColors.BgPrimary),
            contentPadding = icerikDolgusu,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                yukleniyor && haber == null -> {
                    item(key = "haber_ayrinti_iskelet") { HaberIskeletGorunumu(satirSayisi = 1) }
                }

                !hataMesaji.isNullOrBlank() && haber == null -> {
                    item(key = "haber_ayrinti_hata") {
                        HaberHataKarti(
                            hataMesaji = hataMesaji,
                            yenidenDene = yenidenDene,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }

                haber == null -> {
                    item(key = "haber_ayrinti_bos") {
                        HaberBosDurumKarti(
                            baslik = "Haber bulunamadı",
                            aciklama = "Seçilen duyuru kaydı mevcut değil veya kaldırılmış olabilir. Yenile düğmesiyle güncel duyuru listesini tekrar çekebilirsiniz.",
                            yenile = yenidenDene,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }

                else -> {
                    item(key = "haber_ayrinti_kart") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .ilkGirisAnimasyonu(anahtar = "haber_ayrinti_${haber.baglanti}", indeks = 0)
                                .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small),
                            shape = DudukShape.Small,
                            color = DudukHltvColors.SurfaceLevel1,
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Görsel alanı (varsa URL ile, yoksa duyuru yer tutucusu olarak)
                                HaberGorselYerTutucu(
                                    gorselUrl = haber.gorselUrl,
                                    kategori = haber.kategori,
                                    oneCikan = haber.oneCikan,
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    // Kategori ve Tarih satırı
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            shape = DudukShape.ExtraSmall,
                                            color = DudukHltvColors.LinkCyanBg,
                                        ) {
                                            Text(
                                                text = haber.kategori.ifBlank { "Duyuru" }.uppercase(),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp,
                                                color = DudukHltvColors.LinkCyan,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }

                                        if (haber.tarih.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CalendarToday,
                                                    contentDescription = null,
                                                    tint = DudukHltvColors.MetaSlate,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = haber.tarih,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = DudukHltvColors.MetaSlate,
                                                )
                                            }
                                        }
                                    }

                                    // Başlık (HLTV ScreenTitle22 / Headline)
                                    Text(
                                        text = haber.baslik,
                                        fontSize = 22.sp,
                                        lineHeight = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DudukHltvColors.TextPureWhite,
                                    )

                                    HorizontalDivider(
                                        thickness = DudukDimens.dividerThickness,
                                        color = DudukHltvColors.BorderLevel1,
                                    )

                                    // Özet / Gövde metni (HLTV BodyLarge16: 16.sp, lineHeight 24.sp)
                                    Text(
                                        text = haber.ozet.ifBlank {
                                            "Bu duyuru için özet metin bulunmuyor. Duyurunun tam içeriğini resmi portal üzerinden görüntüleyebilirsiniz."
                                        },
                                        fontSize = 16.sp,
                                        lineHeight = 24.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = DudukHltvColors.TextPrimary,
                                    )

                                    if (haber.baglanti.isNotBlank()) {
                                        Text(
                                            text = "Kaynak: ${haber.baglanti}",
                                            fontSize = 11.sp,
                                            lineHeight = 16.sp,
                                            color = DudukHltvColors.MetaSlate,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Birincil CTA Düğmesi: 'Sitede aç' (HLTV Button: 48.dp, #2D6DA3, 15.sp SemiBold)
                                    Button(
                                        onClick = { sitedeAc(haber.baglanti) },
                                        enabled = haber.baglanti.isNotBlank(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(DudukDimens.buttonHeight)
                                            .basmaOlcegi(etkin = haber.baglanti.isNotBlank()),
                                        shape = DudukShape.Small,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DudukHltvColors.AccentBlue,
                                            contentColor = DudukHltvColors.TextPureWhite,
                                            disabledContainerColor = DudukHltvColors.SurfaceLevel2,
                                            disabledContentColor = DudukHltvColors.TextSecondary,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Sitede aç",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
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

/**
 * Diğer `*Screen` adlandırmalarıyla uyumluluk için [HaberAyrinti] sarmalayıcısı.
 */
@Composable
fun HaberAyrintiScreen(
    haber: Haber?,
    geriDon: () -> Unit,
    sitedeAc: (String) -> Unit,
    yukleniyor: Boolean = false,
    hataMesaji: String? = null,
    yenidenDene: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    icerikDolgusu: PaddingValues = dudukListeDolgusu(ekUst = DudukSpacing.lg),
    ustCubukGoster: Boolean = false,
) {
    HaberAyrinti(
        haber = haber,
        geriDon = geriDon,
        sitedeAc = sitedeAc,
        yukleniyor = yukleniyor,
        hataMesaji = hataMesaji,
        yenidenDene = yenidenDene,
        modifier = modifier,
        icerikDolgusu = icerikDolgusu,
        ustCubukGoster = ustCubukGoster,
    )
}

/**
 * Yükleniyor durumunda gösterilen HLTV koyu tema uyumlu iskelet (shimmer) görünümü.
 * Sistem animasyonları kapalıysa sonsuz geçiş çalıştırmaz; alfa yalnız graphicsLayer'da okunur.
 */
@Composable
fun HaberIskeletGorunumu(satirSayisi: Int = 3) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val alfaState = if (animasyonAcik) {
        val gecis = rememberInfiniteTransition(label = "haberIskelet")
        gecis.animateFloat(
            initialValue = 0.65f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "haberIskeletAlfa",
        )
    } else {
        remember { mutableStateOf(0.85f) }
    }
    val kutuRengi = DudukHltvColors.SurfaceLevel3

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = alfaState.value },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Öne çıkan haber iskeleti
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small),
            shape = DudukShape.Small,
            color = DudukHltvColors.SurfaceLevel1,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(DudukDimens.featuredAspectRatio)
                        .background(kutuRengi),
                )
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(12.dp)
                            .clip(DudukShape.ExtraSmall)
                            .background(kutuRengi),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                            .clip(DudukShape.ExtraSmall)
                            .background(kutuRengi),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(14.dp)
                            .clip(DudukShape.ExtraSmall)
                            .background(kutuRengi),
                    )
                }
            }
        }

        // Liste satırları iskeleti
        if (satirSayisi > 0) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small),
                shape = DudukShape.Small,
                color = DudukHltvColors.SurfaceLevel1,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    repeat(satirSayisi) { index ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(DudukDimens.newsThumb)
                                    .clip(DudukShape.ExtraSmall)
                                    .background(kutuRengi),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(80.dp)
                                        .height(10.dp)
                                        .clip(DudukShape.ExtraSmall)
                                        .background(kutuRengi),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(16.dp)
                                        .clip(DudukShape.ExtraSmall)
                                        .background(kutuRengi),
                                )
                            }
                        }
                        if (index < satirSayisi - 1) {
                            HorizontalDivider(
                                thickness = DudukDimens.dividerThickness,
                                color = DudukHltvColors.BorderLevel1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Veri olmadığında gösterilen boş durum kartı (sahte veri gösterilmez).
 */
@Composable
fun HaberBosDurumKarti(
    baslik: String,
    aciklama: String,
    yenile: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small),
        shape = DudukShape.Small,
        color = DudukHltvColors.SurfaceLevel1,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Newspaper,
                contentDescription = null,
                tint = DudukHltvColors.TextSecondary,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = baslik,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = DudukHltvColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = aciklama,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = DudukHltvColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            if (yenile != null) {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = yenile,
                    shape = DudukShape.Small,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        tint = DudukHltvColors.LinkCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Yenile",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DudukHltvColors.LinkCyan,
                    )
                }
            }
        }
    }
}

/**
 * Ağ veya ayrıştırma hatası durumunda gösterilen HLTV koyu tema hata kartı.
 */
@Composable
fun HaberHataKarti(
    hataMesaji: String,
    yenidenDene: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.LossRed.copy(alpha = 0.5f), DudukShape.Small),
        shape = DudukShape.Small,
        color = DudukHltvColors.SurfaceLevel1,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = DudukHltvColors.AlertCoral,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Duyurular yüklenemedi",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DudukHltvColors.TextPureWhite,
                )
            }
            Text(
                text = hataMesaji,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = DudukHltvColors.AlertCoral,
            )
            if (yenidenDene != null) {
                Button(
                    onClick = yenidenDene,
                    shape = DudukShape.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DudukHltvColors.AccentBlue,
                        contentColor = DudukHltvColors.TextPureWhite,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Yeniden Dene",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun HaberUyariSeridi(
    hataMesaji: String,
    yenidenDene: (() -> Unit)?,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.AlertCoral.copy(alpha = 0.4f), DudukShape.ExtraSmall),
        shape = DudukShape.ExtraSmall,
        color = DudukHltvColors.SurfaceLevel2,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = hataMesaji,
                fontSize = 12.sp,
                color = DudukHltvColors.AlertCoral,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (yenidenDene != null) {
                Text(
                    text = "Tekrar Dene",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = DudukHltvColors.LinkCyan,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clip(DudukShape.ExtraSmall)
                        .clickable(onClick = yenidenDene)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}
