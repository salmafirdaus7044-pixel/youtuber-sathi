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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theumamiledger.youtubersathi.core.config.AppConfig
import com.theumamiledger.youtubersathi.core.data.FirestoreTeamRepository
import com.theumamiledger.youtubersathi.core.data.TeamActivityRepository
import com.theumamiledger.youtubersathi.core.model.ActivationAlertItem
import com.theumamiledger.youtubersathi.core.model.PresenceEvaluator
import com.theumamiledger.youtubersathi.core.model.PresenceState
import com.theumamiledger.youtubersathi.core.model.TeamMember
import com.theumamiledger.youtubersathi.core.ui.theme.GlassCard
import com.theumamiledger.youtubersathi.core.ui.theme.GlassMetricTile
import com.theumamiledger.youtubersathi.core.ui.theme.LiveStatusDot
import com.theumamiledger.youtubersathi.core.ui.theme.PresenceOfflineSlate
import com.theumamiledger.youtubersathi.core.ui.theme.PresenceOnlineGreen
import com.theumamiledger.youtubersathi.core.ui.theme.PresenceWorkingGold
import com.theumamiledger.youtubersathi.ui.components.EvidencePolicyBanner
import com.theumamiledger.youtubersathi.ui.components.HonestEmptyStateCard
import kotlinx.coroutines.launch

/**
 * Live Team Members, Presence, Attendance & Activation Alerts Dashboard.
 * Every count comes strictly from real Firestore collections — zero static/dummy numbers.
 */
