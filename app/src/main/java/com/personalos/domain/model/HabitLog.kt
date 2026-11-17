package com.personalos.domain.model

import com.personalos.core.common.DateTimeUtils

/**
 * Single aggregated daily record for a Habit on a given ISO date, permanently linked to
 * the [HabitTargetHistory] snapshot that applied on that date (TD-011, TD-013).
 */
data class HabitLog(
    val id: String,
    val habitId: String,
    val targetHistoryId: String,
    val date: String,
    val recordedValue: Double,
    val isCompleted: Boolean,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "HabitLog id must not be blank" }
        require(habitId.isNotBlank()) { "HabitLog habitId must not be blank" }
        require(targetHistoryId.isNotBlank()) { "HabitLog targetHistoryId must not be blank" }
        DateTimeUtils.parseIsoDate(date)
        require(recordedValue >= 0.0 && recordedValue.isFinite()) {
            "HabitLog recordedValue must be finite and non-negative"
        }
        require(updatedAt >= createdAt) {
            "HabitLog updatedAt ($updatedAt) must not precede createdAt ($createdAt)"
        }
    }
}
