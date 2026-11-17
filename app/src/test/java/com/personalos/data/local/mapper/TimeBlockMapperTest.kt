package com.personalos.data.local.mapper

import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimeBlockMapperTest {
    @Test
    fun toEntityAndToDomain_roundTripAndNormalizeWhitespace() {
        val domain = TimeBlock(
            id = "tb-1",
            title = "  Deep Focus  ",
            date = "2026-11-17",
            startAt = 10_000L,
            endAt = 20_000L,
            zoneId = "Asia/Makassar",
            status = TimeBlockStatus.PLANNED,
            taskId = "task-1",
            habitId = null,
            note = "   ",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )

        val entity = domain.toEntity()
        assertEquals("Deep Focus", entity.title)
        assertNull(entity.note)
        assertEquals("PLANNED", entity.status)

        val mappedBack = entity.toDomain()
        assertEquals(domain.copy(title = "Deep Focus", note = null), mappedBack)
    }
}
