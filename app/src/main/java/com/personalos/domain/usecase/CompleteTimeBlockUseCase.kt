package com.personalos.domain.usecase

import com.personalos.domain.model.ActualActivity
import com.personalos.domain.repository.TimeBlockRepository
import javax.inject.Inject

/**
 * Atomically and idempotently marks a TimeBlock completed and creates its ActualActivity (TD-010).
 */
class CompleteTimeBlockUseCase @Inject constructor(
    private val timeBlockRepository: TimeBlockRepository,
) {
    suspend operator fun invoke(
        timeBlockId: String,
        nowMillis: Long,
    ): ActualActivity = timeBlockRepository.completeTimeBlock(
        id = timeBlockId,
        nowMillis = nowMillis,
    )
}
