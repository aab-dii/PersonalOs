package com.personalos.domain.model

import com.personalos.core.common.DateTimeUtils

/**
 * Immutable effective-dated snapshot of a Habit's target configuration (TD-012).
 */
data class HabitTargetHistory(
    val id: String,
    val habitId: String,
    val targetValue: Double,
    val frequency: HabitFrequency,
    val unit: String? = null,
    val effectiveFrom: String,
    val createdAt: Long,
) {
    init {
        require(id.isNotBlank()) { "HabitTargetHistory id must not be blank" }
        require(habitId.isNotBlank()) { "HabitTargetHistory habitId must not be blank" }
        require(targetValue > 0.0 && targetValue.isFinite()) {
            "HabitTargetHistory targetValue must be finite and positive"
        }
        DateTimeUtils.parseIsoDate(effectiveFrom)
    }

    companion object {
        /**
         * Resolves the target configuration effective for [forDate] (ISO-8601).
         * Picks the latest snapshot with effectiveFrom <= forDate; if backdated before
         * the earliest snapshot, falls back to the earliest target snapshot.
         */
        fun resolveEffectiveTarget(
            history: List<HabitTargetHistory>,
            forDate: String,
        ): HabitTargetHistory? {
            if (history.isEmpty()) return null
            val targetDate = DateTimeUtils.parseIsoDate(forDate)
            val sorted = history.sortedWith(
                compareBy(
                    { DateTimeUtils.parseIsoDate(it.effectiveFrom) },
                    { it.createdAt },
                ),
            )
            return sorted.lastOrNull { !DateTimeUtils.parseIsoDate(it.effectiveFrom).isAfter(targetDate) }
                ?: sorted.first()
        }
    }
}
