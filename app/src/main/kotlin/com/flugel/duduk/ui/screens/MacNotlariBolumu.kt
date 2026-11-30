package com.flugel.duduk.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.MacNotlari
import com.flugel.duduk.data.model.MacNotu
import com.flugel.duduk.data.model.MacRaporu
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.domain.DisaAktarmaBicimi
import com.flugel.duduk.domain.MacRaporuDisaAktarici
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import com.flugel.duduk.ui.components.DudukAyirici
import com.flugel.duduk.ui.components.DudukCip
import com.flugel.duduk.ui.components.DudukIkincilDugme
import com.flugel.duduk.ui.components.DudukKart
import com.flugel.duduk.ui.components.DudukRozet
import com.flugel.duduk.ui.components.DudukRozetTuru
import com.flugel.duduk.ui.components.IskeletGorunumu
import com.flugel.duduk.ui.components.basmaOlcegi
import com.flugel.duduk.ui.components.dudukTiklanabilir
import com.flugel.duduk.ui.components.rememberAnimasyonlarAcikMi
import com.flugel.duduk.ui.components.rememberMacSaati
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHareket
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import com.flugel.duduk.ui.theme.DudukTheme
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private const val NOT_OTOMATIK_KAYIT_GECIKME_MS = 600L
private const val KAYDEDILDI_BILDIRIM_MS = 2200L

private enum class KayitGeriBildirimi {
    BOSTA,
    BEKLIYOR,
    KAYDEDILDI,
}

private val ZORLUK_ETIKETLERI = listOf(
    "Çok rahat",
    "Rahat",
    "Dengeli",
    "Çekişmeli",
    "Çok zor",
)

private val SAAT_BICIMI: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM HH:mm")

/**
 * Maç ayrıntı ekranında gösterilen "Görev Notları" + "Maç sonu raporu" kartı.
 *
 * - ViewModel bağımlılığı yoktur; düz veri + lambda imzası kullanır.
 * - Görev notu ve rapor metinleri 600 ms debounce ile otomatik kaydedilir ve "Kaydedildi" mikro
 *   geri bildirimi gösterir.
 * - Maç henüz oynanmadıysa rapor bölümü pasif kalır ve kullanıcıya açıklama sunulur.
 */
