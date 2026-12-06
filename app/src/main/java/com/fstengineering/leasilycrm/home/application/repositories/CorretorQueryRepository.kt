package com.fstengineering.leasilycrm.home.application.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import kotlinx.coroutines.flow.Flow

interface CorretorQueryRepository {
    fun watchCorretorProfilePictureUrl(): Flow<AppResult<String?>>
}
