package com.theumamiledger.youtubersathi.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theumamiledger.youtubersathi.core.model.DataAvailability
import com.theumamiledger.youtubersathi.ui.components.DashboardModuleCard
import com.theumamiledger.youtubersathi.ui.components.EvidencePolicyBanner
import com.theumamiledger.youtubersathi.ui.components.UmamiBrandHeroCard
import com.theumamiledger.youtubersathi.ui.navigation.DiscoverTab
import com.theumamiledger.youtubersathi.ui.navigation.TeamTab

@Composable
fun HomeDashboardScreen(
    onOpenDiscover: (DiscoverTab) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenTeam: (TeamTab) -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            UmamiBrandHeroCard(
                badgeText = "Sign-in: Phase 4"
            )
        }

        item {
            EvidencePolicyBanner(
                text = "Live data policy: Modules show explicit \"Data unavailable\" states until real APIs and Owner authorization are connected. Nothing is fabricated."
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quick Navigation",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        AssistChip(
                            onClick = { onOpenDiscover(DiscoverTab.TRENDS) },
                            label = { Text("Trends") },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null)
                            }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { onOpenDiscover(DiscoverTab.CAFES) },
                            label = { Text("Cafes") },
                            leadingIcon = {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null)
                            }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenAnalytics,
                            label = { Text("YouTube") },
                            leadingIcon = {
                                Icon(Icons.Rounded.BarChart, contentDescription = null)
                            }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { onOpenTeam(TeamTab.CHAT) },
                            label = { Text("Chat") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Forum, contentDescription = null)
                            }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { onOpenTeam(TeamTab.TASKS) },
                            label = { Text("Tasks") },
                            leadingIcon = {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            }
                        )
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Dashboard Modules (A–G)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // A. Today's Food Blogging Trends
        item {
            DashboardModuleCard(
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                title = "A. Today's Food Blogging Trends",
                summary = "Food-only trending topics with source links, timestamps, and viewer-hook rationale.",
                availability = DataAvailability.UNAVAILABLE,
                phaseLabel = "Phase 5",
                onClick = { onOpenDiscover(DiscoverTab.TRENDS) }
            )
        }

        // B. Nearby Food Discovery
        item {
            DashboardModuleCard(
                icon = Icons.Rounded.LocationOn,
                title = "B. Nearby Food Discovery",
                summary = "Find cafes and restaurants via on-demand GPS or manual city search with map integration.",
                availability = DataAvailability.UNAVAILABLE,
                phaseLabel = "Phase 5",
                onClick = { onOpenDiscover(DiscoverTab.CAFES) }
            )
        }

        // C. YouTube Channel Performance
        item {
            DashboardModuleCard(
                icon = Icons.Rounded.BarChart,
                title = "C. YouTube Channel Performance",
                summary = "Separates public Data API v3 stats from private Owner-authorized Analytics.",
                availability = DataAvailability.REQUIRES_OWNER_AUTH,
                phaseLabel = "Phase 6",
                onClick = onOpenAnalytics
            )
        }

        // D. AI Video Improvement Suggestions
        item {
            DashboardModuleCard(
                icon = Icons.Rounded.AutoAwesome,
                title = "D. AI Video Improvement Suggestions",
                summary = "Hook, retention, thumbnail, and storytelling guidance grounded in real metrics.",
                availability = DataAvailability.UNAVAILABLE,
                phaseLabel = "Phase 7",
                onClick = onOpenAnalytics
            )
        }

        // E. Team Chat and Announcements
        item {
            DashboardModuleCard(
                icon = Icons.Rounded.Forum,
                title = "E. Team Chat & Announcements",
                summary = "Real-time group messaging, pinned Owner broadcasts, polls, and moderation.",
                availability = DataAvailability.UNAVAILABLE,
                phaseLabel = "Phase 8",
                onClick = { onOpenTeam(TeamTab.CHAT) }
            )
        }

        // F. Team Tasks and Schedule
        item {
            DashboardModuleCard(
                icon = Icons.Rounded.CheckCircle,
                title = "F. Team Tasks & Schedule",
                summary = "Shooting schedules, editing queues, deadlines, and assignee status tracking.",
                availability = DataAvailability.UNAVAILABLE,
                phaseLabel = "Phase 8",
                onClick = { onOpenTeam(TeamTab.TASKS) }
            )
        }

        // G. Notifications
        item {
            DashboardModuleCard(
                icon = Icons.Rounded.Notifications,
                title = "G. Notifications",
                summary = "Push alerts via FCM for urgent announcements, assigned tasks, and polls.",
                availability = DataAvailability.UNAVAILABLE,
                phaseLabel = "Phase 8",
                onClick = onOpenNotifications
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
