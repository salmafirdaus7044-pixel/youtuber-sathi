package com.theumamiledger.youtubersathi.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theumamiledger.youtubersathi.ui.components.EvidencePolicyBanner
import com.theumamiledger.youtubersathi.ui.components.UmamiBrandHeroCard

@Composable
fun SignInScreen(
    firebaseConfigured: Boolean,
    errorMessage: String?,
    onGoogleSignInClick: () -> Unit,
    onContinuePreviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            UmamiBrandHeroCard(
                subtitle = "Private Team Workspace · The Umami Ledger",
                badgeText = "Invite Only"
            )
        }

        item {
            Text(
                text = "Sign in to YouTuber Sathi",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Access is restricted to the Owner and invited members of The Umami Ledger team. Sign in with your verified Google account.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!firebaseConfigured) {
            item {
                EvidencePolicyBanner(
                    text = "Firebase Google Sign-In config (google-services.json + Android SHA-1 fingerprint) will be attached before release. No fake login is shown."
                )
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            item {
                EvidencePolicyBanner(text = errorMessage)
            }
        }

        item {
            Button(
                enabled = firebaseConfigured,
                onClick = onGoogleSignInClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Continue with Google")
            }
        }

        item {
            OutlinedButton(
                onClick = onContinuePreviewClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Dashboard (Read-only Status)")
            }
        }
    }
}
