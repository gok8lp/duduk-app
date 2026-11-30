package com.flugel.duduk.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.flugel.duduk.DudukApp
import com.flugel.duduk.MainActivity
import com.flugel.duduk.data.model.ArsivMaci
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import com.flugel.duduk.ui.components.geriSayimMetni
import java.time.LocalDateTime

object SiradakiMacSecici {
    /** Kullanıcının oynanmamış gelecek maçları arasından en yakın olanını seçer; yoksa en son oynadığı maçı döndürür. */
    fun sec(
        maclar: Collection<ArsivMaci>,
        hakemAdi: String,
        simdi: LocalDateTime,
    ): Pair<ArsivMaci?, Boolean> {
        val benimkiler = maclar.filter { it.etkin && it.gorevliMi(hakemAdi) }
        val siradaki = benimkiler
            .filter { it.skor == null && HatirlatmaHesaplayici.macZamani(it)?.isBefore(simdi) == false }
            .minByOrNull { it.date + " " + it.time }
        if (siradaki != null) return siradaki to true

        val sonMac = benimkiler
            .filter { HatirlatmaHesaplayici.macZamani(it)?.isAfter(simdi) == false }
            .maxByOrNull { it.date + " " + it.time }
        return sonMac to false
    }
}

class SiradakiMacWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? DudukApp
        val ayar = app?.ayarlarDeposu?.oku()
        val hakemAdi = ayar?.hakemAdi ?: "AHMET GÖKALP GÖKSU"
        val maclar = app?.depo?.arsivFlow?.value?.maclar?.values.orEmpty()
        val simdi = LocalDateTime.now(HatirlatmaHesaplayici.TR_SAAT_DILIMI)
        val (mac, gelecekMi) = SiradakiMacSecici.sec(maclar, hakemAdi, simdi)

        provideContent {
            GlanceTheme {
                WidgetIcerigi(mac = mac, gelecekMi = gelecekMi, hakemAdi = hakemAdi, simdi = simdi)
            }
        }
    }

    @Composable
    private fun WidgetIcerigi(
        mac: ArsivMaci?,
        gelecekMi: Boolean,
        hakemAdi: String,
        simdi: LocalDateTime,
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(20.dp)
                .background(GlanceTheme.colors.surface)
                .clickable(actionStartActivity<MainActivity>(actionParametersOf()))
                .padding(14.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            if (mac == null) {
                Text(
                    text = "Düdük · Sıradaki Maçım",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = "Yaklaşan atama bulunmuyor. Yenilemek için dokunun.",
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
                )
            } else {
                val geriSayim = if (gelecekMi) geriSayimMetni(mac, simdi) else null
                val baslik = if (gelecekMi) {
                    "SIRADAKİ MAÇIM" + (geriSayim?.let { " · $it" } ?: "")
                } else {
                    "SON MAÇIM"
                }
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    Text(
                        text = baslik,
                        style = TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = "${mac.teamA} – ${mac.teamB}",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(2.dp))
                val skor = mac.skor
                val altSatir = if (skor != null) {
                    "Skor: ${skor.ev}–${skor.deplasman} · ${mac.date} · ${mac.league}"
                } else {
                    val rol = mac.hakemPozisyonu(hakemAdi)?.let { "$it. Hakem" } ?: "Masa"
                    "${mac.date} ${mac.time} · ${mac.hall} ($rol)"
                }
                Text(
                    text = altSatir,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 12.sp,
                    ),
                    maxLines = 2,
                )
            }
        }
    }

    companion object {
        suspend fun tumunuGuncelle(context: Context) {
            SiradakiMacWidget().updateAll(context)
        }
    }
}

class SiradakiMacWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SiradakiMacWidget()
}
