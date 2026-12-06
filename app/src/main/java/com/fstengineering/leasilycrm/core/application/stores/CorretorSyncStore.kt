package com.fstengineering.leasilycrm.core.application.stores

import com.fstengineering.leasilycrm.core.domain.utils.AppResult

interface CorretorSyncStore {
    suspend fun retryUpdate(): AppResult<Unit>
}
