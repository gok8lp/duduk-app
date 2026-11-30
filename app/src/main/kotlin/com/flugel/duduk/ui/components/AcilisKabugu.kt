package com.flugel.duduk.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.flugel.duduk.ui.theme.DudukDimens
import com.flugel.duduk.ui.theme.DudukHltvColors
import com.flugel.duduk.ui.theme.DudukHltvType
import com.flugel.duduk.ui.theme.DudukShape
import com.flugel.duduk.ui.theme.DudukSpacing

/**
 * Açılışın ilk karesi (v0.4.0): ana ekranla aynı zemin, üst çubuk başlığı ve alt çubuk konumu; içerik yerinde
 * iskelet. Animasyon, blur, ViewModel yok — bir kare sonra HomeScreen aynı yerleşimle yerine geçer (zıplama yok).
 */
@Composable
fun AcilisKabugu() {
    Box(Modifier.fillMaxSize().background(DudukHltvColors.BgPrimary)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.fillMaxWidth().height(DudukDimens.topBarHeight), contentAlignment = Alignment.Center) {
                Text("Maçlarım", style = DudukHltvType.TopBarTitle, color = DudukHltvColors.TextPrimary)
            }
            Box(Modifier.padding(horizontal = DudukSpacing.xl, vertical = DudukSpacing.md)) {
                IskeletGorunumu(3)
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(DudukDimens.bottomBarOuterMargin)
                .fillMaxWidth()
                .height(DudukDimens.bottomBarHeight)
                .background(DudukHltvColors.GlassSurfaceLegacy, DudukShape.Pill),
        )
    }
}
