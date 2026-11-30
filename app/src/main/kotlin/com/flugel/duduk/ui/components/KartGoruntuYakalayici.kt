package com.flugel.duduk.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val PAYLASIM_KLASORU = "paylasim"
private const val AZAMI_ONBELLEK_DOSYASI = 10

/**
 * Bir Composable içeriğini [GraphicsLayer] üzerinden yakalayıp
 * `cacheDir/paylasim/` altına 1080×1350 PNG olarak yazan ve FileProvider ile paylaşan durum tutucu.
 */
@Stable
class KartGoruntuYakalayiciDurumu internal constructor(
    internal val graphicsLayer: GraphicsLayer,
    private val context: Context,
) {
    var paylasiliyor by mutableStateOf(false)
        private set

    var hataMesaji by mutableStateOf<String?>(null)
        private set

    fun hatayiTemizle() {
        hataMesaji = null
    }

    /**
     * Yakalanan Composable katmanını 1080×1350 PNG dosyasına yazar ve
     * Android `ACTION_SEND` (`image/png`) paylaşım seçicisini açar.
     */
    suspend fun yakalaVePaylas(
        dosyaAdi: String,
        paylasimMetni: String? = null,
        seciciBasligi: String = "Maç Kartını Paylaş",
    ): Boolean {
        if (paylasiliyor) return false
        paylasiliyor = true
        hataMesaji = null
        return try {
            if (graphicsLayer.size.width <= 0 || graphicsLayer.size.height <= 0) {
                withFrameNanos { }
            }
            if (graphicsLayer.size.width <= 0 || graphicsLayer.size.height <= 0) {
                hataMesaji = "Kart görüntüsü henüz hazır değil."
                return false
            }

            val imageBitmap = graphicsLayer.toImageBitmap()
            val dosya = withContext(Dispatchers.IO) {
                pngDosyasinaYaz(
                    context = context,
                    hamBitmap = imageBitmap.asAndroidBitmap(),
                    dosyaAdi = dosyaAdi,
                )
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                dosya,
            )
            gorselSeciciAc(
                context = context,
                uri = uri,
                paylasimMetni = paylasimMetni,
                seciciBasligi = seciciBasligi,
            )
            true
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            hataMesaji = if (t is IllegalArgumentException) {
                "Paylaşım dosya sağlayıcısı hazır değil."
            } else {
                "Kart paylaşılamadı: ${t.localizedMessage ?: t.javaClass.simpleName}"
            }
            false
        } finally {
            paylasiliyor = false
        }
    }
}

@Composable
fun rememberKartGoruntuYakalayici(): KartGoruntuYakalayiciDurumu {
    val graphicsLayer = rememberGraphicsLayer()
    val context = LocalContext.current
    return remember(graphicsLayer, context) {
        KartGoruntuYakalayiciDurumu(
            graphicsLayer = graphicsLayer,
            context = context,
        )
    }
}

/**
 * Bağlandığı Composable'ın çizimini [KartGoruntuYakalayiciDurumu.graphicsLayer] içine kaydeder
 * ve görünür tuvale de çizer.
 */
fun Modifier.kartGoruntuYakalayici(durum: KartGoruntuYakalayiciDurumu): Modifier =
    this.drawWithContent {
        durum.graphicsLayer.record {
            this@drawWithContent.drawContent()
        }
        drawLayer(durum.graphicsLayer)
    }

/**
 * Yalnız düz metin (`text/plain`) olarak sistem paylaşım seçicisini açar.
 */
fun metinOlarakPaylas(
    context: Context,
    metin: String,
    seciciBasligi: String = "Maç Bilgisini Paylaş",
): Result<Unit> = runCatching {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, metin)
    }
    val secici = Intent.createChooser(intent, seciciBasligi).apply {
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    context.startActivity(secici)
}

private fun pngDosyasinaYaz(
    context: Context,
    hamBitmap: Bitmap,
    dosyaAdi: String,
): File {
    val klasor = File(context.cacheDir, PAYLASIM_KLASORU).also { it.mkdirs() }
    eskiDosyalariTemizle(klasor, korunacakAd = dosyaAdi)

    val guvenliAd = File(dosyaAdi).name.ifBlank { "duduk-mac-kart.png" }
    val hedefDosya = File(klasor, guvenliAd)

    val yazilimBitmap = if (hamBitmap.config == Bitmap.Config.HARDWARE) {
        hamBitmap.copy(Bitmap.Config.ARGB_8888, false) ?: hamBitmap
    } else {
        hamBitmap
    }
    val olcekliBitmap = if (yazilimBitmap.width != PAYLASIM_KARTI_EN_PX || yazilimBitmap.height != PAYLASIM_KARTI_BOY_PX) {
        Bitmap.createScaledBitmap(yazilimBitmap, PAYLASIM_KARTI_EN_PX, PAYLASIM_KARTI_BOY_PX, true)
    } else {
        yazilimBitmap
    }

    try {
        FileOutputStream(hedefDosya).use { cikti ->
            if (!olcekliBitmap.compress(Bitmap.CompressFormat.PNG, 100, cikti)) {
                error("PNG dosyası oluşturulamadı")
            }
            cikti.flush()
        }
    } finally {
        if (olcekliBitmap !== yazilimBitmap && olcekliBitmap !== hamBitmap) {
            olcekliBitmap.recycle()
        }
        if (yazilimBitmap !== hamBitmap) {
            yazilimBitmap.recycle()
        }
    }
    return hedefDosya
}

private fun eskiDosyalariTemizle(klasor: File, korunacakAd: String) {
    val dosyalar = klasor.listFiles()?.filter { it.isFile && it.name != korunacakAd } ?: return
    if (dosyalar.size < AZAMI_ONBELLEK_DOSYASI) return
    dosyalar
        .sortedByDescending { it.lastModified() }
        .drop(AZAMI_ONBELLEK_DOSYASI - 1)
        .forEach { runCatching { it.delete() } }
}

private fun gorselSeciciAc(
    context: Context,
    uri: Uri,
    paylasimMetni: String?,
    seciciBasligi: String,
) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        if (!paylasimMetni.isNullOrBlank()) {
            putExtra(Intent.EXTRA_TEXT, paylasimMetni)
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = ClipData.newRawUri(null, uri)
    }
    val secici = Intent.createChooser(intent, seciciBasligi).apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    context.startActivity(secici)
}
