package com.personalos.core.common

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Date, epoch millisecond, and IANA timezone utilities aligned with TD-007.
 */
object DateTimeUtils {
    private val ISO_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun toIsoDate(date: LocalDate): String = date.format(ISO_DATE_FORMATTER)

    fun parseIsoDate(isoDate: String): LocalDate = LocalDate.parse(isoDate, ISO_DATE_FORMATTER)

    fun toIsoDate(
        epochMillis: Long,
        zoneId: ZoneId,
    ): String {
        val localDate = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        return toIsoDate(localDate)
    }

    fun startOfDayEpochMillis(
        isoDate: String,
        zoneId: ZoneId,
    ): Long = parseIsoDate(isoDate).atStartOfDay(zoneId).toInstant().toEpochMilli()

    fun currentZoneId(): String = ZoneId.systemDefault().id

    fun parseZoneId(ianaId: String): ZoneId = ZoneId.of(ianaId)
}
