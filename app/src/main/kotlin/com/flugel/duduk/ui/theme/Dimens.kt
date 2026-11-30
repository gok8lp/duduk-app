package com.flugel.duduk.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/** Yumuşak köşeler; RoundedCornerShape sürekli eğriyi yaklaşıklar, gerçek squircle değildir. */
object DudukShape {
    val None = RoundedCornerShape(0.dp)
    val Micro = RoundedCornerShape(4.dp)
    val ExtraSmall = RoundedCornerShape(8.dp)
    val Chip = RoundedCornerShape(20.dp)
    val Small = RoundedCornerShape(12.dp)
    val Medium = RoundedCornerShape(16.dp)
    val Large = RoundedCornerShape(20.dp)
    val ExtraLarge = RoundedCornerShape(28.dp)
    val Pill = RoundedCornerShape(50)           // yüzen alt çubuk, avatar, nokta
}

internal val DudukShapes = Shapes(
    extraSmall = DudukShape.ExtraSmall,
    small = DudukShape.Small,
    medium = DudukShape.Medium,
    large = DudukShape.Large,
    extraLarge = DudukShape.ExtraLarge,
)

/** 4dp ana ızgara; xxs=2dp yalnız optik mikro düzeltmeler içindir. */
object DudukSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 8.dp
    val base = 12.dp
    val lg = 12.dp
    val xl = 16.dp
    val xxl = 20.dp
    val xxxl = 24.dp
}

/** Varsayılan bileşen ölçüleri. Yükseklikleri metin ölçeklemesinde minimum olarak kullanın. */
object DudukDimens {
    val topBarHeight = 56.dp
    val topBarTouchTarget = 48.dp
    val topBarBackIcon = 24.dp
    val topBarActionIcon = 24.dp
    val bottomBarHeight = 64.dp
    val bottomBarFabSize = 56.dp
    val bottomBarFabGap = 8.dp
    val bottomBarOuterMargin = 12.dp
    val bottomNavIconVector = 24.dp
    val bottomNavIconBitmap = 24.dp
    val bottomNavDot = 4.dp
    val bottomListPadding = 96.dp
    val buttonHeight = 48.dp
    val filterRowHeight = 56.dp
    val tabRowHeight = 48.dp
    val listRowCompactHeight = 52.dp
    val listRowMatchHeight = 72.dp
    val featuredCardHeight = 96.dp
    val chipHeight = 48.dp
    val liveBadgeWidth = 40.dp
    val badgeHeight = 20.dp
    val dividerThickness = 1.dp
    val cardBorderWidth = 1.dp
    val selectedBorderWidth = 2.dp
    val teamLogoList = 20.dp
    val teamLogoRow = 40.dp
    val teamLogoDetail = 48.dp
    val teamLogoRanking = 36.dp          // z9d.java:1294 — sıralama satırı logosu (a14: a12'den taşındı)
    val rankColumnWidth = 40.dp
    val rowIcon = 16.dp
    val navIconSize = 24.dp
    val newsThumb = 72.dp
    val dialogMaxWidth = 360.dp
    const val featuredAspectRatio = 16f / 9f   // xf6.q öne çıkan haber görseli

    // Varsayılan kart/sheet blur sıfır; yalnız çubuk 16dp. Sıfır, haze modifier çağrısını kaldırmaz.
    val glassBlurRadius = 0.dp
    val glassTopBarBlurRadius = 16.dp
    val glassSheetBackdropBlurRadius = 0.dp
    val glassBorderWidth = 1.dp
}

/** [DudukShape] köşelerinin Dp değerleri (yalnız tek köşe/özel şekil gereken yerler için). */
object DudukRadius {
    val ExtraSmall = 8.dp
    val Chip = 20.dp
    val Small = 12.dp
}

/**
 * Eski hareket API'si korunur. Yaylar DudukMotion değerlerini paylaşır.
 * Süreler tween içindir; spring sabit süreli değildir. Hedef 120 Hz (8.33 ms/kare).
 */
