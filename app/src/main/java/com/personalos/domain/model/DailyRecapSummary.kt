package com.personalos.domain.model

/**
 * Planned vs. actual daily summary aggregated from local records (P1-13).
 * Reflection remains optional and is never enforced by this recap model.
 */
data class DailyRecapSummary(
    val date: String,
    val plannedBlockCount: Int,
    val completedBlockCount: Int,
    val skippedBlockCount: Int,
    val cancelledBlockCount: Int,
    val pendingBlockCount: Int,
    val plannedMinutes: Long,
    val actualMinutes: Long,
    val plannedDerivedActivityCount: Int,
    val spontaneousActivityCount: Int,
    val scheduledEventCount: Int,
    val activeHabitCount: Int,
    val completedHabitCount: Int,
    val plannedBlocks: List<TimeBlock>,
    val actualActivities: List<ActualActivity>,
) {
    companion object {
        private const val MILLIS_PER_MINUTE = 60_000L

        fun create(
            date: String,
            timeBlocks: List<TimeBlock>,
            events: List<Event>,
            actualActivities: List<ActualActivity>,
            activeHabits: List<Habit>,
            habitLogsForDate: List<HabitLog>,
        ): DailyRecapSummary {
            val completedCount = timeBlocks.count { it.status == TimeBlockStatus.COMPLETED }
            val skippedCount = timeBlocks.count { it.status == TimeBlockStatus.SKIPPED }
            val cancelledCount = timeBlocks.count { it.status == TimeBlockStatus.CANCELLED }
            val pendingCount = timeBlocks.count { it.status == TimeBlockStatus.PLANNED }

            val plannedMins = timeBlocks
                .filter { it.status != TimeBlockStatus.CANCELLED }
                .sumOf { it.durationMillis } / MILLIS_PER_MINUTE

            val actualMins = actualActivities.sumOf { it.durationMillis } / MILLIS_PER_MINUTE
            val derivedCount = actualActivities.count { it.timeBlockId != null }
            val spontaneousCount = actualActivities.count { it.timeBlockId == null }

            val activeHabitIds = activeHabits.filter { !it.isArchived }.map { it.id }.toSet()
            val completedHabits = habitLogsForDate
                .count { it.habitId in activeHabitIds && it.isCompleted }

            val activeEventsCount = events.count { it.status == EventStatus.SCHEDULED }

            return DailyRecapSummary(
                date = date,
                plannedBlockCount = timeBlocks.size,
                completedBlockCount = completedCount,
                skippedBlockCount = skippedCount,
                cancelledBlockCount = cancelledCount,
                pendingBlockCount = pendingCount,
                plannedMinutes = plannedMins,
                actualMinutes = actualMins,
                plannedDerivedActivityCount = derivedCount,
                spontaneousActivityCount = spontaneousCount,
                scheduledEventCount = activeEventsCount,
                activeHabitCount = activeHabitIds.size,
                completedHabitCount = completedHabits,
                plannedBlocks = timeBlocks,
                actualActivities = actualActivities,
            )
        }
    }
}
