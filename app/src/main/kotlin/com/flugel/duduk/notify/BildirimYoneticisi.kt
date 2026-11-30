package com.flugel.duduk.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.flugel.duduk.MainActivity
import com.flugel.duduk.R
import com.flugel.duduk.data.model.Degisiklik
import com.flugel.duduk.data.model.DegisiklikTuru

class BildirimYoneticisi(private val context: Context) {

    fun kanallariOlustur() {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val kanallar = listOf(
            NotificationChannel(
                KANAL_ATAMA,
                "Atamalar ve Değişiklikler",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Yeni atama haftası, yeni maç ataması, atama değişikliği ve kaldırılması bildirimleri"
            },
            NotificationChannel(
                KANAL_HATIRLATMA,
                "Maç Hatırlatmaları",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Maç günü sabah, 1 gün önce ve 2 saat önce hatırlatmalar"
            },
            NotificationChannel(
                KANAL_SKOR,
                "Maç Skorları",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Görev aldığınız maçların skoru girildiğinde bildirim"
            },
        )
        kanallar.forEach { nm.createNotificationChannel(it) }
    }

    fun izinVarMi(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    fun testBildir(mesaj: Degisiklik): Boolean = gonder(
        "duduk_bildirim_testi".hashCode(), KANAL_ATAMA, mesaj.baslik, mesaj.ayrinti, null,
    )

    fun degisiklikBildir(degisiklik: Degisiklik) {
        if (!izinVarMi()) return
        val kanal = when (degisiklik.tur) {
            DegisiklikTuru.SKOR_GIRILDI -> KANAL_SKOR
            else -> KANAL_ATAMA
        }
        gonder(
            id = (degisiklik.tur.name + "|" + degisiklik.anahtar.orEmpty() + "|" + degisiklik.ayrinti).hashCode(),
            kanal = kanal,
            baslik = degisiklik.baslik,
            icerik = degisiklik.ayrinti,
            macAnahtari = degisiklik.anahtar,
        )
    }

    fun hatirlatmaBildir(aday: HatirlatmaAdayi): Boolean {
        if (!izinVarMi()) return false
        val m = aday.mac
        val icerik = HatirlatmaHesaplayici.hatirlatmaIcerigi(aday)
        return gonder(
            id = aday.anahtar.hashCode(),
            kanal = KANAL_HATIRLATMA,
            baslik = aday.tur.baslik,
            icerik = icerik,
            macAnahtari = m.anahtar,
        )
    }

    private fun gonder(id: Int, kanal: String, baslik: String, icerik: String, macAnahtari: String?): Boolean {
        if (!izinVarMi()) return false
        val yonetici = context.getSystemService(NotificationManager::class.java)
        if (yonetici.getNotificationChannel(kanal)?.importance == NotificationManager.IMPORTANCE_NONE) return false
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (macAnahtari != null) putExtra(EXTRA_MAC_ANAHTARI, macAnahtari)
            else putExtra("sekme", "maclarim")
        }
        val pi = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val bildirim = NotificationCompat.Builder(context, kanal)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(baslik)
            .setContentText(icerik)
            .setStyle(NotificationCompat.BigTextStyle().bigText(icerik))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        return runCatching { NotificationManagerCompat.from(context).notify(id, bildirim) }.isSuccess
    }

    companion object {
        const val KANAL_ATAMA = "duduk_atama"
        const val KANAL_HATIRLATMA = "duduk_hatirlatma"
        const val KANAL_SKOR = "duduk_skor"
        const val EXTRA_MAC_ANAHTARI = "extra_mac_anahtari"
    }
}
