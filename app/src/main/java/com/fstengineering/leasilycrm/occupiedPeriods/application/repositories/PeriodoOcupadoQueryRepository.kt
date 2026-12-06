package com.fstengineering.leasilycrm.occupiedPeriods.application.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.occupiedPeriods.application.models.PeriodoOcupadoListReadModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow

interface PeriodoOcupadoQueryRepository {
    fun watchAll(): Flow<AppResult<ImmutableList<PeriodoOcupadoListReadModel>>>

    fun watchMustNotShowCheckOutDialogAnymore(): Flow<AppResult<Boolean>>
}
