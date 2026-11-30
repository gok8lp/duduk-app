package com.flugel.duduk.ui.theme

import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Düdük: rafine koyu katmanlar, sistem fontu ve ortak hareket ölçeği.
 * darkTheme/dynamicColor imza uyumluluğu için korunur; ürün bu sürümde koyu kalır.
 * Hafif ripple, referans bileşenlerdeki 0.97 basma ölçeğini destekler.
 * Tema tek başına haptik, blur, navigation veya erişilebilirlik gözlemcisi kurmaz.
 */
@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DudukTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DudukDarkColorScheme,
        typography = DudukTypography,
        shapes = DudukShapes,
    ) {
        CompositionLocalProvider(
            LocalRippleConfiguration provides RippleConfiguration(
                color = DudukHltvColors.TextPrimary,
                rippleAlpha = RippleAlpha(
                    draggedAlpha = 0.10f,
                    focusedAlpha = 0.12f,
                    hoveredAlpha = 0.06f,
                    pressedAlpha = 0.08f,
                ),
            ),
            content = content,
        )
    }
}