@Composable
fun MacNotlariBolumu(
    mac: ArsivMaci,
    notlar: MacNotlari?,
    onNotKaydet: (String) -> Unit,
    onRaporKaydet: (MacRaporu) -> Unit,
    onDisaAktar: (DisaAktarmaBicimi) -> Unit,
    modifier: Modifier = Modifier,
    yukleniyor: Boolean = false,
    onNotSil: (() -> Unit)? = null,
    simdi: LocalDateTime = rememberMacSaati(),
) {
    if (yukleniyor) {
        DudukKart(
            modifier = modifier.fillMaxWidth(),
            icDolgu = PaddingValues(DudukSpacing.xl),
        ) {
            IskeletGorunumu(satirSayisi = 2)
        }
        return
    }

    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val titresim = LocalHapticFeedback.current

    val macOynandi by remember(mac, simdi) {
        derivedStateOf { MacRaporuDisaAktarici.macOynandiMi(mac, simdi) }
    }

    // Görev notu durumu + 600 ms debounce otomatik kayıt
    val depoNotMetni = notlar?.not?.metin.orEmpty()
    var notMetni by rememberSaveable(mac.anahtar) { mutableStateOf(depoNotMetni) }
    var sonKaydedilenNot by remember(mac.anahtar) { mutableStateOf(depoNotMetni) }
    var geriBildirim by remember(mac.anahtar) { mutableStateOf(KayitGeriBildirimi.BOSTA) }

    LaunchedEffect(mac.anahtar, depoNotMetni) {
        if (depoNotMetni != sonKaydedilenNot && notMetni == sonKaydedilenNot) {
            notMetni = depoNotMetni
            sonKaydedilenNot = depoNotMetni
        }
    }

    LaunchedEffect(mac.anahtar, notMetni) {
        if (notMetni == sonKaydedilenNot) return@LaunchedEffect
        geriBildirim = KayitGeriBildirimi.BEKLIYOR
        delay(NOT_OTOMATIK_KAYIT_GECIKME_MS)
        onNotKaydet(notMetni)
        sonKaydedilenNot = notMetni
        geriBildirim = KayitGeriBildirimi.KAYDEDILDI
    }

    // Maç sonu raporu durumu + metin alanları için 600 ms debounce
    val depoRapor = remember(mac.anahtar, notlar?.rapor) {
        notlar?.rapor ?: MacRaporu(macAnahtari = mac.anahtar)
    }
    var raporTaslak by remember(mac.anahtar) { mutableStateOf(depoRapor) }
    var sonKaydedilenRapor by remember(mac.anahtar) { mutableStateOf(depoRapor) }
    var raporAcik by rememberSaveable(mac.anahtar) {
        mutableStateOf(notlar?.rapor != null && !notlar.rapor.bosMu)
    }
    var seciliBicim by rememberSaveable(mac.anahtar) { mutableStateOf(DisaAktarmaBicimi.MARKDOWN) }

    LaunchedEffect(mac.anahtar, depoRapor) {
        if (depoRapor != sonKaydedilenRapor && raporTaslak == sonKaydedilenRapor) {
            raporTaslak = depoRapor
            sonKaydedilenRapor = depoRapor
        }
    }

    LaunchedEffect(mac.anahtar, raporTaslak) {
        if (!macOynandi || raporTaslak == sonKaydedilenRapor) return@LaunchedEffect
        geriBildirim = KayitGeriBildirimi.BEKLIYOR
        delay(NOT_OTOMATIK_KAYIT_GECIKME_MS)
        onRaporKaydet(raporTaslak)
        sonKaydedilenRapor = raporTaslak
        geriBildirim = KayitGeriBildirimi.KAYDEDILDI
    }

    LaunchedEffect(geriBildirim) {
        if (geriBildirim == KayitGeriBildirimi.KAYDEDILDI) {
            delay(KAYDEDILDI_BILDIRIM_MS)
            if (geriBildirim == KayitGeriBildirimi.KAYDEDILDI) {
                geriBildirim = KayitGeriBildirimi.BOSTA
            }
        }
    }

    // Kullanıcı 600 ms dolmadan ekrandan çıkarsa bekleyen son taslağı kaybetme.
    val guncelNotMetni by rememberUpdatedState(notMetni)
    val guncelSonNot by rememberUpdatedState(sonKaydedilenNot)
    val guncelNotKaydet by rememberUpdatedState(onNotKaydet)
    val guncelRaporTaslak by rememberUpdatedState(raporTaslak)
    val guncelSonRapor by rememberUpdatedState(sonKaydedilenRapor)
    val guncelRaporKaydet by rememberUpdatedState(onRaporKaydet)
    val guncelMacOynandi by rememberUpdatedState(macOynandi)
    DisposableEffect(mac.anahtar) {
        onDispose {
            if (guncelNotMetni != guncelSonNot) {
                guncelNotKaydet(guncelNotMetni)
            }
            if (guncelMacOynandi && guncelRaporTaslak != guncelSonRapor) {
                guncelRaporKaydet(guncelRaporTaslak)
            }
        }
    }

    fun anlikRaporGuncelle(donustur: (MacRaporu) -> MacRaporu) {
        if (!macOynandi) return
        val yeni = donustur(raporTaslak).normalizeEt()
        raporTaslak = yeni
        sonKaydedilenRapor = yeni
        onRaporKaydet(yeni)
        geriBildirim = KayitGeriBildirimi.KAYDEDILDI
    }

    val guncellemeMetni = remember(notlar?.not?.guncellemeMs, notlar?.rapor?.guncellemeMs) {
        val sonMs = maxOf(notlar?.not?.guncellemeMs ?: 0L, notlar?.rapor?.guncellemeMs ?: 0L)
        if (sonMs > 0L) {
            val dt = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(sonMs),
                HatirlatmaHesaplayici.TR_SAAT_DILIMI,
            )
            "Son kayıt: ${dt.format(SAAT_BICIMI)}"
        } else {
            null
        }
    }

    DudukKart(
        modifier = modifier.fillMaxWidth(),
        kademe = 1,
        icDolgu = PaddingValues(DudukSpacing.xl),
    ) {
        // 1. Kart üst başlığı + "Kaydedildi" mikro geri bildirimi
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = DudukDimens.rowIcon),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = DudukHltvColors.LinkCyan,
                    modifier = Modifier.size(DudukDimens.navIconSize),
                )
                Text(
                    text = "Görev Notları",
                    style = DudukHltvType.SectionTitle16,
                    color = DudukHltvColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            KayitDurumuRozeti(
                durum = geriBildirim,
                animasyonAcik = animasyonAcik,
            )
        }

        Spacer(Modifier.height(DudukSpacing.base))

        // 2. Görev notu giriş alanı
        NotMetinAlani(
            deger = notMetni,
            yerTutucu = "Maç öncesi hazırlık, salon durumu veya hakem notlarınızı yazın…",
            onDegerDegisti = { notMetni = it },
            minYukseklik = DudukDimens.featuredCardHeight,
            animasyonAcik = animasyonAcik,
        )

        Spacer(Modifier.height(DudukSpacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = guncellemeMetni ?: "Yazdıkça otomatik kaydedilir",
                style = MaterialTheme.typography.labelSmall,
                color = DudukHltvColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (notMetni.isNotBlank() && onNotSil != null) {
                Row(
                    modifier = Modifier
                        .heightIn(min = DudukDimens.topBarTouchTarget)
                        .clip(DudukShape.ExtraSmall)
                        .dudukTiklanabilir {
                            notMetni = ""
                            sonKaydedilenNot = ""
                            geriBildirim = KayitGeriBildirimi.BOSTA
                            onNotSil()
                        }
                        .padding(horizontal = DudukSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = DudukHltvColors.LossRed,
                        modifier = Modifier.size(DudukDimens.rowIcon),
                    )
                    Text(
                        text = "Notu temizle",
                        style = MaterialTheme.typography.labelSmall,
                        color = DudukHltvColors.LossRed,
                    )
                }
            }
        }

        Spacer(Modifier.height(DudukSpacing.base))
        DudukAyirici()
        Spacer(Modifier.height(DudukSpacing.base))

        // 3. "Maç sonu raporu" açılır bölümü
        val okAcisiState = animateFloatAsState(
            targetValue = if (raporAcik && macOynandi) 180f else 0f,
            animationSpec = if (animasyonAcik) DudukHareket.yaySekmeFloat() else snap(),
            label = "raporAcikOk",
        )
        val raporRozetMetni = when {
            !macOynandi -> "Maç Sonrası"
            raporTaslak.tamamlandi -> "Tamamlandı"
            !raporTaslak.bosMu -> "Taslak"
            else -> null
        }
        val raporRozetTuru = when {
            !macOynandi -> DudukRozetTuru.NOTR
            raporTaslak.tamamlandi -> DudukRozetTuru.BASARI
            else -> DudukRozetTuru.VURGU
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = DudukDimens.listRowCompactHeight)
                .clip(DudukShape.Small)
                .background(DudukHltvColors.SurfaceLevel2)
                .border(
                    width = DudukDimens.cardBorderWidth,
                    color = if (raporAcik && macOynandi) DudukHltvColors.BorderLevel2 else DudukHltvColors.BorderLevel1,
                    shape = DudukShape.Small,
                )
                .then(
                    if (macOynandi) {
                        Modifier.dudukTiklanabilir {
                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            raporAcik = !raporAcik
                        }
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.base),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Assessment,
                contentDescription = null,
                tint = if (macOynandi) DudukHltvColors.LinkCyan else DudukHltvColors.TextSecondary,
                modifier = Modifier.size(DudukDimens.navIconSize),
            )
            Spacer(Modifier.width(DudukSpacing.base))
            Text(
                text = "Maç sonu raporu",
                style = MaterialTheme.typography.titleMedium,
                color = if (macOynandi) DudukHltvColors.TextPrimary else DudukHltvColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (raporRozetMetni != null) {
                Spacer(Modifier.width(DudukSpacing.sm))
                DudukRozet(metin = raporRozetMetni, tur = raporRozetTuru)
            }
            Spacer(Modifier.width(DudukSpacing.sm))
            if (macOynandi) {
                Icon(
                    imageVector = Icons.Outlined.ExpandMore,
                    contentDescription = if (raporAcik) "Raporu daralt" else "Raporu aç",
                    tint = DudukHltvColors.TextPrimary,
                    modifier = Modifier
                        .size(DudukDimens.navIconSize)
                        .graphicsLayer { rotationZ = okAcisiState.value },
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Maç henüz oynanmadı",
                    tint = DudukHltvColors.TextSecondary,
                    modifier = Modifier.size(DudukDimens.rowIcon),
                )
            }
        }

        if (!macOynandi) {
            Spacer(Modifier.height(DudukSpacing.sm))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(DudukShape.Small)
                    .background(DudukHltvColors.SurfaceLevel2.copy(alpha = 0.55f))
                    .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small)
                    .padding(DudukSpacing.base),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = DudukHltvColors.TextSecondary,
                    modifier = Modifier.size(DudukDimens.rowIcon),
                )
                Text(
                    text = "Maç henüz oynanmadı. Maç başlangıç saati geçtikten veya skor eklendikten sonra performans, zorluk ve disiplin raporunu doldurabilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DudukHltvColors.TextSecondary,
                )
            }
        }

        AnimatedVisibility(
            visible = macOynandi && raporAcik,
            enter = if (animasyonAcik) {
                fadeIn(tween(DudukHareket.SURE_ORTA_MS, easing = DudukHareket.EgriIos)) +
                    expandVertically(tween(DudukHareket.SURE_ORTA_MS, easing = DudukHareket.EgriIos))
            } else {
                fadeIn(snap())
            },
            exit = if (animasyonAcik) {
                fadeOut(tween(DudukHareket.SURE_HIZLI_MS)) +
                    shrinkVertically(tween(DudukHareket.SURE_HIZLI_MS, easing = DudukHareket.EgriIos))
            } else {
                fadeOut(snap())
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = DudukSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
            ) {
                // Yıldız seçici: Kendi Performansı (1-5)
                YildizSeciciBolumu(
                    baslik = "Kendi Performansım",
                    seciliPuan = raporTaslak.puan,
                    animasyonAcik = animasyonAcik,
                    onSecildi = { secilen ->
                        titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val yeniPuan = if (raporTaslak.puan == secilen) 0 else secilen
                        anlikRaporGuncelle { it.copy(puan = yeniPuan) }
                    },
                )

                // Segment seçici: Maç Zorluğu (1-5)
                ZorlukSegmentBolumu(
                    seciliZorluk = raporTaslak.zorluk,
                    onSecildi = { secilen ->
                        titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val yeniZorluk = if (raporTaslak.zorluk == secilen) 0 else secilen
                        anlikRaporGuncelle { it.copy(zorluk = yeniZorluk) }
                    },
                )

                DudukAyirici()

                // Disiplin Sayaçları (+ / - basma ölçeği animasyonlu)
                Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.sm)) {
                    Text(
                        text = "Disiplin & Fauller",
                        style = DudukHltvType.BodyMediumBold13,
                        color = DudukHltvColors.TextPrimary,
                    )
                    SayacSatiri(
                        etiket = "Teknik Faul",
                        deger = raporTaslak.teknikFaul,
                        onAzalt = {
                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            anlikRaporGuncelle { it.copy(teknikFaul = (it.teknikFaul - 1).coerceAtLeast(0)) }
                        },
                        onArtir = {
                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            anlikRaporGuncelle { it.copy(teknikFaul = it.teknikFaul + 1) }
                        },
                    )
                    SayacSatiri(
                        etiket = "Sportmenlik Dışı Faul",
                        deger = raporTaslak.sportmenlikDisi,
                        onAzalt = {
                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            anlikRaporGuncelle { it.copy(sportmenlikDisi = (it.sportmenlikDisi - 1).coerceAtLeast(0)) }
                        },
                        onArtir = {
                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            anlikRaporGuncelle { it.copy(sportmenlikDisi = it.sportmenlikDisi + 1) }
                        },
                    )
                    SayacSatiri(
                        etiket = "Diskalifiye",
                        deger = raporTaslak.diskalifiye,
                        onAzalt = {
                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            anlikRaporGuncelle { it.copy(diskalifiye = (it.diskalifiye - 1).coerceAtLeast(0)) }
                        },
                        onArtir = {
                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            anlikRaporGuncelle { it.copy(diskalifiye = it.diskalifiye + 1) }
                        },
                    )
                }

                DudukAyirici()

                // Rapor metin alanları
                RaporMetinBolumu(
                    baslik = "Oyun Kuralları Notları",
                    yerTutucu = "Kritik düdükler, kural yorumları, mekanik notları…",
                    deger = raporTaslak.oyunKurallariNotlari,
                    onDegerDegisti = { raporTaslak = raporTaslak.copy(oyunKurallariNotlari = it) },
                    animasyonAcik = animasyonAcik,
                )
                RaporMetinBolumu(
                    baslik = "İletişim Notu",
                    yerTutucu = "Partner hakemler, masa görevlileri ve antrenörlerle iletişim…",
                    deger = raporTaslak.iletisimNotu,
                    onDegerDegisti = { raporTaslak = raporTaslak.copy(iletisimNotu = it) },
                    animasyonAcik = animasyonAcik,
                )
                RaporMetinBolumu(
                    baslik = "Gelişim Hedefi",
                    yerTutucu = "Bir sonraki maç için odaklanılacak nokta…",
                    deger = raporTaslak.gelisimHedefi,
                    onDegerDegisti = { raporTaslak = raporTaslak.copy(gelisimHedefi = it) },
                    animasyonAcik = animasyonAcik,
                )

                // Rapor tamamlandı anahtarı
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = DudukDimens.listRowCompactHeight)
                        .clip(DudukShape.Small)
                        .background(DudukHltvColors.SurfaceLevel2)
                        .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small)
                        .dudukTiklanabilir {
                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            anlikRaporGuncelle { it.copy(tamamlandi = !it.tamamlandi) }
                        }
                        .padding(horizontal = DudukSpacing.lg, vertical = DudukSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rapor tamamlandı",
                            style = DudukHltvType.BodyMediumBold13,
                            color = DudukHltvColors.TextPrimary,
                        )
                        Text(
                            text = "Dışa aktarmada tamamlanan rapor olarak işaretlenir",
                            style = MaterialTheme.typography.bodySmall,
                            color = DudukHltvColors.TextSecondary,
                        )
                    }
                    Spacer(Modifier.width(DudukSpacing.base))
                    Switch(
                        checked = raporTaslak.tamamlandi,
                        onCheckedChange = { secili ->
                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            anlikRaporGuncelle { it.copy(tamamlandi = secili) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DudukHltvColors.TextPureWhite,
                            checkedTrackColor = DudukHltvColors.WinGreen,
                            uncheckedThumbColor = DudukHltvColors.TextSecondary,
                            uncheckedTrackColor = DudukHltvColors.SurfaceLevel3,
                            uncheckedBorderColor = DudukHltvColors.BorderLevel2,
                        ),
                    )
                }
            }
        }

        Spacer(Modifier.height(DudukSpacing.base))
        DudukAyirici()
        Spacer(Modifier.height(DudukSpacing.base))

        // 4. Dışa aktarma biçim seçimi + "Dışa aktar" düğmesi
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.sm),
        ) {
            DisaAktarmaBicimi.entries.forEach { bicim ->
                DudukCip(
                    metin = bicim.etiket,
                    secili = seciliBicim == bicim,
                    tiklandi = { seciliBicim = bicim },
                )
            }
            Spacer(Modifier.weight(1f))
            DudukIkincilDugme(
                metin = "Dışa aktar",
                ikon = Icons.Outlined.Share,
                tiklandi = { onDisaAktar(seciliBicim) },
            )
        }
    }
}

