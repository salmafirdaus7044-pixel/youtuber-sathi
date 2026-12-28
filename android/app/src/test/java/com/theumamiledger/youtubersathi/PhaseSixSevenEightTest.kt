package com.theumamiledger.youtubersathi

import com.theumamiledger.youtubersathi.core.model.TeamPollItem
import com.theumamiledger.youtubersathi.core.model.TeamPollOption
import com.theumamiledger.youtubersathi.core.model.TeamTaskStatuses
import org.junit.Assert.assertEquals
import org.junit.Test

class PhaseSixSevenEightTest {

    @Test
    fun pollCountsVotesAccuratelyPerOption() {
        val poll = TeamPollItem(
            id = "p1",
            question = "Next shoot location?",
            options = listOf(
                TeamPollOption("a", "Haroa"),
                TeamPollOption("b", "Basirhat")
            ),
            votes = mapOf("u1" to "a", "u2" to "a", "u3" to "b"),
            status = "open",
            createdBy = "owner1",
            createdAt = "2026-12-28T10:00:00Z"
        )
        assertEquals(2, poll.countForOption("a"))
        assertEquals(1, poll.countForOption("b"))
        assertEquals(0, poll.countForOption("missing"))
    }

    @Test
    fun taskStatusLabelsMatchWorkflow() {
        assertEquals("To Do", TeamTaskStatuses.label("todo"))
        assertEquals("In Progress", TeamTaskStatuses.label("in_progress"))
        assertEquals("In Review", TeamTaskStatuses.label("in_review"))
        assertEquals("Done", TeamTaskStatuses.label("done"))
    }
}
