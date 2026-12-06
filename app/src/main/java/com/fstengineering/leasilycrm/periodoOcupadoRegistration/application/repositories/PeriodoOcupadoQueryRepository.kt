package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaRawReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.UnavailablePeriodRawReadModel
import kotlinx.collections.immutable.ImmutableList

interface PeriodoOcupadoQueryRepository {
    suspend fun getEstadiaById(id: Long): AppResult<EstadiaRawReadModel>

    suspend fun getUnavailablePeriodById(id: Long): AppResult<UnavailablePeriodRawReadModel>

    suspend fun getPeriodosOcupadosByImovelId(
        imovelId: Long,
    ): AppResult<ImmutableList<PeriodoOcupadoReadModel>>
}
