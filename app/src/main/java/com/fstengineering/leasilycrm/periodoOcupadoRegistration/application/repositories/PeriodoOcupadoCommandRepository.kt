package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.Estadia
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.UnavailablePeriod

interface PeriodoOcupadoCommandRepository {
    suspend fun insertOrUpdate(estadia: Estadia): AppResult<Unit>

    suspend fun insertOrUpdate(unavailablePeriod: UnavailablePeriod): AppResult<Unit>
}
