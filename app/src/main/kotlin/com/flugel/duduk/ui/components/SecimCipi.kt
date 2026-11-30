package com.flugel.duduk.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.flugel.duduk.notify.HatirlatmaHesaplayici
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Seçim rengi ve işareti, duvar kâğıdı paletinden bağımsız olarak okunur kalır. */
@Composable
fun SecimCipi(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        leadingIcon = if (selected) {{ Icon(Icons.Default.Check, contentDescription = null) }} else null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
}

@Composable
fun rememberMacSaati(): LocalDateTime {
    val simdi by produceState(LocalDateTime.now(HatirlatmaHesaplayici.TR_SAAT_DILIMI)) {
        while (true) {
            delay(30_000)
            value = LocalDateTime.now(HatirlatmaHesaplayici.TR_SAAT_DILIMI)
        }
    }
    return simdi
}

private val KISA_TARIH_BICIMI: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM EEE", Locale.forLanguageTag("tr-TR"))

fun kisaTarih(tarih: String): String = runCatching {
    LocalDate.parse(tarih).format(KISA_TARIH_BICIMI)
}.getOrDefault(tarih)
