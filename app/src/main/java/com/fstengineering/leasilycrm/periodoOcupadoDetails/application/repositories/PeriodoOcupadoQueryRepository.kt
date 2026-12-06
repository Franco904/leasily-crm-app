package com.fstengineering.leasilycrm.periodoOcupadoDetails.application.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.PeriodoOcupadoRawReadModel
import kotlinx.coroutines.flow.Flow

interface PeriodoOcupadoQueryRepository {
    fun watchById(estadiaId: Long): Flow<AppResult<PeriodoOcupadoRawReadModel?>>

    fun watchMustNotShowCheckOutDialogAnymore(): Flow<AppResult<Boolean>>
}
