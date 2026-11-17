package com.personalos.domain.model

/**
 * Lifecycle states of a planned [TimeBlock] per DATABASE.md section 3.
 */
enum class TimeBlockStatus {
    PLANNED,
    COMPLETED,
    SKIPPED,
    CANCELLED,
}