object DudukHareket {
    // Tween süreleri (160–320 ms; nabız ayrı)
    const val SURE_HIZLI_MS = 160
    const val SURE_ORTA_MS = 240
    const val SURE_YILDIZ_MS = 280
    const val SURE_EKRAN_MS = 320
    const val SURE_NABIZ_MS = 1400

    // Basma ve mikro etkileşim ölçekleri
    const val BASMA_OLCEGI = 0.97f
    const val BASMA_KARARMA_ALFA = 0.08f
    const val YILDIZ_ACILIS_OLCEGI = 1.12f
    const val YILDIZ_KAPANIS_OLCEGI = 0.94f

    // Canlı rozet düşük maliyetli nabız sınırları
    const val CANLI_NABIZ_MIN_ALFA = 0.90f
    const val CANLI_NABIZ_MAX_ALFA = 1.0f
    const val CANLI_NABIZ_MIN_OLCEK = 1.0f
    const val CANLI_NABIZ_MAX_OLCEK = 1.0f

    // Cam (glass) alfa sabitleri
    const val CAM_ALFA_ANDROID12 = 1.0f
    const val CAM_UST_CUBUK_ALFA_ANDROID12 = 0.95f
    const val CAM_SAYFA_ALFA_ANDROID12 = 1.0f
    const val CAM_ALFA_ESKI = 1.0f

    // Giriş ve kayma mesafeleri
    val GirisKaymaMesafesi: Dp = 8.dp
    const val SEKME_KAYMA_BOLENI = 12
    const val ALT_EKRAN_GIRIS_KAYMA_BOLENI = 1
    const val ALT_EKRAN_PARALAKS_BOLENI = 4

    // Eğriler (Easing)
    val EgriIos = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val EgriAkici = FastOutSlowInEasing
    val EgriGiris = LinearOutSlowInEasing
    val EgriCikis = FastOutLinearInEasing

    // Yay (Spring) tanımları
    fun yayBasma(): SpringSpec<Float> = spring(
        dampingRatio = DudukMotion.PressDampingRatio,
        stiffness = DudukMotion.PressStiffness,
    )

    fun yaySekmeDp(): SpringSpec<Dp> = spring(
        dampingRatio = DudukMotion.TabDampingRatio,
        stiffness = DudukMotion.TabStiffness,
    )

    fun yaySekmeFloat(): SpringSpec<Float> = spring(
        dampingRatio = DudukMotion.TabDampingRatio,
        stiffness = DudukMotion.TabStiffness,
    )

    fun yayYildiz(): SpringSpec<Float> = spring(
        dampingRatio = DudukMotion.FeedbackDampingRatio,
        stiffness = DudukMotion.FeedbackStiffness,
    )

    fun yayYerDegistirme(): SpringSpec<IntOffset> = spring(
        dampingRatio = DudukMotion.NavigationDampingRatio,
        stiffness = DudukMotion.NavigationStiffness,
    )
}


/** Sayısal yay parametreleri; damping oranı boyutsuz, stiffness Compose spring birimindedir.
 * Push/pop ve sheet değerleri yeni entegrasyon içindir; bu dosya gezgin bağlamaz.
 */
object DudukMotion {
    const val PressDampingRatio = 0.86f
    const val PressStiffness = 700f
    const val TabDampingRatio = 0.90f
    const val TabStiffness = 500f
    const val FeedbackDampingRatio = 0.72f
    const val FeedbackStiffness = 600f
    const val NavigationDampingRatio = 1.0f
    const val NavigationStiffness = 380f
    const val SheetDampingRatio = 0.92f
    const val SheetStiffness = 420f
    const val ShimmerDurationMs = 1200
    const val ShimmerMaxAlpha = 0.10f
    const val FrameBudget120HzMs = 8.33f
}
