package com.fstengineering.leasilycrm.occupiedPeriodDetails.application.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.occupiedPeriodDetails.application.models.TenantReadModel

interface TenantQueryRepository {
    suspend fun getById(tenantId: Long): AppResult<TenantReadModel>
}
