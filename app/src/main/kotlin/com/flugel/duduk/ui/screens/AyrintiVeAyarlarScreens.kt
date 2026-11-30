package com.flugel.duduk.ui.screens

import android.Manifest
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sports
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.flugel.duduk.ui.components.rememberMacSaati
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flugel.duduk.data.model.AdKarsilastirma
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Degisiklik
import com.flugel.duduk.data.model.DegisiklikTuru
import com.flugel.duduk.data.model.Salon
import com.flugel.duduk.data.model.TbfPuanSatiri
import com.flugel.duduk.data.repo.SalonBulucu
import com.flugel.duduk.data.store.KullaniciAyarlari
import com.flugel.duduk.data.store.VurguRengi
import com.flugel.duduk.domain.GorevRolu
import com.flugel.duduk.domain.KazancHesaplayici
import com.flugel.duduk.domain.MacYildizi
import com.flugel.duduk.domain.UcretTablosu
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import com.flugel.duduk.ui.components.DudukCamYuzey
import com.flugel.duduk.ui.components.DudukGecisler.sekmeGecisi
import com.flugel.duduk.ui.components.DudukKaydirmaIzleyici
import com.flugel.duduk.ui.components.LocalDudukAnimasyonAcik
import com.flugel.duduk.ui.components.LocalDudukIcerikBoslugu
import com.flugel.duduk.ui.components.TakimLogosu
import com.flugel.duduk.ui.components.YildizGerekceKarti
import com.flugel.duduk.ui.components.basmaOlcegi
import com.flugel.duduk.ui.components.dudukTiklanabilir
import com.flugel.duduk.ui.components.geriSayimMetni
import com.flugel.duduk.ui.components.ilkGirisAnimasyonu
import com.flugel.duduk.ui.components.rememberAnimasyonlarAcikMi
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHareket
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import com.flugel.duduk.ui.theme.DudukTheme

// ---------------------------------------------------------------------------
// HLTV 3.0.67 Tasarım Tokenları (tasarim-degerleri.md — entegrasyonda ui/theme'e taşınacak)
// ---------------------------------------------------------------------------







/**
 * HLTV Match Detail (`id7.java`: Live | Stats | Match_info | Stream) sekme karşılıkları:
 * - [BILGI] (`Info` / `Match_info`): Maç künyesi, lig/grup, maç kodu, kaynaklar, arşiv izleme ve hızlı eylemler
 * - [HAKEMLER] (`Live` / Operasyonel Görev Akışı): 1./2./3. hakem ekibi, masa görevlileri (1..4) ve tahmini görev ücreti
 * - [SKOR_PUAN] (`Stats` / `Groups`): Final/hükmen skoru ve takımların TBF puan tablosu karşılaştırması
 * - [SALON] (`Stream` / Mekan & Ulaşım): Salon adı, katalog koordinatı, harita/yol tarifi ve yayın durumu
 */
enum class MacAyrintiSekmesi(val baslik: String, val hltvKarsiligi: String, val ikon: ImageVector) {
    BILGI("Bilgi", "Info", Icons.Outlined.Info),
    HAKEMLER("Hakemler", "Live", Icons.Outlined.Sports),
    SKOR_PUAN("Skor/Puan", "Stats", Icons.Outlined.Leaderboard),
    SALON("Salon", "Stream", Icons.Outlined.LocationOn),
}

