package com.theumamiledger.youtubersathi.core.data

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.theumamiledger.youtubersathi.core.config.AppConfig
import com.theumamiledger.youtubersathi.core.model.AnnouncementItem
import com.theumamiledger.youtubersathi.core.model.ChatMessageItem
import com.theumamiledger.youtubersathi.core.model.TeamPollItem
import com.theumamiledger.youtubersathi.core.model.TeamPollOption
import com.theumamiledger.youtubersathi.core.model.TeamTaskItem
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.Instant

/**
 * Real-time Cloud Firestore repository bound explicitly to the named Enterprise DB
 * `youtuber-sathi-db` and strictly matching the audited 4/5 firestore.rules.
 */
class FirestoreTeamRepository {

    private fun getDbOrNull(): FirebaseFirestore? {
        return try {
            if (FirebaseApp.getApps(FirebaseApp.getInstance().applicationContext).isEmpty()) {
                null
            } else {
                FirebaseFirestore.getInstance(
                    FirebaseApp.getInstance(),
                    AppConfig.firestoreDatabaseId
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    val isSignedIn: Boolean
        get() = try {
            FirebaseAuth.getInstance().currentUser != null
        } catch (_: Exception) {
            false
        }

    fun observeAnnouncements(): Flow<List<AnnouncementItem>> = callbackFlow {
        val db = getDbOrNull() ?: run {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = db.collection("announcements")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val items = snap.documents.mapNotNull { d ->
                    AnnouncementItem(
                        id = d.getString("id") ?: d.id,
                        title = d.getString("title") ?: return@mapNotNull null,
                        body = d.getString("body") ?: "",
                        priority = d.getString("priority") ?: "normal",
                        pinned = d.getBoolean("pinned") ?: false,
                        authorUid = d.getString("authorUid") ?: "",
                        authorName = d.getString("authorName") ?: "",
                        createdAt = d.getString("createdAt") ?: ""
                    )
                }
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    fun observeChat(roomId: String = "general"): Flow<List<ChatMessageItem>> = callbackFlow {
        val db = getDbOrNull() ?: run {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = db.collection("chat_messages")
            .whereEqualTo("roomId", roomId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val items = snap.documents.mapNotNull { d ->
                    ChatMessageItem(
                        id = d.getString("id") ?: d.id,
                        roomId = d.getString("roomId") ?: roomId,
                        senderUid = d.getString("senderUid") ?: return@mapNotNull null,
                        senderName = d.getString("senderName") ?: "Member",
                        senderRole = d.getString("senderRole") ?: "member",
                        text = d.getString("text") ?: "",
                        messageType = d.getString("messageType") ?: "text",
                        readBy = (d.get("readBy") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                        deleted = d.getBoolean("deleted") ?: false,
                        createdAt = d.getString("createdAt") ?: ""
                    )
                }
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    fun observeTasks(): Flow<List<TeamTaskItem>> = callbackFlow {
        val db = getDbOrNull() ?: run {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = db.collection("tasks")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val items = snap.documents.mapNotNull { d ->
                    TeamTaskItem(
                        id = d.getString("id") ?: d.id,
                        title = d.getString("title") ?: return@mapNotNull null,
                        description = d.getString("description") ?: "",
                        category = d.getString("category") ?: "general",
                        status = d.getString("status") ?: "todo",
                        priority = d.getString("priority") ?: "medium",
                        assigneeUid = d.getString("assigneeUid") ?: "",
                        createdBy = d.getString("createdBy") ?: "",
                        dueAt = d.getString("dueAt") ?: "",
                        locationName = d.getString("locationName") ?: "",
                        createdAt = d.getString("createdAt") ?: "",
                        updatedAt = d.getString("updatedAt") ?: ""
                    )
                }
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    fun observePolls(): Flow<List<TeamPollItem>> = callbackFlow {
        val db = getDbOrNull() ?: run {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = db.collection("polls")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val items = snap.documents.mapNotNull { d ->
                    val rawOpts = (d.get("options") as? List<*>) ?: emptyList<Any>()
                    val options = rawOpts.mapNotNull { entry ->
                        val map = entry as? Map<*, *> ?: return@mapNotNull null
                        val id = map["id"] as? String ?: return@mapNotNull null
                        val label = map["label"] as? String ?: return@mapNotNull null
                        TeamPollOption(id, label)
                    }
                    val rawVotes = (d.get("votes") as? Map<*, *>) ?: emptyMap<Any, Any>()
                    val votes = rawVotes.entries.mapNotNull { (k, v) ->
                        val uid = k as? String ?: return@mapNotNull null
                        val optId = v as? String ?: return@mapNotNull null
                        uid to optId
                    }.toMap()
                    TeamPollItem(
                        id = d.getString("id") ?: d.id,
                        question = d.getString("question") ?: return@mapNotNull null,
                        options = options,
                        votes = votes,
                        status = d.getString("status") ?: "open",
                        createdBy = d.getString("createdBy") ?: "",
                        createdAt = d.getString("createdAt") ?: ""
                    )
                }
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    suspend fun sendChatMessage(
        senderName: String,
        senderRole: String,
        text: String,
        roomId: String = "general"
    ) {
        val db = getDbOrNull() ?: error("Firebase is not initialized")
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: error("Sign in required")
        val ref = db.collection("chat_messages").document()
        val nowIso = Instant.now().toString()
        ref.set(
            mapOf(
                "id" to ref.id,
                "roomId" to roomId,
                "senderUid" to uid,
                "senderName" to senderName,
                "senderRole" to senderRole,
                "text" to text.trim(),
                "messageType" to "text",
                "readBy" to listOf(uid),
                "deleted" to false,
                "createdAt" to nowIso
            )
        ).await()
    }

    suspend fun softDeleteMessage(messageId: String) {
        val db = getDbOrNull() ?: error("Firebase is not initialized")
        db.collection("chat_messages").document(messageId)
            .update("deleted", true)
            .await()
    }

    suspend fun updateTaskStatus(taskId: String, newStatus: String) {
        val db = getDbOrNull() ?: error("Firebase is not initialized")
        db.collection("tasks").document(taskId)
            .update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to Instant.now().toString()
                )
            ).await()
    }

    suspend fun castPollVote(pollId: String, optionId: String) {
        val db = getDbOrNull() ?: error("Firebase is not initialized")
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: error("Sign in required")
        db.collection("polls").document(pollId)
            .update("votes.$uid", optionId)
            .await()
    }
}
