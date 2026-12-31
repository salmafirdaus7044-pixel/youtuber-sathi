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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.theumamiledger.youtubersathi.core.ui.theme.GlassCard
import com.theumamiledger.youtubersathi.ui.components.EvidencePolicyBanner
import com.theumamiledger.youtubersathi.ui.components.UmamiBrandHeroCard

/**
 * Mandatory Glassmorphism Sign-in wall.
 * Supports Email & Password login/registration as well as Google Sign-In.
 * Nobody can bypass login into the internal workspace or private team data.
 */
@Composable
fun SignInScreen(
    firebaseConfigured: Boolean,
    googleOAuthClientPresent: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    infoMessage: String? = null,
    showResendVerification: Boolean = false,
    onEmailSignInClick: (email: String, password: String) -> Unit,
    onEmailSignUpClick: (email: String, password: String, displayName: String) -> Unit,
    onPasswordResetClick: (email: String) -> Unit,
    onResendVerificationClick: () -> Unit = {},
    onGoogleSignInClick: () -> Unit,
    onOpenPermissionsSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isSignUpMode by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    val trimmedEmail = email.trim()
    val canSubmitEmail = firebaseConfigured &&
        trimmedEmail.contains("@") &&
        trimmedEmail.contains(".") &&
        password.length >= 6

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
                        text = if (isSignUpMode) "Create Team Account" else "Sign in to YouTuber Sathi",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "লগইন ছাড়া অ্যাপের ভিতরে প্রবেশ করা যাবে না। অনুমোদিত ইমেইল ও পাসওয়ার্ড অথবা Google Account দিয়ে লগইন করুন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!firebaseConfigured) {
                        EvidencePolicyBanner(
                            text = "Firebase config (google-services.json) missing. Add the project config to enable sign-in."
                        )
                    }

                    if (!infoMessage.isNullOrBlank()) {
                        EvidencePolicyBanner(text = infoMessage)
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        EvidencePolicyBanner(text = "Login Error: $errorMessage")
                    }

                    if (isSignUpMode) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Full Name") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            enabled = !isLoading && firebaseConfigured,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        enabled = !isLoading && firebaseConfigured,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password (min 6 chars)") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        enabled = !isLoading && firebaseConfigured,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isLoading) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        Button(
                            enabled = canSubmitEmail,
                            onClick = {
                                if (isSignUpMode) {
                                    onEmailSignUpClick(trimmedEmail, password, displayName.trim())
                                } else {
                                    onEmailSignInClick(trimmedEmail, password)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isSignUpMode) "Create Account with Email" else "Sign In with Email")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                enabled = firebaseConfigured,
                                onClick = { isSignUpMode = !isSignUpMode }
                            ) {
                                Text(if (isSignUpMode) "Already have an account? Sign In" else "New here? Create Account")
                            }

                            if (!isSignUpMode) {
                                TextButton(
                                    enabled = firebaseConfigured && trimmedEmail.contains("@"),
                                    onClick = { onPasswordResetClick(trimmedEmail) }
                                ) {
                                    Text("Forgot Password?")
                                }
                            }
                        }

                        if (showResendVerification) {
                            OutlinedButton(
                                onClick = onResendVerificationClick,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Resend Verification Email")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f))
                            Text(
                                text = "OR",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f))
                        }

                        OutlinedButton(
                            enabled = firebaseConfigured && googleOAuthClientPresent,
                            onClick = onGoogleSignInClick,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Continue with Google Account")
                        }

                        if (firebaseConfigured && !googleOAuthClientPresent) {
                            Text(
                                text = "Note: Google One-Tap/Sign-In requires Release SHA-1 in Firebase Console. Email & Password login works without SHA-1.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
