package com.theumamiledger.youtubersathi.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theumamiledger.youtubersathi.core.data.FirestoreTeamRepository
import com.theumamiledger.youtubersathi.core.model.TeamTaskStatuses
import com.theumamiledger.youtubersathi.ui.components.EvidencePolicyBanner
import com.theumamiledger.youtubersathi.ui.components.HonestEmptyStateCard
import com.theumamiledger.youtubersathi.ui.navigation.TeamTab
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamScreen(
    selectedTab: TeamTab,
    onTabSelected: (TeamTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val repo = remember { FirestoreTeamRepository() }
    val signedIn = repo.isSignedIn
    val scope = rememberCoroutineScope()

    val announcements by repo.observeAnnouncements().collectAsState(initial = emptyList())
    val chatMessages by repo.observeChat().collectAsState(initial = emptyList())
    val tasks by repo.observeTasks().collectAsState(initial = emptyList())
    val polls by repo.observePolls().collectAsState(initial = emptyList())

    var draftMessage by rememberSaveable { mutableStateOf("") }
    var actionNotice by rememberSaveable { mutableStateOf<String?>(null) }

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
                text = "Real-time Firestore collaboration · Database youtuber-sathi-db",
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

        if (!signedIn) {
            item {
                EvidencePolicyBanner(
                    text = "Sign in with an invited verified Google account to read/write live team chat, tasks, and polls protected by audited Firestore Security Rules (4/5)."
                )
            }
        }

        if (!actionNotice.isNullOrBlank()) {
            item { EvidencePolicyBanner(text = actionNotice!!) }
        }

        when (selectedTab) {
            TeamTab.CHAT -> {
                if (announcements.isEmpty()) {
                    item {
                        HonestEmptyStateCard(
                            icon = Icons.Rounded.Campaign,
                            title = "No Announcements",
                            message = "Owner and Admin announcements sync live here once signed in."
                        )
                    }
                } else {
                    items(announcements, key = { it.id }) { ann ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(ann.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(ann.body, style = MaterialTheme.typography.bodySmall)
                                Text("By ${ann.authorName} · ${ann.createdAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draftMessage,
                            onValueChange = { draftMessage = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            enabled = signedIn,
                            label = { Text("Message team...") }
                        )
                        Button(
                            enabled = signedIn && draftMessage.isNotBlank(),
                            onClick = {
                                val textToSend = draftMessage.trim()
                                draftMessage = ""
                                scope.launch {
                                    try {
                                        repo.sendChatMessage(
                                            senderName = "Team Member",
                                            senderRole = "member",
                                            text = textToSend
                                        )
                                        actionNotice = null
                                    } catch (e: Exception) {
                                        actionNotice = "Could not send message: ${e.message}"
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                        }
                    }
                }

                if (chatMessages.isEmpty()) {
                    item {
                        HonestEmptyStateCard(
                            icon = Icons.Rounded.Forum,
                            title = "No Chat Messages Yet",
                            message = "Messages with timestamps, read receipts, and soft-delete moderation appear live here."
                        )
                    }
                } else {
                    items(chatMessages, key = { it.id }) { msg ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${msg.senderName} · ${msg.senderRole}", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = if (msg.deleted) "[Message removed]" else msg.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (msg.deleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                )
                                Text("${msg.createdAt} · Read by ${msg.readBy.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            TeamTab.TASKS -> {
                if (tasks.isEmpty()) {
                    item {
                        HonestEmptyStateCard(
                            icon = Icons.Rounded.CheckCircle,
                            title = "No Tasks or Schedules Yet",
                            message = "Assigned shooting schedules, editing queues, and progress status sync live from Firestore."
                        )
                    }
                } else {
                    items(tasks, key = { it.id }) { task ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("${task.category} · Priority: ${task.priority} · Due: ${task.dueAt.ifBlank { "TBD" }}", style = MaterialTheme.typography.labelSmall)
                                if (task.description.isNotBlank()) {
                                    Text(task.description, style = MaterialTheme.typography.bodySmall)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TeamTaskStatuses.ordered.forEach { st ->
                                        FilterChip(
                                            selected = task.status == st,
                                            enabled = signedIn,
                                            onClick = {
                                                scope.launch {
                                                    try {
                                                        repo.updateTaskStatus(task.id, st)
                                                    } catch (e: Exception) {
                                                        actionNotice = "Status update denied: ${e.message}"
                                                    }
                                                }
                                            },
                                            label = { Text(TeamTaskStatuses.label(st)) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TeamTab.POLLS -> {
                if (polls.isEmpty()) {
                    item {
                        HonestEmptyStateCard(
                            icon = Icons.Rounded.Poll,
                            title = "No Polls Yet",
                            message = "Owner/Admin decision polls sync live here. Active members can cast votes directly."
                        )
                    }
                } else {
                    items(polls, key = { it.id }) { poll ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(poll.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("Status: ${poll.status} · Total votes: ${poll.votes.size}", style = MaterialTheme.typography.labelSmall)
                                poll.options.forEach { opt ->
                                    OutlinedButton(
                                        enabled = signedIn && poll.status == "open",
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    repo.castPollVote(poll.id, opt.id)
                                                } catch (e: Exception) {
                                                    actionNotice = "Vote failed: ${e.message}"
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("${opt.label} (${poll.countForOption(opt.id)})")
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
