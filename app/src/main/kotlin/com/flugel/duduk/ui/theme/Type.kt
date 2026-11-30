package com.flugel.duduk.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Sistem fontu: SF Pro taklidi/harici font yok; Android'in font ölçeği korunur. */
val DudukFont: FontFamily = FontFamily.SansSerif
val DudukNumericFont: FontFamily = FontFamily.SansSerif

/** iOS rol hiyerarşisi, Android sp birimiyle. Boyut/satır yüksekliği birlikte ölçeklenir. */
object DudukType {
    val LargeTitle = TextStyle(fontFamily = DudukFont, fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)
    val Title1 = TextStyle(fontFamily = DudukFont, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
    val Title2 = TextStyle(fontFamily = DudukFont, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp)
    val Title3 = TextStyle(fontFamily = DudukFont, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp)
    val Headline = TextStyle(fontFamily = DudukFont, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp)
    val Body = TextStyle(fontFamily = DudukFont, fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)
    val Callout = TextStyle(fontFamily = DudukFont, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)
    val Subhead = TextStyle(fontFamily = DudukFont, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)
    val Footnote = TextStyle(fontFamily = DudukFont, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.1.sp)
    val Caption = TextStyle(fontFamily = DudukFont, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.2.sp)
    val Caption2 = TextStyle(fontFamily = DudukFont, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp)
    val Score = TextStyle(fontFamily = DudukNumericFont, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, fontFeatureSettings = "tnum")
}

/** Eski adlar ve TextStyle türleri korunur; sayısal sonekler tarihsel API adlarıdır. */
object DudukHltvType {
    val HeaderSubtitle19 = DudukType.Title3.copy(fontSize = 19.sp, lineHeight = 25.sp)
    val ScreenTitle22 = DudukType.Title2
    val SectionTitle16 = DudukType.Headline.copy(fontSize = 16.sp)
    val BodyLarge16 = DudukType.Callout.copy(lineHeight = 24.sp)
    val BodyMediumBold13 = DudukType.Footnote.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val BodyMedium13 = DudukType.Footnote.copy(fontSize = 14.sp, lineHeight = 20.sp)
    val Caption10 = DudukType.Caption
    val DisplayStat44 = DudukType.Score.copy(fontSize = 44.sp, lineHeight = 52.sp, letterSpacing = (-0.8).sp)
    val DisplayStat28 = DudukType.Score
    val TitleStat20 = DudukType.Score.copy(fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.1).sp)
    val Numeric16 = DudukType.Score.copy(fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.sp)
    val Numeric13 = DudukType.Score.copy(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp)
    val Overline11 = DudukType.Caption2.copy(fontFamily = DudukNumericFont, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp, fontFeatureSettings = "tnum")
    val TopBarTitle = DudukType.Headline
    val BottomNavLabel = DudukType.Caption.copy(fontWeight = FontWeight.Medium)
    val ButtonLabel = DudukType.Headline.copy(fontSize = 16.sp)
    val SectionOverline = DudukType.Caption2.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
    val BadgeMicro = DudukType.Caption2.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp)
}

/** MaterialTheme kullanıcıları da aynı rol ölçeğini paylaşır. */
internal val DudukTypography = Typography(
    displayLarge = DudukHltvType.DisplayStat44,
    displayMedium = DudukType.LargeTitle,
    displaySmall = DudukType.Title1,
    headlineLarge = DudukType.LargeTitle,
    headlineMedium = DudukType.Title1,
    headlineSmall = DudukType.Title2,
    titleLarge = DudukType.Title3,
    titleMedium = DudukType.Headline,
    titleSmall = DudukType.Subhead.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = DudukType.Body,
    bodyMedium = DudukType.Callout,
    bodySmall = DudukType.Footnote,
    labelLarge = DudukType.Callout.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = DudukType.Caption.copy(fontWeight = FontWeight.Medium),
    labelSmall = DudukType.Caption2,
)
