package com.flugel.duduk.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.flugel.duduk.domain.MacYildizi

object YildizVarsayilanlari {
    /** HLTV koyu temadaki önem yıldızı altın/kehribar rengi. */
    val AltinSarisi = Color(0xFFF5A623)
}

/**
 * HLTV maç satırındaki gibi küçük ve yoğun 0–5 önem yıldızı göstergesi (`★`).
 *
 * @param yildiz Gösterilecek yıldız sayısı (`0..5` aralığına kırpılır).
 * @param modifier Dış yerleşim düzenleyicisi.
 * @param renk Dolu yıldız rengi (varsayılan HLTV altın sarısı).
 * @param boyut Tek bir yıldız ikonunun kenar ölçüsü (HLTV gibi küçük: varsayılan `11.dp`).
 * @param aralik Yıldızlar arası yatay boşluk (yoğun görünüm için varsayılan `1.dp`).
 * @param bosYildizlariGoster `false` (varsayılan) ise yalnız `yildiz` adet dolu yıldız çizer ve `0` yıldızda
 *   hiçbir şey çizmez; `true` ise 5 yuvanın tamamını (kalanları [bosRenk] ile sönük) çizer.
 * @param bosRenk [bosYildizlariGoster] açıkken boş yıldızların rengi.
 */
@Composable
fun YildizGostergesi(
    yildiz: Int,
    modifier: Modifier = Modifier,
    renk: Color = YildizVarsayilanlari.AltinSarisi,
    boyut: Dp = 11.dp,
    aralik: Dp = 1.dp,
    bosYildizlariGoster: Boolean = false,
    bosRenk: Color = renk.copy(alpha = 0.24f),
) {
    val adet = yildiz.coerceIn(MacYildizi.MIN_YILDIZ, MacYildizi.MAX_YILDIZ)
    if (adet == 0 && !bosYildizlariGoster) return

    val toplamSlot = if (bosYildizlariGoster) MacYildizi.MAX_YILDIZ else adet
    Row(
        modifier = modifier.semantics {
            contentDescription = "$adet yıldız"
        },
        horizontalArrangement = Arrangement.spacedBy(aralik),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until toplamSlot) {
            val dolu = i < adet
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = if (dolu) renk else bosRenk,
                modifier = Modifier.size(boyut),
            )
        }
    }
}

/**
 * [MacYildizi] modelini doğrudan alan kolaylık yüklemesi.
 */
@Composable
fun YildizGostergesi(
    macYildizi: MacYildizi,
    modifier: Modifier = Modifier,
    renk: Color = YildizVarsayilanlari.AltinSarisi,
    boyut: Dp = 11.dp,
    aralik: Dp = 1.dp,
    bosYildizlariGoster: Boolean = false,
    bosRenk: Color = renk.copy(alpha = 0.24f),
) {
    YildizGostergesi(
        yildiz = macYildizi.yildiz,
        modifier = modifier,
        renk = renk,
        boyut = boyut,
        aralik = aralik,
        bosYildizlariGoster = bosYildizlariGoster,
        bosRenk = bosRenk,
    )
}
