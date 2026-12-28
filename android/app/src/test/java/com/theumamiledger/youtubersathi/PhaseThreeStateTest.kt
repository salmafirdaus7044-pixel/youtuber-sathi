package com.theumamiledger.youtubersathi

import com.theumamiledger.youtubersathi.core.ui.theme.ThemeMode
import com.theumamiledger.youtubersathi.ui.navigation.AppDestination
import com.theumamiledger.youtubersathi.ui.navigation.DiscoverTab
import com.theumamiledger.youtubersathi.ui.navigation.TeamTab
import org.junit.Assert.assertEquals
import org.junit.Test

class PhaseThreeStateTest {

    @Test
    fun themeModeParsingFallsBackToSystem() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("dark"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("light"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("unknown"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(null))
    }

    @Test
    fun navigationRoutesAreUniqueAndComplete() {
        val routes = AppDestination.entries.map { it.route }
        assertEquals(5, routes.size)
        assertEquals(routes.size, routes.toSet().size)
        assertEquals(2, DiscoverTab.entries.size)
        assertEquals(4, TeamTab.entries.size)
    }
}
