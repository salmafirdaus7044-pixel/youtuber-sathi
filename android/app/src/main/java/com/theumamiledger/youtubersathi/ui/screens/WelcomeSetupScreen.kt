package com.theumamiledger.youtubersathi.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.theumamiledger.youtubersathi.core.ui.theme.GlassCard
import com.theumamiledger.youtubersathi.core.ui.theme.PresenceOnlineGreen
import com.theumamiledger.youtubersathi.ui.components.UmamiBrandHeroCard

@Composable
fun WelcomeSetupScreen(
    onFinishSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val deniedFlags = remember { mutableStateMapOf<String, Boolean>() }

    fun isGranted(permission: String): Boolean {
        val ignored = refreshTick
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED || ignored < 0
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        deniedFlags["notif"] = !granted
        refreshTick += 1
    }
    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { res ->
        val ok = res[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            res[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        deniedFlags["location"] = !ok
        refreshTick += 1
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        deniedFlags["camera"] = !granted
        refreshTick += 1
    }
    val mediaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        deniedFlags["media"] = !granted
        refreshTick += 1
    }

    val mediaPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        context.startActivity(intent)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            UmamiBrandHeroCard(
                subtitle = "Welcome · The Umami Ledger Crew Setup",
                badgeText = "Step 1 of 2"
            )
        }

        item {
            Text(
                text = "Welcome to YouTuber Sathi",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "সব পারমিশন বাধ্যতামূলক নয়। আপনি যে ফিচার ব্যবহার করতে চান, শুধু সেটিই চালু করুন — বাকিগুলো পরেও Settings থেকে চালু করা যাবে।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. Notifications
        item {
            val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                isGranted(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                true
            }
            PermissionSetupCard(
                icon = Icons.Rounded.Notifications,
                title = "Notifications (নোটিফিকেশন)",
                reason = "Admin বা Team Leader যখন Team Activation Alert, মিটিং বা শুটিংয়ের সময় পাঠাবে, তখন সাথে সাথে জানতে।",
                fallback = "বন্ধ রাখলে অ্যাপের ভেতরের Notification Inbox-এ দেখতে পাবেন।",
                granted = granted,
                denied = deniedFlags["notif"] == true,
                onAllowClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onOpenSettings = ::openAppSettings
            )
        }

        // 2. Location
        item {
            val granted = isGranted(Manifest.permission.ACCESS_COARSE_LOCATION) ||
                isGranted(Manifest.permission.ACCESS_FINE_LOCATION)
            PermissionSetupCard(
                icon = Icons.Rounded.LocationOn,
                title = "Location (লোকেশন — ঐচ্ছিক)",
                reason = "আপনার আশেপাশের ক্যাফে ও রেস্টুরেন্ট খুঁজতে (GPS Discovery)।",
                fallback = "বন্ধ রাখলেও Kolkata, Haroa, Bhangar, Basirhat, Rajarhat ম্যানুয়ালি সার্চ করতে পারবেন।",
                granted = granted,
                denied = deniedFlags["location"] == true,
                onAllowClick = {
                    locationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        )
                    )
                },
                onOpenSettings = ::openAppSettings
            )
        }

        // 3. Camera
        item {
            PermissionSetupCard(
                icon = Icons.Rounded.CameraAlt,
                title = "Camera (ক্যামেরা — ঐচ্ছিক)",
                reason = "ভবিষ্যতে ফুড ভ্লগ শুটিংয়ের সময় দ্রুত ছবি বা থাম্বনেইল শট ক্যাপচার করার জন্য।",
                fallback = "বন্ধ রাখলে গ্যালারি থেকে ছবি বাছাই বা সরাসরি YouTube অ্যাপ ব্যবহার করা যাবে।",
                granted = isGranted(Manifest.permission.CAMERA),
                denied = deniedFlags["camera"] == true,
                onAllowClick = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                onOpenSettings = ::openAppSettings
            )
        }

        // 4. Photos / Media
        item {
            PermissionSetupCard(
                icon = Icons.Rounded.PhotoLibrary,
                title = "Photos / Media (ছবি — ঐচ্ছিক)",
                reason = "টিম শেয়ারিং ও থাম্বনেইল/রেফারেন্স ছবি বাছাই করার জন্য।",
                fallback = "বন্ধ রাখলেও সব টেক্সট চ্যাট, টাস্ক ও অ্যানালিটিক্স স্বাভাবিকভাবে চলবে।",
                granted = isGranted(mediaPermission),
                denied = deniedFlags["media"] == true,
                onAllowClick = { mediaLauncher.launch(mediaPermission) },
                onOpenSettings = ::openAppSettings
            )
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onFinishSetup,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continue to Sign In")
            }
            TextButton(
                onClick = onFinishSetup,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Skip optional permissions for now")
            }
        }
    }
}

@Composable
private fun PermissionSetupCard(
    icon: ImageVector,
    title: String,
    reason: String,
    fallback: String,
    granted: Boolean,
    denied: Boolean,
    onAllowClick: () -> Unit,
    onOpenSettings: () -> Unit
) {
    GlassCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (granted) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Allowed",
                        tint = PresenceOnlineGreen
                    )
                }
            }
            Text(
                text = reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "বিকল্প: $fallback",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!granted) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onAllowClick) {
                        Text("Allow")
                    }
                    if (denied) {
                        OutlinedButton(onClick = onOpenSettings) {
                            Icon(Icons.Rounded.Settings, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("App Settings")
                        }
                    }
                }
            }
        }
    }
}