@Composable
fun MacAyrintiScreen(
    mac: ArsivMaci?,
    kullaniciAdi: String,
    evSirasi: TbfPuanSatiri?,
    depSirasi: TbfPuanSatiri?,
    evLogo: String?,
    depLogo: String?,
    salon: Salon?,
    geriDon: () -> Unit,
    modifier: Modifier = Modifier,
    ustCubukGoster: Boolean = false,
    icerikUstBosluk: Dp = if (ustCubukGoster) 0.dp else LocalDudukIcerikBoslugu.current.calculateTopPadding(),
    icerikAltBosluk: Dp = LocalDudukIcerikBoslugu.current.calculateBottomPadding(),
    baslangicSekmesi: Int = 0,
    ucretTablosu: UcretTablosu = UcretTablosu(),
    paylasTiklandiginda: ((ArsivMaci) -> Unit)? = null,
    takvimeEkleTiklandiginda: ((ArsivMaci) -> Unit)? = null,
    haritadaAcTiklandiginda: ((ArsivMaci, Salon?) -> Unit)? = null,
    macSecildiginde: ((String) -> Unit)? = null,
    hakemSecildiginde: ((String) -> Unit)? = null,
    takimSecildiginde: ((String) -> Unit)? = null,
    macYildizi: MacYildizi? = null,
    /** v0.4.0: Bilgi sekmesinin altına eklenen bölüm (görev notları + maç sonu raporu). */
    bilgiEkBolumu: (@Composable (ArsivMaci) -> Unit)? = null,
) {
    val context = LocalContext.current
    val simdi = rememberMacSaati()
    var seciliSekmeIndex by rememberSaveable(mac?.anahtar) {
        mutableIntStateOf(baslangicSekmesi.coerceIn(0, MacAyrintiSekmesi.entries.lastIndex))
    }
    val seciliSekme = MacAyrintiSekmesi.entries[seciliSekmeIndex]

    val haritaEylemi: (ArsivMaci) -> Unit = { m ->
        if (haritadaAcTiklandiginda != null) {
            haritadaAcTiklandiginda(m, salon)
        } else {
            salonuHaritadaAc(context, m.hall, salon)
        }
    }
    val takvimEylemi: (ArsivMaci) -> Unit = { m ->
        if (takvimeEkleTiklandiginda != null) {
            takvimeEkleTiklandiginda(m)
        } else {
            maciTakvimeEkle(context, m)
        }
    }
    val paylasEylemi: (ArsivMaci) -> Unit = { m ->
        if (paylasTiklandiginda != null) {
            paylasTiklandiginda(m)
        } else {
            maciPaylas(context, m, evSirasi, depSirasi)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DudukHltvColors.BgPrimary)
            .then(if (ustCubukGoster) Modifier.statusBarsPadding() else Modifier),
    ) {
        if (ustCubukGoster) {
            HltvDetayUstCubugu(
                baslik = mac?.let {
                    it.league.ifBlank { it.matchType }.ifBlank { "Maç Ayrıntısı" }
                } ?: "Maç Ayrıntısı",
                geriDon = geriDon,
                sagIkonlar = {
                    if (mac != null) {
                        IconButton(
                            onClick = { takvimEylemi(mac) },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EventAvailable,
                                contentDescription = "Takvime Ekle",
                                tint = DudukHltvColors.TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (mac.hall.isNotBlank()) {
                            IconButton(
                                onClick = { haritaEylemi(mac) },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Map,
                                    contentDescription = "Haritada Aç",
                                    tint = DudukHltvColors.TextPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = { paylasEylemi(mac) },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Maç Bilgisini Paylaş",
                                tint = DudukHltvColors.TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                },
            )
        }

        val listeDurumu = rememberLazyListState()
        val animasyonAcik = rememberAnimasyonlarAcikMi()
        DudukKaydirmaIzleyici(listeDurumu)

        LazyColumn(
            state = listeDurumu,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = icerikUstBosluk + 12.dp,
                bottom = icerikAltBosluk,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (mac == null) {
                item(key = "mac_ayrinti_bos") {
                    HltvBosDurumKarti(
                        baslik = "Maç bulunamadı",
                        aciklama = "Seçilen maç kaydı yerel arşivde yer almıyor. Listeye dönüp fikstürü yenileyebilirsiniz.",
                        eylemMetni = "← Listeye Dön",
                        eylem = geriDon,
                    )
                }
            } else {
                // 1) HLTV Match Başlık Kartı (Lig/grup, iki takım, ortada büyük skor ya da saat, altında tarih/salon)
                item(key = "mac_baslik_${mac.anahtar}") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "mac_baslik_${mac.anahtar}", indeks = 0),
                    ) {
                        HltvMacBaslikKarti(
                            mac = mac,
                            kullaniciAdi = kullaniciAdi,
                            evSirasi = evSirasi,
                            depSirasi = depSirasi,
                            evLogo = evLogo,
                            depLogo = depLogo,
                            salon = salon,
                            simdi = simdi,
                            haritadaAc = { haritaEylemi(mac) },
                            yeniMacaGit = mac.yerineGelen?.let { yeniAnahtar ->
                                macSecildiginde?.let { cb -> { cb(yeniAnahtar) } }
                            },
                            takimSecildiginde = takimSecildiginde,
                        )
                    }
                }

                // 2) HLTV Alt Çizgili Sekme Şeridi (Bilgi | Hakemler | Skor/Puan | Salon)
                item(key = "mac_sekmeler_${mac.anahtar}") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "mac_sekmeler_${mac.anahtar}", indeks = 1),
                    ) {
                        HltvSekmeCubugu(
                            sekmeler = MacAyrintiSekmesi.entries.map { it.baslik },
                            seciliIndex = seciliSekmeIndex,
                            secildiginde = { seciliSekmeIndex = it },
                        )
                    }
                }

                // 3) Seçili Sekme İçeriği (AnimatedContent ile yumuşak sekme geçişi)
                item(key = "mac_sekme_icerik_${mac.anahtar}") {
                    AnimatedContent(
                        targetState = seciliSekme,
                        transitionSpec = {
                            sekmeGecisi(
                                ileri = targetState.ordinal >= initialState.ordinal,
                                animasyonAcik = animasyonAcik,
                            )
                        },
                        label = "macAyrintiSekmeGecisi",
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "mac_sekme_icerik_${mac.anahtar}", indeks = 2),
                    ) { aktifSekme ->
                        when (aktifSekme) {
                            MacAyrintiSekmesi.BILGI -> Column {
                                MacBilgiSekmesiIcerigi(
                                    mac = mac,
                                    kullaniciAdi = kullaniciAdi,
                                    salon = salon,
                                    macYildizi = macYildizi,
                                    takvimeEkle = { takvimEylemi(mac) },
                                    haritadaAc = { haritaEylemi(mac) },
                                    paylas = { paylasEylemi(mac) },
                                    sekmeSec = { seciliSekmeIndex = it.ordinal },
                                    yeniMacaGit = mac.yerineGelen?.let { yeniAnahtar ->
                                        macSecildiginde?.let { cb -> { cb(yeniAnahtar) } }
                                    },
                                )
                                bilgiEkBolumu?.invoke(mac)
                            }
                            MacAyrintiSekmesi.HAKEMLER -> {
                                MacHakemlerSekmesiIcerigi(
                                    mac = mac,
                                    kullaniciAdi = kullaniciAdi,
                                    ucretTablosu = ucretTablosu,
                                    hakemSecildiginde = hakemSecildiginde,
                                    paylas = { paylasEylemi(mac) },
                                )
                            }
                            MacAyrintiSekmesi.SKOR_PUAN -> {
                                MacSkorPuanSekmesiIcerigi(
                                    mac = mac,
                                    evSirasi = evSirasi,
                                    depSirasi = depSirasi,
                                    takimSecildiginde = takimSecildiginde,
                                )
                            }
                            MacAyrintiSekmesi.SALON -> {
                                MacSalonSekmesiIcerigi(
                                    mac = mac,
                                    salon = salon,
                                    haritadaAc = { haritaEylemi(mac) },
                                    webHaritadaAc = { webHaritadaAc(context, mac.hall, salon) },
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
private fun HltvMacBaslikKarti(
    mac: ArsivMaci,
    kullaniciAdi: String,
    evSirasi: TbfPuanSatiri?,
    depSirasi: TbfPuanSatiri?,
    evLogo: String?,
    depLogo: String?,
    salon: Salon?,
    simdi: LocalDateTime,
    haritadaAc: () -> Unit,
    yeniMacaGit: (() -> Unit)?,
    takimSecildiginde: ((String) -> Unit)? = null,
) {
    val benimPozisyon = mac.hakemPozisyonu(kullaniciAdi)
    val masadayim = mac.masadaMi(kullaniciAdi)
    val geriSayim = remember(mac.date, mac.time, mac.skor, simdi) {
        if (mac.skor == null) geriSayimMetni(mac, simdi) else null
    }
    val skor = mac.skor

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = DudukShape.Small,
        color = DudukHltvColors.SurfaceLevel1,
        border = BorderStroke(
            width = if (benimPozisyon != null || masadayim) 1.5.dp else 1.dp,
            color = if (benimPozisyon != null || masadayim) DudukHltvColors.BrandBlue else DudukHltvColors.BorderLevel1,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Üst Şerit: Turnuva/Lig/Grup + Görev/Geri Sayım Rozetleri
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DudukHltvColors.SurfaceLevel2)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val ligEtiketi = buildString {
                        if (mac.matchType.isNotBlank()) append(mac.matchType)
                        if (mac.league.isNotBlank() && mac.league != mac.matchType) {
                            if (isNotEmpty()) append(" · ")
                            append(mac.league)
                        }
                        if (!mac.grup.isNullOrBlank()) {
                            append(" · Grup ${mac.grup}")
                        }
                    }.ifBlank { "Ankara Basketbol Müsabakası" }

                    Text(
                        text = ligEtiketi,
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = DudukHltvColors.LinkCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Maç No: ${mac.matchNumber}" + (mac.week.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = DudukHltvColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (benimPozisyon != null || masadayim) {
                        HltvRozet(
                            metin = if (benimPozisyon != null) "$benimPozisyon. HAKEM" else "MASA",
                            zeminRengi = DudukHltvColors.BrandBlue,
                            metinRengi = DudukHltvColors.TextPureWhite,
                        )
                    }
                    if (geriSayim != null) {
                        HltvRozet(
                            metin = geriSayim,
                            zeminRengi = DudukHltvColors.MajorBadgeBg,
                            metinRengi = DudukHltvColors.MajorBadgeText,
                        )
                    } else if (skor != null) {
                        HltvRozet(
                            metin = if (skor.hukmen) "HÜKMEN" else "MS",
                            zeminRengi = if (skor.hukmen) DudukHltvColors.LossBarRed else DudukHltvColors.SurfaceLevel3,
                            metinRengi = DudukHltvColors.TextPureWhite,
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = DudukHltvColors.BorderLevel1)

            // Kaldırıldı veya Ertelendi Durum Uyarısı
            if (mac.kaldirildi != null || mac.yerineGelen != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DudukHltvColors.LossBarRed.copy(alpha = 0.25f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = DudukHltvColors.AlertCoral,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (mac.yerineGelen != null) {
                                "Bu maç ertelendi veya yeni tarihe alındı."
                            } else {
                                "Bu maç güncel atama listesinden kaldırıldı."
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DudukHltvColors.AlertCoral,
                        )
                    }
                    if (yeniMacaGit != null) {
                        Text(
                            text = "Güncel Maç →",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DudukHltvColors.LinkCyan,
                            modifier = Modifier
                                .clip(DudukShape.ExtraSmall)
                                .clickable(onClick = yeniMacaGit)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = DudukHltvColors.BorderLevel1)
            }

            // Orta Blok: İki Takım + Ortada Büyük Skor veya Saat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Ev Sahibi Takım Sütunu
                HltvDetayTakimBloku(
                    modifier = Modifier.weight(1f),
                    takimAdi = mac.teamA.ifBlank { "Ev Sahibi" },
                    logoUrl = evLogo ?: evSirasi?.teamLogo?.takeIf { it.isNotBlank() },
                    puanSatiri = evSirasi,
                    kazandiMi = skor?.let { it.ev > it.deplasman },
                    tiklandiginda = if (takimSecildiginde != null && mac.teamA.isNotBlank()) {
                        { takimSecildiginde(mac.teamA) }
                    } else {
                        null
                    },
                )

                // Orta Skor veya Saat Bloğu (HLTV DisplayStat28 / DisplayStat44 karşılığı)
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (skor != null) {
                        val evKazandi = skor.ev > skor.deplasman
                        val depKazandi = skor.deplasman > skor.ev
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "${skor.ev}",
                                fontSize = 30.sp,
                                lineHeight = 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    evKazandi -> DudukHltvColors.WinBarGreen
                                    depKazandi -> DudukHltvColors.TextSecondary
                                    else -> DudukHltvColors.TextPureWhite
                                },
                            )
                            Text(
                                text = " - ",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = DudukHltvColors.TextSecondary,
                            )
                            Text(
                                text = "${skor.deplasman}",
                                fontSize = 30.sp,
                                lineHeight = 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    depKazandi -> DudukHltvColors.WinBarGreen
                                    evKazandi -> DudukHltvColors.TextSecondary
                                    else -> DudukHltvColors.TextPureWhite
                                },
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = DudukShape.Chip,
                            color = DudukHltvColors.SurfaceLevel2,
                            border = BorderStroke(1.dp, DudukHltvColors.BorderLevel2),
                        ) {
                            Text(
                                text = if (skor.hukmen) {
                                    "Hükmen (${skor.kaynak})"
                                } else {
                                    "Final (${skor.kaynak})"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DudukHltvColors.TextPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    } else {
                        Text(
                            text = mac.time.ifBlank { "--:--" },
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = DudukHltvColors.TextPureWhite,
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = DudukShape.Chip,
                            color = DudukHltvColors.SurfaceLevel2,
                            border = BorderStroke(1.dp, DudukHltvColors.BorderLevel2),
                        ) {
                            Text(
                                text = geriSayim ?: "Planlandı",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (geriSayim != null) DudukHltvColors.StarGold else DudukHltvColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                // Deplasman Takım Sütunu
                HltvDetayTakimBloku(
                    modifier = Modifier.weight(1f),
                    takimAdi = mac.teamB.ifBlank { "Deplasman" },
                    logoUrl = depLogo ?: depSirasi?.teamLogo?.takeIf { it.isNotBlank() },
                    puanSatiri = depSirasi,
                    kazandiMi = skor?.let { it.deplasman > it.ev },
                    tiklandiginda = if (takimSecildiginde != null && mac.teamB.isNotBlank()) {
                        { takimSecildiginde(mac.teamB) }
                    } else {
                        null
                    },
                )
            }

            HorizontalDivider(thickness = 1.dp, color = DudukHltvColors.BorderLevel1)

            // Alt Şerit: Tarih/Saat + Salon (tıklanınca haritada açar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DudukHltvColors.SurfaceLevel2.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = DudukHltvColors.TextSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = buildString {
                            append(mac.date)
                            if (mac.time.isNotBlank()) append(" · ${mac.time}")
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = DudukHltvColors.TextPrimary,
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(start = 12.dp)
                        .clip(DudukShape.ExtraSmall)
                        .then(if (mac.hall.isNotBlank()) Modifier.clickable(onClick = haritadaAc) else Modifier)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = if (mac.hall.isNotBlank()) DudukHltvColors.LinkCyan else DudukHltvColors.TextSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = mac.hall.ifBlank { "Salon belirtilmedi" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (mac.hall.isNotBlank()) DudukHltvColors.LinkCyan else DudukHltvColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HltvDetayTakimBloku(
    modifier: Modifier,
    takimAdi: String,
    logoUrl: String?,
    puanSatiri: TbfPuanSatiri?,
    kazandiMi: Boolean?,
    tiklandiginda: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .clip(DudukShape.Small)
            .then(if (tiklandiginda != null) Modifier.dudukTiklanabilir(tiklandi = tiklandiginda) else Modifier)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(50))
                .background(DudukHltvColors.SurfaceLevel2)
                .border(
                    width = if (kazandiMi == true) 1.5.dp else 1.dp,
                    color = if (kazandiMi == true) DudukHltvColors.WinBarGreen else DudukHltvColors.BorderLevel2,
                    shape = RoundedCornerShape(50),
                ),
            contentAlignment = Alignment.Center,
        ) {
            TakimLogosu(takimAdi = takimAdi, logoUrl = logoUrl, boyut = DudukDimens.teamLogoDetail)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = takimAdi,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Bold,
            color = if (kazandiMi == false) DudukHltvColors.TextPrimary else DudukHltvColors.TextPureWhite,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (puanSatiri != null) {
            Spacer(Modifier.height(3.dp))
            val avMetni = if (puanSatiri.averaj >= 0) "+${puanSatiri.averaj}" else "${puanSatiri.averaj}"
            Text(
                text = "#${puanSatiri.sira} · ${puanSatiri.puan}P · ${puanSatiri.g}G/${puanSatiri.m}M · Av $avMetni",
                fontSize = 10.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = DudukHltvColors.LinkCyan,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Sekme 1: Bilgi (HLTV Info / Match_info karşılığı)
// ---------------------------------------------------------------------------
@Composable
private fun MacBilgiSekmesiIcerigi(
    mac: ArsivMaci,
    kullaniciAdi: String,
    salon: Salon?,
    macYildizi: MacYildizi?,
    takvimeEkle: () -> Unit,
    haritadaAc: () -> Unit,
    paylas: () -> Unit,
    sekmeSec: (MacAyrintiSekmesi) -> Unit,
    yeniMacaGit: (() -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (macYildizi != null) {
            YildizGerekceKarti(macYildizi = macYildizi)
        }

        // Hızlı Eylemler Kartı
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DudukShape.Small,
            color = DudukHltvColors.SurfaceLevel1,
            border = BorderStroke(1.dp, DudukHltvColors.BorderLevel1),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HltvEylemDugmesi(
                    modifier = Modifier.weight(1f),
                    etiket = "Takvime Ekle",
                    ikon = Icons.Outlined.EventAvailable,
                    birincil = false,
                    tiklandiginda = takvimeEkle,
                )
                if (mac.hall.isNotBlank()) {
                    HltvEylemDugmesi(
                        modifier = Modifier.weight(1f),
                        etiket = "Haritada Aç",
                        ikon = Icons.Outlined.LocationOn,
                        birincil = true,
                        tiklandiginda = haritadaAc,
                    )
                }
                HltvEylemDugmesi(
                    modifier = Modifier.weight(1f),
                    etiket = "Paylaş",
                    ikon = Icons.Outlined.Share,
                    birincil = false,
                    tiklandiginda = paylas,
                )
            }
        }

        // Maç Künyesi (HLTV Match Information tablosu)
        HltvBolumBasligi("MAÇ KÜNYESİ (INFO)")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DudukShape.Small,
            color = DudukHltvColors.SurfaceLevel1,
            border = BorderStroke(1.dp, DudukHltvColors.BorderLevel1),
        ) {
            val satirlar = buildList {
                add("Müsabaka Türü" to mac.matchType.ifBlank { "Belirtilmedi" })
                add("Lig" to mac.league.ifBlank { "Belirtilmedi" })
                add("Grup" to (mac.grup?.takeIf { it.isNotBlank() } ?: "Tek Grup / Belirtilmedi"))
                add("Maç Numarası" to mac.matchNumber)
                add("Hafta" to mac.week.ifBlank { "Belirtilmedi" })
                add("Tarih ve Saat" to "${mac.date} · ${mac.time.ifBlank { "--:--" }}")
                add("Salon" to mac.hall.ifBlank { "Belirtilmedi" })
                if (salon?.lat != null && salon.lng != null) {
                    add("Koordinat" to "${salon.lat}, ${salon.lng}")
                }
                val benimRol = when (val poz = mac.hakemPozisyonu(kullaniciAdi)) {
                    1 -> "Başhakem (1. Hakem)"
                    2 -> "1. Yardımcı (2. Hakem)"
                    3 -> "2. Yardımcı (3. Hakem)"
                    else -> if (mac.masadaMi(kullaniciAdi)) "Masa Görevlisi" else "Görevli Değilsiniz"
                }
                add("Sizin Göreviniz" to benimRol)
                add("Veri Kaynakları" to mac.kaynaklar.joinToString(", ").ifBlank { "Yerel arşiv" })
                if (mac.tbfMacId != null || mac.tbfFaaliyetId != null) {
                    add(
                        "TBF Eşleşmesi" to buildString {
                            if (mac.tbfFaaliyetId != null) append("Faaliyet #${mac.tbfFaaliyetId}")
                            if (mac.tbfMacId != null) {
                                if (isNotEmpty()) append(" · ")
                                append("Maç #${mac.tbfMacId}")
                            }
                        },
                    )
                }
                if (mac.ilkGorulme.isNotBlank()) {
                    add("İlk Görülme" to mac.ilkGorulme)
                }
                if (mac.sonGorulme.isNotBlank()) {
                    add("Son Güncelleme" to mac.sonGorulme)
                }
            }

            Column {
                satirlar.forEachIndexed { index, (etiket, deger) ->
                    HltvTabloBilgiSatiri(
                        etiket = etiket,
                        deger = deger,
                        ciftSira = index % 2 == 0,
                        vurgulu = etiket == "Sizin Göreviniz" && mac.gorevliMi(kullaniciAdi),
                    )
                }
            }
        }

        // Hakem & Masa Kısa Özeti Kartı (Hakemler sekmesine geçiş bağlantılı)
        HltvBolumBasligi(
            baslik = "GÖREVLİ EKİBİ ÖZETİ",
            sagBaglanti = "Tümünü Gör →",
            sagTiklandiginda = { sekmeSec(MacAyrintiSekmesi.HAKEMLER) },
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { sekmeSec(MacAyrintiSekmesi.HAKEMLER) },
            shape = DudukShape.Small,
            color = DudukHltvColors.SurfaceLevel1,
            border = BorderStroke(1.dp, DudukHltvColors.BorderLevel1),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = if (mac.hakemListesi.isEmpty()) {
                        "Hakem ataması bulunmuyor"
                    } else {
                        "Hakemler: " + mac.hakemListesi.joinToString(" · ")
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DudukHltvColors.TextPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (mac.masa.isEmpty()) {
                        "Masa görevlisi kaydı bu maçta boş"
                    } else {
                        "Masa: " + mac.masa.joinToString(" · ")
                    },
                    fontSize = 12.sp,
                    color = DudukHltvColors.TextSecondary,
                )
            }
        }

        if (yeniMacaGit != null) {
            Button(
                onClick = yeniMacaGit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DudukDimens.buttonHeight),
                shape = DudukShape.Small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DudukHltvColors.AccentBlue,
                    contentColor = DudukHltvColors.TextPureWhite,
                ),
            ) {
                Text("Ertelenen Maçın Güncel Kaydına Git", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sekme 2: Hakemler (HLTV Live / Görevli Kadrosu karşılığı)
// ---------------------------------------------------------------------------
@Composable
private fun MacHakemlerSekmesiIcerigi(
    mac: ArsivMaci,
    kullaniciAdi: String,
    ucretTablosu: UcretTablosu,
    hakemSecildiginde: ((String) -> Unit)?,
    paylas: () -> Unit,
) {
    val roller = listOf(
        "Başhakem (1. Hakem)",
        "1. Yardımcı (2. Hakem)",
        "2. Yardımcı (3. Hakem)",
    )
    val benimPozisyon = mac.hakemPozisyonu(kullaniciAdi)
    val masadayim = mac.masadaMi(kullaniciAdi)
    val aktifRol = when {
        benimPozisyon != null -> GorevRolu.HAKEM
        masadayim -> GorevRolu.MASA
        else -> GorevRolu.HAKEM
    }
    val ilgiliKalem = remember(mac, aktifRol, ucretTablosu) {
        KazancHesaplayici.kalemBul(mac, aktifRol, ucretTablosu)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Hakem Ekibi Tablosu
        HltvBolumBasligi("HAKEM EKİBİ (${mac.hakemListesi.size})")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DudukShape.Small,
            color = DudukHltvColors.SurfaceLevel1,
            border = BorderStroke(1.dp, DudukHltvColors.BorderLevel1),
        ) {
            if (mac.hakemListesi.isEmpty()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Hakem ataması bulunmuyor",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DudukHltvColors.TextPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "assignr üzerinde bu maç için henüz hakem ekibi yayımlanmamış.",
                        fontSize = 12.sp,
                        color = DudukHltvColors.TextSecondary,
                    )
                }
            } else {
                Column {
                    var gorunenSira = 0
                    mac.hakemler.forEachIndexed { idx, ad ->
                        if (ad.isNotBlank()) {
                            val benMiyim = AdKarsilastirma.ayniKisi(kullaniciAdi, ad)
                            val etiket = roller.getOrElse(idx) { "${idx + 1}. Hakem" }
                            val cift = gorunenSira % 2 == 0
                            gorunenSira++

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(DudukDimens.listRowCompactHeight)
                                    .background(
                                        when {
                                            benMiyim -> DudukHltvColors.BrandBlue.copy(alpha = 0.22f)
                                            cift -> DudukHltvColors.RowEven
                                            else -> DudukHltvColors.RowOdd
                                        },
                                    )
                                    .then(
                                        if (hakemSecildiginde != null) {
                                            Modifier.clickable { hakemSecildiginde(ad) }
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    HltvRozet(
                                        metin = "#${idx + 1}",
                                        zeminRengi = if (benMiyim) DudukHltvColors.BrandBlue else DudukHltvColors.SurfaceLevel3,
                                        metinRengi = DudukHltvColors.TextPureWhite,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = etiket,
                                        fontSize = 12.sp,
                                        color = DudukHltvColors.TextSecondary,
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = ad,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (benMiyim) DudukHltvColors.LinkCyan else DudukHltvColors.TextPureWhite,
                                    )
                                    if (benMiyim) {
                                        Spacer(Modifier.width(6.dp))
                                        HltvRozet(
                                            metin = "SİZ",
                                            zeminRengi = DudukHltvColors.BrandBlue,
                                            metinRengi = DudukHltvColors.TextPureWhite,
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = DudukHltvColors.BorderLevel1)
                        }
                    }
                }
            }
        }

        // Masa Görevlileri Tablosu
        HltvBolumBasligi("MASA GÖREVLİLERİ (${mac.masa.size})")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DudukShape.Small,
            color = DudukHltvColors.SurfaceLevel1,
            border = BorderStroke(1.dp, DudukHltvColors.BorderLevel1),
        ) {
            if (mac.masa.isEmpty()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Masa görevlisi kaydı bu maçta boş",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DudukHltvColors.TextPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "assignr masa görevlisi listesinde bu maç için kayıt bulunmuyor.",
                        fontSize = 12.sp,
                        color = DudukHltvColors.TextSecondary,
                    )
                }
            } else {
                Column {
                    mac.masa.forEachIndexed { idx, ad ->
                        val benMiyim = AdKarsilastirma.ayniKisi(kullaniciAdi, ad)
                        val cift = idx % 2 == 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(DudukDimens.listRowCompactHeight)
                                .background(
                                    when {
                                        benMiyim -> DudukHltvColors.BrandBlue.copy(alpha = 0.22f)
                                        cift -> DudukHltvColors.RowEven
                                        else -> DudukHltvColors.RowOdd
                                    },
                                )
                                .then(
                                    if (hakemSecildiginde != null) {
                                        Modifier.clickable { hakemSecildiginde(ad) }
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                HltvRozet(
                                    metin = "M${idx + 1}",
                                    zeminRengi = if (benMiyim) DudukHltvColors.BrandBlue else DudukHltvColors.SurfaceLevel3,
                                    metinRengi = DudukHltvColors.TextPureWhite,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${idx + 1}. Masa Görevlisi",
                                    fontSize = 12.sp,
                                    color = DudukHltvColors.TextSecondary,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = ad,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (benMiyim) DudukHltvColors.LinkCyan else DudukHltvColors.TextPrimary,
                                )
                                if (benMiyim) {
                                    Spacer(Modifier.width(6.dp))
                                    HltvRozet(
                                        metin = "SİZ",
                                        zeminRengi = DudukHltvColors.BrandBlue,
                                        metinRengi = DudukHltvColors.TextPureWhite,
                                    )
                                }
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = DudukHltvColors.BorderLevel1)
                    }
                }
            }
        }

        // Görev Ücret Kalemi Özeti
        if (ilgiliKalem != null) {
            HltvBolumBasligi("TARİFE & GÖREV ÜCRETİ BİLGİSİ")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = DudukShape.Small,
                color = DudukHltvColors.SurfaceLevel1,
                border = BorderStroke(1.dp, DudukHltvColors.BorderLevel1),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ilgiliKalem.baslik,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = DudukHltvColors.TextPrimary,
                        )
                        Text(
                            text = ilgiliKalem.aciklama,
                            fontSize = 11.sp,
                            color = DudukHltvColors.TextSecondary,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    HltvRozet(
                        metin = ilgiliKalem.tutarTl?.let { "$it TL" } ?: "Ücret tanımsız",
                        zeminRengi = if (ilgiliKalem.tanimsiz) DudukHltvColors.LossBarRed else DudukHltvColors.AccentBlue,
                        metinRengi = DudukHltvColors.TextPureWhite,
                    )
                }
            }
        }

        HltvEylemDugmesi(
            modifier = Modifier.fillMaxWidth(),
            etiket = "Görevli Ekibini & Maç Bilgisini Paylaş",
            ikon = Icons.Outlined.Share,
            birincil = false,
            tiklandiginda = paylas,
        )
    }
}

// ---------------------------------------------------------------------------
// Sekme 3: Skor/Puan (HLTV Stats / Groups karşılığı)
// ---------------------------------------------------------------------------
@Composable
private fun MacSkorPuanSekmesiIcerigi(
    mac: ArsivMaci,
    evSirasi: TbfPuanSatiri?,
    depSirasi: TbfPuanSatiri?,
    takimSecildiginde: ((String) -> Unit)? = null,
) {
    val skor = mac.skor
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Skor Özeti Kartı
        HltvBolumBasligi("MAÇ SKORU & İSTATİSTİK DURUMU")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DudukShape.Small,
            color = DudukHltvColors.SurfaceLevel1,
            border = BorderStroke(1.dp, DudukHltvColors.BorderLevel1),
        ) {
            if (skor == null) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Henüz skor kaydı girilmedi",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DudukHltvColors.TextPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Maç tamamlandıktan sonra ankarabasket.org.tr veya TBF yerel lig servisi üzerinden final skoru otomatik senkronize edilir.",
                        fontSize = 12.sp,
                        color = DudukHltvColors.TextSecondary,
                    )
                }
            } else {
                val fark = abs(skor.ev - skor.deplasman)
                val kazanan = when {
                    skor.ev > skor.deplasman -> mac.teamA
                    skor.deplasman > skor.ev -> mac.teamB
                    else -> "Berabere"
                }
                Column {
                    HltvTabloBilgiSatiri(
                        etiket = "Final Skoru",
                        deger = "${mac.teamA} ${skor.ev} – ${skor.deplasman} ${mac.teamB}",
                        ciftSira = true,
                        vurgulu = true,
                    )
                    HltvTabloBilgiSatiri(
                        etiket = "Kazanan / Fark",
                        deger = "$kazanan (+$fark sayı)",
                        ciftSira = false,
                    )
                    HltvTabloBilgiSatiri(
                        etiket = "Durum / Kaynak",
                        deger = (if (skor.hukmen) "Hükmen Sonuç" else "Normal Süre Sonucu") + " · Kaynak: ${skor.kaynak}",
                        ciftSira = true,
                    )
                    if (skor.zaman.isNotBlank()) {
                        HltvTabloBilgiSatiri(
                            etiket = "Skor Kayıt Zamanı",
                            deger = com.flugel.duduk.domain.ZamanBicimi.kisa(skor.zaman),
                            ciftSira = false,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DudukHltvColors.SurfaceLevel2)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = DudukHltvColors.TextSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "TBF yerel lig API'sinde çeyrek kırılımı (Q1–Q4) ve oyuncu istatistiği (box score) yayımlanmamaktadır.",
                            fontSize = 11.sp,
                            color = DudukHltvColors.TextSecondary,
                        )
                    }
                }
            }
        }

        // Takım Puan Durumu Karşılaştırması
        HltvBolumBasligi("TBF GRUP PUAN DURUMU KARŞILAŞTIRMASI")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DudukShape.Small,
            color = DudukHltvColors.SurfaceLevel1,
            border = BorderStroke(1.dp, DudukHltvColors.BorderLevel1),
        ) {
            if (evSirasi == null && depSirasi == null) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Puan tablosu kaydı bulunamadı",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DudukHltvColors.TextPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Bu maçın ligi için TBF puan durumu eşleşmesi yok (OKUL, AGL, ABL, AA veya henüz TBF'de açılmamış grup).",
                        fontSize = 12.sp,
                        color = DudukHltvColors.TextSecondary,
                    )
                }
            } else {
                Column {
                    // Tablo Üst Başlığı
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DudukHltvColors.SurfaceLevel2)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = mac.teamA,
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (takimSecildiginde != null && mac.teamA.isNotBlank()) {
                                        Modifier.clickable { takimSecildiginde(mac.teamA) }
                                    } else {
                                        Modifier
                                    },
                                ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DudukHltvColors.HomeSideBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "İSTATİSTİK",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DudukHltvColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        Text(
                            text = mac.teamB,
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (takimSecildiginde != null && mac.teamB.isNotBlank()) {
                                        Modifier.clickable { takimSecildiginde(mac.teamB) }
                                    } else {
                                        Modifier
                                    },
                                ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DudukHltvColors.AwaySideGold,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = DudukHltvColors.BorderLevel1)

                    val karsilastirmaSatirlari = listOf(
                        Triple(
                            evSirasi?.let { "#${it.sira}" } ?: "—",
                            "Grup Sırası",
                            depSirasi?.let { "#${it.sira}" } ?: "—",
                        ),
                        Triple(
                            evSirasi?.let { "${it.puan} P" } ?: "—",
                            "Puan",
                            depSirasi?.let { "${it.puan} P" } ?: "—",
                        ),
                        Triple(
                            evSirasi?.let { "${it.o} (${it.g}G / ${it.m}M)" } ?: "—",
                            "Oynanan (G/M)",
                            depSirasi?.let { "${it.o} (${it.g}G / ${it.m}M)" } ?: "—",
                        ),
                        Triple(
                            evSirasi?.let { if (it.o > 0) "%${(it.g * 100) / it.o}" else "—" } ?: "—",
                            "Galibiyet %",
                            depSirasi?.let { if (it.o > 0) "%${(it.g * 100) / it.o}" else "—" } ?: "—",
                        ),
                        Triple(
                            evSirasi?.let {
                                val mb = if (it.o > 0) String.format(Locale.US, "%.1f", it.a.toDouble() / it.o) else "-"
                                "${it.a} ($mb)"
                            } ?: "—",
                            "Atılan Sayı (MB)",
                            depSirasi?.let {
                                val mb = if (it.o > 0) String.format(Locale.US, "%.1f", it.a.toDouble() / it.o) else "-"
                                "${it.a} ($mb)"
                            } ?: "—",
                        ),
                        Triple(
                            evSirasi?.let {
                                val mb = if (it.o > 0) String.format(Locale.US, "%.1f", it.y.toDouble() / it.o) else "-"
                                "${it.y} ($mb)"
                            } ?: "—",
                            "Yenen Sayı (MB)",
                            depSirasi?.let {
                                val mb = if (it.o > 0) String.format(Locale.US, "%.1f", it.y.toDouble() / it.o) else "-"
                                "${it.y} ($mb)"
                            } ?: "—",
                        ),
                        Triple(
                            evSirasi?.let { if (it.averaj >= 0) "+${it.averaj}" else "${it.averaj}" } ?: "—",
                            "Averaj",
                            depSirasi?.let { if (it.averaj >= 0) "+${it.averaj}" else "${it.averaj}" } ?: "—",
                        ),
                    )

                    karsilastirmaSatirlari.forEachIndexed { idx, (sol, orta, sag) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(DudukDimens.listRowCompactHeight)
                                .background(if (idx % 2 == 0) DudukHltvColors.RowEven else DudukHltvColors.RowOdd)
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = sol,
                                modifier = Modifier.weight(1f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = DudukHltvColors.TextPureWhite,
                            )
                            Text(
                                text = orta,
                                fontSize = 11.sp,
                                color = DudukHltvColors.TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = sag,
                                modifier = Modifier.weight(1f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = DudukHltvColors.TextPureWhite,
                                textAlign = TextAlign.End,
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = DudukHltvColors.BorderLevel1)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sekme 4: Salon (HLTV Stream / Mekan & Ulaşım karşılığı)
// ---------------------------------------------------------------------------
@Composable
private fun MacSalonSekmesiIcerigi(
    mac: ArsivMaci,
    salon: Salon?,
    haritadaAc: () -> Unit,
    webHaritadaAc: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HltvBolumBasligi("SALON & KONUM BİLGİLERİ")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DudukShape.Small,
            color = DudukHltvColors.SurfaceLevel1,
            border = BorderStroke(1.dp, DudukHltvColors.BorderLevel1),
        ) {
            Column {
                HltvTabloBilgiSatiri(
                    etiket = "Atama Salonu",
                    deger = mac.hall.ifBlank { "Belirtilmedi" },
                    ciftSira = true,
                    vurgulu = true,
                )
                HltvTabloBilgiSatiri(
                    etiket = "Katalog Eşleşmesi",
                    deger = salon?.name ?: "Doğrudan isim araması",
                    ciftSira = false,
                )
                HltvTabloBilgiSatiri(
                    etiket = "GPS Koordinatı",
                    deger = if (salon?.lat != null && salon.lng != null) {
                        "${salon.lat}, ${salon.lng}"
                    } else {
                        "Katalogda koordinat yok (isimle aranır)"
                    },
                    ciftSira = true,
                )
                if (!salon?.aliases.isNullOrEmpty()) {
                    HltvTabloBilgiSatiri(
                        etiket = "Bilinen Kısa Adlar",
                        deger = salon!!.aliases.joinToString(", "),
                        ciftSira = false,
                    )
                }

                if (mac.hall.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = haritadaAc,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(DudukDimens.buttonHeight),
                            shape = DudukShape.Small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DudukHltvColors.AccentBlue,
                                contentColor = DudukHltvColors.TextPureWhite,
                            ),
                        ) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Haritada Aç", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = webHaritadaAc,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp),
                            shape = DudukShape.Small,
                            border = BorderStroke(1.dp, DudukHltvColors.BorderLevel2),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DudukHltvColors.TextPrimary),
                        ) {
                            Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Google Haritalar (Web) ile Aç", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        // HLTV Stream sekmesi dürüst yayın durumu karşılığı
        HltvBolumBasligi("YAYIN AKIŞI (STREAM)")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DudukShape.Small,
            color = DudukHltvColors.SurfaceLevel1,
            border = BorderStroke(1.dp, DudukHltvColors.BorderLevel1),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Canlı yayın bağlantısı bulunmuyor",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = DudukHltvColors.TextPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Ankara yerel lig ve okul sporları maçlarında TBF / ankarabasket üzerinden canlı video yayın akışı sağlanmamaktadır.",
                    fontSize = 12.sp,
                    color = DudukHltvColors.TextSecondary,
                )
            }
        }
    }
}

