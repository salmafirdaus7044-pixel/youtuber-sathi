package com.theumamiledger.youtubersathi.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theumamiledger.youtubersathi.ui.components.EvidencePolicyBanner
import com.theumamiledger.youtubersathi.ui.components.HonestEmptyStateCard
import com.theumamiledger.youtubersathi.ui.navigation.TeamTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamScreen(
    selectedTab: TeamTab,
    onTabSelected: (TeamTab) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Team Workspace",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Private collaboration for The Umami Ledger crew.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TeamTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = { onTabSelected(tab) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = TeamTab.entries.size
                        ),
                        label = { Text(tab.label) }
                    )
                }
            }
        }

        item {
            EvidencePolicyBanner(
                text = "Authentication required: Sign-in, Owner allowlist invites, and audited Firestore rules arrive in Phase 4. Real-time chat, tasks, and polls connect in Phase 8."
            )
        }

        when (selectedTab) {
            TeamTab.CHAT -> {
                item {
                    HonestEmptyStateCard(
                        icon = Icons.Rounded.Campaign,
                        title = "No Announcements Loaded",
                        message = "Pinned Owner and Admin broadcasts will appear here once Firebase Auth & Firestore are connected."
                    )
                }
                item {
                    HonestEmptyStateCard(
                        icon = Icons.Rounded.Forum,
                        title = "Group Chat Not Connected",
                        message = "Real-time team messaging with timestamps, read receipts, and Owner moderation connects in Phase 8."
                    )
                }
            }

            TeamTab.TASKS -> {
                item {
                    HonestEmptyStateCard(
                        icon = Icons.Rounded.CheckCircle,
                        title = "No Tasks or Schedules Loaded",
                        message = "Assigned shooting schedules, editing queues, and progress tracking will sync live from Firestore database youtuber-sathi-db in Phase 8."
                    )
                }
            }

            TeamTab.POLLS -> {
                item {
                    HonestEmptyStateCard(
                        icon = Icons.Rounded.Poll,
                        title = "No Polls or Decisions Loaded",
                        message = "Owner/Admin team polls and the finalized decision log will appear here in Phase 8."
                    )
                }
            }
        }
    }
}
