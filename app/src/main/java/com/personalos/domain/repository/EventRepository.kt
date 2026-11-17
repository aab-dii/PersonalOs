package com.personalos.domain.repository

import com.personalos.domain.model.Event
import kotlinx.coroutines.flow.Flow

interface EventRepository {
    suspend fun upsert(event: Event)

    suspend fun getById(id: String): Event?

    fun observeByDate(date: String): Flow<List<Event>>

    fun observeByDateRange(
        startDate: String,
        endDate: String,
    ): Flow<List<Event>>

    suspend fun cancel(
        id: String,
        nowMillis: Long,
    ): Event

    suspend fun deleteById(id: String)
}