// ===========================================================================
// 3) AyarlarScreen — iPhone Ayarlar Tarzı Gruplu Cam Kartlar & Animasyonlar
// ===========================================================================
@Composable
fun AyarlarScreen(
    ayarlar: KullaniciAyarlari,
    gecmisDegisiklikler: List<Degisiklik>,
    hakemAdiKaydet: (String, String) -> Unit,
    sunucuKaydet: (String, String, String) -> Unit,
    bildirimTercihleriKaydet: (Boolean, Boolean, Boolean) -> Unit,
    bildirimTesti: suspend () -> String,
    geriDon: () -> Unit,
    modifier: Modifier = Modifier,
    ustCubukGoster: Boolean = false,
    icerikUstBosluk: Dp = if (ustCubukGoster) 0.dp else LocalDudukIcerikBoslugu.current.calculateTopPadding(),
    icerikAltBosluk: Dp = LocalDudukIcerikBoslugu.current.calculateBottomPadding(),
    degisiklikSecildiginde: ((Degisiklik) -> Unit)? = null,
    bildirimTurleriKaydet: (gorev: Boolean, degisiklik: Boolean, sonuc: Boolean) -> Unit = { _, _, _ -> },
    hatirlatmaZamaniKaydet: (Int) -> Unit = {},
    vurguRengiKaydet: (VurguRengi) -> Unit = {},
    animasyonlariAzaltKaydet: (Boolean) -> Unit = {},
    veriYenilemeSikligiKaydet: (Int) -> Unit = {},
    sabahHatirlatmaKaydet: (acik: Boolean, saat: Int, dakika: Int) -> Unit = { _, _, _ -> },
    acilisEkraniKaydet: (String) -> Unit = {},
    hedefleriKaydet: (Int?, Int?) -> Unit = { _, _ -> },
    notluMacSayisi: Int = 0,
    tumRaporlariDisaAktar: () -> Unit = {},
    favorileriSifirla: () -> Unit = {},
    arsivDisaAktarTiklandiginda: (() -> Unit)? = null,
    arsivIceAktarTiklandiginda: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var testSuruyor by remember { mutableStateOf(false) }
    var testSonucu by remember { mutableStateOf<String?>(null) }
    val testiBaslat: () -> Unit = {
        kapsam.launch {
            testSuruyor = true
            try { testSonucu = bildirimTesti() }
            finally { testSuruyor = false }
        }
    }
    val izinIste = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { izin ->
        if (izin) testiBaslat()
        else testSonucu = "Bildirim izni verilmedi. Android bildirim ayarlarını açabilirsiniz."
    }
    var hakemAdi by remember(ayarlar.hakemAdi) { mutableStateOf(ayarlar.hakemAdi) }
    var alternatifler by remember(ayarlar.hakemAdiAlternatifleri) {
        mutableStateOf(ayarlar.hakemAdiAlternatifleri.joinToString("\n"))
    }
    var cfUrl by remember(ayarlar.cloudflareUrl) { mutableStateOf(ayarlar.cloudflareUrl) }
    var tsUrl by remember(ayarlar.tailscaleUrl) { mutableStateOf(ayarlar.tailscaleUrl) }
    var anahtar by remember(ayarlar.sunucuAnahtari) { mutableStateOf(ayarlar.sunucuAnahtari) }
    var bildirimAcik by remember(ayarlar.bildirimAcik) { mutableStateOf(ayarlar.bildirimAcik) }
    var birGunOnce by remember(ayarlar.hatirlatma1GunOnce) { mutableStateOf(ayarlar.hatirlatma1GunOnce) }
    var ikiSaatOnce by remember(ayarlar.hatirlatma2SaatOnce) { mutableStateOf(ayarlar.hatirlatma2SaatOnce) }
    var sabahAcik by remember(ayarlar.hatirlatmaMacGunuSabah) { mutableStateOf(ayarlar.hatirlatmaMacGunuSabah) }
    var sabahSaati by remember(ayarlar.hatirlatmaSabahSaat, ayarlar.hatirlatmaSabahDakika) {
        mutableStateOf(ayarlar.hatirlatmaSabahSaat to ayarlar.hatirlatmaSabahDakika)
    }
    var bildirimGorev by remember(ayarlar.bildirimTurGorev) { mutableStateOf(ayarlar.bildirimTurGorev) }
    var bildirimDegisiklik by remember(ayarlar.bildirimTurDegisiklik) { mutableStateOf(ayarlar.bildirimTurDegisiklik) }
    var bildirimSonuc by remember(ayarlar.bildirimTurSonuc) { mutableStateOf(ayarlar.bildirimTurSonuc) }
    var hatirlatmaZamaniDk by remember(ayarlar.hatirlatmaZamaniDk) { mutableIntStateOf(ayarlar.hatirlatmaZamaniDk) }
    var seciliVurguRengi by remember(ayarlar.vurguRengi) { mutableStateOf(ayarlar.vurguRengi) }
    var animasyonAzalt by remember(ayarlar.animasyonlariAzalt) { mutableStateOf(ayarlar.animasyonlariAzalt) }
    var yenilemeDakika by remember(ayarlar.veriYenilemeDakika) { mutableIntStateOf(ayarlar.veriYenilemeDakika) }

    var adKaydedildiBilgisi by remember { mutableStateOf(false) }
    var sunucuKaydedildiBilgisi by remember { mutableStateOf(false) }
    var sunucuBolumuAcik by rememberSaveable { mutableStateOf(false) }
    var lisanslarAcik by rememberSaveable { mutableStateOf(false) }
    var safBilgiMesaji by remember { mutableStateOf<String?>(null) }

    val surumBilgisi = remember(context) { uygulamaSurumBilgisi(context) }

    val ustAnimasyonAcik = LocalDudukAnimasyonAcik.current
    CompositionLocalProvider(LocalDudukAnimasyonAcik provides (ustAnimasyonAcik && !animasyonAzalt)) {
        val animasyonAcik = rememberAnimasyonlarAcikMi()
        val aktifVurguColor by animateColorAsState(
            targetValue = seciliVurguRengi.temaRengi(),
            animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_ORTA_MS) else snap(),
            label = "ayarVurguRenk",
        )

        val textFieldRenkleri = OutlinedTextFieldDefaults.colors(
            focusedTextColor = DudukHltvColors.TextPureWhite,
            unfocusedTextColor = DudukHltvColors.TextPrimary,
            focusedContainerColor = DudukHltvColors.RowOdd,
            unfocusedContainerColor = DudukHltvColors.RowOdd,
            focusedBorderColor = aktifVurguColor,
            unfocusedBorderColor = DudukHltvColors.BorderLevel2,
            focusedLabelColor = DudukHltvColors.LinkCyan,
            unfocusedLabelColor = DudukHltvColors.TextSecondary,
            cursorColor = aktifVurguColor,
        )

        val switchRenkleri = SwitchDefaults.colors(
            checkedThumbColor = DudukHltvColors.TextPureWhite,
            checkedTrackColor = aktifVurguColor,
            uncheckedThumbColor = DudukHltvColors.TextPrimary,
            uncheckedTrackColor = DudukHltvColors.SurfaceLevel3,
            uncheckedBorderColor = DudukHltvColors.BorderLevel3,
        )

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(DudukHltvColors.BgPrimary)
                .then(if (ustCubukGoster) Modifier.statusBarsPadding() else Modifier),
        ) {
            if (ustCubukGoster) {
                HltvDetayUstCubugu(
                    baslik = "Ayarlar",
                    geriDon = geriDon,
                    sagIkonlar = {
                        IconButton(
                            onClick = {
                                hakemAdiKaydet(hakemAdi, alternatifler)
                                sunucuKaydet(cfUrl, tsUrl, anahtar)
                                adKaydedildiBilgisi = true
                                sunucuKaydedildiBilgisi = true
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .basmaOlcegi(),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Save,
                                contentDescription = "Tümünü Kaydet",
                                tint = DudukHltvColors.LinkCyan,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                )
            }

            val listeDurumu = rememberLazyListState()
            DudukKaydirmaIzleyici(listeDurumu)

            LazyColumn(
                state = listeDurumu,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = icerikUstBosluk + DudukSpacing.lg,
                    bottom = icerikAltBosluk + DudukSpacing.xl,
                    start = DudukSpacing.xl,
                    end = DudukSpacing.xl,
                ),
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.xl),
            ) {
                // 0) Üst Profil & Durum Cam Kartı (iPhone Ayarlar üst kimlik kartı)
                item(key = "ayar_profil_ozet") {
                    AyarProfilOzetKarti(
                        hakemAdi = hakemAdi.ifBlank { ayarlar.hakemAdi },
                        sezon = ayarlar.sezon,
                        sonSenkronMs = ayarlar.sonSenkronZamaniMs,
                        sonKaynak = ayarlar.sonKaynakAdi,
                        vurguRengi = seciliVurguRengi,
                        aktifVurguColor = aktifVurguColor,
                        modifier = Modifier
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "ayar_profil_ozet", indeks = 0),
                    )
                }

                item(key = "ayar_bildirim_testi") {
                    AyarCamBolumu(baslik = "TELEFON BİLDİRİM TESTİ", dipnot = null) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(DudukSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                        ) {
                            Text(
                                "Sunucudan deneme mesajı alınır ve bu telefonda bildirim gösterilir.",
                                color = DudukHltvColors.TextSecondary,
                                fontSize = 12.sp,
                            )
                            Button(
                                enabled = !testSuruyor,
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        izinIste.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else testiBaslat()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = aktifVurguColor),
                            ) {
                                Text(if (testSuruyor) "Sunucuya bağlanılıyor…" else "Sunucudan test bildirimi al")
                            }
                            testSonucu?.let {
                                Text(it, color = DudukHltvColors.TextSecondary, fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                                )
                            }) { Text("Android bildirim ayarlarını aç") }
                        }
                    }
                }

                // 1) Hakem Kimliği & Alternatif Yazımlar
                item(key = "ayar_grup_kimlik") {
                    AyarCamBolumu(
                        baslik = "HAKEM KİMLİĞİ (ASSIGNR EŞLEŞMESİ)",
                        dipnot = "assignr eşleştirmesinde küçük yazım, Türkçe karakter ve soyad varyasyonları zaten tolere edilir.",
                        modifier = Modifier
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "ayar_grup_kimlik", indeks = 1),
                    ) {
                        AyarSatirBasligi(
                            ikon = Icons.Outlined.Badge,
                            ikonZemini = aktifVurguColor,
                            baslik = "Hakem Adı",
                            aciklama = "Atama listelerinde eşleştirilecek tam ad soyad",
                            sagRozet = "Sezon ${ayarlar.sezon}",
                        )
                        Column(
                            modifier = Modifier.padding(
                                start = DudukSpacing.lg,
                                end = DudukSpacing.lg,
                                bottom = DudukSpacing.lg,
                            ),
                        ) {
                            OutlinedTextField(
                                value = hakemAdi,
                                onValueChange = {
                                    hakemAdi = it
                                    adKaydedildiBilgisi = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Ad Soyad (BÜYÜK HARF)") },
                                singleLine = true,
                                colors = textFieldRenkleri,
                            )
                        }

                        AyarIcAyirici()

                        AyarSatirBasligi(
                            ikon = Icons.Outlined.Person,
                            ikonZemini = DudukHltvColors.LinkCyan,
                            baslik = "Alternatif Yazımlar (Takma Adlar)",
                            aciklama = "Ör. AHMET GÖKALP AKSU — her satıra bir yazım girin",
                        )
                        Column(
                            modifier = Modifier.padding(
                                start = DudukSpacing.lg,
                                end = DudukSpacing.lg,
                                bottom = DudukSpacing.lg,
                            ),
                        ) {
                            OutlinedTextField(
                                value = alternatifler,
                                onValueChange = {
                                    alternatifler = it
                                    adKaydedildiBilgisi = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Alternatif yazımlar (her satıra bir)") },
                                minLines = 2,
                                colors = textFieldRenkleri,
                            )
                        }

                        AyarIcAyirici(baslangicBoslugu = 0.dp)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DudukHltvColors.SurfaceLevel2.copy(alpha = 0.35f))
                                .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AnimatedVisibility(
                                visible = adKaydedildiBilgisi,
                                enter = if (animasyonAcik) fadeIn(tween(DudukHareket.SURE_HIZLI_MS)) else fadeIn(snap()),
                                exit = if (animasyonAcik) fadeOut(tween(DudukHareket.SURE_HIZLI_MS)) else fadeOut(snap()),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = DudukHltvColors.WinBarGreen,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(DudukSpacing.xs))
                                    Text(
                                        text = "Hakem adı kaydedildi",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DudukHltvColors.WinBarGreen,
                                    )
                                }
                            }
                            if (!adKaydedildiBilgisi) {
                                Text(
                                    text = "Toleranslı eşleştirme etkin",
                                    fontSize = 11.sp,
                                    color = DudukHltvColors.TextSecondary,
                                )
                            }

                            Button(
                                onClick = {
                                    hakemAdiKaydet(hakemAdi, alternatifler)
                                    adKaydedildiBilgisi = true
                                },
                                modifier = Modifier.basmaOlcegi(),
                                shape = DudukShape.Small,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = aktifVurguColor,
                                    contentColor = DudukHltvColors.TextPureWhite,
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Adı Kaydet", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // 2) Bildirimler, Türler ve Hatırlatma Zamanı
                item(key = "ayar_grup_bildirim") {
                    AyarCamBolumu(
                        baslik = "BİLDİRİMLER VE HATIRLATMALAR",
                        dipnot = "Hatırlatmalar yalnız görevli olduğunuz yaklaşan maçlar için yerel olarak planlanır. Tür ve özel dakika filtreleri bildirim işçisiyle entegre edildikçe uygulanır.",
                        modifier = Modifier
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "ayar_grup_bildirim", indeks = 2),
                    ) {
                        AyarSwitchSatiri(
                            ikon = Icons.Outlined.Notifications,
                            ikonZemini = DudukHltvColors.LiveBadgeBg,
                            baslik = "Bildirimleri Etkinleştir",
                            altAciklama = "Tüm maç, atama ve skor bildirimleri için ana anahtar",
                            secili = bildirimAcik,
                            switchRenkleri = switchRenkleri,
                            degistiginde = {
                                bildirimAcik = it
                                bildirimTercihleriKaydet(bildirimAcik, birGunOnce, ikiSaatOnce)
                            },
                        )

                        AnimatedVisibility(
                            visible = bildirimAcik,
                            enter = if (animasyonAcik) {
                                expandVertically(tween(DudukHareket.SURE_ORTA_MS, easing = DudukHareket.EgriIos)) +
                                    fadeIn(tween(DudukHareket.SURE_ORTA_MS))
                            } else {
                                fadeIn(snap())
                            },
                            exit = if (animasyonAcik) {
                                shrinkVertically(tween(DudukHareket.SURE_HIZLI_MS, easing = DudukHareket.EgriCikis)) +
                                    fadeOut(tween(DudukHareket.SURE_HIZLI_MS))
                            } else {
                                fadeOut(snap())
                            },
                        ) {
                            Column {
                                AyarIcAyirici()
                                AyarSwitchSatiri(
                                    ikon = Icons.Outlined.NotificationsActive,
                                    ikonZemini = DudukHltvColors.WinBarGreen,
                                    baslik = "Görev ve Yeni Hafta",
                                    altAciklama = "Yeni hafta listeleri ve yeni atanan maçlar",
                                    secili = bildirimGorev,
                                    switchRenkleri = switchRenkleri,
                                    degistiginde = {
                                        bildirimGorev = it
                                        bildirimTurleriKaydet(bildirimGorev, bildirimDegisiklik, bildirimSonuc)
                                    },
                                )
                                AyarIcAyirici()
                                AyarSwitchSatiri(
                                    ikon = Icons.Outlined.SwapHoriz,
                                    ikonZemini = DudukHltvColors.MajorBadgeBg,
                                    baslik = "Maç Değişikliği ve İptal",
                                    altAciklama = "Saat, salon, hakem değişikliği veya ertelemeler",
                                    secili = bildirimDegisiklik,
                                    switchRenkleri = switchRenkleri,
                                    degistiginde = {
                                        bildirimDegisiklik = it
                                        bildirimTurleriKaydet(bildirimGorev, bildirimDegisiklik, bildirimSonuc)
                                    },
                                )
                                AyarIcAyirici()
                                AyarSwitchSatiri(
                                    ikon = Icons.Outlined.Leaderboard,
                                    ikonZemini = DudukHltvColors.AccentBlue,
                                    baslik = "Skor ve Maç Sonucu",
                                    altAciklama = "Görevli olduğunuz maçlara girilen kesin skorlar",
                                    secili = bildirimSonuc,
                                    switchRenkleri = switchRenkleri,
                                    degistiginde = {
                                        bildirimSonuc = it
                                        bildirimTurleriKaydet(bildirimGorev, bildirimDegisiklik, bildirimSonuc)
                                    },
                                )
                                AyarIcAyirici()
                                AyarSwitchSatiri(
                                    ikon = Icons.Outlined.CalendarMonth,
                                    ikonZemini = DudukHltvColors.RankGold,
                                    baslik = "Maçtan 1 Gün Önce Hatırlat",
                                    altAciklama = "Görevli olduğunuz maçtan ~24 saat önce hatırlatma",
                                    secili = birGunOnce,
                                    switchRenkleri = switchRenkleri,
                                    degistiginde = {
                                        birGunOnce = it
                                        bildirimTercihleriKaydet(bildirimAcik, birGunOnce, ikiSaatOnce)
                                    },
                                )
                                AyarIcAyirici()
                                AyarSwitchSatiri(
                                    ikon = Icons.Outlined.AccessTime,
                                    ikonZemini = DudukHltvColors.HomeSideBlue,
                                    baslik = "Maçtan 2 Saat Önce Hatırlat",
                                    altAciklama = "Maç saatine 2 saat kala salon ve hazırlık uyarısı",
                                    secili = ikiSaatOnce,
                                    switchRenkleri = switchRenkleri,
                                    degistiginde = {
                                        ikiSaatOnce = it
                                        bildirimTercihleriKaydet(bildirimAcik, birGunOnce, ikiSaatOnce)
                                    },
                                )
                                AyarIcAyirici()
                                // v0.4.0: maç günü sabah hatırlatması (bildirim lane'i, Gemini 4 Neon)
                                AyarSwitchSatiri(
                                    ikon = Icons.Outlined.WbSunny,
                                    ikonZemini = DudukHltvColors.FeaturedGold,
                                    baslik = "Maç Günü Sabah Hatırlat",
                                    altAciklama = "Görev günü sabahı günün maçlarını özetleyen bildirim (sessiz saat 23:00–07:00)",
                                    secili = sabahAcik,
                                    switchRenkleri = switchRenkleri,
                                    degistiginde = {
                                        sabahAcik = it
                                        sabahHatirlatmaKaydet(sabahAcik, sabahSaati.first, sabahSaati.second)
                                    },
                                )
                                if (sabahAcik) {
                                    AyarSecenekSatiri(
                                        ikon = Icons.Outlined.Schedule,
                                        ikonZemini = DudukHltvColors.FeaturedGold,
                                        baslik = "Sabah Hatırlatma Saati",
                                        altAciklama = "Maç günü bildiriminin geleceği saat",
                                        secenekler = KullaniciAyarlari.SABAH_HATIRLATMA_SECENEKLERI,
                                        seciliDeger = sabahSaati,
                                        etiketUretici = { (s, d) -> "%02d:%02d".format(s, d) },
                                        vurguRengi = aktifVurguColor,
                                        animasyonAcik = animasyonAcik,
                                        secildi = { secim ->
                                            sabahSaati = secim
                                            sabahHatirlatmaKaydet(true, secim.first, secim.second)
                                        },
                                    )
                                }
                                AyarIcAyirici()
                                AyarSecenekSatiri(
                                    ikon = Icons.Outlined.Schedule,
                                    ikonZemini = DudukHltvColors.LinkCyan,
                                    baslik = "Özel Hatırlatma Zamanı",
                                    altAciklama = "Maç başlangıcından önce ek hatırlatma süresi",
                                    secenekler = KullaniciAyarlari.HATIRLATMA_ZAMANI_SECENEKLERI,
                                    seciliDeger = hatirlatmaZamaniDk,
                                    etiketUretici = { "$it dk" },
                                    vurguRengi = aktifVurguColor,
                                    animasyonAcik = animasyonAcik,
                                    secildi = { dk ->
                                        hatirlatmaZamaniDk = dk
                                        hatirlatmaZamaniKaydet(dk)
                                    },
                                )
                                AyarGecikmeliEtkiNotu("Özel süre kaydedilir; şu an bildirimler 1 gün önce, 2 saat önce ve maç günü sabahı seçeneklerine göre gelir.")
                            }
                        }
                    }
                }

                // 3) Görünüm ve Erişilebilirlik
                item(key = "ayar_grup_gorunum") {
                    AyarCamBolumu(
                        baslik = "GÖRÜNÜM VE ERİŞİLEBİLİRLİK",
                        dipnot = "HLTV koyu paleti sabit kullanılır. Seçilen vurgu rengi şimdilik yalnızca Ayarlar ekranında uygulanır.",
                        modifier = Modifier
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "ayar_grup_gorunum", indeks = 3),
                    ) {
                        AyarVurguRengiSatiri(
                            seciliRenk = seciliVurguRengi,
                            animasyonAcik = animasyonAcik,
                            renkSecildi = { yeniRenk ->
                                seciliVurguRengi = yeniRenk
                                vurguRengiKaydet(yeniRenk)
                            },
                        )
                        AyarGecikmeliEtkiNotu("Animasyon tercihi hemen uygulanır; vurgu rengi şimdilik ayarlar ekranında kullanılır.")
                        AyarIcAyirici()
                        AyarSwitchSatiri(
                            ikon = Icons.Outlined.Animation,
                            ikonZemini = DudukHltvColors.SurfaceLevel3,
                            baslik = "Animasyonları Azalt",
                            altAciklama = "Kart giriş, yaylı basma ölçeği ve sekme kaymalarını sadeleştir",
                            secili = animasyonAzalt,
                            switchRenkleri = switchRenkleri,
                            degistiginde = {
                                animasyonAzalt = it
                                animasyonlariAzaltKaydet(it)
                            },
                        )
                    }
                }

                // 4) Veri Yenileme ve Sunucu Ayarları
                item(key = "ayar_grup_veri_sunucu") {
                    AyarCamBolumu(
                        baslik = "VERİ YENİLEME VE SUNUCU",
                        dipnot = "Bağlantı sırası: 1. Cloudflare → 2. Tailscale → 3. Doğrudan açık kaynaklar. Adresler boşsa doğrudan kaynaklardan çalışır.",
                        modifier = Modifier
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "ayar_grup_veri_sunucu", indeks = 4),
                    ) {
                        AyarSecenekSatiri(
                            ikon = Icons.Outlined.Sync,
                            ikonZemini = DudukHltvColors.WinBarGreen,
                            baslik = "Veri Yenileme Sıklığı",
                            altAciklama = "Uygulama açıkken otomatik yenileme aralığı",
                            secenekler = KullaniciAyarlari.YENILEME_SIKLIGI_SECENEKLERI_DK,
                            seciliDeger = yenilemeDakika,
                            etiketUretici = { dk -> if (dk == 0) "El ile" else "$dk dk" },
                            vurguRengi = aktifVurguColor,
                            animasyonAcik = animasyonAcik,
                            secildi = { dk ->
                                yenilemeDakika = dk
                                veriYenilemeSikligiKaydet(dk)
                            },
                        )

                        AyarIcAyirici()

                        val okAcisi by animateFloatAsState(
                            targetValue = if (sunucuBolumuAcik) 180f else 0f,
                            animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                            label = "sunucuOkAcisi",
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .dudukTiklanabilir { sunucuBolumuAcik = !sunucuBolumuAcik }
                                .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AyarIkonKaresi(
                                ikon = Icons.Outlined.Public,
                                zeminRengi = DudukHltvColors.AccentBlue,
                            )
                            Spacer(Modifier.width(DudukSpacing.lg))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sunucu ve Bağlantı Sırası",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DudukHltvColors.TextPureWhite,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (ayarlar.sonHataMesaji.isNotBlank()) {
                                        "Son uyarı: ${ayarlar.sonHataMesaji}"
                                    } else {
                                        "Kaynak: ${ayarlar.sonKaynakAdi.ifBlank { "Doğrudan" }}"
                                    },
                                    fontSize = 11.sp,
                                    color = if (ayarlar.sonHataMesaji.isNotBlank()) DudukHltvColors.AlertCoral else DudukHltvColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            HltvRozet(
                                metin = if (sunucuBolumuAcik) "Gizle" else "Düzenle",
                                zeminRengi = DudukHltvColors.SurfaceLevel2,
                                metinRengi = DudukHltvColors.LinkCyan,
                            )
                            Spacer(Modifier.width(DudukSpacing.xs))
                            Icon(
                                imageVector = Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = DudukHltvColors.TextSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = okAcisi },
                            )
                        }

                        AnimatedVisibility(
                            visible = sunucuBolumuAcik,
                            enter = if (animasyonAcik) {
                                expandVertically(tween(DudukHareket.SURE_ORTA_MS, easing = DudukHareket.EgriIos)) +
                                    fadeIn(tween(DudukHareket.SURE_ORTA_MS))
                            } else {
                                fadeIn(snap())
                            },
                            exit = if (animasyonAcik) {
                                shrinkVertically(tween(DudukHareket.SURE_HIZLI_MS, easing = DudukHareket.EgriCikis)) +
                                    fadeOut(tween(DudukHareket.SURE_HIZLI_MS))
                            } else {
                                fadeOut(snap())
                            },
                        ) {
                            Column {
                                AyarIcAyirici(baslangicBoslugu = 0.dp)
                                Column(
                                    modifier = Modifier.padding(DudukSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(DudukSpacing.base),
                                ) {
                                    OutlinedTextField(
                                        value = cfUrl,
                                        onValueChange = {
                                            cfUrl = it
                                            sunucuKaydedildiBilgisi = false
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("1. Cloudflare Adresi (https://...)") },
                                        placeholder = { Text(KullaniciAyarlari.VARSAYILAN_CLOUDFLARE_URL) },
                                        singleLine = true,
                                        colors = textFieldRenkleri,
                                    )
                                    OutlinedTextField(
                                        value = tsUrl,
                                        onValueChange = {
                                            tsUrl = it
                                            sunucuKaydedildiBilgisi = false
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("2. Tailscale Adresi (https://... veya http://...)") },
                                        placeholder = { Text(KullaniciAyarlari.VARSAYILAN_TAILSCALE_URL) },
                                        singleLine = true,
                                        colors = textFieldRenkleri,
                                    )
                                    OutlinedTextField(
                                        value = anahtar,
                                        onValueChange = {
                                            anahtar = it
                                            sunucuKaydedildiBilgisi = false
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Sunucu API Anahtarı (opsiyonel)") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        colors = textFieldRenkleri,
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (sunucuKaydedildiBilgisi) {
                                            Text(
                                                text = "Sunucu ayarları kaydedildi",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = DudukHltvColors.WinBarGreen,
                                            )
                                        } else {
                                            Text(
                                                text = senkronOzetiMetni(ayarlar.sonSenkronZamaniMs, ayarlar.sonKaynakAdi),
                                                fontSize = 11.sp,
                                                color = DudukHltvColors.TextSecondary,
                                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                sunucuKaydet(cfUrl, tsUrl, anahtar)
                                                sunucuKaydedildiBilgisi = true
                                            },
                                            modifier = Modifier.basmaOlcegi(),
                                            shape = DudukShape.Small,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = aktifVurguColor,
                                                contentColor = DudukHltvColors.TextPureWhite,
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        ) {
                                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Kaydet", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5) Arşiv Dışa / İçe Aktarma (SAF)
                item(key = "ayar_grup_arsiv") {
                    AyarCamBolumu(
                        baslik = "ARŞİV VE YEDEKLEME",
                        dipnot = "Yerel maç arşiviniz cihazda arsiv.json olarak saklanır. Dışa aktarma seçtiğiniz konuma JSON yedeği yazar; içe aktarma yedekteki maçları ekler, yerel kayıtları silmez.",
                        modifier = Modifier
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "ayar_grup_arsiv", indeks = 5),
                    ) {
                        val disaAktarEtkin = arsivDisaAktarTiklandiginda != null
                        AyarEylemSatiri(
                            ikon = Icons.Outlined.Upload,
                            ikonZemini = aktifVurguColor,
                            baslik = "Arşivi Dışa Aktar (JSON)",
                            altAciklama = "Tüm maç, hakem ve skor arşivini yedek dosyasına yaz",
                            sagEtiket = if (disaAktarEtkin) "SAF" else "Yakında",
                            etkin = disaAktarEtkin,
                            tiklandiginda = {
                                if (arsivDisaAktarTiklandiginda != null) {
                                    safBilgiMesaji = null
                                    arsivDisaAktarTiklandiginda()
                                }
                            },
                        )
                        AyarIcAyirici()
                        val iceAktarEtkin = arsivIceAktarTiklandiginda != null
                        AyarEylemSatiri(
                            ikon = Icons.Outlined.Download,
                            ikonZemini = DudukHltvColors.LinkCyan,
                            baslik = "Arşivi İçe Aktar (JSON)",
                            altAciklama = "Önceden yedeklenmiş arşiv dosyasından kayıtları yükle",
                            sagEtiket = if (iceAktarEtkin) "SAF" else "Yakında",
                            etkin = iceAktarEtkin,
                            tiklandiginda = {
                                if (arsivIceAktarTiklandiginda != null) {
                                    safBilgiMesaji = null
                                    arsivIceAktarTiklandiginda()
                                }
                            },
                        )

                        AnimatedVisibility(
                            visible = safBilgiMesaji != null,
                            enter = if (animasyonAcik) expandVertically() + fadeIn() else fadeIn(snap()),
                            exit = if (animasyonAcik) shrinkVertically() + fadeOut() else fadeOut(snap()),
                        ) {
                            Column {
                                AyarIcAyirici(baslangicBoslugu = 0.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DudukHltvColors.SelectedRowBg)
                                        .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = DudukHltvColors.LinkCyan,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(DudukSpacing.md))
                                    Text(
                                        text = safBilgiMesaji.orEmpty(),
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        color = DudukHltvColors.TextPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                // 6) Son Algılanan Değişiklikler
                item(key = "ayar_grup_degisiklikler") {
                    AyarCamBolumu(
                        baslik = "SON ALGILANAN DEĞİŞİKLİKLER (${gecmisDegisiklikler.size})",
                        dipnot = "İlk kurulumdan sonraki senkronizasyonlarda algılanan yeni atama, değişiklik ve skorlar burada listelenir.",
                        modifier = Modifier
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "ayar_grup_degisiklikler", indeks = 6),
                    ) {
                        if (gecmisDegisiklikler.isEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(DudukSpacing.lg),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AyarIkonKaresi(
                                    ikon = Icons.Outlined.History,
                                    zeminRengi = DudukHltvColors.SurfaceLevel3,
                                )
                                Spacer(Modifier.width(DudukSpacing.lg))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Henüz kaydedilmiş değişiklik yok",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DudukHltvColors.TextPrimary,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Yeni atama, saat değişikliği veya skor algılandığında burada görünecek.",
                                        fontSize = 11.sp,
                                        color = DudukHltvColors.TextSecondary,
                                    )
                                }
                            }
                        } else {
                            val gosterilen = gecmisDegisiklikler.take(20)
                            gosterilen.forEachIndexed { idx, d ->
                                val (etiket, renk) = when (d.tur) {
                                    DegisiklikTuru.YENI_HAFTA -> "HAFTA" to DudukHltvColors.AccentBlue
                                    DegisiklikTuru.YENI_ATAMA -> "ATAMA" to DudukHltvColors.WinGreen
                                    DegisiklikTuru.ATAMA_DEGISTI -> "DEĞİŞTİ" to DudukHltvColors.MajorBadgeBg
                                    DegisiklikTuru.ATAMA_KALDIRILDI -> "İPTAL" to DudukHltvColors.LossBarRed
                                    DegisiklikTuru.SKOR_GIRILDI -> "SKOR" to DudukHltvColors.BrandBlue
                                }
                                val tiklanabilirCb = if (!d.anahtar.isNullOrBlank()) degisiklikSecildiginde else null
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (tiklanabilirCb != null) {
                                                Modifier.dudukTiklanabilir { tiklanabilirCb(d) }
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    HltvRozet(
                                        metin = etiket,
                                        zeminRengi = renk,
                                        metinRengi = DudukHltvColors.TextPureWhite,
                                    )
                                    Spacer(Modifier.width(DudukSpacing.base))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = d.baslik,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = DudukHltvColors.TextPureWhite,
                                        )
                                        if (d.ayrinti.isNotBlank()) {
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = d.ayrinti,
                                                fontSize = 12.sp,
                                                color = DudukHltvColors.TextPrimary,
                                            )
                                        }
                                        if (d.zaman.isNotBlank()) {
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = com.flugel.duduk.domain.ZamanBicimi.kisa(d.zaman),
                                                fontSize = 10.sp,
                                                color = DudukHltvColors.TextSecondary,
                                            )
                                        }
                                    }
                                    if (tiklanabilirCb != null) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = DudukHltvColors.TextSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                if (idx < gosterilen.lastIndex) {
                                    AyarIcAyirici(baslangicBoslugu = DudukSpacing.lg)
                                }
                            }
                        }
                    }
                }

                // 7) Uygulama Sürümü, Hakkında ve Lisanslar
                // v0.4.0 — ayrıntılı ayarlar: başlangıç/hedefler, kişisel veriler, sistem kısayolları
                item(key = "ayar_grup_baslangic") {
                    AyarCamBolumu(
                        baslik = "BAŞLANGIÇ VE AYLIK HEDEFLER",
                        dipnot = "Hedefler İstatistik & Kazanç ekranındaki halkalarda gösterilir.",
                        modifier = Modifier.animateItem(),
                    ) {
                        AyarSecenekSatiri(
                            ikon = Icons.Outlined.Home,
                            ikonZemini = DudukHltvColors.BrandBlue,
                            baslik = "Açılış Ekranı",
                            altAciklama = "Uygulama açıldığında ilk görünen sekme",
                            secenekler = AYAR_ACILIS_SECENEKLERI.map { it.first },
                            seciliDeger = ayarlar.acilisEkrani,
                            etiketUretici = { rota -> AYAR_ACILIS_SECENEKLERI.firstOrNull { it.first == rota }?.second ?: rota },
                            vurguRengi = aktifVurguColor,
                            animasyonAcik = animasyonAcik,
                            secildi = acilisEkraniKaydet,
                        )
                        AyarIcAyirici()
                        AyarSecenekSatiri(
                            ikon = Icons.Outlined.SportsBasketball,
                            ikonZemini = DudukHltvColors.WinBarGreen,
                            baslik = "Aylık Maç Hedefi",
                            altAciklama = "Ay sonuna kadar almak istediğin görev sayısı",
                            secenekler = listOf(0, 4, 6, 8, 10, 12, 15, 20),
                            seciliDeger = ayarlar.hedefAylikMac ?: 0,
                            etiketUretici = { if (it == 0) "Kapalı" else "$it maç" },
                            vurguRengi = aktifVurguColor,
                            animasyonAcik = animasyonAcik,
                            secildi = { hedefleriKaydet(it.takeIf { v -> v > 0 }, ayarlar.hedefAylikKazancTl) },
                        )
                        AyarIcAyirici()
                        AyarSecenekSatiri(
                            ikon = Icons.Outlined.Payments,
                            ikonZemini = DudukHltvColors.FeaturedGold,
                            baslik = "Aylık Kazanç Hedefi",
                            altAciklama = "Ücret tablosuna göre hesaplanan aylık toplam hedefi",
                            secenekler = listOf(0, 3000, 5000, 7500, 10000, 15000, 20000),
                            seciliDeger = ayarlar.hedefAylikKazancTl ?: 0,
                            etiketUretici = { if (it == 0) "Kapalı" else "%,d ₺".format(it).replace(',', '.') },
                            vurguRengi = aktifVurguColor,
                            animasyonAcik = animasyonAcik,
                            secildi = { hedefleriKaydet(ayarlar.hedefAylikMac, it.takeIf { v -> v > 0 }) },
                        )
                    }
                }
                item(key = "ayar_grup_kisisel") {
                    AyarCamBolumu(
                        baslik = "KİŞİSEL VERİLER",
                        dipnot = "Görev notları ve maç raporları yalnız bu cihazda saklanır; sunucuya gönderilmez.",
                        modifier = Modifier.animateItem(),
                    ) {
                        AyarBilgiSatiri(
                            ikon = Icons.Outlined.EditNote,
                            ikonZemini = DudukHltvColors.HomeSideBlue,
                            baslik = "Görev Notu / Raporu Olan Maçlar",
                            deger = "$notluMacSayisi maç",
                        )
                        AyarIcAyirici()
                        AyarEylemSatiri(
                            ikon = Icons.Outlined.IosShare,
                            ikonZemini = DudukHltvColors.LinkCyan,
                            baslik = "Tüm Maç Raporlarını Dışa Aktar",
                            aciklama = if (notluMacSayisi > 0) "Tek Markdown dosyası olarak paylaş" else "Henüz not veya rapor yok",
                            etkin = notluMacSayisi > 0,
                            tiklandi = tumRaporlariDisaAktar,
                        )
                        AyarIcAyirici()
                        AyarEylemSatiri(
                            ikon = Icons.Outlined.StarOutline,
                            ikonZemini = DudukHltvColors.StarGold,
                            baslik = "Favorileri Sıfırla",
                            aciklama = "Kural rehberi (${ayarlar.favoriKuralIdleri.size}) ve lig (${ayarlar.favoriLigIdleri.size}) favorilerini temizle",
                            etkin = ayarlar.favoriKuralIdleri.isNotEmpty() || ayarlar.favoriLigIdleri.isNotEmpty(),
                            tiklandi = favorileriSifirla,
                        )
                    }
                }
                item(key = "ayar_grup_sistem") {
                    var onbellekBoyutu by remember { mutableStateOf<Long?>(null) }
                    var onbellekSayaci by remember { mutableIntStateOf(0) }
                    LaunchedEffect(onbellekSayaci) {
                        onbellekBoyutu = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                        }
                    }
                    val kapsam = androidx.compose.runtime.rememberCoroutineScope()
                    AyarCamBolumu(
                        baslik = "SİSTEM VE DEPOLAMA",
                        dipnot = "Bildirimlerin zamanında gelmesi için Android pil optimizasyonundan Düdük'ü hariç tutabilirsin.",
                        modifier = Modifier.animateItem(),
                    ) {
                        AyarEylemSatiri(
                            ikon = Icons.Outlined.Notifications,
                            ikonZemini = DudukHltvColors.AlertCoral,
                            baslik = "Android Bildirim Ayarları",
                            aciklama = "Kanal sesleri, titreşim ve kilit ekranı",
                            tiklandi = {
                                runCatching {
                                    context.startActivity(
                                        android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName),
                                    )
                                }
                            },
                        )
                        AyarIcAyirici()
                        AyarEylemSatiri(
                            ikon = Icons.Outlined.BatteryChargingFull,
                            ikonZemini = DudukHltvColors.WinGreen,
                            baslik = "Pil Optimizasyonu",
                            aciklama = "Arka plan senkronu ve hatırlatmalar için sistem ayarını aç",
                            tiklandi = {
                                runCatching {
                                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                }
                            },
                        )
                        AyarIcAyirici()
                        AyarEylemSatiri(
                            ikon = Icons.Outlined.DeleteSweep,
                            ikonZemini = DudukHltvColors.SurfaceLevel3,
                            baslik = "Önbelleği Temizle",
                            aciklama = "Takım logoları ve paylaşım dosyaları · " +
                                (onbellekBoyutu?.let { "%.1f MB".format(it / 1_048_576.0) } ?: "hesaplanıyor…"),
                            tiklandi = {
                                kapsam.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                                    onbellekSayaci++
                                }
                            },
                        )
                    }
                }
                item(key = "ayar_grup_yenilikler") {
                    AyarCamBolumu(baslik = "BU SÜRÜMDE YENİ (v0.4.0)", dipnot = null, modifier = Modifier.animateItem()) {
                        AYAR_YENILIKLER.forEachIndexed { i, (baslik, aciklama) ->
                            if (i > 0) AyarIcAyirici()
                            AyarSatirBasligi(
                                ikon = Icons.Outlined.NewReleases,
                                ikonZemini = DudukHltvColors.BrandBlue,
                                baslik = baslik,
                                aciklama = aciklama,
                            )
                        }
                    }
                }
                item(key = "ayar_grup_hakkinda") {
                    AyarCamBolumu(
                        baslik = "UYGULAMA HAKKINDA VE LİSANSLAR",
                        dipnot = "Düdük, Ankara basketbol hakem atamalarını ve fikstürünü cihazınızda yerel olarak düzenler.",
                        modifier = Modifier
                            .animateItem()
                            .ilkGirisAnimasyonu(anahtar = "ayar_grup_hakkinda", indeks = 7),
                    ) {
                        AyarBilgiSatiri(
                            ikon = Icons.Outlined.Info,
                            ikonZemini = DudukHltvColors.SurfaceLevel3,
                            baslik = "Uygulama Sürümü",
                            deger = "v${surumBilgisi.first} (${surumBilgisi.second})",
                        )
                        AyarIcAyirici()
                        AyarBilgiSatiri(
                            ikon = Icons.Outlined.Storage,
                            ikonZemini = DudukHltvColors.SurfaceLevel3,
                            baslik = "Paket Kimliği",
                            deger = context.packageName,
                        )
                        AyarIcAyirici()

                        val lisansOkAcisi by animateFloatAsState(
                            targetValue = if (lisanslarAcik) 180f else 0f,
                            animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                            label = "lisansOkAcisi",
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .dudukTiklanabilir { lisanslarAcik = !lisanslarAcik }
                                .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AyarIkonKaresi(
                                ikon = Icons.Outlined.Description,
                                zeminRengi = DudukHltvColors.MajorBadgeBg,
                            )
                            Spacer(Modifier.width(DudukSpacing.lg))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Lisanslar ve Veri Kaynakları",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DudukHltvColors.TextPureWhite,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Açık kaynak kitaplıklar ve kamuya açık fikstür kaynakları",
                                    fontSize = 11.sp,
                                    color = DudukHltvColors.TextSecondary,
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = DudukHltvColors.TextSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = lisansOkAcisi },
                            )
                        }

                        AnimatedVisibility(
                            visible = lisanslarAcik,
                            enter = if (animasyonAcik) expandVertically() + fadeIn() else fadeIn(snap()),
                            exit = if (animasyonAcik) shrinkVertically() + fadeOut() else fadeOut(snap()),
                        ) {
                            Column {
                                AyarIcAyirici(baslangicBoslugu = 0.dp)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DudukHltvColors.SurfaceLevel2.copy(alpha = 0.35f))
                                        .padding(DudukSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                                ) {
                                    Text(
                                        text = "Açık Kaynak Kitaplıklar",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DudukHltvColors.TextPureWhite,
                                    )
                                    Text(
                                        text = "Jetpack Compose, AndroidX Core/DataStore/WorkManager/Glance, Material 3 & Icons Extended, Haze Blur (Apache 2.0) · OkHttp (Apache 2.0) · Jsoup (MIT) · Kotlinx Serialization & Coroutines (Apache 2.0)",
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        color = DudukHltvColors.TextSecondary,
                                    )
                                    Spacer(Modifier.height(DudukSpacing.xs))
                                    Text(
                                        text = "Veri Kaynakları Notu",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DudukHltvColors.TextPureWhite,
                                    )
                                    Text(
                                        text = "Atama, puan ve fikstür bilgileri assignr, TBF ve ankarabasket.org.tr açık kaynaklarından okunur. Düdük hiçbir üçüncü taraf markasıyla ilişkili değildir.",
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        color = DudukHltvColors.TextSecondary,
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

// ---------------------------------------------------------------------------
// Ayarlar Özel Bileşenleri (iPhone Ayarlar tarzı cam kart + kare ikon + seçiciler)
// ---------------------------------------------------------------------------
private fun VurguRengi.temaRengi(): Color = when (this) {
    VurguRengi.MAVI -> DudukHltvColors.BrandBlue
    VurguRengi.CAMGOBEGI -> DudukHltvColors.LinkCyan
    VurguRengi.ALTIN -> DudukHltvColors.StarGold
    VurguRengi.YESIL -> DudukHltvColors.WinBarGreen
}

private fun uygulamaSurumBilgisi(context: Context): Pair<String, Long> = runCatching {
    val bilgi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    val ad = bilgi.versionName?.takeIf { it.isNotBlank() } ?: "0.1.0"
    val kod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        bilgi.longVersionCode
    } else {
        @Suppress("DEPRECATION")
        bilgi.versionCode.toLong()
    }
    ad to kod
}.getOrDefault("0.1.0" to 1L)

private fun senkronOzetiMetni(zamanMs: Long, kaynak: String): String {
    if (zamanMs <= 0L) return "Henüz senkron kaydı yok"
    val zaman = Instant.ofEpochMilli(zamanMs)
        .atZone(ZoneId.of("Europe/Istanbul"))
        .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
    return "$zaman · ${kaynak.ifBlank { "Doğrudan" }}"
}

@Composable
private fun AyarProfilOzetKarti(
    hakemAdi: String,
    sezon: String,
    sonSenkronMs: Long,
    sonKaynak: String,
    vurguRengi: VurguRengi,
    aktifVurguColor: Color,
    modifier: Modifier = Modifier,
) {
    DudukCamYuzey(
        modifier = modifier.fillMaxWidth(),
        sekil = DudukShape.Medium,
        secili = true,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DudukSpacing.xl),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(aktifVurguColor.copy(alpha = 0.22f))
                    .border(1.dp, aktifVurguColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Sports,
                    contentDescription = null,
                    tint = aktifVurguColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(DudukSpacing.lg))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hakemAdi,
                    style = DudukHltvType.SectionTitle16,
                    color = DudukHltvColors.TextPureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Sezon $sezon · ${senkronOzetiMetni(sonSenkronMs, sonKaynak)}",
                    fontSize = 11.sp,
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(DudukSpacing.md))
            Surface(
                shape = DudukShape.Chip,
                color = DudukHltvColors.SurfaceLevel2,
                border = BorderStroke(1.dp, DudukHltvColors.BorderLevel2),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(aktifVurguColor),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = vurguRengi.ad,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DudukHltvColors.TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AyarCamBolumu(
    baslik: String,
    dipnot: String?,
    modifier: Modifier = Modifier,
    icerik: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
    ) {
        HltvBolumBasligi(baslik)
        DudukCamYuzey(
            modifier = Modifier.fillMaxWidth(),
            sekil = DudukShape.Medium,
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = icerik)
        }
        if (!dipnot.isNullOrBlank()) {
            Text(
                text = dipnot,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = DudukHltvColors.TextSecondary,
                modifier = Modifier.padding(horizontal = DudukSpacing.xs),
            )
        }
    }
}

@Composable
private fun AyarIkonKaresi(
    ikon: ImageVector,
    zeminRengi: Color,
) {
    val ikonRengi = if (zeminRengi == DudukHltvColors.StarGold) {
        DudukHltvColors.BgPrimary
    } else {
        DudukHltvColors.TextPureWhite
    }
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(DudukShape.Chip)
            .background(zeminRengi),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = ikon,
            contentDescription = null,
            tint = ikonRengi,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun AyarIcAyirici(baslangicBoslugu: Dp = 56.dp) {
    HorizontalDivider(
        modifier = Modifier.padding(start = baslangicBoslugu),
        thickness = DudukDimens.dividerThickness,
        color = DudukHltvColors.ListDivider,
    )
}

@Composable
private fun AyarSatirBasligi(
    ikon: ImageVector,
    ikonZemini: Color,
    baslik: String,
    aciklama: String,
    sagRozet: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AyarIkonKaresi(ikon = ikon, zeminRengi = ikonZemini)
        Spacer(Modifier.width(DudukSpacing.lg))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = baslik,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = DudukHltvColors.TextPureWhite,
            )
            Text(
                text = aciklama,
                fontSize = 11.sp,
                color = DudukHltvColors.TextSecondary,
            )
        }
        if (sagRozet != null) {
            HltvRozet(
                metin = sagRozet,
                zeminRengi = DudukHltvColors.SurfaceLevel2,
                metinRengi = DudukHltvColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun AyarSwitchSatiri(
    ikon: ImageVector,
    ikonZemini: Color,
    baslik: String,
    altAciklama: String,
    secili: Boolean,
    switchRenkleri: androidx.compose.material3.SwitchColors,
    degistiginde: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .dudukTiklanabilir { degistiginde(!secili) }
            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AyarIkonKaresi(ikon = ikon, zeminRengi = ikonZemini)
        Spacer(Modifier.width(DudukSpacing.lg))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = DudukSpacing.md),
        ) {
            Text(
                text = baslik,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = DudukHltvColors.TextPureWhite,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = altAciklama,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = DudukHltvColors.TextSecondary,
            )
        }
        Switch(
            checked = secili,
            onCheckedChange = degistiginde,
            colors = switchRenkleri,
        )
    }
}

