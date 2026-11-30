package com.flugel.duduk.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/** Düdük koyu paleti. Eski HLTV sembolleri kaynak uyumluluğu için korunur.
 * Dolgu mavileri beyaz etiket; LinkCyan ise koyu yüzey üzerinde bağlantı içindir.
 * Kartlar opaktır; cam yalnız gezinme yüzeylerine ayrılır.
 */
object DudukHltvColors {
    val BgPrimary = Color(0xFF171C24)
    val BgHeaderDivider = Color(0xFF131820)
    val SurfaceLevel1 = Color(0xFF202733)
    val BorderLevel1 = Color(0xFF34404F)
    val SurfaceLevel2 = Color(0xFF2A3442)
    val BorderLevel2 = Color(0xFF435163)
    val SurfaceLevel3 = Color(0xFF354151)
    val BorderLevel3 = Color(0xFF536377)
    val RowEven = Color(0xFF242D39)
    val RowOdd = Color(0xFF202733)
    val SurfaceMuted = Color(0xFF435163)
    val BorderSubtle = Color(0x24FFFFFF)
    val ListDivider = Color(0x1AFFFFFF)
    val SelectedRowBg = Color(0xFF223C59)

    val TextPrimary = Color(0xFFF3F5F7)
    val TextSecondary = Color(0xFFB8C3D1)
    val TextPureWhite = Color(0xFFFFFFFF)
    val TextNearWhite = Color(0xFFF8FAFC)
    val TextFadedLevel1 = Color(0xFFB8C3D1)
    val TextFadedLevel2 = Color(0xFFB8C3D1)
    val TextFadedLevel3 = Color(0xFFBCC7D5)
    val MetaSlate = Color(0xFFB0BECE)

    val AccentBlue = Color(0xFF1769E0)
    val BrandBlue = Color(0xFF1769E0)
    val LinkCyan = Color(0xFF70BCFF)
    val LinkCyanBg = Color(0xFF213D59)

    val WinGreen = Color(0xFF23834C)
    val WinBarGreen = Color(0xFF62D694)
    val LossRed = Color(0xFFFF8F96)
    val LossBarRed = Color(0xFFB83948)
    val AlertCoral = Color(0xFFFFAAA5)
    val LiveBadgeBg = Color(0xFFB42D40)
    val MajorBadgeBg = Color(0xFF513920)
    val MajorBadgeText = Color(0xFFFFCD8A)
    val StarGold = Color(0xFFFFD16A)
    val FeaturedGold = Color(0xFFFFCB55)
    val RankGold = Color(0xFFFFD16A)
    val RankSilver = Color(0xFFCCD5DF)
    val RankBronze = Color(0xFFE9B58F)
    val HomeSideBlue = Color(0xFF70BCFF)
    val AwaySideGold = Color(0xFFFFCB55)
    val ShadowScrim = Color(0x66000000)

    val GlassSurfaceAndroid12 = Color(0xFF202733)
    val GlassSurfaceSelectedAndroid12 = Color(0xFF2A3442)
    val GlassTopBarAndroid12 = Color(0xF2171C24)
    val GlassSheetAndroid12 = Color(0xFF202733)

    val GlassSurfaceLegacy = Color(0xFF202733)
    val GlassSurfaceSelectedLegacy = Color(0xFF2A3442)
    val GlassTopBarLegacy = Color(0xFF171C24)
    val GlassSheetLegacy = Color(0xFF202733)

    val GlassBorderLight = Color(0x14FFFFFF)
    val GlassBorderStrong = Color(0x24FFFFFF)
    val GlassHighlightTop = Color(0x0AFFFFFF)
    val GlassHighlightMid = Color(0x00FFFFFF)
    val GlassPillIndicator = Color(0xFF223C59)
    val GlassPillIndicatorBorder = Color(0x6670BCFF)
    val PressScrim = Color(0x14000000)

    // Parlak semantik ön planlar; beyaz etiketli eski rozet dolgularından ayrıdır.
    val WinText = Color(0xFF62D694)
    val LossText = Color(0xFFFF8F96)
    val FocusRing = Color(0xFF70BCFF)
    val SkeletonBase = Color(0xFF2A3442)
    val SkeletonHighlight = Color(0xFF354151)

}

/** Sabit koyu Material 3 eşlemesi; dinamik renk uygulama kimliğini değiştirmez. */
internal val DudukDarkColorScheme = darkColorScheme(
    primary = DudukHltvColors.BrandBlue,
    onPrimary = DudukHltvColors.TextPureWhite,
    primaryContainer = DudukHltvColors.SelectedRowBg,
    onPrimaryContainer = DudukHltvColors.TextPureWhite,
    inversePrimary = DudukHltvColors.AccentBlue,
    secondary = DudukHltvColors.AccentBlue,
    onSecondary = DudukHltvColors.TextPureWhite,
    secondaryContainer = DudukHltvColors.SurfaceLevel2,
    onSecondaryContainer = DudukHltvColors.TextPrimary,
    tertiary = DudukHltvColors.StarGold,
    onTertiary = DudukHltvColors.BgPrimary,
    tertiaryContainer = DudukHltvColors.SurfaceLevel3,
    onTertiaryContainer = DudukHltvColors.TextPrimary,
    background = DudukHltvColors.BgPrimary,
    onBackground = DudukHltvColors.TextPrimary,
    surface = DudukHltvColors.SurfaceLevel1,
    onSurface = DudukHltvColors.TextPrimary,
    surfaceVariant = DudukHltvColors.SurfaceLevel2,
    onSurfaceVariant = DudukHltvColors.TextSecondary,
    surfaceTint = Color.Transparent,
    inverseSurface = DudukHltvColors.TextPrimary,
    inverseOnSurface = DudukHltvColors.BgPrimary,
    error = DudukHltvColors.LossRed,
    onError = DudukHltvColors.BgPrimary,
    errorContainer = DudukHltvColors.LossBarRed,
    onErrorContainer = DudukHltvColors.TextPureWhite,
    outline = DudukHltvColors.BorderLevel1,
    outlineVariant = DudukHltvColors.BorderSubtle,
    scrim = DudukHltvColors.ShadowScrim,
    surfaceBright = DudukHltvColors.SurfaceLevel3,
    surfaceDim = DudukHltvColors.BgPrimary,
    surfaceContainerLowest = DudukHltvColors.BgHeaderDivider,
    surfaceContainerLow = DudukHltvColors.BgPrimary,
    surfaceContainer = DudukHltvColors.SurfaceLevel1,
    surfaceContainerHigh = DudukHltvColors.SurfaceLevel2,
    surfaceContainerHighest = DudukHltvColors.SurfaceLevel3,
)

/** Eski adlar: açık tema henüz etkin değildir; iki ad da aynı koyu paleti verir. */
internal val DarkColors = DudukDarkColorScheme
internal val LightColors = DudukDarkColorScheme
