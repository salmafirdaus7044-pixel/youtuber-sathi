package com.theumamiledger.youtubersathi.core.model

enum class PresenceState(val key: String, val label: String) {
    ONLINE("online", "Active Now"),
    WORKING("working", "Working"),
    OFFLINE("offline", "Offline");

    companion object {
        fun fromKey(raw: String?): PresenceState =
            entries.firstOrNull { it.key == raw } ?: OFFLINE
    }
}

data class MemberPresence(
    val uid: String,
    val state: PresenceState,
    val activeTaskId: String? = null,
    val activeTaskTitle: String? = null,
    val lastActiveAt: String,
    val updatedAt: String
)

data class LiveTeamCounts(
    val totalMembers: Int,
    val activeNow: Int,
    val workingNow: Int,
    val offline: Int,
    val checkedInToday: Int
)

data class ActivationAlertItem(
    val id: String,
    val title: String,
    val reason: String,
    val meetingTime: String? = null,
    val locationName: String? = null,
    val createdBy: String,
    val createdByName: String,
    val createdByRole: String,
    val targetCount: Int,
    val status: String,
    val createdAt: String
)

data class ActivationRecipientItem(
    val uid: String,
    val deliveryStatus: String,
    val deliveryError: String? = null,
    val openedAt: String? = null,
    val response: String,
    val responseNote: String? = null,
    val respondedAt: String? = null
)

data class AttendanceItem(
    val id: String,
    val uid: String,
    val dateKey: String,
    val checkInAt: String,
    val checkOutAt: String? = null,
    val status: String,
    val note: String? = null
)

object PresenceEvaluator {
    const val STALE_THRESHOLD_MS = 90_000L

    /**
     * Never reports someone as WORKING unless they explicitly started a task session.
     * Never reports stale heartbeats as Active.
     */
    fun effectiveState(presence: MemberPresence?, nowMs: Long): PresenceState {
        if (presence == null || presence.state == PresenceState.OFFLINE) {
            return PresenceState.OFFLINE
        }
        val lastMs = runCatching { java.time.Instant.parse(presence.lastActiveAt).toEpochMilli() }
            .getOrNull() ?: return PresenceState.OFFLINE
        if (nowMs - lastMs > STALE_THRESHOLD_MS || lastMs - nowMs > 60_000L) {
            return PresenceState.OFFLINE
        }
        return if (presence.state == PresenceState.WORKING && !presence.activeTaskId.isNullOrBlank()) {
            PresenceState.WORKING
        } else {
            PresenceState.ONLINE
        }
    }

    fun computeCounts(
        members: List<TeamMember>,
        presences: Map<String, MemberPresence>,
        checkedInUidsToday: Set<String>,
        nowMs: Long
    ): LiveTeamCounts {
        val activeMembers = members.filter { it.active }
        var activeNow = 0
        var workingNow = 0
        activeMembers.forEach { member ->
            when (effectiveState(presences[member.uid], nowMs)) {
                PresenceState.ONLINE -> activeNow += 1
                PresenceState.WORKING -> {
                    activeNow += 1
                    workingNow += 1
                }
                PresenceState.OFFLINE -> Unit
            }
        }
        val total = activeMembers.size
        val checkedIn = activeMembers.count { checkedInUidsToday.contains(it.uid) }
        return LiveTeamCounts(
            totalMembers = total,
            activeNow = activeNow,
            workingNow = workingNow,
            offline = (total - activeNow).coerceAtLeast(0),
            checkedInToday = checkedIn
        )
    }
}
