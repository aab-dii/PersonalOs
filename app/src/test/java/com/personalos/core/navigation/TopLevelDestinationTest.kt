package com.personalos.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class TopLevelDestinationTest {
    @Test
    fun destinations_containExactlyFourApprovedRoutesInOrder() {
        val destinations = TopLevelDestination.entries

        assertEquals(4, destinations.size)
        assertEquals(
            listOf("home", "calendar", "growth", "profile"),
            destinations.map { it.route },
        )
    }

    @Test
    fun destinations_haveUniqueRoutesAndResources() {
        val destinations = TopLevelDestination.entries

        assertEquals(destinations.size, destinations.map { it.route }.toSet().size)
        assertEquals(destinations.size, destinations.map { it.labelRes }.toSet().size)
        assertEquals(destinations.size, destinations.map { it.iconRes }.toSet().size)
    }
}
