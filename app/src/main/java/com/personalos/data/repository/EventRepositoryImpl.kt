package com.personalos.data.repository

import androidx.room.withTransaction
import com.personalos.data.local.dao.EventDao
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.mapper.toDomain
import com.personalos.data.local.mapper.toEntity
import com.personalos.domain.model.Event
import com.personalos.domain.repository.EventRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class EventRepositoryImpl @Inject constructor(
    private val database: PersonalOSDatabase,
    private val eventDao: EventDao,
) : EventRepository {
    override suspend fun upsert(event: Event) {
        eventDao.upsert(event.toEntity())
    }

    override suspend fun getById(id: String): Event? {
        return eventDao.getById(id)?.toDomain()
    }

    override fun observeByDate(date: String): Flow<List<Event>> {
        return eventDao.observeByDate(date).map { list -> list.map { it.toDomain() } }
    }

    override fun observeByDateRange(
        startDate: String,
        endDate: String,
    ): Flow<List<Event>> {
        return eventDao.observeByDateRange(startDate, endDate)
            .map { list -> list.map { it.toDomain() } }
    }

    override suspend fun cancel(
        id: String,
        nowMillis: Long,
    ): Event = database.withTransaction {
        val current = eventDao.getById(id)?.toDomain()
            ?: throw NoSuchElementException("Event not found: $id")
        val cancelled = current.cancel(nowMillis)
        if (cancelled != current) {
            eventDao.upsert(cancelled.toEntity())
        }
        cancelled
    }

    override suspend fun deleteById(id: String) {
        eventDao.deleteById(id)
    }
}
