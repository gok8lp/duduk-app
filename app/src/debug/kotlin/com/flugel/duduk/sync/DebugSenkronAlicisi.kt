package com.flugel.duduk.sync

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.flugel.duduk.DudukApp
import com.flugel.duduk.data.model.Degisiklik
import com.flugel.duduk.data.model.DegisiklikTuru
import kotlinx.coroutines.launch

/** Yalnız debug APK: ADB/DUMP izniyle arka plan ve bildirim görünürlüğü doğrulaması. */
class DebugSenkronAlicisi : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.getBooleanExtra("bildirimleriTemizle", false)) {
            context.getSystemService(NotificationManager::class.java).cancelAll()
            return
        }
        if (intent.getBooleanExtra("bildirimTesti", false)) {
            val app = context.applicationContext as DudukApp
            val bekleyen = goAsync()
            app.uygulamaKapsami.launch {
                try {
                    val ayar = app.ayarlarDeposu.oku()
                    if (ayar.bildirimAcik) {
                        val mac = app.depo.arsivFlow.value.maclar.values
                            .filter { it.etkin && it.gorevliMi(ayar.hakemAdi) }
                            .minByOrNull { it.date + " " + it.time }
                        listOf(
                            Degisiklik(DegisiklikTuru.YENI_HAFTA, null, "TEST · Yeni atama haftası yayınlandı", "Deneme bildirimi; gerçek yeni hafta değildir."),
                            Degisiklik(DegisiklikTuru.YENI_ATAMA, mac?.anahtar, "TEST · Yeni maç atandı", "Deneme bildirimi; maç ayrıntısını açmak için dokunun."),
                        ).forEach(app.bildirimYoneticisi::degisiklikBildir)
                    }
                } finally { bekleyen.finish() }
            }
            return
        }
        SenkronZamanlayici.hemenSenkronla(context)
    }
}
