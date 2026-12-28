package com.theumamiledger.youtubersathi

import com.theumamiledger.youtubersathi.core.model.MemberPresence
import com.theumamiledger.youtubersathi.core.model.PresenceEvaluator
import com.theumamiledger.youtubersathi.core.model.PresenceState
import com.theumamiledger.youtubersathi.core.model.TeamMember
import com.theumamiledger.youtubersathi.core.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class PresenceEvaluatorTest {

    private val nowMs = Instant.parse("2026-12-28T18:00:00Z").toEpochMilli()
    private val freshIso = Instant.ofEpochMilli(nowMs - 10_000).toString()
    private val staleIso = Instant.ofEpochMilli(nowMs - PresenceEvaluator.STALE_THRESHOLD_MS - 10_000).toString()

    @Test
    fun openingAppWithoutTaskShowsOnlineNeverWorking() {
        val noTask = MemberPresence("u1", PresenceState.WORKING, null, null, freshIso, freshIso)
        assertEquals(PresenceState.ONLINE, PresenceEvaluator.effectiveState(noTask, nowMs))

        val withTask = MemberPresence("u1", PresenceState.WORKING, "task-1", "Edit Reel", freshIso, freshIso)
        assertEquals(PresenceState.WORKING, PresenceEvaluator.effectiveState(withTask, nowMs))
    }

    @Test
    fun staleAndFutureHeartbeatsReportOffline() {
        val stale = MemberPresence("u1", PresenceState.ONLINE, null, null, staleIso, staleIso)
        assertEquals(PresenceState.OFFLINE, PresenceEvaluator.effectiveState(stale, nowMs))

        val futureIso = "2099-12-31T23:59:59Z"
        val spoofed = MemberPresence("u1", PresenceState.ONLINE, null, null, futureIso, futureIso)
        assertEquals(PresenceState.OFFLINE, PresenceEvaluator.effectiveState(spoofed, nowMs))
    }

    @Test
    fun liveCountsAreComputedPurelyFromRealDocs() {
        val members = listOf(
            TeamMember("u1", "a@x.com", "A", role = UserRole.OWNER, active = true),
            TeamMember("u2", "b@x.com", "B", role = UserRole.ADMIN, active = true),
            TeamMember("u3", "c@x.com", "C", role = UserRole.MEMBER, active = true),
            TeamMember("u4", "d@x.com", "D", role = UserRole.MEMBER, active = false)
        )
        val presences = mapOf(
            "u1" to MemberPresence("u1", PresenceState.WORKING, "t1", "Shoot", freshIso, freshIso),
            "u2" to MemberPresence("u2", PresenceState.ONLINE, null, null, freshIso, freshIso),
            "u3" to MemberPresence("u3", PresenceState.ONLINE, null, null, staleIso, staleIso)
        )

        val counts = PresenceEvaluator.computeCounts(members, presences, setOf("u1", "u2"), nowMs)
        assertEquals(3, counts.totalMembers)
        assertEquals(2, counts.activeNow)
        assertEquals(1, counts.workingNow)
        assertEquals(1, counts.offline)
        assertEquals(2, counts.checkedInToday)
    }
}
