package com.personalos.core.common

import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

interface TimeProvider {
    fun nowMillis(): Long

    fun todayIsoDate(): String

    fun currentZoneId(): String
}

@Singleton
class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun nowMillis(): Long = System.currentTimeMillis()

    override fun todayIsoDate(): String = DateTimeUtils.toIsoDate(LocalDate.now(ZoneId.systemDefault()))

    override fun currentZoneId(): String = DateTimeUtils.currentZoneId()
}
