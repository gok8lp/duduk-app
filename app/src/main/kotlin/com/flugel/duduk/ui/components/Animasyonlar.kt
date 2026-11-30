package com.flugel.duduk.ui.components

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.flugel.duduk.ui.theme.DudukHareket
import kotlinx.coroutines.delay

/*
 * Ortak animasyon, basma ölçeği, liste ilk giriş ve ekran geçiş yardımcıları (a17-cam-animasyon).
 *
 * Performans & Erişilebilirlik İlkeleri:
 * 1. Tüm ölçek, alfa ve kayma animasyonları [Modifier.graphicsLayer] veya [Modifier.drawWithContent]
 *    lambda'ları içinde (yalnız Draw aşamasında) okunur; her karede recomposition tetiklenmez (60 fps).
 * 2. Sistemde animasyonlar kapalıysa (`Settings.Global.ANIMATOR_DURATION_SCALE == 0f`) tüm geçişler
 *    ve sonsuz animasyonlar devre dışı bırakılarak anında uygulanır.
 * 3. Liste öğesi ilk giriş animasyonu [LocalGorulenListeAnahtarlari] ile izlenir; yalnız ilk
 *    kompozisyonda çalışır, aşağı/yukarı kaydırmada tekrar etmez.
 */

/** Sistem ayarlarında animasyon ölçeğinin açık (> 0) olup olmadığını güvenli biçimde okur. */
fun animasyonlarAcikMi(context: Context): Boolean {
    return runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) > 0f
    }.getOrDefault(true)
}

/** Erişilebilirlik animasyon durumu için CompositionLocal (varsayılan `true`). */
val LocalDudukAnimasyonAcik = compositionLocalOf { true }

/**
 * Mevcut bağlamda animasyonların açık olup olmadığını döndürür.
 * Sistem `ANIMATOR_DURATION_SCALE` ayarı uygulama açıkken değişirse [ContentObserver] ile güncellenir.
 */
@Composable
fun rememberAnimasyonlarAcikMi(): Boolean {
    val context = LocalContext.current
    val ustTercih = LocalDudukAnimasyonAcik.current
    var sistemAcik by remember(context) { mutableStateOf(animasyonlarAcikMi(context)) }
    DisposableEffect(context) {
        val gozlemci = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                sistemAcik = animasyonlarAcikMi(context)
            }
        }
        val uri = runCatching {
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        }.getOrNull()
        if (uri != null) {
            runCatching { context.contentResolver.registerContentObserver(uri, false, gozlemci) }
        }
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(gozlemci) }
        }
    }
    return ustTercih && sistemAcik
}

/** Üst çubuğun kaydırma durumuna göre cam görünümünü yoğunlaştırması için CompositionLocal. */
val LocalDudukUstCubukKaydirildi = compositionLocalOf { false }

/** Liste ekranlarının kaydırma durumunu HomeScreen üst çubuğuna bildirmesi için geri çağrı. */
val LocalDudukKaydirmaBildirici = compositionLocalOf<(Boolean) -> Unit> { {} }

/**
 * Bir [LazyListState]'in kaydırılıp kaydırılmadığını (`firstVisibleItemIndex > 0` veya `offset > 6`)
 * yalnızca durum değiştiğinde ([derivedStateOf]) üst çubuğa bildirir. Her karede recomposition yapmaz.
 */
@Composable
fun DudukKaydirmaIzleyici(listeDurumu: LazyListState) {
    val bildirici = LocalDudukKaydirmaBildirici.current
    val kaydirildi by remember(listeDurumu) {
        derivedStateOf {
            listeDurumu.firstVisibleItemIndex > 0 || listeDurumu.firstVisibleItemScrollOffset > 6
        }
    }
    LaunchedEffect(kaydirildi) {
        bildirici(kaydirildi)
    }
}

/**
 * Liste/kart öğelerinin ilk kompozisyonda bir kez giriş animasyonu oynatıp
 * kaydırma sırasında tekrar etmemesi için görülen anahtarları tutan CompositionLocal.
 */
val LocalGorulenListeAnahtarlari = compositionLocalOf<MutableSet<Any>> { LinkedHashSet() }

/**
 * Ekran veya sekme düzeyinde görülen liste öğesi anahtarlarını saklayan kapsayıcı.
 */
