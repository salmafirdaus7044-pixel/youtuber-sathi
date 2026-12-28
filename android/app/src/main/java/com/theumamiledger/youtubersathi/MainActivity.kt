package com.theumamiledger.youtubersathi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theumamiledger.youtubersathi.core.config.AppConfig
import com.theumamiledger.youtubersathi.core.model.DashboardModuleStatus
import com.theumamiledger.youtubersathi.core.model.DataAvailability
import com.theumamiledger.youtubersathi.core.ui.theme.UmamiLedgerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UmamiLedgerTheme {
                PhaseTwoFoundationScreen()
            }
        }
    }
}

@Composable
private fun PhaseTwoFoundationScreen() {
    val modules = listOf(
        DashboardModuleStatus(
            id = "trends",
            title = "Today's Food Blogging Trends",
            description = "Live food-only feeds with source links and timestamps. No fabricated data.",
            phaseLabel = "Phase 5",
            availability = DataAvailability.UNAVAILABLE
        ),
        DashboardModuleStatus(
            id = "places",
            title = "Nearby Food Discovery",
            description = "GPS + manual search powered by Google Places/Maps.",
            phaseLabel = "Phase 5",
            availability = DataAvailability.UNAVAILABLE
        ),
        DashboardModuleStatus(
            id = "youtube",
            title = "YouTube Channel Performance",
            description = "Separates public Data API v3 stats from private Owner OAuth analytics.",
            phaseLabel = "Phase 6",
            availability = DataAvailability.REQUIRES_OWNER_AUTH
        ),
        DashboardModuleStatus(
            id = "ai",
            title = "AI Video Improvement Suggestions",
            description = "Grounded strictly in real fetched metrics and metadata.",
            phaseLabel = "Phase 7",
            availability = DataAvailability.UNAVAILABLE
        ),
        DashboardModuleStatus(
            id = "chat",
            title = "Team Chat & Announcements",
            description = "Real-time Firestore collaboration, polls, and Owner moderation.",
            phaseLabel = "Phase 8",
            availability = DataAvailability.UNAVAILABLE
        ),
        DashboardModuleStatus(
            id = "tasks",
            title = "Team Tasks & Schedule",
            description = "Assignments, shooting schedules, editing queues, and progress tracking.",
            phaseLabel = "Phase 8",
            availability = DataAvailability.UNAVAILABLE
        ),
        DashboardModuleStatus(
            id = "notifications",
            title = "Notifications",
            description = "Firebase Cloud Messaging alerts for team updates.",
            phaseLabel = "Phase 8",
            availability = DataAvailability.UNAVAILABLE
        )
    )

    Scaffold { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column {
                        Image(
                            painter = painterResource(id = R.drawable.umami_banner),
                            contentDescription = "The Umami Ledger Official Banner",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp),
                            contentScale = ContentScale.Crop
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.umami_logo),
                                contentDescription = "The Umami Ledger Official Logo",
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Column {
                                Text(
                                    text = "YouTuber Sathi",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "The Umami Ledger · ${AppConfig.youtubeChannelHandle}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Architecture Foundation (Phase 2)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = "Firestore DB: ${AppConfig.firestoreDatabaseId} · Live modules activate phase by phase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(modules, key = { it.id }) { module ->
                ModuleStatusCard(module)
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ModuleStatusCard(module: DashboardModuleStatus) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = module.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = module.phaseLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = module.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when (module.availability) {
                    DataAvailability.AVAILABLE -> "Status: Connected"
                    DataAvailability.REQUIRES_OWNER_AUTH -> "Status: Data unavailable — requires Owner OAuth authorization"
                    DataAvailability.UNAVAILABLE -> "Status: Data unavailable — integration not yet connected"
                    DataAvailability.ERROR -> "Status: Error loading data"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
