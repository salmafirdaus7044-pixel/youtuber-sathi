package com.theumamiledger.youtubersathi.core.data

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.theumamiledger.youtubersathi.core.config.AppConfig
import com.theumamiledger.youtubersathi.core.model.ActivationAlertItem
import com.theumamiledger.youtubersathi.core.model.ActivationRecipientItem
import com.theumamiledger.youtubersathi.core.model.AttendanceItem
import com.theumamiledger.youtubersathi.core.model.MemberPresence
import com.theumamiledger.youtubersathi.core.model.PresenceState
import com.theumamiledger.youtubersathi.core.model.TeamMember
import com.theumamiledger.youtubersathi.core.model.UserRole
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.ZoneOffset

class TeamActivityRepository {

    private fun getDbOrNull(): FirebaseFirestore? = runCatching {
        if (FirebaseApp.getApps(FirebaseApp.getInstance().applicationContext).isEmpty()) {
            null
        } else {
            FirebaseFirestore.getInstance(FirebaseApp.getInstance(), AppConfig.firestoreDatabaseId)
        }
    }.getOrNull()

    private fun signedInUidOrNull(): String? = runCatching {
        FirebaseAuth.getInstance().currentUser?.uid
    }.getOrNull()

    private fun DocumentSnapshot.readIsoString(field: String): String {
        val ts = runCatching { getTimestamp(field) }.getOrNull()
        if (ts != null) return ts.toDate().toInstant().toString()
        return runCatching { getString(field) }.getOrNull() ?: ""
    }

    fun observeMembers(): Flow<List<TeamMember>> = callbackFlow {
        val db = getDbOrNull()
        if (db == null || signedInUidOrNull() == null) {
            trySend(emptyList()); close(); return@callbackFlow
        }
        val reg = db.collection("users")
            .limit(200)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val items = snap.documents.mapNotNull { d ->
                    val role = UserRole.fromKey(d.getString("role")) ?: return@mapNotNull null
                    TeamMember(
                        uid = d.getString("uid") ?: d.id,
                        email = d.getString("email") ?: "",
                        displayName = d.getString("displayName") ?: "Member",
                        photoUrl = d.getString("photoUrl") ?: "",
                        role = role,
                        active = d.getBoolean("active") ?: true
                    )
                }
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    fun observePresences(): Flow<Map<String, MemberPresence>> = callbackFlow {
        val db = getDbOrNull()
        if (db == null || signedInUidOrNull() == null) {
            trySend(emptyMap()); close(); return@callbackFlow
        }
        val reg = db.collection("presence")
            .limit(200)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val map = mutableMapOf<String, MemberPresence>()
                for (d in snap.documents) {
                    val uid = d.getString("uid") ?: d.id
                    map[uid] = MemberPresence(
                        uid = uid,
                        state = PresenceState.fromKey(d.getString("state")),
                        activeTaskId = d.getString("activeTaskId"),
                        activeTaskTitle = d.getString("activeTaskTitle"),
                        lastActiveAt = d.readIsoString("lastActiveAt"),
                        updatedAt = d.readIsoString("updatedAt")
                    )
                }
                trySend(map)
            }
        awaitClose { reg.remove() }
    }

    fun observeTodayAttendance(
        isAdminOrOwner: Boolean,
        dateKey: String = LocalDate.now(ZoneOffset.UTC).toString()
    ): Flow<List<AttendanceItem>> =
        callbackFlow {
            val db = getDbOrNull()
            val uid = signedInUidOrNull()
            if (db == null || uid == null) {
                trySend(emptyList()); close(); return@callbackFlow
            }
            val baseQuery = db.collection("attendance").whereEqualTo("dateKey", dateKey)
            val scopedQuery = if (isAdminOrOwner) baseQuery else baseQuery.whereEqualTo("uid", uid)
            val reg = scopedQuery
                .limit(200)
                .addSnapshotListener { snap, err ->
                    if (err != null || snap == null) return@addSnapshotListener
                    val items = snap.documents.mapNotNull { d ->
                        AttendanceItem(
                            id = d.getString("id") ?: d.id,
                            uid = d.getString("uid") ?: return@mapNotNull null,
                            dateKey = d.getString("dateKey") ?: dateKey,
                            checkInAt = d.readIsoString("checkInAt"),
                            checkOutAt = d.readIsoString("checkOutAt").takeIf { it.isNotBlank() },
                            status = d.getString("status") ?: "checked_in",
                            note = d.getString("note")
                        )
                    }
                    trySend(items)
                }
            awaitClose { reg.remove() }
        }

