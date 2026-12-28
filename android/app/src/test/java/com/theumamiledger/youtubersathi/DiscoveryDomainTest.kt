package com.theumamiledger.youtubersathi

import com.theumamiledger.youtubersathi.core.model.DiscoveryAreas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryDomainTest {

    @Test
    fun ownerDefaultShootingAreasAreConfigured() {
        assertEquals(
            listOf("Kolkata", "Haroa", "Bhangar", "Basirhat", "Rajarhat"),
            DiscoveryAreas.defaultAreas
        )
        assertEquals("IN", DiscoveryAreas.REGION_CODE)
        assertTrue(DiscoveryAreas.REGION_LABEL.contains("West Bengal"))
    }
}
