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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theumamiledger.youtubersathi.core.config.AppConfig
import com.theumamiledger.youtubersathi.core.model.AiVideoReviewResult
import com.theumamiledger.youtubersathi.core.model.DataAvailability
import com.theumamiledger.youtubersathi.core.model.PublicChannelSummary
import com.theumamiledger.youtubersathi.core.model.RemoteState
import com.theumamiledger.youtubersathi.core.model.YouTubeMetricScope
import com.theumamiledger.youtubersathi.core.network.AnalyticsApiClient
import com.theumamiledger.youtubersathi.ui.components.AvailabilityBadge
import com.theumamiledger.youtubersathi.ui.components.EvidencePolicyBanner
import com.theumamiledger.youtubersathi.ui.components.HonestEmptyStateCard
import kotlinx.coroutines.launch

@Composable
fun AnalyticsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var publicState by remember { mutableStateOf<RemoteState<PublicChannelSummary>>(RemoteState.Idle) }
    var reviewTitle by rememberSaveable { mutableStateOf("") }
    var reviewNotes by rememberSaveable { mutableStateOf("") }
    var aiState by remember { mutableStateOf<RemoteState<AiVideoReviewResult>>(RemoteState.Idle) }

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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(AppConfig.youtubeChannelUrl))
                                )
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Channel")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    publicState = RemoteState.Loading
                                    publicState = AnalyticsApiClient.fetchPublicChannel()
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Refresh")
                        }
                    }
                }
            }
        }

        item {
            EvidencePolicyBanner(
                text = "Public Data API v3 stats and private Owner-authorized Analytics are strictly separated. OAuth uses Google account selection (prompt=select_account consent) so you can connect a DIFFERENT Google account that manages your chosen YouTube channel — even if it is not signed into this phone's YouTube app."
            )
        }

        // Public stats section
        item {
            MetricScopeHeader(
                scope = YouTubeMetricScope.PUBLIC_DATA_API,
                title = "Public Channel Stats",
                subtitle = "Source: YouTube Data API v3"
            )
        }

        when (val s = publicState) {
            RemoteState.Idle -> item {
                HonestEmptyStateCard(
                    icon = Icons.Rounded.Public,
                    title = "Tap Refresh for Public Stats",
                    message = "Loads latest uploaded videos, views, likes, and comments from YouTube Data API v3 when the backend is configured."
                )
            }

            RemoteState.Loading -> item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.Center
                ) { CircularProgressIndicator() }
            }

            is RemoteState.Unavailable -> item {
                HonestEmptyStateCard(
                    icon = Icons.Rounded.Public,
                    title = "Public Stats Unavailable",
                    message = s.message
                )
            }

            is RemoteState.Ready -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = s.data.channelTitle ?: s.data.channelHandle,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Subscribers: ${s.data.subscriberCount ?: "Hidden/N/A"} · Videos: ${s.data.videoCount ?: "N/A"} · Views: ${s.data.viewCount ?: "N/A"}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            AvailabilityBadge(DataAvailability.AVAILABLE, customLabel = "PUBLIC_DATA_API")
                        }
                    }
                }
                items(s.data.latestVideos, key = { it.videoId }) { video ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = video.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Views: ${video.views ?: "N/A"} · Likes: ${video.likes ?: "N/A"} · Comments: ${video.comments ?: "N/A"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Private Owner Analytics section
        item {
            Spacer(modifier = Modifier.height(4.dp))
            MetricScopeHeader(
                scope = YouTubeMetricScope.PRIVATE_OWNER_ANALYTICS,
                title = "Private Owner Analytics",
                subtitle = "Source: YouTube Analytics API (Multi-Account OAuth 2.0)"
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("• Watch time & average view duration — Requires Owner OAuth", style = MaterialTheme.typography.bodySmall)
                    Text("• Audience retention percentage — Requires Owner OAuth", style = MaterialTheme.typography.bodySmall)
                    Text("• Subscriber changes — Requires Owner OAuth", style = MaterialTheme.typography.bodySmall)
                    Text("• Impressions & CTR — Requires YouTube Reporting API reach reports", style = MaterialTheme.typography.bodySmall)
                    AvailabilityBadge(
                        availability = DataAvailability.REQUIRES_OWNER_AUTH,
                        customLabel = "Select other Google Account via backend OAuth"
                    )
                }
            }
        }

        // Phase 7: Grounded AI Video Review Assistant
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "AI Video Review Assistant (Gemini API)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = reviewTitle,
                onValueChange = { reviewTitle = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Video title") },
                placeholder = { Text("e.g., Best Biryani in Basirhat Under ₹150") }
            )
            OutlinedTextField(
                value = reviewNotes,
                onValueChange = { reviewNotes = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Real notes / metrics (optional)") },
                placeholder = { Text("Paste views, drop-off point, or edit notes") }
            )
            Button(
                enabled = reviewTitle.trim().length >= 2,
                onClick = {
                    scope.launch {
                        aiState = RemoteState.Loading
                        aiState = AnalyticsApiClient.requestAiVideoReview(reviewTitle, reviewNotes)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Get Grounded Suggestions")
            }
        }

        when (val a = aiState) {
            RemoteState.Idle -> item {
                EvidencePolicyBanner(
                    text = "AI never claims to have watched unsupplied video footage. Suggestions rely strictly on provided title, notes, and fetched metrics. Note: Gemini consumer subscription does NOT include API access."
                )
            }

            RemoteState.Loading -> item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.Center
                ) { CircularProgressIndicator() }
            }

            is RemoteState.Unavailable -> item {
                HonestEmptyStateCard(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "AI Review Unavailable",
                    message = a.message
                )
            }

            is RemoteState.Ready -> item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(a.data.limitations, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        AiSection("Hooks", a.data.hooks)
                        AiSection("Opening Sequence", a.data.openingSequence)
                        AiSection("Thumbnails", a.data.thumbnails)
                        AiSection("Retention", a.data.retention)
                        AiSection("Editing", a.data.editing)
                        AiSection("Storytelling", a.data.storytelling)
                        AiSection("Engagement", a.data.engagement)
                        AiSection("Future Ideas", a.data.futureIdeas)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricScopeHeader(
    scope: YouTubeMetricScope,
    title: String,
    subtitle: String
) {
    val icon = if (scope == YouTubeMetricScope.PUBLIC_DATA_API) Icons.Rounded.Public else Icons.Rounded.Lock
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AiSection(title: String, items: List<String>) {
    if (items.isEmpty()) return
    Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    items.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
}
