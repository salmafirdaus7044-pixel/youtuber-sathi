package com.theumamiledger.youtubersathi.core.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val PresenceOnlineGreen = Color(0xFF22C55E)
val PresenceWorkingGold = Color(0xFFF5C518)
val PresenceOfflineSlate = Color(0xFF94A3B8)

/**
 * Rich layered ambient gradient backdrop matching The Umami Ledger's Espresso,
 * Turmeric Gold, and Chili Red identity so frosted glass cards stand out.
 */
@Composable
fun UmamiGlassBackground(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable BoxScope.() -> Unit
) {
    val brush = if (darkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1D120A),
                Color(0xFF120C08),
                Color(0xFF22130B)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFF7EC),
                Color(0xFFFFFBF6),
                Color(0xFFF6E7D4)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush)
    ) {
        // Subtle warm glow orb top-right (turmeric gold)
        Box(
            modifier = Modifier
                .size(260.dp)
                .align(Alignment.TopEnd)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            UmamiTurmeric.copy(alpha = if (darkTheme) 0.18f else 0.24f),
                            Color.Transparent
                        )
                    )
                )
        )
        // Subtle warm glow orb bottom-left (chili red / amber)
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.BottomStart)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            UmamiChiliRed.copy(alpha = if (darkTheme) 0.14f else 0.08f),
                            Color.Transparent
                        )
                    )
                )
        )
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.3f
    val containerColor = if (isDark) {
        Color(0xFF291B12).copy(alpha = 0.72f)
    } else {
        Color.White.copy(alpha = 0.78f)
    }
    val borderBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                UmamiTurmeric.copy(alpha = 0.38f),
                Color.White.copy(alpha = 0.10f),
                UmamiChiliRed.copy(alpha = 0.22f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.92f),
                UmamiTurmeric.copy(alpha = 0.42f),
                UmamiEspresso.copy(alpha = 0.16f)
            )
        }
    )

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(cornerRadius),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderBrush),
            content = content
        )
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(cornerRadius),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderBrush),
            content = content
        )
    }
}

@Composable
fun LiveStatusDot(
    color: Color,
    size: Dp = 10.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun GlassMetricTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.32f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiveStatusDot(color = accentColor, size = 8.dp)
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