@Composable
fun ListeGirisHafizasiSaglayici(
    anahtar: Any = Unit,
    icerik: @Composable () -> Unit,
) {
    val gorulenler = remember(anahtar) { LinkedHashSet<Any>() }
    CompositionLocalProvider(LocalGorulenListeAnahtarlari provides gorulenler, content = icerik)
}

/**
 * Kart, satır ve düğmeler için iOS tarzı basma geri bildirimi:
 * - Basılıyken ölçek `0.97f` ([DudukHareket.yayBasma] yay animasyonu) + hafif kararma (`%8` siyah).
 * - [interactionSource] verilirse doğrudan `collectIsPressedAsState()` kullanır (LazyColumn kaydırma
 *   gecikmesiyle tam uyumludur). Verilmezse `PointerEventPass.Initial` üzerinden olayları tüketmeden
 *   basma durumunu izler; mevcut `.clickable` ve ripple ile birlikte sorunsuz çalışır.
 * - Durum okuması yalnız `graphicsLayer` ve `drawWithContent` içinde yapılır (0 recomposition/kare).
 */
fun Modifier.basmaOlcegi(
    etkin: Boolean = true,
    basiliOlcek: Float = DudukHareket.BASMA_OLCEGI,
    kararmaAlfa: Float = DudukHareket.BASMA_KARARMA_ALFA,
    interactionSource: InteractionSource? = null,
): Modifier = composed {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    if (!etkin) return@composed Modifier

    var pointerBasili by remember { mutableStateOf(false) }
    val interactionBasili = interactionSource?.collectIsPressedAsState()?.value ?: false
    val basili = interactionBasili || pointerBasili

    val olcekState = animateFloatAsState(
        targetValue = if (basili) basiliOlcek else 1f,
        animationSpec = if (animasyonAcik) DudukHareket.yayBasma() else snap(),
        label = "basmaOlcegi",
    )
    val kararmaState = animateFloatAsState(
        targetValue = if (basili) kararmaAlfa else 0f,
        animationSpec = if (animasyonAcik) tween(durationMillis = DudukHareket.SURE_HIZLI_MS) else snap(),
        label = "basmaKararma",
    )

    val girisModifier = if (interactionSource == null) {
        Modifier.pointerInput(etkin) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pointerBasili = true
                try {
                    waitForUpOrCancellation(pass = PointerEventPass.Initial)
                } finally {
                    pointerBasili = false
                }
            }
        }
    } else {
        Modifier
    }

    this
        .then(girisModifier)
        .graphicsLayer {
            val s = olcekState.value
            scaleX = s
            scaleY = s
        }
        .drawWithContent {
            drawContent()
            val alfa = kararmaState.value
            if (alfa > 0.001f) {
                drawRect(color = Color.Black.copy(alpha = alfa))
            }
        }
}

/**
 * Ortak [MutableInteractionSource] üzerinden hem [basmaOlcegi] (0.97 yay ölçeği + hafif kararma)
 * hem de mevcut HLTV ripple ile uyumlu tıklama (`clickable` / `combinedClickable`) uygular.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.dudukTiklanabilir(
    etkin: Boolean = true,
    basiliOlcek: Float = DudukHareket.BASMA_OLCEGI,
    kararmaAlfa: Float = DudukHareket.BASMA_KARARMA_ALFA,
    uzunBasildi: (() -> Unit)? = null,
    tiklandi: () -> Unit,
): Modifier = composed {
    val etkilesim = remember { MutableInteractionSource() }
    val tiklamaModifier = if (uzunBasildi != null) {
        Modifier.combinedClickable(
            interactionSource = etkilesim,
            indication = LocalIndication.current,
            enabled = etkin,
            onClick = tiklandi,
            onLongClick = uzunBasildi,
        )
    } else {
        Modifier.clickable(
            interactionSource = etkilesim,
            indication = LocalIndication.current,
            enabled = etkin,
            onClick = tiklandi,
        )
    }
    this
        .basmaOlcegi(
            etkin = etkin,
            basiliOlcek = basiliOlcek,
            kararmaAlfa = kararmaAlfa,
            interactionSource = etkilesim,
        )
        .then(tiklamaModifier)
}

/**
 * LazyColumn öğelerinde ilk görünüşte hafif fade + yukarı kayma animasyonu.
 * [LocalGorulenListeAnahtarlari] sayesinde yalnız ilk kompozisyonda bir kez çalışır;
 * liste aşağı/yukarı kaydırıldığında tekrar etmez.
 */