@Composable
private fun <T> AyarSecenekSatiri(
    ikon: ImageVector,
    ikonZemini: Color,
    baslik: String,
    altAciklama: String,
    secenekler: List<T>,
    seciliDeger: T,
    etiketUretici: (T) -> String,
    vurguRengi: Color,
    animasyonAcik: Boolean,
    secildi: (T) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.base),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AyarIkonKaresi(ikon = ikon, zeminRengi = ikonZemini)
            Spacer(Modifier.width(DudukSpacing.lg))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = baslik,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DudukHltvColors.TextPureWhite,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = altAciklama,
                    fontSize = 11.sp,
                    color = DudukHltvColors.TextSecondary,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
        ) {
            secenekler.forEach { secenek ->
                val aktif = secenek == seciliDeger
                val zemin by animateColorAsState(
                    targetValue = if (aktif) vurguRengi.copy(alpha = 0.24f) else DudukHltvColors.SurfaceLevel2,
                    animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                    label = "ayarSecenekZemin",
                )
                val kenar by animateColorAsState(
                    targetValue = if (aktif) vurguRengi else DudukHltvColors.BorderLevel2,
                    animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                    label = "ayarSecenekKenar",
                )
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(DudukShape.Chip)
                        .background(zemin)
                        .border(1.dp, kenar, DudukShape.Chip)
                        .dudukTiklanabilir { secildi(secenek) }
                        .padding(horizontal = DudukSpacing.lg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = etiketUretici(secenek),
                        fontSize = 12.sp,
                        fontWeight = if (aktif) FontWeight.Bold else FontWeight.Medium,
                        color = if (aktif) DudukHltvColors.TextPureWhite else DudukHltvColors.TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AyarVurguRengiSatiri(
    seciliRenk: VurguRengi,
    animasyonAcik: Boolean,
    renkSecildi: (VurguRengi) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.base),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AyarIkonKaresi(
                ikon = Icons.Outlined.Palette,
                zeminRengi = seciliRenk.temaRengi(),
            )
            Spacer(Modifier.width(DudukSpacing.lg))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Vurgu Rengi",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DudukHltvColors.TextPureWhite,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Yalnız Ayarlar ekranı için önizleme vurgusu",
                    fontSize = 11.sp,
                    color = DudukHltvColors.TextSecondary,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
        ) {
            VurguRengi.entries.forEach { secenek ->
                val aktif = secenek == seciliRenk
                val renk = secenek.temaRengi()
                val zemin by animateColorAsState(
                    targetValue = if (aktif) renk.copy(alpha = 0.24f) else DudukHltvColors.SurfaceLevel2,
                    animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                    label = "vurguZemin",
                )
                val kenar by animateColorAsState(
                    targetValue = if (aktif) renk else DudukHltvColors.BorderLevel2,
                    animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                    label = "vurguKenar",
                )
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(DudukShape.Chip)
                        .background(zemin)
                        .border(1.dp, kenar, DudukShape.Chip)
                        .dudukTiklanabilir { renkSecildi(secenek) }
                        .padding(horizontal = DudukSpacing.base),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(renk)
                            .border(1.dp, DudukHltvColors.TextPureWhite.copy(alpha = 0.45f), CircleShape),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = secenek.ad,
                        fontSize = 12.sp,
                        fontWeight = if (aktif) FontWeight.Bold else FontWeight.Medium,
                        color = if (aktif) DudukHltvColors.TextPureWhite else DudukHltvColors.TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AyarGecikmeliEtkiNotu(metin: String) {
    Text(
        text = metin,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = DudukHltvColors.TextSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 58.dp, end = DudukSpacing.lg, bottom = DudukSpacing.base),
    )
}

@Composable
private fun AyarEylemSatiri(
    ikon: ImageVector,
    ikonZemini: Color,
    baslik: String,
    altAciklama: String,
    sagEtiket: String? = null,
    etkin: Boolean = true,
    tiklandiginda: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (etkin) Modifier.dudukTiklanabilir(tiklandi = tiklandiginda) else Modifier)
            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.graphicsLayer { alpha = if (etkin) 1f else 0.55f }) {
            AyarIkonKaresi(ikon = ikon, zeminRengi = ikonZemini)
        }
        Spacer(Modifier.width(DudukSpacing.lg))
        Column(modifier = Modifier.weight(1f).padding(end = DudukSpacing.md)) {
            Text(
                text = baslik,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (etkin) DudukHltvColors.TextPureWhite else DudukHltvColors.TextSecondary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = altAciklama,
                fontSize = 11.sp,
                color = DudukHltvColors.TextSecondary,
            )
        }
        if (sagEtiket != null) {
            HltvRozet(
                metin = sagEtiket,
                zeminRengi = DudukHltvColors.SurfaceLevel2,
                metinRengi = if (etkin) DudukHltvColors.LinkCyan else DudukHltvColors.TextSecondary,
            )
            if (etkin) {
                Spacer(Modifier.width(DudukSpacing.xs))
            }
        }
        if (etkin) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = DudukHltvColors.TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun AyarBilgiSatiri(
    ikon: ImageVector,
    ikonZemini: Color,
    baslik: String,
    deger: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AyarIkonKaresi(ikon = ikon, zeminRengi = ikonZemini)
        Spacer(Modifier.width(DudukSpacing.lg))
        Text(
            text = baslik,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = DudukHltvColors.TextPureWhite,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = deger,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = DudukHltvColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AyarlarScreenOnizleme() {
    DudukTheme {
        AyarlarScreen(
            ayarlar = KullaniciAyarlari(),
            gecmisDegisiklikler = emptyList(),
            hakemAdiKaydet = { _, _ -> },
            sunucuKaydet = { _, _, _ -> },
            bildirimTercihleriKaydet = { _, _, _ -> },
            bildirimTesti = { "Önizleme" },
            geriDon = {},
            ustCubukGoster = true,
        )
    }
}

// ---------------------------------------------------------------------------
// Ortak HLTV Yardımcı Bileşenler (Private — AyrintiVeAyarlarScreens.kt)
// ---------------------------------------------------------------------------
@Composable
private fun HltvDetayUstCubugu(
    baslik: String,
    geriDon: () -> Unit,
    sagIkonlar: @Composable () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DudukHltvColors.BgPrimary),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(DudukDimens.topBarHeight)
                .padding(horizontal = 4.dp),
        ) {
            IconButton(
                onClick = geriDon,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Geri",
                    tint = DudukHltvColors.TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Text(
                text = baslik,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 96.dp),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = DudukHltvColors.TextPureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )

            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                sagIkonlar()
            }
        }
        HorizontalDivider(thickness = 1.dp, color = DudukHltvColors.BgHeaderDivider)
    }
}