@Composable
private fun KayitDurumuRozeti(
    durum: KayitGeriBildirimi,
    animasyonAcik: Boolean,
) {
    AnimatedVisibility(
        visible = durum != KayitGeriBildirimi.BOSTA,
        enter = if (animasyonAcik) fadeIn(tween(DudukHareket.SURE_HIZLI_MS)) else fadeIn(snap()),
        exit = if (animasyonAcik) fadeOut(tween(DudukHareket.SURE_ORTA_MS)) else fadeOut(snap()),
    ) {
        val metin = if (durum == KayitGeriBildirimi.KAYDEDILDI) "Kaydedildi" else "Kaydediliyor…"
        val renk = if (durum == KayitGeriBildirimi.KAYDEDILDI) DudukHltvColors.WinText else DudukHltvColors.TextSecondary
        Row(
            modifier = Modifier
                .clip(DudukShape.Pill)
                .background(DudukHltvColors.SurfaceLevel2)
                .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Pill)
                .padding(horizontal = DudukSpacing.sm, vertical = DudukSpacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
        ) {
            if (durum == KayitGeriBildirimi.KAYDEDILDI) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = renk,
                    modifier = Modifier.size(DudukDimens.rowIcon),
                )
            }
            Text(
                text = metin,
                style = DudukHltvType.BadgeMicro,
                color = renk,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun NotMetinAlani(
    deger: String,
    yerTutucu: String,
    onDegerDegisti: (String) -> Unit,
    minYukseklik: androidx.compose.ui.unit.Dp,
    animasyonAcik: Boolean,
) {
    var odakta by remember { mutableStateOf(false) }
    val kenarRengiState = animateColorAsState(
        targetValue = if (odakta) DudukHltvColors.FocusRing else DudukHltvColors.BorderLevel1,
        animationSpec = if (animasyonAcik) tween(DudukHareket.SURE_HIZLI_MS) else snap(),
        label = "notAlaniKenar",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minYukseklik)
            .clip(DudukShape.Small)
            .background(DudukHltvColors.SurfaceLevel2)
            .border(
                width = if (odakta) DudukDimens.selectedBorderWidth else DudukDimens.cardBorderWidth,
                color = kenarRengiState.value,
                shape = DudukShape.Small,
            )
            .padding(DudukSpacing.base),
    ) {
        if (deger.isEmpty()) {
            Text(
                text = yerTutucu,
                style = MaterialTheme.typography.bodyMedium,
                color = DudukHltvColors.TextSecondary,
            )
        }
        BasicTextField(
            value = deger,
            onValueChange = onDegerDegisti,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = DudukHltvColors.TextPrimary),
            cursorBrush = SolidColor(DudukHltvColors.LinkCyan),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minYukseklik - DudukSpacing.xxxl)
                .onFocusChanged { odakta = it.isFocused },
        )
    }
}