fun Modifier.ilkGirisAnimasyonu(
    anahtar: Any,
    indeks: Int = 0,
    kaymaMesafesi: Dp = DudukHareket.GirisKaymaMesafesi,
): Modifier = composed {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val gorulenler = LocalGorulenListeAnahtarlari.current

    val ilkKez = remember(anahtar) {
        if (!animasyonAcik) {
            false
        } else {
            if (gorulenler.size > 600) {
                val ilk = gorulenler.firstOrNull()
                if (ilk != null) gorulenler.remove(ilk)
            }
            gorulenler.add(anahtar)
        }
    }

    // Performans (ios-kalite): daha önce görülmüş öğe (kaydırmada yeniden kompoze edilen satırların çoğu)
    // için Animatable, LaunchedEffect ve graphicsLayer katmanı hiç oluşturulmaz.
    if (!ilkKez) return@composed this

    val ilerleme = remember(anahtar) { Animatable(0f) }

    LaunchedEffect(anahtar, animasyonAcik) {
        if (!animasyonAcik) {
            if (ilerleme.value < 1f) ilerleme.snapTo(1f)
            return@LaunchedEffect
        }
        if (ilerleme.value < 1f) {
            val gecikme = (indeks.coerceIn(0, 5) * 18L)
            if (gecikme > 0L) delay(gecikme)
            ilerleme.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = DudukHareket.SURE_ORTA_MS,
                    easing = DudukHareket.EgriIos,
                ),
            )
        }
    }

    this.graphicsLayer {
        val t = ilerleme.value
        alpha = t
        translationY = (1f - t) * kaymaMesafesi.toPx()
    }
}

/**
 * Canlı rozet ve bildirim noktası için düşük maliyetli nabız animasyonu.
 * Yalnız bileşen görünürken (kompozisyondayken) ve sistem animasyonları açıkken çalışır;
 * değer yalnız `graphicsLayer` içinde okunur.
 */
fun Modifier.canliRozetNabiz(etkin: Boolean = true): Modifier = composed {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    if (!etkin || !animasyonAcik) return@composed Modifier

    val gecis = rememberInfiniteTransition(label = "canliRozetNabiz")
    val nabizState = gecis.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = DudukHareket.SURE_NABIZ_MS,
                easing = DudukHareket.EgriAkici,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "canliNabizFaz",
    )

    this.graphicsLayer {
        val t = nabizState.value
        alpha = DudukHareket.CANLI_NABIZ_MIN_ALFA +
            (DudukHareket.CANLI_NABIZ_MAX_ALFA - DudukHareket.CANLI_NABIZ_MIN_ALFA) * t
        val s = DudukHareket.CANLI_NABIZ_MIN_OLCEK +
            (DudukHareket.CANLI_NABIZ_MAX_OLCEK - DudukHareket.CANLI_NABIZ_MIN_OLCEK) * t
        scaleX = s
        scaleY = s
    }
}

/**
 * Yıldız filtresi açılıp kapandığında yıldız ikonuna kısa yaylı ölçek animasyonu uygular.
 */
