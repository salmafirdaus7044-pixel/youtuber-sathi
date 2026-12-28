package com.theumamiledger.youtubersathi.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Brand palette extracted directly from The Umami Ledger's original logo and banner.
val UmamiTurmeric = Color(0xFFF5C518)
val UmamiChiliRed = Color(0xFFC81010)
val UmamiEspresso = Color(0xFF622A00)
val UmamiEspressoDark = Color(0xFF3E1900)
val UmamiCream = Color(0xFFFFFBF6)
val UmamiCreamSurface = Color(0xFFF8EFE3)
val UmamiInk = Color(0xFF231810)

private val LightColorScheme = lightColorScheme(
    primary = UmamiEspresso,
    onPrimary = Color.White,
    primaryContainer = UmamiTurmeric,
    onPrimaryContainer = UmamiInk,
    secondary = UmamiChiliRed,
    onSecondary = Color.White,
    background = UmamiCream,
    onBackground = UmamiInk,
    surface = UmamiCream,
    onSurface = UmamiInk,
    surfaceVariant = UmamiCreamSurface,
    onSurfaceVariant = Color(0xFF5A4435)
)

private val DarkColorScheme = darkColorScheme(
    primary = UmamiTurmeric,
    onPrimary = UmamiInk,
    primaryContainer = UmamiEspresso,
    onPrimaryContainer = UmamiCream,
    secondary = UmamiChiliRed,
    onSecondary = Color.White,
    background = Color(0xFF1A120C),
    onBackground = UmamiCream,
    surface = Color(0xFF241810),
    onSurface = UmamiCream,
    surfaceVariant = Color(0xFF332318),
    onSurfaceVariant = Color(0xFFE0CBB8)
)

@Composable
fun UmamiLedgerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