@Composable
private fun HltvSekmeCubugu(
    sekmeler: List<String>,
    seciliIndex: Int,
    secildiginde: (Int) -> Unit,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val guvenliIndeks = seciliIndex.coerceIn(0, (sekmeler.size - 1).coerceAtLeast(0))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = DudukShape.Small,
        color = DudukHltvColors.SurfaceLevel1,
        border = BorderStroke(1.dp, DudukHltvColors.BorderLevel1),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
        ) {
            val sekmeSayisi = sekmeler.size.coerceAtLeast(1)
            val sekmeGenisligi = maxWidth / sekmeSayisi
            val gostergeOfsetState = animateDpAsState(
                targetValue = sekmeGenisligi * guvenliIndeks,
                animationSpec = if (animasyonAcik) DudukHareket.yaySekmeDp() else snap(),
                label = "ayrintiSekmeOfset",
            )

            Row(modifier = Modifier.fillMaxSize()) {
                sekmeler.forEachIndexed { idx, etiket ->
                    val secili = idx == guvenliIndeks
                    val metinRengi by animateColorAsState(
                        targetValue = if (secili) DudukHltvColors.TextPureWhite else DudukHltvColors.TextSecondary,
                        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
                        label = "ayrintiSekmeRenk",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .dudukTiklanabilir { secildiginde(idx) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = etiket,
                            fontSize = 13.sp,
                            fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal,
                            color = metinRengi,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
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
                        .background(DudukHltvColors.BrandBlue),
                )
            }
        }
    }
}