fun Modifier.yildizFiltreOlcegi(aktif: Boolean): Modifier = composed {
    val animasyonAcik = rememberAnimasyonlarAcikMi()
    val olcek = remember { Animatable(1f) }
    var ilkDeger by remember { mutableStateOf(true) }

    LaunchedEffect(aktif) {
        if (ilkDeger) {
            ilkDeger = false
            return@LaunchedEffect
        }
        if (!animasyonAcik) {
            olcek.snapTo(1f)
            return@LaunchedEffect
        }
        val tepe = if (aktif) DudukHareket.YILDIZ_ACILIS_OLCEGI else DudukHareket.YILDIZ_KAPANIS_OLCEGI
        olcek.animateTo(
            targetValue = tepe,
            animationSpec = tween(durationMillis = DudukHareket.SURE_HIZLI_MS, easing = DudukHareket.EgriGiris),
        )
        olcek.animateTo(
            targetValue = 1f,
            animationSpec = DudukHareket.yayYildiz(),
        )
    }

    this.graphicsLayer {
        val s = olcek.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Kök sekme ve alt ekran (iOS push/pop) geçiş tanımları.
 */
object DudukGecisler {

    /**
     * Sekme geçişi: yumuşak crossfade + sekme sırasına göre hafif yatay kayma (`180–240 ms`).
     */
    fun <S> AnimatedContentTransitionScope<S>.sekmeGecisi(
        ileri: Boolean,
        animasyonAcik: Boolean,
    ): ContentTransform {
        if (!animasyonAcik) {
            return EnterTransition.None togetherWith ExitTransition.None
        }
        val giris = fadeIn(
            animationSpec = tween(
                durationMillis = DudukHareket.SURE_ORTA_MS,
                easing = DudukHareket.EgriIos,
            ),
        ) + slideInHorizontally(
            animationSpec = tween(
                durationMillis = DudukHareket.SURE_ORTA_MS,
                easing = DudukHareket.EgriIos,
            ),
        ) { tamGenislik ->
            val kayma = tamGenislik / DudukHareket.SEKME_KAYMA_BOLENI
            if (ileri) kayma else -kayma
        }

        val cikis = fadeOut(
            animationSpec = tween(
                durationMillis = DudukHareket.SURE_HIZLI_MS,
                easing = DudukHareket.EgriCikis,
            ),
        ) + slideOutHorizontally(
            animationSpec = tween(
                durationMillis = DudukHareket.SURE_ORTA_MS,
                easing = DudukHareket.EgriIos,
            ),
        ) { tamGenislik ->
            val kayma = tamGenislik / (DudukHareket.SEKME_KAYMA_BOLENI + 2)
            if (ileri) -kayma else kayma
        }

        return (giris togetherWith cikis).using(SizeTransform(clip = false))
    }

    /**
     * Alt ekran (ayrıntı) açılışı: iOS push benzeri sağdan kayma + fade (`300 ms`),
     * arkada kalan ekran hafif sola paralaks kayar.
     */
    fun <S> AnimatedContentTransitionScope<S>.altEkranAcilisGecisi(
        animasyonAcik: Boolean,
    ): ContentTransform {
        if (!animasyonAcik) {
            return EnterTransition.None togetherWith ExitTransition.None
        }
        val giris = fadeIn(
            animationSpec = tween(
                durationMillis = DudukHareket.SURE_ORTA_MS,
                easing = DudukHareket.EgriIos,
            ),
        ) + slideInHorizontally(
            animationSpec = tween(
                durationMillis = DudukHareket.SURE_EKRAN_MS,
                easing = DudukHareket.EgriIos,
            ),
        ) { tamGenislik -> tamGenislik / DudukHareket.ALT_EKRAN_GIRIS_KAYMA_BOLENI }

        val cikis = fadeOut(
            animationSpec = tween(
                durationMillis = DudukHareket.SURE_ORTA_MS,
                easing = DudukHareket.EgriIos,
            ),
        ) + slideOutHorizontally(
            animationSpec = tween(
                durationMillis = DudukHareket.SURE_EKRAN_MS,
                easing = DudukHareket.EgriIos,
            ),
        ) { tamGenislik -> -tamGenislik / DudukHareket.ALT_EKRAN_PARALAKS_BOLENI }

        return (giris togetherWith cikis).using(SizeTransform(clip = false))
    }

    /**
     * Alt ekran (ayrıntı) kapanışı (geri hareketi): iOS pop benzeri sağa kayarak çıkma + fade (`280 ms`),
     * alttaki ekran soldan yerine döner.
     */
    fun <S> AnimatedContentTransitionScope<S>.altEkranKapanisGecisi(
        animasyonAcik: Boolean,
    ): ContentTransform {
        if (!animasyonAcik) {
            return EnterTransition.None togetherWith ExitTransition.None
        }
        val giris = fadeIn(
            animationSpec = tween(
                durationMillis = DudukHareket.SURE_ORTA_MS,
                easing = DudukHareket.EgriIos,
            ),
        ) + slideInHorizontally(
            animationSpec = tween(
                durationMillis = DudukHareket.SURE_EKRAN_MS,
                easing = DudukHareket.EgriIos,
            ),
        ) { tamGenislik -> -tamGenislik / DudukHareket.ALT_EKRAN_PARALAKS_BOLENI }

        val cikis = fadeOut(
            animationSpec = tween(
                durationMillis = DudukHareket.SURE_ORTA_MS,
                easing = DudukHareket.EgriCikis,
            ),
        ) + slideOutHorizontally(
            animationSpec = tween(
                durationMillis = DudukHareket.SURE_EKRAN_MS,
                easing = DudukHareket.EgriIos,
            ),
        ) { tamGenislik -> tamGenislik / DudukHareket.ALT_EKRAN_GIRIS_KAYMA_BOLENI }

        return (giris togetherWith cikis).using(SizeTransform(clip = false))
    }
}
