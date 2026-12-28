package com.theumamiledger.youtubersathi.ui.screens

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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theumamiledger.youtubersathi.core.model.OwnershipPolicy
import com.theumamiledger.youtubersathi.core.model.TeamMember
import com.theumamiledger.youtubersathi.core.model.UserRole
import com.theumamiledger.youtubersathi.ui.components.EvidencePolicyBanner
import com.theumamiledger.youtubersathi.ui.components.HonestEmptyStateCard

@Composable
fun OwnerAdminScreen(
    currentMember: TeamMember?,
    backendConfigured: Boolean,
    onInviteSubmit: (email: String, role: UserRole) -> Unit,
    onTransferOwnershipRequest: (targetUid: String, confirmation: String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Hard UI guard: never expose Super Admin controls to non-owners.
    if (!OwnershipPolicy.canAccessSuperAdmin(currentMember)) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            HonestEmptyStateCard(
                icon = Icons.Rounded.Block,
                title = "Owner Access Only",
                message = "Only the authenticated Owner & Super Admin can manage team invites, roles, and ownership transfer."
            )
        }
        return
    }

    var inviteEmail by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.MEMBER) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var transferTargetUid by remember { mutableStateOf("") }
    var transferConfirm by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Owner Admin Panel",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Signed in as ${currentMember!!.email} (Owner & Super Admin)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!backendConfigured) {
            item {
                EvidencePolicyBanner(
                    text = "Backend proxy URL is not yet deployed. Invite and ownership transfer requests will execute live once Cloud Run is deployed."
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                        Text("Invite Team Member", style = MaterialTheme.typography.titleSmall)
                    }
                    OutlinedTextField(
                        value = inviteEmail,
                        onValueChange = { inviteEmail = it },
                        label = { Text("Member Google Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Assign Role", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OwnershipPolicy.assignableInviteRoles().take(3).forEach { role ->
                            FilterChip(
                                selected = selectedRole == role,
                                onClick = { selectedRole = role },
                                label = { Text(role.key) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OwnershipPolicy.assignableInviteRoles().drop(3).forEach { role ->
                            FilterChip(
                                selected = selectedRole == role,
                                onClick = { selectedRole = role },
                                label = { Text(role.key) }
                            )
                        }
                    }
                    Button(
                        enabled = backendConfigured && inviteEmail.contains("@"),
                        onClick = { onInviteSubmit(inviteEmail.trim(), selectedRole) }
                    ) {
                        Text("Send Allowlist Invite")
                    }
                }
            }
        }

        item {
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
                        Icon(Icons.Rounded.Security, contentDescription = null)
                        Text("Change Owner Email Later", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = "Ownership is NOT hardcoded forever. You can safely transfer Super Admin ownership to another verified active team member anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        enabled = backendConfigured,
                        onClick = { showTransferDialog = true }
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Transfer Ownership")
                    }
                }
            }
        }

        items(emptyList<TeamMember>()) { }
    }

    if (showTransferDialog) {
        AlertDialog(
            onDismissRequest = { showTransferDialog = false },
            title = { Text("Transfer Ownership") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter the target active member UID and type ${OwnershipPolicy.TRANSFER_CONFIRMATION} to confirm.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = transferTargetUid,
                        onValueChange = { transferTargetUid = it },
                        label = { Text("New Owner UID") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = transferConfirm,
                        onValueChange = { transferConfirm = it },
                        label = { Text("Confirmation") },
                        placeholder = { Text(OwnershipPolicy.TRANSFER_CONFIRMATION) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = transferTargetUid.isNotBlank() &&
                        OwnershipPolicy.isValidTransferConfirmation(transferConfirm),
                    onClick = {
                        onTransferOwnershipRequest(transferTargetUid.trim(), transferConfirm)
                        showTransferDialog = false
                    }
                ) {
                    Text("Confirm Transfer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTransferDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
