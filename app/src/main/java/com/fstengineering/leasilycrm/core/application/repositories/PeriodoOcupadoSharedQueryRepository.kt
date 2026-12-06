package com.fstengineering.leasilycrm.core.application.repositories

import com.fstengineering.leasilycrm.core.application.models.EstadiaCheckInCheckOutCountsReadModel
import com.fstengineering.leasilycrm.core.application.models.PeriodoOcupadoNotificationReadModel
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow

interface PeriodoOcupadoSharedQueryRepository {
    fun getAllTodayCheckInsAndCheckOutsToNotify(): AppResult<ImmutableList<PeriodoOcupadoNotificationReadModel>>

    fun watchAllPastCheckInCheckOutNotDoneCounts(): Flow<AppResult<EstadiaCheckInCheckOutCountsReadModel>>
}