@Composable
private fun HltvBolumBasligi(
    baslik: String,
    sagBaglanti: String? = null,
    sagTiklandiginda: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = baslik,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.0.sp,
            color = DudukHltvColors.TextSecondary,
        )
        if (sagBaglanti != null && sagTiklandiginda != null) {
            Text(
                text = sagBaglanti,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = DudukHltvColors.LinkCyan,
                modifier = Modifier
                    .clip(DudukShape.ExtraSmall)
                    .clickable(onClick = sagTiklandiginda)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun HltvTabloBilgiSatiri(
    etiket: String,
    deger: String,
    ciftSira: Boolean,
    vurgulu: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (ciftSira) DudukHltvColors.RowEven else DudukHltvColors.RowOdd)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = etiket,
            fontSize = 12.sp,
            color = DudukHltvColors.TextSecondary,
            modifier = Modifier.weight(0.42f),
        )
        Text(
            text = deger,
            fontSize = 13.sp,
            fontWeight = if (vurgulu) FontWeight.Bold else FontWeight.SemiBold,
            color = if (vurgulu) DudukHltvColors.LinkCyan else DudukHltvColors.TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.58f),
        )
    }
    HorizontalDivider(thickness = 1.dp, color = DudukHltvColors.BorderLevel1)
}

@Composable
private fun HltvRozet(
    metin: String,
    zeminRengi: Color,
    metinRengi: Color,
) {
    Surface(
        shape = DudukShape.ExtraSmall,
        color = zeminRengi,
    ) {
        Text(
            text = metin,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = metinRengi,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun HltvEylemDugmesi(
    modifier: Modifier,
    etiket: String,
    ikon: ImageVector,
    birincil: Boolean,
    tiklandiginda: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(40.dp)
            .clip(DudukShape.Chip)
            .dudukTiklanabilir(tiklandi = tiklandiginda),
        shape = DudukShape.Chip,
        color = if (birincil) DudukHltvColors.AccentBlue else DudukHltvColors.SurfaceLevel2,
        border = BorderStroke(1.dp, if (birincil) DudukHltvColors.BrandBlue else DudukHltvColors.BorderLevel2),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = ikon,
                contentDescription = null,
                tint = DudukHltvColors.TextPureWhite,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = etiket,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = DudukHltvColors.TextPureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HltvBosDurumKarti(
    baslik: String,
    aciklama: String,
    eylemMetni: String? = null,
    eylem: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = DudukShape.Small,
        color = DudukHltvColors.SurfaceLevel1,
        border = BorderStroke(1.dp, DudukHltvColors.BorderLevel1),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = baslik,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = DudukHltvColors.TextPureWhite,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = aciklama,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = DudukHltvColors.TextSecondary,
            )
            if (eylemMetni != null && eylem != null) {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = eylem,
                    shape = DudukShape.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DudukHltvColors.AccentBlue,
                        contentColor = DudukHltvColors.TextPureWhite,
                    ),
                ) {
                    Text(eylemMetni, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Android Intent Yardımcıları (Harita, Takvim, Paylaşım)
// ---------------------------------------------------------------------------
internal fun salonuHaritadaAc(context: Context, salonAdi: String, salon: Salon?) {
    if (salonAdi.isBlank()) return
    val uri = Uri.parse(SalonBulucu.haritaUri(salonAdi, salon))
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }.onFailure {
        webHaritadaAc(context, salonAdi, salon)
    }
}

private fun webHaritadaAc(context: Context, salonAdi: String, salon: Salon?) {
    if (salonAdi.isBlank()) return
    val web = Uri.parse(SalonBulucu.webHaritaUrl(salonAdi, salon))
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, web)) }
}

internal fun maciTakvimeEkle(context: Context, mac: ArsivMaci) {
    val baslangicZaman = HatirlatmaHesaplayici.macZamani(mac)
        ?.atZone(HatirlatmaHesaplayici.TR_SAAT_DILIMI)
        ?.toInstant()
        ?.toEpochMilli()
    val lig = buildString {
        append(mac.league.ifBlank { mac.matchType })
        if (!mac.grup.isNullOrBlank()) append(" · Grup ${mac.grup}")
    }
    val aciklama = buildString {
        appendLine("Lig: $lig")
        appendLine("Maç No: ${mac.matchNumber}")
        if (mac.hakemListesi.isNotEmpty()) {
            appendLine("Hakemler: ${mac.hakemListesi.joinToString(", ")}")
        }
        if (mac.masa.isNotEmpty()) {
            appendLine("Masa: ${mac.masa.joinToString(", ")}")
        }
    }.trim()

    val intent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, "${mac.teamA} - ${mac.teamB} ($lig)")
        putExtra(CalendarContract.Events.EVENT_LOCATION, mac.hall)
        putExtra(CalendarContract.Events.DESCRIPTION, aciklama)
        if (baslangicZaman != null) {
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, baslangicZaman)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, baslangicZaman + 2 * 60 * 60 * 1000L)
        }
    }
    runCatching { context.startActivity(intent) }
}

