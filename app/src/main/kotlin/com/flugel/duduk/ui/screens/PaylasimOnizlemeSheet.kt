package com.flugel.duduk.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.data.model.Skor
import com.flugel.duduk.domain.PaylasimKarti
import com.flugel.duduk.domain.PaylasimKartiOlusturucu
import com.flugel.duduk.ui.components.DudukBirincilDugme
import com.flugel.duduk.ui.components.DudukBosDurum
import com.flugel.duduk.ui.components.DudukIkincilDugme
import com.flugel.duduk.ui.components.IskeletGorunumu
import com.flugel.duduk.ui.components.PAYLASIM_KARTI_ORANI
import com.flugel.duduk.ui.components.PaylasimKartiGorunumu
import com.flugel.duduk.ui.components.TakimLogosu
import com.flugel.duduk.ui.components.basmaOlcegi
import com.flugel.duduk.ui.components.kartGoruntuYakalayici
import com.flugel.duduk.ui.components.metinOlarakPaylas
import com.flugel.duduk.ui.components.rememberAnimasyonlarAcikMi
import com.flugel.duduk.ui.components.rememberKartGoruntuYakalayici
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukMotion
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing
import com.flugel.duduk.ui.theme.DudukTheme
import com.flugel.duduk.ui.theme.DudukType
import kotlinx.coroutines.launch

/**
 * Maç paylaşım kartı önizleme alt sayfası.
 * ViewModel'e bağlı değildir; düz veri ve geri çağrılar alır.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaylasimOnizlemeSheet(
    kart: PaylasimKarti?,
    onKapat: () -> Unit,
    modifier: Modifier = Modifier,
    yukleniyor: Boolean = false,
    onGorselPaylasildi: (() -> Unit)? = null,
    onMetinPaylasildi: (() -> Unit)? = null,
    takimLogosu: @Composable (takimAdi: String, logoUrl: String?, boyut: Dp) -> Unit = { takimAdi, logoUrl, boyut ->
        TakimLogosu(takimAdi = takimAdi, logoUrl = logoUrl, boyut = boyut)
    },
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onKapat,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = DudukHltvColors.GlassSheetLegacy,
        contentColor = DudukHltvColors.TextPrimary,
        scrimColor = DudukHltvColors.ShadowScrim,
        shape = DudukShape.Medium,
    ) {
        PaylasimOnizlemeIcerigi(
            kart = kart,
            yukleniyor = yukleniyor,
            onKapat = onKapat,
            onGorselPaylasildi = onGorselPaylasildi,
            onMetinPaylasildi = onMetinPaylasildi,
            takimLogosu = takimLogosu,
        )
    }
}

/**
 * [PaylasimOnizlemeSheet] içeriği; önizleme kartını 4:5 ölçekli gösterir,
 * "Paylaş" (1080×1350 PNG) ve "Metin olarak paylaş" eylemlerini sunar.
 */
