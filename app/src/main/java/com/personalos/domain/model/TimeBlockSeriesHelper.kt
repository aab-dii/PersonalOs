package com.personalos.domain.model

import com.personalos.core.common.DateTimeUtils
import com.personalos.core.common.IdGenerator
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object TimeBlockSeriesHelper {
    const val DEFAULT_ROLLING_HORIZON_DAYS = 28L
    const val MAX_ROLLING_HORIZON_DAYS = 180L
    const val MIN_MULTI_WEEK_UPCOMING_COUNT = 2
    const val MAX_GENERATED_BLOCKS_PER_PASS = 60

    private val hmFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun computeRollingHorizonDate(
        todayIso: String,
        requestedEndIso: String? = null,
    ): String {
        val today = DateTimeUtils.parseIsoDate(todayIso)
        val baseHorizon = today.plusDays(DEFAULT_ROLLING_HORIZON_DAYS)
        val requestedHorizon = requestedEndIso?.trim()?.ifBlank { null }?.let {
            DateTimeUtils.parseIsoDate(it).plusDays(DEFAULT_ROLLING_HORIZON_DAYS)
        }
        val target = if (requestedHorizon != null && requestedHorizon.isAfter(baseHorizon)) {
            requestedHorizon
        } else {
            baseHorizon
        }
        val maxCap = today.plusDays(MAX_ROLLING_HORIZON_DAYS)
        val capped = if (target.isAfter(maxCap)) maxCap else target
        return DateTimeUtils.toIsoDate(capped)
    }

    fun expandRollingDates(
        series: TimeBlockSeries,
        fromDate: String,
        upToDate: String,
        minUpcomingMultiWeekCount: Int = MIN_MULTI_WEEK_UPCOMING_COUNT,
        maxNewBlocks: Int = MAX_GENERATED_BLOCKS_PER_PASS,
    ): List<String> {
        if (!series.isActive || series.recurrencePattern == RecurrencePattern.NONE) {
            return emptyList()
        }
        val anchor = DateTimeUtils.parseIsoDate(series.anchorDate)
        val from = DateTimeUtils.parseIsoDate(fromDate)
        val effectiveStart = if (from.isAfter(anchor)) from else anchor
        val upTo = DateTimeUtils.parseIsoDate(upToDate)
        val seriesEnd = series.endDate?.let { DateTimeUtils.parseIsoDate(it) }
        val excluded = series.excludedDates

        if (seriesEnd != null && effectiveStart.isAfter(seriesEnd)) {
            return emptyList()
        }

        val effectiveEnd = if (seriesEnd != null && seriesEnd.isBefore(upTo)) seriesEnd else upTo

        return when (series.recurrencePattern) {
            RecurrencePattern.NONE -> emptyList()
            RecurrencePattern.DAILY,
            RecurrencePattern.WEEKDAYS,
            RecurrencePattern.CUSTOM_DAYS,
            -> {
                if (effectiveStart.isAfter(effectiveEnd)) return emptyList()
                val customDays = if (series.recurrencePattern == RecurrencePattern.CUSTOM_DAYS) {
                    RecurrencePattern.parseRecurrenceDays(series.recurrenceDays)
                } else {
                    emptySet()
                }
                if (series.recurrencePattern == RecurrencePattern.CUSTOM_DAYS && customDays.isEmpty()) {
                    return emptyList()
                }
                val result = ArrayList<String>()
                var cursor = effectiveStart
                while (!cursor.isAfter(effectiveEnd) && result.size < maxNewBlocks) {
                    val matches = when (series.recurrencePattern) {
                        RecurrencePattern.DAILY -> true
                        RecurrencePattern.WEEKDAYS ->
                            cursor.dayOfWeek != DayOfWeek.SATURDAY && cursor.dayOfWeek != DayOfWeek.SUNDAY
                        RecurrencePattern.CUSTOM_DAYS -> cursor.dayOfWeek in customDays
                        RecurrencePattern.NONE,
                        RecurrencePattern.WEEKLY,
                        RecurrencePattern.EVERY_4_WEEKS,
                        RecurrencePattern.EVERY_8_WEEKS,
                        -> false
                    }
                    if (matches) {
                        val iso = DateTimeUtils.toIsoDate(cursor)
                        if (iso !in excluded) {
                            result += iso
                        }
                    }
                    cursor = cursor.plusDays(1)
                }
                result
            }
            RecurrencePattern.WEEKLY,
            RecurrencePattern.EVERY_4_WEEKS,
            RecurrencePattern.EVERY_8_WEEKS,
            -> {
                val stepWeeks = when (series.recurrencePattern) {
                    RecurrencePattern.EVERY_4_WEEKS -> 4L
                    RecurrencePattern.EVERY_8_WEEKS -> 8L
                    else -> 1L
                }
                val requireMinCount = if (series.recurrencePattern == RecurrencePattern.WEEKLY) {
                    0
                } else {
                    minUpcomingMultiWeekCount
                }

                val stepDays = stepWeeks * 7L
                val daysBetween = ChronoUnit.DAYS.between(anchor, effectiveStart).coerceAtLeast(0L)
                val firstStepIndex = (daysBetween + stepDays - 1L) / stepDays
                var cursor = anchor.plusWeeks(firstStepIndex * stepWeeks)

                val result = ArrayList<String>()
                var safetyIterations = 0
                while (result.size < maxNewBlocks && safetyIterations < 120) {
                    safetyIterations++
                    if (seriesEnd != null && cursor.isAfter(seriesEnd)) break
                    val pastUpTo = cursor.isAfter(effectiveEnd)
                    if (pastUpTo && result.size >= requireMinCount) break

                    val iso = DateTimeUtils.toIsoDate(cursor)
                    if (iso !in excluded) {
                        result += iso
                    }
                    cursor = cursor.plusWeeks(stepWeeks)
                }
                result
            }
        }
    }

    fun buildBlocksForDates(
        series: TimeBlockSeries,
        dates: List<String>,
        nowMillis: Long,
    ): List<TimeBlock> {
        if (dates.isEmpty()) return emptyList()
        val zone = ZoneId.of(series.zoneId)
        val startTime = LocalTime.parse(series.startTime.trim(), hmFormatter)
        val endTime = LocalTime.parse(series.endTime.trim(), hmFormatter)
        val normalizedTitle = series.title.trim()
        val normalizedNote = series.note?.trim()?.ifBlank { null }

        return dates.map { slotDate ->
            val localDate: LocalDate = DateTimeUtils.parseIsoDate(slotDate)
            val startAt = localDate.atTime(startTime).atZone(zone).toInstant().toEpochMilli()
            val endAt = localDate.atTime(endTime).atZone(zone).toInstant().toEpochMilli()
            TimeBlock(
                id = IdGenerator.newId(),
                title = normalizedTitle,
                date = slotDate,
                startAt = startAt,
                endAt = endAt,
                zoneId = series.zoneId,
                status = TimeBlockStatus.PLANNED,
                taskId = series.taskId,
                lifeDomainId = series.lifeDomainId,
                seriesId = series.id,
                seriesOccurrenceDate = slotDate,
                note = normalizedNote,
                createdAt = nowMillis,
                updatedAt = nowMillis,
            )
        }
    }

    fun buildSeriesAndInitialBlocks(
        title: String,
        baseDate: String,
        startHm: String,
        endHm: String,
        zoneId: String,
        taskId: String? = null,
        lifeDomainId: String? = null,
        note: String? = null,
        recurrence: RecurrencePattern = RecurrencePattern.NONE,
        recurrenceDays: String? = null,
        existingSeriesId: String? = null,
        nowMillis: Long,
    ): Pair<TimeBlockSeries?, List<TimeBlock>> {
        val zone = ZoneId.of(zoneId)
        val startTime = LocalTime.parse(startHm.trim(), hmFormatter)
        val endTime = LocalTime.parse(endHm.trim(), hmFormatter)
        require(endTime.isAfter(startTime)) { "End time must be after start time" }

        val normalizedTitle = title.trim()
        val normalizedNote = note?.trim()?.ifBlank { null }

        if (recurrence == RecurrencePattern.NONE) {
            val localDate = DateTimeUtils.parseIsoDate(baseDate)
            val startAt = localDate.atTime(startTime).atZone(zone).toInstant().toEpochMilli()
            val endAt = localDate.atTime(endTime).atZone(zone).toInstant().toEpochMilli()
            return null to listOf(
                TimeBlock(
                    id = IdGenerator.newId(),
                    title = normalizedTitle,
                    date = baseDate,
                    startAt = startAt,
                    endAt = endAt,
                    zoneId = zoneId,
                    status = TimeBlockStatus.PLANNED,
                    taskId = taskId,
                    lifeDomainId = lifeDomainId,
                    seriesId = existingSeriesId,
                    seriesOccurrenceDate = if (existingSeriesId != null) baseDate else null,
                    note = normalizedNote,
                    createdAt = nowMillis,
                    updatedAt = nowMillis,
                ),
            )
        }

        val normalizedDays = if (recurrence == RecurrencePattern.CUSTOM_DAYS) {
            RecurrencePattern.normalizeRecurrenceDays(recurrenceDays)
        } else {
            null
        }
        val effectiveSeriesId = existingSeriesId ?: IdGenerator.newId()
        val horizonDate = computeRollingHorizonDate(todayIso = baseDate)
        val series = TimeBlockSeries(
            id = effectiveSeriesId,
            title = normalizedTitle,
            startTime = startHm.trim(),
            endTime = endHm.trim(),
            zoneId = zoneId,
            recurrencePattern = recurrence,
            recurrenceDays = normalizedDays,
            anchorDate = baseDate,
            isActive = true,
            taskId = taskId,
            lifeDomainId = lifeDomainId,
            note = normalizedNote,
            createdAt = nowMillis,
            updatedAt = nowMillis,
        )
        val targetDates = expandRollingDates(
            series = series,
            fromDate = baseDate,
            upToDate = horizonDate,
        )
        return series to buildBlocksForDates(series = series, dates = targetDates, nowMillis = nowMillis)
    }

    fun buildSeriesBlocks(
        title: String,
        baseDate: String,
        startHm: String,
        endHm: String,
        zoneId: String,
        taskId: String? = null,
        lifeDomainId: String? = null,
        note: String? = null,
        recurrence: RecurrencePattern = RecurrencePattern.NONE,
        recurrenceDays: String? = null,
        existingSeriesId: String? = null,
        nowMillis: Long,
    ): List<TimeBlock> = buildSeriesAndInitialBlocks(
        title = title,
        baseDate = baseDate,
        startHm = startHm,
        endHm = endHm,
        zoneId = zoneId,
        taskId = taskId,
        lifeDomainId = lifeDomainId,
        note = note,
        recurrence = recurrence,
        recurrenceDays = recurrenceDays,
        existingSeriesId = existingSeriesId,
        nowMillis = nowMillis,
    ).second
}
