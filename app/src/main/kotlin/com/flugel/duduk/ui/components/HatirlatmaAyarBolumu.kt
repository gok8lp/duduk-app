package com.flugel.duduk.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.flugel.duduk.data.store.KullaniciAyarlari
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHareket
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukSpacing
import java.util.Locale

/**
 * Ayarlar ekranı için ViewModel'den bağımsız maç hatırlatma ayarları bölümü.
 * Maç günü sabah hatırlatması (ayarlanabilir saat), maçtan 2 saat önce ve 1 gün önce tercihlerini yönetir.
 */
@Composable
fun HatirlatmaAyarBolumu(
    bildirimAcik: Boolean,
    sabahAcik: Boolean,
    sabahSaat: Int,
    sabahDakika: Int,
    ikiSaatAcik: Boolean,
    birGunAcik: Boolean,
    onSabahDegisti: (acik: Boolean, saat: Int, dakika: Int) -> Unit,
    onIkiSaatDegisti: (Boolean) -> Unit,
    onBirGunDegisti: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    sabahSecenekleri: List<Pair<Int, Int>> = KullaniciAyarlari.SABAH_HATIRLATMA_SECENEKLERI,
) {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val gecerliSaat = KullaniciAyarlari.gecerliSabahSaat(sabahSaat)
    val gecerliDakika = KullaniciAyarlari.gecerliSabahDakika(sabahDakika)
    val seciliSaatMetni = remember(gecerliSaat, gecerliDakika) {
        String.format(Locale.US, "%02d:%02d", gecerliSaat, gecerliDakika)
    }
    val saatEtiketleri = remember(sabahSecenekleri) {
        sabahSecenekleri.map { (s, d) -> String.format(Locale.US, "%02d:%02d", s, d) }
    }
    val seciliIndeks = remember(sabahSecenekleri, gecerliSaat, gecerliDakika) {
        sabahSecenekleri.indexOfFirst { it.first == gecerliSaat && it.second == gecerliDakika }
            .takeIf { it >= 0 }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        DudukUstYazi(metin = "Maç Hatırlatmaları")
        DudukKart(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DudukSpacing.xl),
            icDolgu = PaddingValues(vertical = DudukSpacing.sm),
        ) {
            HatirlatmaAnahtarSatiri(
                baslik = "Maç günü sabah hatırlatması",
                aciklama = "Maç günü $seciliSaatMetni · saatsiz maçlarda da çalışır",
                secili = sabahAcik,
                etkin = bildirimAcik,
                onDegisti = { yeni -> onSabahDegisti(yeni, gecerliSaat, gecerliDakika) },
            )

            AnimatedVisibility(
                visible = bildirimAcik && sabahAcik,
                enter = if (animasyonAcik) {
                    expandVertically(
                        animationSpec = tween(DudukHareket.SURE_ORTA_MS, easing = DudukHareket.EgriIos),
                    ) + fadeIn(animationSpec = tween(DudukHareket.SURE_HIZLI_MS))
                } else {
                    EnterTransition.None
                },
                exit = if (animasyonAcik) {
                    shrinkVertically(
                        animationSpec = tween(DudukHareket.SURE_ORTA_MS, easing = DudukHareket.EgriIos),
                    ) + fadeOut(animationSpec = tween(DudukHareket.SURE_HIZLI_MS))
                } else {
                    ExitTransition.None
                },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = DudukSpacing.sm),
                ) {
                    Text(
                        text = "Sabah hatırlatma saati",
                        style = MaterialTheme.typography.labelMedium,
                        color = DudukHltvColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = DudukSpacing.xl),
                    )
                    Spacer(Modifier.height(DudukSpacing.xs))
                    DudukCipSatiri(
                        secenekler = saatEtiketleri,
                        seciliIndeks = seciliIndeks,
                        secildi = { indeks ->
                            val secim = sabahSecenekleri.getOrNull(indeks) ?: return@DudukCipSatiri
                            onSabahDegisti(true, secim.first, secim.second)
                        },
                    )
                }
            }

            DudukAyirici()

            HatirlatmaAnahtarSatiri(
                baslik = "Maçtan 2 saat önce",
                aciklama = "Başlamadan 2 saat önce hatırlatır · sessiz saate uyar",
                secili = ikiSaatAcik,
                etkin = bildirimAcik,
                onDegisti = onIkiSaatDegisti,
            )

            DudukAyirici()

            HatirlatmaAnahtarSatiri(
                baslik = "Maçtan 1 gün önce",
                aciklama = "Bir önceki gün hatırlatır · sessiz saate uyar",
                secili = birGunAcik,
                etkin = bildirimAcik,
                onDegisti = onBirGunDegisti,
            )

            DudukAyirici()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bedtime,
                    contentDescription = null,
                    tint = DudukHltvColors.TextSecondary,
                    modifier = Modifier.size(DudukDimens.rowIcon),
                )
                Spacer(Modifier.width(DudukSpacing.sm))
                Text(
                    text = "Pil dostu: yalnız sıradaki en yakın hatırlatma planlanır. Gece 23:00–07:00 arası sessiz saattir (sabah hatırlatması hariç).",
                    style = MaterialTheme.typography.bodySmall,
                    color = DudukHltvColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun HatirlatmaAnahtarSatiri(
    baslik: String,
    aciklama: String,
    secili: Boolean,
    etkin: Boolean,
    onDegisti: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = DudukDimens.listRowCompactHeight)
            .padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.base),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = baslik,
                style = MaterialTheme.typography.titleSmall,
                color = if (etkin) DudukHltvColors.TextPrimary else DudukHltvColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(DudukSpacing.xxs))
            Text(
                text = aciklama,
                style = MaterialTheme.typography.bodySmall,
                color = DudukHltvColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(DudukSpacing.lg))
        Switch(
            checked = secili,
            onCheckedChange = onDegisti,
            enabled = etkin,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DudukHltvColors.TextPureWhite,
                checkedTrackColor = DudukHltvColors.BrandBlue,
                uncheckedThumbColor = DudukHltvColors.TextSecondary,
                uncheckedTrackColor = DudukHltvColors.SurfaceLevel2,
                uncheckedBorderColor = DudukHltvColors.BorderLevel2,
            ),
        )
    }
}
