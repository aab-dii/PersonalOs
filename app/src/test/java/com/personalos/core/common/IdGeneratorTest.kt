package com.personalos.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class IdGeneratorTest {
    @Test
    fun newId_returnsValidUuidV4String() {
        val generated = IdGenerator.newId()
        val parsed = UUID.fromString(generated)

        assertEquals(4, parsed.version())
        assertEquals(2, parsed.variant())
        assertTrue(UUID_V4_REGEX.matches(generated))
    }

    @Test
    fun newId_returnsUniqueValuesAcrossCalls() {
        val first = IdGenerator.newId()
        val second = IdGenerator.newId()

        assertNotEquals(first, second)
    }

    private companion object {
        val UUID_V4_REGEX =
            Regex("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")
    }
}
