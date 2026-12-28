package com.theumamiledger.youtubersathi.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Brand palette extracted directly from The Umami Ledger's original logo and banner.
val UmamiTurmeric = Color(0xFFF5C518)
val UmamiTurmericSoft = Color(0xFFFFE57F)
val UmamiChiliRed = Color(0xFFC81010)
val UmamiChiliSoft = Color(0xFFFFDAD6)
val UmamiEspresso = Color(0xFF622A00)
val UmamiEspressoDark = Color(0xFF3E1900)
val UmamiCream = Color(0xFFFFFBF6)
val UmamiCreamSurface = Color(0xFFF5EBDD)
val UmamiCreamHigh = Color(0xFFEDE0CE)
val UmamiInk = Color(0xFF231810)
val UmamiMuted = Color(0xFF665041)
val UmamiOutline = Color(0xFFD6C2AE)

val UmamiStatusAmber = Color(0xFF9A5B00)
val UmamiStatusAmberBg = Color(0xFFFFF1D6)
val UmamiStatusGreen = Color(0xFF1E6A3A)
val UmamiStatusGreenBg = Color(0xFFDDF5E4)

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(raw: String?): ThemeMode =
            entries.firstOrNull { it.key == raw } ?: SYSTEM
    }
}

private val LightColorScheme = lightColorScheme(
    primary = UmamiEspresso,
    onPrimary = Color.White,
    primaryContainer = UmamiTurmeric,
    onPrimaryContainer = UmamiInk,
    secondary = UmamiChiliRed,
    onSecondary = Color.White,
    secondaryContainer = UmamiChiliSoft,
    onSecondaryContainer = Color(0xFF410002),
    tertiary = UmamiStatusGreen,
    onTertiary = Color.White,
    background = UmamiCream,
    onBackground = UmamiInk,
    surface = UmamiCream,
    onSurface = UmamiInk,
    surfaceVariant = UmamiCreamSurface,
    onSurfaceVariant = UmamiMuted,
    surfaceContainerHigh = UmamiCreamHigh,
    outlineVariant = UmamiOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = UmamiTurmeric,
    onPrimary = UmamiInk,
    primaryContainer = UmamiEspresso,
    onPrimaryContainer = UmamiCream,
    secondary = Color(0xFFFF897D),
    onSecondary = Color(0xFF560705),
    secondaryContainer = Color(0xFF7D1111),
    onSecondaryContainer = Color(0xFFFFDAD6),
    tertiary = Color(0xFF81D99C),
    onTertiary = Color(0xFF00391A),
    background = Color(0xFF18110B),
    onBackground = UmamiCream,
    surface = Color(0xFF1F160F),
    onSurface = UmamiCream,
    surfaceVariant = Color(0xFF312218),
    onSurfaceVariant = Color(0xFFDBC6B3),
    surfaceContainerHigh = Color(0xFF3B2A1F),
    outlineVariant = Color(0xFF594232)
)

@Composable
fun UmamiLedgerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (useDark) DarkColorScheme else LightColorScheme,
        typography = UmamiTypography,
        content = content
    )
}
