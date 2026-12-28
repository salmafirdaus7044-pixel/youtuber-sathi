package com.theumamiledger.youtubersathi.core.messaging

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.theumamiledger.youtubersathi.MainActivity
import com.theumamiledger.youtubersathi.R
import com.theumamiledger.youtubersathi.core.config.AppConfig
import java.time.Instant

/**
 * Handles FCM registration tokens (stored privately under /users/{uid}/private/tokens)
 * and renders high-priority Team Activation Alerts deep-linking straight to the Team screen.
 */
class YouTuberSathiMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        persistTokenIfSignedIn(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "Team Activation Alert"
        val body = message.notification?.body ?: message.data["body"] ?: "Open YouTuber Sathi to respond."
        val alertId = message.data["alertId"]
        val deepLink = message.data["deepLink"]
            ?: if (!alertId.isNullOrBlank()) "youtubersathi://team/activation/$alertId" else "youtubersathi://team"

        showUrgentNotification(title, body, deepLink)
    }

    private fun showUrgentNotification(title: String, body: String, deepLink: String) {
        ensureChannel(this)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink), this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            deepLink.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_TEAM_ACTIVATION)
            .setSmallIcon(R.drawable.umami_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(deepLink.hashCode(), notification)
    }

    companion object {
        const val CHANNEL_TEAM_ACTIVATION = "team_activation_urgent"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_TEAM_ACTIVATION) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_TEAM_ACTIVATION,
                        "Team Activation Alerts",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Urgent calls from Owner or Team Leader asking the crew to become active."
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }

        fun persistTokenIfSignedIn(context: Context, token: String) {
            if (token.length < 10) return
            runCatching {
                if (FirebaseApp.getApps(context).isEmpty()) return
                val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
                val db = FirebaseFirestore.getInstance(
                    FirebaseApp.getInstance(),
                    AppConfig.firestoreDatabaseId
                )
                db.collection("users")
                    .document(uid)
                    .collection("private")
                    .document("tokens")
                    .set(
                        mapOf(
                            "fcmTokens" to FieldValue.arrayUnion(token),
                            "updatedAt" to Instant.now().toString()
                        ),
                        SetOptions.merge()
                    )
            }
        }
    }
}
