package com.personalos.core.common

import com.personalos.ui.components.UiDateTimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException

class DateTimeUtilsTest {
    @Test
    fun toIsoDateAndParseIsoDate_roundTripProperly() {
        val date = LocalDate.of(2026, 11, 17)
        val iso = DateTimeUtils.toIsoDate(date)

        assertEquals("2026-11-17", iso)
        assertEquals(date, DateTimeUtils.parseIsoDate(iso))
    }

    @Test
    fun toIsoDate_fromEpochMillis_respectsTimezoneBoundary() {
        // 2026-11-17T18:30:00Z -> Nov 17 in UTC, Nov 18 in Asia/Makassar (+08:00)
        val instantMillis = 1794940200000L

        assertEquals("2026-11-17", DateTimeUtils.toIsoDate(instantMillis, ZoneId.of("UTC")))
        assertEquals(
            "2026-11-18",
            DateTimeUtils.toIsoDate(instantMillis, ZoneId.of("Asia/Makassar")),
        )
    }

    @Test
    fun startOfDayEpochMillis_roundTripsBackToSameIsoDate() {
        val zone = DateTimeUtils.parseZoneId("Asia/Jakarta")
        val millis = DateTimeUtils.startOfDayEpochMillis("2026-11-17", zone)

        assertEquals("2026-11-17", DateTimeUtils.toIsoDate(millis, zone))
    }

    @Test
    fun parseIsoDate_rejectsNonIsoFormat() {
        assertThrows(DateTimeParseException::class.java) {
            DateTimeUtils.parseIsoDate("17-11-2026")
        }
    }

    @Test
    fun formatFriendlyDate_returnsRelativeSameYearAndCrossYearLabels() {
        val ref = "2026-11-18"
        assertEquals("Today", UiDateTimeFormatter.formatFriendlyDate("2026-11-18", ref))
        assertEquals("Tomorrow", UiDateTimeFormatter.formatFriendlyDate("2026-11-19", ref))
        assertEquals("Yesterday", UiDateTimeFormatter.formatFriendlyDate("2026-11-17", ref))
        assertEquals("Fri, 20 Nov", UiDateTimeFormatter.formatFriendlyDate("2026-11-20", ref))
        assertEquals("Wed, 15 Jan 2025", UiDateTimeFormatter.formatFriendlyDate("2025-01-15", ref))
    }
}
