package com.fstengineering.leasilycrm.core.infra.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.api.CorretorApi
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage

class CorretorSyncRepository(
    private val corretorApi: CorretorApi,
    private val corretorLocalStorage: CorretorLocalStorage,
) {
    suspend fun retryUpdate(): AppResult<Unit> {
        val updateCorretorDto = corretorLocalStorage.getUpdatePending()
            .fold(
                onError = { return AppResult.Error(error = it) },
                onSuccess = { it },
            ) ?: return AppResult.Success(data = Unit)

        corretorApi.update(updateCorretorDto = updateCorretorDto)
            .onError { return AppResult.Error(error = it) }
            .onSuccess {
                corretorLocalStorage.saveUpdateSynced()
                    .onError { return AppResult.Error(error = it) }
            }

        return AppResult.Success(data = Unit)
    }
}
