package com.flugel.duduk.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.flugel.duduk.DudukApp

/**
 * Telefon yeniden başlatıldığında (`ACTION_BOOT_COMPLETED`) veya uygulama güncellendiğinde
 * (`ACTION_MY_PACKAGE_REPLACED`) WorkManager periyodik kontrolünü ve maç hatırlatmalarını yeniden kurar.
 */
class AcilisAlicisi : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val eylem = intent?.action ?: return
        if (eylem == Intent.ACTION_BOOT_COMPLETED || eylem == Intent.ACTION_MY_PACKAGE_REPLACED) {
            SenkronZamanlayici.periyodikKur(context)
            (context.applicationContext as? DudukApp)?.acilisSonrasiPlanla()
        }
    }
}
