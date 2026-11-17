package com.personalos.data.repository

import com.personalos.data.local.dao.ActualActivityDao
import com.personalos.data.local.mapper.toDomain
import com.personalos.data.local.mapper.toEntity
import com.personalos.domain.model.ActualActivity
import com.personalos.domain.repository.ActualActivityRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ActualActivityRepositoryImpl @Inject constructor(
    private val actualActivityDao: ActualActivityDao,
) : ActualActivityRepository {
    override suspend fun upsert(activity: ActualActivity) {
        actualActivityDao.upsert(activity.toEntity())
    }

    override suspend fun getById(id: String): ActualActivity? {
        return actualActivityDao.getById(id)?.toDomain()
    }

    override suspend fun getByTimeBlockId(timeBlockId: String): ActualActivity? {
        return actualActivityDao.getByTimeBlockId(timeBlockId)?.toDomain()
    }

    override fun observeByDate(date: String): Flow<List<ActualActivity>> {
        return actualActivityDao.observeByDate(date).map { list -> list.map { it.toDomain() } }
    }

    override fun observeByDateRange(
        startDate: String,
        endDate: String,
    ): Flow<List<ActualActivity>> {
        return actualActivityDao.observeByDateRange(startDate, endDate)
            .map { list -> list.map { it.toDomain() } }
    }

    override suspend fun deleteById(id: String) {
        actualActivityDao.deleteById(id)
    }
}