    fun observeActivationAlerts(): Flow<List<ActivationAlertItem>> = callbackFlow {
        val db = getDbOrNull()
        if (db == null || signedInUidOrNull() == null) {
            trySend(emptyList()); close(); return@callbackFlow
        }
        val reg = db.collection("activation_alerts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val items = snap.documents.mapNotNull { d ->
                    ActivationAlertItem(
                        id = d.getString("id") ?: d.id,
                        title = d.getString("title") ?: return@mapNotNull null,
                        reason = d.getString("reason") ?: "",
                        meetingTime = d.getString("meetingTime"),
                        locationName = d.getString("locationName"),
                        createdBy = d.getString("createdBy") ?: "",
                        createdByName = d.getString("createdByName") ?: "",
                        createdByRole = d.getString("createdByRole") ?: "admin",
                        targetCount = (d.getLong("targetCount") ?: 0L).toInt(),
                        status = d.getString("status") ?: "active",
                        createdAt = d.readIsoString("createdAt")
                    )
                }
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    fun observeAlertRecipients(
        alertId: String,
        isAdminOrOwner: Boolean
    ): Flow<List<ActivationRecipientItem>> = callbackFlow {
        val db = getDbOrNull()
        val uid = signedInUidOrNull()
        if (db == null || uid == null) {
            trySend(emptyList()); close(); return@callbackFlow
        }
        val base = db.collection("activation_alerts").document(alertId).collection("recipients")
        val scoped = if (isAdminOrOwner) base else base.whereEqualTo("uid", uid)
        val reg = scoped
            .limit(200)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val items = snap.documents.map { d ->
                    ActivationRecipientItem(
                        uid = d.getString("uid") ?: d.id,
                        deliveryStatus = d.getString("deliveryStatus") ?: "queued",
                        deliveryError = d.getString("deliveryError"),
                        openedAt = d.readIsoString("openedAt").takeIf { it.isNotBlank() },
                        response = d.getString("response") ?: "pending",
                        responseNote = d.getString("responseNote"),
                        respondedAt = d.readIsoString("respondedAt").takeIf { it.isNotBlank() }
                    )
                }
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    /**
     * Server-timestamped UTC check-in transaction: prevents client clock spoofing.
     */
    suspend fun checkInToday(note: String = "") {
        val db = getDbOrNull() ?: error("Firebase not initialized")
        val uid = signedInUidOrNull() ?: error("Sign in required")
        val dateKey = LocalDate.now(ZoneOffset.UTC).toString()
        val id = "${dateKey}_$uid"
        val ref = db.collection("attendance").document(id)

        db.runTransaction { tx ->
            val snap = tx.get(ref)
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "id" to id,
                    "uid" to uid,
                    "dateKey" to dateKey,
                    "checkInAt" to FieldValue.serverTimestamp(),
                    "status" to "checked_in",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (note.isNotBlank()) payload["note"] = note.trim().take(300)
                tx.set(ref, payload)
            } else if (snap.getString("status") == "checked_in") {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (note.isNotBlank()) updates["note"] = note.trim().take(300)
                tx.update(ref, updates)
            }
        }.await()
    }

    suspend fun checkOutToday() {
        val db = getDbOrNull() ?: error("Firebase not initialized")
        val uid = signedInUidOrNull() ?: error("Sign in required")
        val dateKey = LocalDate.now(ZoneOffset.UTC).toString()
        val id = "${dateKey}_$uid"
        db.collection("attendance").document(id)
            .update(
                mapOf(
                    "status" to "checked_out",
                    "checkOutAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    /**
     * Server-timestamped response update: preserves immutable first-open openedAt.
     */
    suspend fun markAlertOpenedAndRespond(
        alertId: String,
        response: String,
        note: String = ""
    ) {
        val db = getDbOrNull() ?: error("Firebase not initialized")
        val uid = signedInUidOrNull() ?: error("Sign in required")
        val ref = db.collection("activation_alerts")
            .document(alertId)
            .collection("recipients")
            .document(uid)

        db.runTransaction { tx ->
            val snap = tx.get(ref)
            if (!snap.exists()) error("Recipient receipt not found")
            val updates = mutableMapOf<String, Any>(
                "response" to response,
                "respondedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.readIsoString("openedAt").isBlank()) {
                updates["openedAt"] = FieldValue.serverTimestamp()
            }
            if (note.isNotBlank()) updates["responseNote"] = note.trim().take(300)
            tx.update(ref, updates)
        }.await()
    }
}
