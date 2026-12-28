package com.theumamiledger.youtubersathi.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theumamiledger.youtubersathi.core.config.AppConfig
import com.theumamiledger.youtubersathi.core.model.DataAvailability
import com.theumamiledger.youtubersathi.core.model.YouTubeMetricScope
import com.theumamiledger.youtubersathi.ui.components.AvailabilityBadge
import com.theumamiledger.youtubersathi.ui.components.EvidencePolicyBanner
import com.theumamiledger.youtubersathi.ui.components.HonestEmptyStateCard

@Composable
fun AnalyticsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "YouTube & AI Review",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Channel performance for ${AppConfig.youtubeChannelHandle}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "The Umami Ledger",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppConfig.youtubeChannelUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(AppConfig.youtubeChannelUrl)
                            )
                            context.startActivity(intent)
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Channel on YouTube")
                    }
                }
            }
        }

        item {
            EvidencePolicyBanner(
                text = "Public Data API v3 statistics and private Owner-authorized YouTube Analytics metrics are strictly separated below."
            )
        }

        item {
            MetricScopeCard(
                scope = YouTubeMetricScope.PUBLIC_DATA_API,
                title = "Public Channel Stats",
                subtitle = "Source: YouTube Data API v3",
                metrics = listOf("Latest uploads", "Video views", "Likes & comments"),
                availability = DataAvailability.UNAVAILABLE,
                statusText = "Pending Phase 6 API connection"
            )
        }

        item {
            MetricScopeCard(
                scope = YouTubeMetricScope.PRIVATE_OWNER_ANALYTICS,
                title = "Private Owner Analytics",
                subtitle = "Source: YouTube Analytics API (Google OAuth 2.0)",
                metrics = listOf(
                    "Impressions & Click-through rate (CTR)",
                    "Audience retention",
                    "Watch time & subscriber changes"
                ),
                availability = DataAvailability.REQUIRES_OWNER_AUTH,
                statusText = "Owner OAuth required (Phase 6)"
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "AI Video Review Assistant",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        item {
            HonestEmptyStateCard(
                icon = Icons.Rounded.AutoAwesome,
                title = "AI Review Unavailable",
                message = "In Phase 7, Gemini will analyze real fetched video metrics and supplied metadata for hooks, thumbnails, pacing, and retention. Unsupplied footage is never claimed as analyzed."
            )
        }
    }
}

@Composable
private fun MetricScopeCard(
    scope: YouTubeMetricScope,
    title: String,
    subtitle: String,
    metrics: List<String>,
    availability: DataAvailability,
    statusText: String
) {
    val icon = when (scope) {
        YouTubeMetricScope.PUBLIC_DATA_API -> Icons.Rounded.Public
        YouTubeMetricScope.PRIVATE_OWNER_ANALYTICS -> Icons.Rounded.Lock
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            metrics.forEach { item ->
                Text(
                    text = "• $item — Data unavailable",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AvailabilityBadge(availability = availability, customLabel = statusText)
        }
    }
}