internal fun maciPaylas(
    context: Context,
    mac: ArsivMaci,
    evSirasi: TbfPuanSatiri?,
    depSirasi: TbfPuanSatiri?,
) {
    val skorMetni = mac.skor?.let { "${it.ev} - ${it.deplasman} (${it.kaynak})" } ?: mac.time.ifBlank { "--:--" }
    val metin = buildString {
        appendLine("${mac.matchType} · ${mac.league}" + (mac.grup?.let { " · Grup $it" } ?: ""))
        appendLine("${mac.teamA} vs ${mac.teamB} ($skorMetni)")
        appendLine("Tarih: ${mac.date} ${mac.time} · Maç No: ${mac.matchNumber}")
        if (mac.hall.isNotBlank()) appendLine("Salon: ${mac.hall}")
        if (evSirasi != null || depSirasi != null) {
            val evPuan = evSirasi?.let { "#${it.sira} (${it.puan}P)" } ?: "-"
            val depPuan = depSirasi?.let { "#${it.sira} (${it.puan}P)" } ?: "-"
            appendLine("Puan Sırası: ${mac.teamA} $evPuan | ${mac.teamB} $depPuan")
        }
        if (mac.hakemListesi.isNotEmpty()) {
            appendLine("Hakemler: ${mac.hakemListesi.joinToString(" · ")}")
        }
        if (mac.masa.isNotEmpty()) {
            appendLine("Masa: ${mac.masa.joinToString(" · ")}")
        }
    }.trim()

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${mac.teamA} - ${mac.teamB}")
        putExtra(Intent.EXTRA_TEXT, metin)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Maç Bilgisini Paylaş"))
    }
}

