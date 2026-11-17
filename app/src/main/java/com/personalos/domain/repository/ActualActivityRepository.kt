package com.personalos.domain.repository

import com.personalos.domain.model.ActualActivity
import kotlinx.coroutines.flow.Flow

interface ActualActivityRepository {
    suspend fun upsert(activity: ActualActivity)

    suspend fun getById(id: String): ActualActivity?

    suspend fun getByTimeBlockId(timeBlockId: String): ActualActivity?

    fun observeByDate(date: String): Flow<List<ActualActivity>>

    fun observeByDateRange(
        startDate: String,
        endDate: String,
    ): Flow<List<ActualActivity>>

    suspend fun deleteById(id: String)
}
