package com.flugel.duduk

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.flugel.duduk.notify.BildirimYoneticisi
import com.flugel.duduk.ui.screens.HomeScreen
import com.flugel.duduk.ui.theme.DudukTheme

class MainActivity : ComponentActivity() {

    private var macAnahtariState by mutableStateOf<String?>(null)
    private var sekmeState by mutableStateOf<String?>(null)

    /** Her yeni intent'te artar; aynı extra ile gelen tekrar açılışlar da HomeScreen'de işlenir. */
    private var acilisOlayiState by mutableIntStateOf(0)

    private val bildirimIzinIsteyici = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Kullanıcı tercihini yaptı */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        // HLTV teması yalnız koyu: sistem çubuğu ikonları her zaman açık renk.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        bildirimIzniIsteGerekirse()
        // Yapılandırma değişikliğinde (döndürme) aynı intent'i yeniden işleme: gezinme yığını zaten saklı.
        if (savedInstanceState == null) intentOku(intent)

        setContent {
            DudukTheme {
                // v0.4.0 aşamalı ilk kare: ölçümde açılışın ~350 ms'si ana ekran ağacının ilk kompozisyonuydu.
                // İlk karede aynı yerleşimde hafif kabuk (AcilisKabugu) çizilir, tam ana ekran bir sonraki karede gelir.
                // İçerik hazır olunca HomeScreen reportFullyDrawn() çağırır (logcat "Fully drawn").
                var anaEkranHazir by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                if (anaEkranHazir) {
                    HomeScreen(
                        baslangicMacAnahtari = macAnahtariState,
                        baslangicSekme = sekmeState,
                        acilisOlayi = acilisOlayiState,
                    )
                } else {
                    com.flugel.duduk.ui.components.AcilisKabugu()
                    com.flugel.duduk.util.AcilisZamani.isaret("kabuk_kompozisyon")
                    androidx.compose.runtime.LaunchedEffect(Unit) {
                        androidx.compose.runtime.withFrameNanos { }
                        anaEkranHazir = true
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intentOku(intent)
    }

    private fun intentOku(intent: Intent?) {
        val macAnahtari = intent?.getStringExtra(BildirimYoneticisi.EXTRA_MAC_ANAHTARI)
        val sekme = intent?.getStringExtra("sekme")
        macAnahtariState = macAnahtari
        sekmeState = sekme
        if (macAnahtari != null || sekme != null) acilisOlayiState++
    }

    private fun bildirimIzniIsteGerekirse() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val durum = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            if (durum != PackageManager.PERMISSION_GRANTED) {
                bildirimIzinIsteyici.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
