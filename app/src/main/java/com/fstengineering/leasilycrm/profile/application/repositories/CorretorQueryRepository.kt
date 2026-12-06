package com.fstengineering.leasilycrm.profile.application.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.profile.application.models.CorretorReadModel
import kotlinx.coroutines.flow.Flow

interface CorretorQueryRepository {
    fun watch(): Flow<AppResult<CorretorReadModel>>
}
