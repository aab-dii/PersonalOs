package com.personalos.domain.model

/**
 * Recurring behavior tracked over time (P1-05). Supports binary, quantity, and duration
 * measurements on daily or weekly frequencies, preferring archival over destructive deletion.
 */
data class Habit(
    val id: String,
    val name: String,
    val description: String? = null,
    val trackingType: HabitTrackingType,
    val frequency: HabitFrequency,
    val unit: String? = null,
    val lifeDomainId: String? = null,
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "Habit id must not be blank" }
        require(name.isNotBlank()) { "Habit name must not be blank" }
        require(updatedAt >= createdAt) {
            "Habit updatedAt ($updatedAt) must not precede createdAt ($createdAt)"
        }
        if (isArchived) {
            require(archivedAt != null && archivedAt >= createdAt) {
                "Archived Habit requires valid archivedAt timestamp"
            }
        }
    }

    fun archive(nowMillis: Long): Habit {
        if (isArchived) return this
        val timestamp = maxOf(nowMillis, updatedAt)
        return copy(
            isArchived = true,
            archivedAt = timestamp,
            updatedAt = timestamp,
        )
    }

    fun unarchive(nowMillis: Long): Habit {
        if (!isArchived) return this
        return copy(
            isArchived = false,
            archivedAt = null,
            updatedAt = maxOf(nowMillis, updatedAt),
        )
    }
}