@Composable
fun PaylasimOnizlemeIcerigi(
    kart: PaylasimKarti?,
    onKapat: () -> Unit,
    modifier: Modifier = Modifier,
    yukleniyor: Boolean = false,
    onGorselPaylasildi: (() -> Unit)? = null,
    onMetinPaylasildi: (() -> Unit)? = null,
    takimLogosu: @Composable (takimAdi: String, logoUrl: String?, boyut: Dp) -> Unit = { takimAdi, logoUrl, boyut ->
        TakimLogosu(takimAdi = takimAdi, logoUrl = logoUrl, boyut = boyut)
    },
) {
    val context = LocalContext.current
    val titresim = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val yakalayici = rememberKartGoruntuYakalayici()
    var metinHatasi by remember(kart?.macAnahtari) { mutableStateOf<String?>(null) }

    val girisIlerleme = remember(kart?.macAnahtari) {
        Animatable(if (animasyonAcik) 0.94f else 1f)
    }
    LaunchedEffect(kart?.macAnahtari, animasyonAcik) {
        if (animasyonAcik) {
            girisIlerleme.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = DudukMotion.SheetDampingRatio,
                    stiffness = DudukMotion.SheetStiffness,
                ),
            )
        } else {
            girisIlerleme.snapTo(1f)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
        verticalArrangement = Arrangement.spacedBy(DudukSpacing.lg),
    ) {
        // Üst başlık ve kapatma düğmesi
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Maç Kartını Paylaş",
                    style = DudukHltvType.ScreenTitle22,
                    color = DudukHltvColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "4:5 görsel kart (1080×1350 PNG) veya metin",
                    style = DudukType.Footnote,
                    color = DudukHltvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onKapat,
                modifier = Modifier
                    .size(DudukDimens.topBarTouchTarget)
                    .basmaOlcegi(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Kapat",
                    tint = DudukHltvColors.TextSecondary,
                    modifier = Modifier.size(DudukDimens.navIconSize),
                )
            }
        }

        when {
            yukleniyor -> {
                Box(
                    modifier = Modifier
                        .widthIn(max = DudukDimens.dialogMaxWidth)
                        .fillMaxWidth()
                        .aspectRatio(PAYLASIM_KARTI_ORANI)
                        .align(Alignment.CenterHorizontally)
                        .clip(DudukShape.Medium)
                        .background(DudukHltvColors.SkeletonBase),
                )
                IskeletGorunumu(satirSayisi = 2)
            }

            kart == null -> {
                DudukBosDurum(
                    baslik = "Paylaşılacak maç bulunamadı",
                    aciklama = "Maç kaydı hazır olduğunda paylaşım kartı burada önizlenir.",
                    ikon = Icons.Outlined.Share,
                    eylemEtiketi = "Kapat",
                    eylem = onKapat,
                )
            }

            else -> {
                // Ölçekli 4:5 önizleme ve GraphicsLayer yakalama hedefi
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val olcek = girisIlerleme.value
                            scaleX = olcek
                            scaleY = olcek
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    PaylasimKartiGorunumu(
                        kart = kart,
                        takimLogosu = takimLogosu,
                        modifier = Modifier
                            .widthIn(max = DudukDimens.dialogMaxWidth)
                            .fillMaxWidth(0.88f)
                            .kartGoruntuYakalayici(yakalayici),
                    )
                }

                val etkinHata = yakalayici.hataMesaji ?: metinHatasi
                if (!etkinHata.isNullOrBlank()) {
                    Text(
                        text = etkinHata,
                        style = DudukType.Footnote,
                        color = DudukHltvColors.AlertCoral,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(DudukSpacing.base),
                ) {
                    DudukBirincilDugme(
                        metin = if (yakalayici.paylasiliyor) "Hazırlanıyor…" else "Paylaş",
                        ikon = Icons.Outlined.Share,
                        etkin = !yakalayici.paylasiliyor,
                        tiklandi = {
                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            metinHatasi = null
                            yakalayici.hatayiTemizle()
                            scope.launch {
                                val basarili = yakalayici.yakalaVePaylas(
                                    dosyaAdi = kart.dosyaAdi,
                                    paylasimMetni = kart.paylasimMetni,
                                )
                                if (basarili) {
                                    onGorselPaylasildi?.invoke()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    DudukIkincilDugme(
                        metin = "Metin olarak paylaş",
                        ikon = Icons.Outlined.Description,
                        tiklandi = {
                            titresim.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            metinHatasi = null
                            yakalayici.hatayiTemizle()
                            metinOlarakPaylas(context, kart.paylasimMetni)
                                .onSuccess { onMetinPaylasildi?.invoke() }
                                .onFailure { t ->
                                    metinHatasi = "Metin paylaşılamadı: ${t.localizedMessage ?: t.javaClass.simpleName}"
                                }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Spacer(Modifier.height(DudukSpacing.xs))
    }
}

@Preview(showBackground = true)
@Composable
private fun PaylasimOnizlemeIcerigiPreview() {
    val ornekMac = ArsivMaci(
        anahtar = "ANK-U14-2026-014|2026-11-24|18:30",
        matchNumber = "ANK-U14-2026-014",
        matchType = "BÖLGE",
        date = "2026-11-24",
        time = "18:30",
        hall = "MEB SPOR SALONU",
        league = "U 14 ERKEK C",
        grup = "B",
        teamA = "TED ANKARA KOLEJLİLER SK",
        teamB = "ERYAMAN BASKETBOL SK",
        hakemler = listOf("AHMET GÖKALP GÖKSU", "HAKEM 001"),
        skor = Skor(ev = 64, deplasman = 59, kaynak = "tbf"),
    )
    val kart = PaylasimKartiOlusturucu.olustur(
        mac = ornekMac,
        kullaniciAdi = "AHMET GÖKALP GÖKSU",
    )
    DudukTheme {
        Box(modifier = Modifier.background(DudukHltvColors.GlassSheetLegacy)) {
            PaylasimOnizlemeIcerigi(
                kart = kart,
                onKapat = {},
            )
        }
    }
}