private val AYAR_ACILIS_SECENEKLERI = listOf(
    "maclarim" to "Maçlarım",
    "fikstur" to "Fikstür",
    "puan" to "Puan",
    "haberler" to "Haberler",
    "ben" to "İstatistik",
)

private val AYAR_YENILIKLER = listOf(
    "Hızlı ve akıcı sürüm" to "Release + R8 + başlangıç profili: açılış ~4 kat hızlı, kaydırma takılmasız",
    "Sıradaki görev kartı" to "Maçlarım'ın başında canlı geri sayım, yol tarifi ve takvime ekle",
    "Takvim" to "Ay/hafta görünümü ve .ics ile telefon takvimine aktarma",
    "Lig fikstürleri" to "TBF'deki tüm liglerin haftalık fikstür ve skorları, favori ligler",
    "Görev notları ve maç raporu" to "Maç ayrıntısında not, maç sonu raporu, Markdown dışa aktarma",
    "Sezon dağılımı" to "Lig/salon/rol grafikleri ve birlikte görev yapılan hakemler",
    "Kural & işaret rehberi" to "Süreler, faul kriterleri, işaretler ve mekanik notları",
    "Maç kartını paylaş" to "4:5 görsel kart olarak paylaş",
    "Sabah hatırlatması" to "Maç günü sabahı bildirim, sessiz saat, pil dostu planlama",
)

/** Dokunulabilir ayar satırı (ikon + başlık + açıklama + sağ ok). */
@Composable
private fun AyarEylemSatiri(
    ikon: ImageVector,
    ikonZemini: Color,
    baslik: String,
    aciklama: String,
    etkin: Boolean = true,
    tiklandi: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (etkin) 1f else 0.5f }
            .dudukTiklanabilir(etkin = etkin, tiklandi = tiklandi),
    ) {
        AyarSatirBasligi(ikon = ikon, ikonZemini = ikonZemini, baslik = baslik, aciklama = aciklama, sagRozet = "›")
    }
}