@Composable
private fun RaporMetinBolumu(
    baslik: String,
    yerTutucu: String,
    deger: String,
    onDegerDegisti: (String) -> Unit,
    animasyonAcik: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs)) {
        Text(
            text = baslik,
            style = DudukHltvType.BodyMediumBold13,
            color = DudukHltvColors.TextPrimary,
        )
        NotMetinAlani(
            deger = deger,
            yerTutucu = yerTutucu,
            onDegerDegisti = onDegerDegisti,
            minYukseklik = DudukDimens.listRowMatchHeight,
            animasyonAcik = animasyonAcik,
        )
    }
}

@Composable
private fun YildizSeciciBolumu(
    baslik: String,
    seciliPuan: Int,
    animasyonAcik: Boolean,
    onSecildi: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = baslik,
                style = DudukHltvType.BodyMediumBold13,
                color = DudukHltvColors.TextPrimary,
            )
            Text(
                text = if (seciliPuan in MacRaporu.MIN_DERECE..MacRaporu.MAX_DERECE) "$seciliPuan / 5" else "Seçilmedi",
                style = DudukHltvType.Numeric13,
                color = if (seciliPuan > 0) DudukHltvColors.StarGold else DudukHltvColors.TextSecondary,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (yildiz in MacRaporu.MIN_DERECE..MacRaporu.MAX_DERECE) {
                val aktif = yildiz <= seciliPuan
                val olcekState = animateFloatAsState(
                    targetValue = if (aktif) 1.08f else 1.0f,
                    animationSpec = if (animasyonAcik) DudukHareket.yayYildiz() else snap(),
                    label = "performansYildiz$yildiz",
                )
                IconButton(
                    onClick = { onSecildi(yildiz) },
                    modifier = Modifier
                        .size(DudukDimens.topBarTouchTarget)
                        .basmaOlcegi()
                        .semantics { contentDescription = "Performans puanı $yildiz yıldız" },
                ) {
                    Icon(
                        imageVector = if (aktif) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = if (aktif) DudukHltvColors.StarGold else DudukHltvColors.TextSecondary,
                        modifier = Modifier
                            .size(DudukDimens.navIconSize)
                            .graphicsLayer {
                                val s = olcekState.value
                                scaleX = s
                                scaleY = s
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun ZorlukSegmentBolumu(
    seciliZorluk: Int,
    onSecildi: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DudukSpacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Maç Zorluğu",
                style = DudukHltvType.BodyMediumBold13,
                color = DudukHltvColors.TextPrimary,
            )
            val etiket = ZORLUK_ETIKETLERI.getOrNull(seciliZorluk - 1) ?: "Seçilmedi"
            Text(
                text = if (seciliZorluk in MacRaporu.MIN_DERECE..MacRaporu.MAX_DERECE) "$seciliZorluk/5 · $etiket" else etiket,
                style = DudukHltvType.Numeric13,
                color = if (seciliZorluk > 0) DudukHltvColors.LinkCyan else DudukHltvColors.TextSecondary,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DudukSpacing.xs),
        ) {
            for (seviye in MacRaporu.MIN_DERECE..MacRaporu.MAX_DERECE) {
                val secili = seviye == seciliZorluk
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = DudukDimens.buttonHeight)
                        .clip(DudukShape.ExtraSmall)
                        .background(if (secili) DudukHltvColors.LinkCyanBg else DudukHltvColors.SurfaceLevel2)
                        .border(
                            width = if (secili) DudukDimens.selectedBorderWidth else DudukDimens.cardBorderWidth,
                            color = if (secili) DudukHltvColors.LinkCyan else DudukHltvColors.BorderLevel1,
                            shape = DudukShape.ExtraSmall,
                        )
                        .dudukTiklanabilir { onSecildi(seviye) }
                        .semantics { contentDescription = "Maç zorluğu $seviye" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = seviye.toString(),
                        style = DudukHltvType.Numeric16,
                        fontWeight = if (secili) FontWeight.Bold else FontWeight.Medium,
                        color = if (secili) DudukHltvColors.LinkCyan else DudukHltvColors.TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SayacSatiri(
    etiket: String,
    deger: Int,
    onAzalt: () -> Unit,
    onArtir: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = DudukDimens.listRowCompactHeight)
            .clip(DudukShape.Small)
            .background(DudukHltvColors.SurfaceLevel2)
            .border(DudukDimens.cardBorderWidth, DudukHltvColors.BorderLevel1, DudukShape.Small)
            .padding(start = DudukSpacing.lg, end = DudukSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = etiket,
            style = MaterialTheme.typography.bodyMedium,
            color = DudukHltvColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        Box(
            modifier = Modifier
                .size(DudukDimens.topBarTouchTarget)
                .clip(DudukShape.ExtraSmall)
                .dudukTiklanabilir(etkin = deger > 0, tiklandi = onAzalt)
                .semantics { contentDescription = "$etiket azalt" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Remove,
                contentDescription = null,
                tint = if (deger > 0) DudukHltvColors.TextPrimary else DudukHltvColors.SurfaceMuted,
                modifier = Modifier.size(DudukDimens.rowIcon),
            )
        }

        Text(
            text = deger.toString(),
            style = DudukHltvType.TitleStat20,
            color = if (deger > 0) DudukHltvColors.LinkCyan else DudukHltvColors.TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = DudukDimens.rankColumnWidth),
        )

        Box(
            modifier = Modifier
                .size(DudukDimens.topBarTouchTarget)
                .clip(DudukShape.ExtraSmall)
                .dudukTiklanabilir(tiklandi = onArtir)
                .semantics { contentDescription = "$etiket artır" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = DudukHltvColors.TextPrimary,
                modifier = Modifier.size(DudukDimens.rowIcon),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MacNotlariBolumuOynanmisPreview() {
    val ornekMac = ArsivMaci(
        anahtar = "ANK-101|2026-11-20|18:30",
        matchNumber = "ANK-101",
        matchType = "AGL",
        date = "2026-11-20",
        time = "18:30",
        hall = "Taha Akgül Spor Salonu",
        league = "U 16 Erkek",
        teamA = "Çankaya Üniversitesi",
        teamB = "TED Ankara Kolejliler",
        skor = Skor(ev = 74, deplasman = 68, kaynak = "tbf"),
    )
    DudukTheme {
        Box(modifier = Modifier.background(DudukHltvColors.BgPrimary).padding(DudukSpacing.xl)) {
            MacNotlariBolumu(
                mac = ornekMac,
                notlar = MacNotlari(
                    macAnahtari = ornekMac.anahtar,
                    not = MacNotu(ornekMac.anahtar, "Salon zemini biraz kaygandı.", 1700000000000L, 1700000600000L),
                    rapor = MacRaporu(
                        macAnahtari = ornekMac.anahtar,
                        puan = 4,
                        zorluk = 4,
                        teknikFaul = 1,
                        sportmenlikDisi = 1,
                        diskalifiye = 0,
                        oyunKurallariNotlari = "Son çeyrekte şut saati sıfırlama pozisyonu doğru yönetildi.",
                        iletisimNotu = "Masa ile göz teması iyiydi.",
                        gelisimHedefi = "Lead pozisyonunda derinliği koru.",
                        tamamlandi = true,
                    ),
                ),
                onNotKaydet = {},
                onRaporKaydet = {},
                onDisaAktar = {},
                onNotSil = {},
                simdi = LocalDateTime.of(2026, 11, 24, 12, 0),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MacNotlariBolumuGelecekPreview() {
    val gelecekMac = ArsivMaci(
        anahtar = "ANK-205|2026-11-28|19:00",
        matchNumber = "ANK-205",
        matchType = "BÖLGE",
        date = "2026-11-28",
        time = "19:00",
        hall = "Ankara Arena Küçük Salon",
        league = "Büyük Erkekler",
        teamA = "Ormanspor",
        teamB = "Mamak Belediyesi",
    )
    DudukTheme {
        Box(modifier = Modifier.background(DudukHltvColors.BgPrimary).padding(DudukSpacing.xl)) {
            MacNotlariBolumu(
                mac = gelecekMac,
                notlar = null,
                onNotKaydet = {},
                onRaporKaydet = {},
                onDisaAktar = {},
                simdi = LocalDateTime.of(2026, 11, 24, 12, 0),
            )
        }
    }
}
