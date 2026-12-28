package com.theumamiledger.youtubersathi.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.theumamiledger.youtubersathi.core.ui.theme.GlassCard
import com.theumamiledger.youtubersathi.ui.components.EvidencePolicyBanner
import com.theumamiledger.youtubersathi.ui.components.UmamiBrandHeroCard

/**
 * Mandatory Glassmorphism Sign-in wall.
 * Nobody can bypass login into the internal workspace or private team data.
 */
@Composable
fun SignInScreen(
    firebaseConfigured: Boolean,
    googleOAuthClientPresent: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onGoogleSignInClick: () -> Unit,
    onOpenPermissionsSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            UmamiBrandHeroCard(
                subtitle = "Private Team Workspace · The Umami Ledger",
                badgeText = "Login Required"
            )
        }

        item {
            GlassCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Sign in to YouTuber Sathi",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "লগইন ছাড়া অ্যাপের ভিতরে প্রবেশ করা যাবে না। শুধুমাত্র Main Admin (Owner) এবং অনুমোদিত Team Member-রা নিজেদের Google Account দিয়ে লগইন করতে পারবেন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!firebaseConfigured) {
                        EvidencePolicyBanner(
                            text = "Firebase config (google-services.json) missing. Add the project config to enable sign-in."
                        )
                    } else if (!googleOAuthClientPresent) {
                        EvidencePolicyBanner(
                            text = "Google Sign-In চালুর জন্য Firebase Console-এ এই Release APK-এর SHA-1 ফিংগারপ্রিন্টটি যুক্ত করে google-services.json রিফ্রেশ করুন। কোনো ভুয়া লগইন বাইপাস নেই।"
                        )
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        EvidencePolicyBanner(text = "Login Error: $errorMessage")
                    }

                    if (isLoading) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        Button(
                            enabled = firebaseConfigured && googleOAuthClientPresent,
                            onClick = onGoogleSignInClick,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Continue with Google Account")
                        }
                    }

                    TextButton(
                        onClick = onOpenPermissionsSetup,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Review App Permissions & Setup")
                    }
                }
            }
        }

        item {
            GlassCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Role-Based Access Control",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "• Main Admin (Owner): Full control, Member Add/Remove, Roles, YouTube OAuth, Analytics.\n• Team Leader (Admin): Activation Alerts, Announcements, Tasks, Attendance, Moderation.\n• Crew Member: Chat, Tasks, Polls, Discovery & own Attendance.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