@Composable
fun TeamDashboardScreen(
    currentMember: TeamMember,
    deepLinkedAlertId: String?,
    onClearDeepLink: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activityRepo = remember { TeamActivityRepository() }
    val teamRepo = remember { FirestoreTeamRepository() }
    val scope = rememberCoroutineScope()

    val canManage = currentMember.role.canModerate
    val members by activityRepo.observeMembers().collectAsState(initial = emptyList())
    val presences by activityRepo.observePresences().collectAsState(initial = emptyMap())
    val attendance by activityRepo.observeTodayAttendance(isAdminOrOwner = canManage).collectAsState(initial = emptyList())
    val tasks by teamRepo.observeTasks().collectAsState(initial = emptyList())
    val alerts by activityRepo.observeActivationAlerts().collectAsState(initial = emptyList())

    val nowMs = System.currentTimeMillis()
    val checkedInUids = attendance.filter { it.status == "checked_in" }.map { it.uid }.toSet()
    val counts = PresenceEvaluator.computeCounts(members, presences, checkedInUids, nowMs)
    val myAttendance = attendance.firstOrNull { it.uid == currentMember.uid }

    var statusBanner by remember { mutableStateOf<String?>(null) }
    var showCreateAlertDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Live Team Activity",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Real-time Firebase Presence · Zero static/dummy counts",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Live counts 2x2 grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassMetricTile(
                        label = "Total Members",
                        value = counts.totalMembers.toString(),
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    GlassMetricTile(
                        label = "Active Now",
                        value = counts.activeNow.toString(),
                        accentColor = PresenceOnlineGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassMetricTile(
                        label = "Working Task",
                        value = counts.workingNow.toString(),
                        accentColor = PresenceWorkingGold,
                        modifier = Modifier.weight(1f)
                    )
                    GlassMetricTile(
                        label = "Offline",
                        value = counts.offline.toString(),
                        accentColor = PresenceOfflineSlate,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Attendance check-in/out
        item {
            GlassCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Today's Attendance (Checked in: ${counts.checkedInToday})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (myAttendance?.status == "checked_in") {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        runCatching { activityRepo.checkOutToday() }
                                            .onSuccess { statusBanner = "Checked out for today." }
                                            .onFailure { statusBanner = "Check-out failed: ${it.message}" }
                                    }
                                }
                            ) {
                                Text("Check Out")
                            }
                            Text(
                                text = "Checked in at ${myAttendance.checkInAt.take(16)}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        } else {
                            Button(
                                onClick = {
                                    scope.launch {
                                        runCatching { activityRepo.checkInToday() }
                                            .onSuccess { statusBanner = "Attendance checked in." }
                                            .onFailure { statusBanner = "Check-in failed: ${it.message}" }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Check In Today")
                            }
                        }
                    }
                }
            }
        }

        if (!statusBanner.isNullOrBlank()) {
            item { EvidencePolicyBanner(text = statusBanner!!) }
        }

        // Deep-linked activation banner if opened from FCM push tap
        if (!deepLinkedAlertId.isNullOrBlank()) {
            item {
                EvidencePolicyBanner(
                    text = "Opened from Team Activation notification ($deepLinkedAlertId). Please select your response below."
                )
            }
        }

        // Team Activation Alerts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Team Activation Alerts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (canManage) {
                    Button(onClick = { showCreateAlertDialog = true }) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Alert Team")
                    }
                }
            }
        }

        if (alerts.isEmpty()) {
            item {
                HonestEmptyStateCard(
                    icon = Icons.Rounded.Campaign,
                    title = "No Activation Alerts",
                    message = "When the Main Admin or Team Leader triggers an urgent call, delivery, opened, and response receipts appear live here."
                )
            }
        } else {
            items(alerts.take(5), key = { it.id }) { alert ->
                ActivationAlertCard(
                    alert = alert,
                    activityRepo = activityRepo,
                    canManage = canManage,
                    onRespond = { resp ->
                        scope.launch {
                            runCatching {
                                activityRepo.markAlertOpenedAndRespond(alert.id, resp)
                                onClearDeepLink()
                            }.onSuccess {
                                statusBanner = "Response recorded: $resp"
                            }.onFailure {
                                statusBanner = "Could not save response: ${it.message}"
                            }
                        }
                    }
                )
            }
        }

        // Real member activity list
        item {
            Text(
                text = "Member Activity & Completed Tasks",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (members.isEmpty()) {
            item {
                HonestEmptyStateCard(
                    icon = Icons.Rounded.CheckCircle,
                    title = "No Team Members Loaded",
                    message = "Live member records sync directly from Firestore collection /users once accounts are provisioned."
                )
            }
        } else {
            items(members.filter { it.active }, key = { it.uid }) { member ->
                val p = presences[member.uid]
                val effective = PresenceEvaluator.effectiveState(p, nowMs)
                val dotColor = when (effective) {
                    PresenceState.ONLINE -> PresenceOnlineGreen
                    PresenceState.WORKING -> PresenceWorkingGold
                    PresenceState.OFFLINE -> PresenceOfflineSlate
                }
                val doneTasks = tasks.count { it.assigneeUid == member.uid && it.status == "done" }
                GlassCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiveStatusDot(color = dotColor, size = 10.dp)
                            Text(
                                text = member.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = effective.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = dotColor
                            )
                        }
                        Text(
                            text = "${member.role.displayLabel} · Completed tasks: $doneTasks",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (effective == PresenceState.WORKING && !p?.activeTaskTitle.isNullOrBlank()) {
                            Text(
                                text = "Working on: ${p!!.activeTaskTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PresenceWorkingGold
                            )
                        }
                        Text(
                            text = "Last active: ${p?.lastActiveAt?.take(19) ?: "Never seen"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showCreateAlertDialog) {
        AlertDialog(
            onDismissRequest = { showCreateAlertDialog = false },
            title = { Text("Send Team Activation Alert") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (AppConfig.isBackendConfigured) {
                            "Triggers server-side FCM push notification with delivery/read/response tracking."
                        } else {
                            "Cloud Run backend URL is not configured yet. Deploy the backend proxy to trigger server-side FCM push alerts (zero client-side secret bypass)."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showCreateAlertDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun ActivationAlertCard(
    alert: ActivationAlertItem,
    activityRepo: TeamActivityRepository,
    canManage: Boolean,
    onRespond: (String) -> Unit
) {
    val recipients by activityRepo.observeAlertRecipients(alert.id, isAdminOrOwner = canManage).collectAsState(initial = emptyList())
    val sent = recipients.count { it.deliveryStatus == "sent" }
    val failed = recipients.count { it.deliveryStatus == "failed" }
    val noToken = recipients.count { it.deliveryStatus == "no_token" }
    val opened = recipients.count { !it.openedAt.isNullOrBlank() }

    GlassCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(alert.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(alert.reason, style = MaterialTheme.typography.bodySmall)
            if (!alert.meetingTime.isNullOrBlank() || !alert.locationName.isNullOrBlank()) {
                Text(
                    text = listOfNotNull(alert.meetingTime, alert.locationName).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (canManage && recipients.isNotEmpty()) {
                Text(
                    text = "FCM: Sent $sent · Failed $failed · No token $noToken · Opened $opened",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (alert.status == "active") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = false, onClick = { onRespond("active_now") }, label = { Text("Active Now") })
                    FilterChip(selected = false, onClick = { onRespond("on_the_way") }, label = { Text("On the Way") })
                    FilterChip(selected = false, onClick = { onRespond("unavailable") }, label = { Text("Unavailable") })
                }
            }
        }
    }
}
