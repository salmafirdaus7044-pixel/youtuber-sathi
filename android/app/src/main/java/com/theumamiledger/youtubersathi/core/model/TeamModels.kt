package com.theumamiledger.youtubersathi.core.model

data class AnnouncementItem(
    val id: String,
    val title: String,
    val body: String,
    val priority: String,
    val pinned: Boolean,
    val authorUid: String,
    val authorName: String,
    val createdAt: String
)

data class ChatMessageItem(
    val id: String,
    val roomId: String,
    val senderUid: String,
    val senderName: String,
    val senderRole: String,
    val text: String,
    val messageType: String,
    val readBy: List<String>,
    val deleted: Boolean,
    val createdAt: String
)

data class TeamTaskItem(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val status: String,
    val priority: String,
    val assigneeUid: String,
    val createdBy: String,
    val dueAt: String,
    val locationName: String,
    val createdAt: String,
    val updatedAt: String
)

data class TeamPollOption(
    val id: String,
    val label: String
)

data class TeamPollItem(
    val id: String,
    val question: String,
    val options: List<TeamPollOption>,
    val votes: Map<String, String>,
    val status: String,
    val createdBy: String,
    val createdAt: String
) {
    fun countForOption(optionId: String): Int =
        votes.values.count { it == optionId }
}

data class TeamDecisionItem(
    val id: String,
    val title: String,
    val summary: String,
    val decidedBy: String,
    val decidedAt: String
)

data class AppNotificationItem(
    val id: String,
    val recipientUid: String,
    val type: String,
    val title: String,
    val body: String,
    val read: Boolean,
    val createdAt: String
)

object TeamTaskStatuses {
    val ordered = listOf("todo", "in_progress", "in_review", "done")
    fun label(status: String): String = when (status) {
        "todo" -> "To Do"
        "in_progress" -> "In Progress"
        "in_review" -> "In Review"
        "done" -> "Done"
        else -> status
    }
}
