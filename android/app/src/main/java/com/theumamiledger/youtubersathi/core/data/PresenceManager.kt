package com.theumamiledger.youtubersathi.core.data

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.theumamiledger.youtubersathi.core.config.AppConfig
import com.theumamiledger.youtubersathi.core.model.PresenceState

/**
 * Tracks real-time foreground/background presence strictly matching Firestore rules.
 * Opening the app marks the member ONLINE — NEVER WORKING.
 * WORKING requires an explicit task session started via startWorkingOnTask().
 */
class PresenceManager : DefaultLifecycleObserver {

    private var activeTaskId: String? = null
    private var activeTaskTitle: String? = null

    private fun getDb(): FirebaseFirestore? = runCatching {
        if (FirebaseApp.getApps(FirebaseApp.getInstance().applicationContext).isEmpty()) {
            null
        } else {
            FirebaseFirestore.getInstance(FirebaseApp.getInstance(), AppConfig.firestoreDatabaseId)
        }
    }.getOrNull()

    private fun currentUid(): String? = runCatching {
        FirebaseAuth.getInstance().currentUser?.uid
    }.getOrNull()

    override fun onStart(owner: LifecycleOwner) {
        val state = if (!activeTaskId.isNullOrBlank()) PresenceState.WORKING else PresenceState.ONLINE
        writePresence(state)
    }

    override fun onStop(owner: LifecycleOwner) {
        writePresence(PresenceState.OFFLINE)
    }

    fun startWorkingOnTask(taskId: String, taskTitle: String) {
        activeTaskId = taskId
        activeTaskTitle = taskTitle
        writePresence(PresenceState.WORKING)
    }

    fun stopWorking() {
        activeTaskId = null
        activeTaskTitle = null
        writePresence(PresenceState.ONLINE)
    }

    fun markOfflineForLogout() {
        activeTaskId = null
        activeTaskTitle = null
        writePresence(PresenceState.OFFLINE)
    }

    fun heartbeat() {
        val state = if (!activeTaskId.isNullOrBlank()) PresenceState.WORKING else PresenceState.ONLINE
        writePresence(state)
    }

    private fun writePresence(state: PresenceState) {
        val db = getDb() ?: return
        val uid = currentUid() ?: return
        val payload = mutableMapOf<String, Any>(
            "uid" to uid,
            "state" to state.key,
            "lastActiveAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (state == PresenceState.WORKING && !activeTaskId.isNullOrBlank()) {
            payload["activeTaskId"] = activeTaskId!!
            activeTaskTitle?.takeIf { it.isNotBlank() }?.let {
                payload["activeTaskTitle"] = it.take(200)
            }
        }
        runCatching {
            db.collection("presence").document(uid).set(payload)
                .addOnFailureListener {
                    if (state == PresenceState.WORKING) {
                        activeTaskId = null
                        activeTaskTitle = null
                    }
                }
        }
    }
}
