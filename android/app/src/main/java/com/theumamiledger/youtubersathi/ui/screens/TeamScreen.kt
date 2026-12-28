package com.theumamiledger.youtubersathi.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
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
import com.theumamiledger.youtubersathi.core.data.PresenceManager
import com.theumamiledger.youtubersathi.core.model.TeamMember
import com.theumamiledger.youtubersathi.core.model.TeamTaskStatuses
import com.theumamiledger.youtubersathi.core.ui.theme.GlassCard
import com.theumamiledger.youtubersathi.ui.components.EvidencePolicyBanner
import com.theumamiledger.youtubersathi.ui.components.HonestEmptyStateCard
import com.theumamiledger.youtubersathi.ui.navigation.TeamTab
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamScreen(
    currentMember: TeamMember,
    presenceManager: PresenceManager,
    selectedTab: TeamTab,
    onTabSelected: (TeamTab) -> Unit,
    deepLinkedAlertId: String?,
    onClearDeepLink: () -> Unit,
    modifier: Modifier = Modifier
) {
    val repo = remember { FirestoreTeamRepository() }
    val scope = rememberCoroutineScope()

    val announcements by repo.observeAnnouncements().collectAsState(initial = emptyList())
    val chatMessages by repo.observeChat().collectAsState(initial = emptyList())
    val tasks by repo.observeTasks().collectAsState(initial = emptyList())
    val polls by repo.observePolls().collectAsState(initial = emptyList())

    var draftMessage by rememberSaveable { mutableStateOf("") }
    var activeWorkTaskId by rememberSaveable { mutableStateOf<String?>(null) }
    var actionNotice by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Team Workspace",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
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

        if (selectedTab == TeamTab.LIVE) {
            TeamDashboardScreen(
                currentMember = currentMember,
                deepLinkedAlertId = deepLinkedAlertId,
                onClearDeepLink = onClearDeepLink,
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!actionNotice.isNullOrBlank()) {
                item { EvidencePolicyBanner(text = actionNotice!!) }
            }

            when (selectedTab) {
                TeamTab.LIVE -> Unit

                TeamTab.CHAT -> {
                    if (announcements.isEmpty()) {
                        item {
                            HonestEmptyStateCard(
                                icon = Icons.Rounded.Campaign,
                                title = "No Announcements",
                                message = "Main Admin & Team Leader broadcasts sync live here."
                            )
                        }
                    } else {
                        items(announcements, key = { it.id }) { ann ->
                            GlassCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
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
                                label = { Text("Message team...") }
                            )
                            Button(
                                enabled = draftMessage.isNotBlank(),
                                onClick = {
                                    val textToSend = draftMessage.trim()
                                    draftMessage = ""
                                    scope.launch {
                                        runCatching {
                                            repo.sendChatMessage(
                                                senderName = currentMember.displayName,
                                                senderRole = currentMember.role.key,
                                                text = textToSend
                                            )
                                        }.onFailure {
                                            actionNotice = "Send failed: ${it.message}"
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
                                message = "Send a message above to start real-time crew collaboration."
                            )
                        }
                    } else {
                        items(chatMessages, key = { it.id }) { msg ->
                            GlassCard {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${msg.senderName} · ${msg.senderRole}", style = MaterialTheme.typography.labelLarge)
                                        if (!msg.deleted && (currentMember.role.canModerate || msg.senderUid == currentMember.uid)) {
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        runCatching { repo.softDeleteMessage(msg.id) }
                                                            .onFailure { actionNotice = "Remove failed: ${it.message}" }
                                                    }
                                                }
                                            ) { Text("Remove") }
                                        }
                                    }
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
                    item {
                        EvidencePolicyBanner(
                            text = "Tap \"Start Task\" to explicitly mark your Live Presence as WORKING on that task. Merely keeping the app open shows ONLINE, not WORKING."
                        )
                    }

                    if (tasks.isEmpty()) {
                        item {
                            HonestEmptyStateCard(
                                icon = Icons.Rounded.CheckCircle,
                                title = "No Tasks Assigned Yet",
                                message = "Shooting schedules, editing queues, and task deadlines appear live here."
                            )
                        }
                    } else {
                        items(tasks, key = { it.id }) { task ->
                            val isWorkingHere = activeWorkTaskId == task.id
                            GlassCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("${task.category} · Priority: ${task.priority} · Due: ${task.dueAt.ifBlank { "TBD" }}", style = MaterialTheme.typography.labelSmall)
                                    if (task.description.isNotBlank()) {
                                        Text(task.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (isWorkingHere) {
                                            OutlinedButton(
                                                onClick = {
                                                    activeWorkTaskId = null
                                                    presenceManager.stopWorking()
                                                    actionNotice = "Stopped task session. Status set back to Active Now."
                                                }
                                            ) {
                                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Stop Working")
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    activeWorkTaskId = task.id
                                                    presenceManager.startWorkingOnTask(task.id, task.title)
                                                    actionNotice = "Live Presence updated to WORKING on: ${task.title}"
                                                }
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Start Task")
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TeamTaskStatuses.ordered.forEach { st ->
                                            FilterChip(
                                                selected = task.status == st,
                                                onClick = {
                                                    scope.launch {
                                                        runCatching { repo.updateTaskStatus(task.id, st) }
                                                            .onFailure { actionNotice = "Status update denied: ${it.message}" }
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
                                message = "Main Admin & Team Leader polls sync live here."
                            )
                        }
                    } else {
                        items(polls, key = { it.id }) { poll ->
                            GlassCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(poll.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("Status: ${poll.status} · Total votes: ${poll.votes.size}", style = MaterialTheme.typography.labelSmall)
                                    poll.options.forEach { opt ->
                                        OutlinedButton(
                                            enabled = poll.status == "open",
                                            onClick = {
                                                scope.launch {
                                                    runCatching { repo.castPollVote(poll.id, opt.id) }
                                                        .onFailure { actionNotice = "Vote failed: ${it.message}" }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("${opt.label} (${poll.countForOption(opt.id)})")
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
}
