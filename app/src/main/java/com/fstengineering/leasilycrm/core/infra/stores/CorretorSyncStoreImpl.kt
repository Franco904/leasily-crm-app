package com.fstengineering.leasilycrm.core.infra.stores

import com.fstengineering.leasilycrm.core.application.stores.CorretorSyncStore
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.api.CorretorApi
import com.fstengineering.leasilycrm.core.infra.api.requestDtos.corretor.UpdateCorretorDto
import com.fstengineering.leasilycrm.core.infra.localStorage.encrypted.EncryptedPreferences
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import com.fstengineering.leasilycrm.core.infra.projections.SyncState
import kotlinx.coroutines.flow.firstOrNull

class CorretorSyncStoreImpl(
    private val remoteDataSource: CorretorApi,
    private val encryptedLocalStorage: LocalStorage<EncryptedPreferences>,
) : CorretorSyncStore {
    override suspend fun retryUpdate(): AppResult<Unit> {
        val prefs = encryptedLocalStorage.readPreferences()
            .fold(
                onError = { return AppResult.Error(error = it) },
                onSuccess = { prefsFlow -> prefsFlow.firstOrNull() },
            )

        val syncStateId = prefs?.corretorSyncStateId
        val creciNumber = prefs?.creciNumber

        if (syncStateId != SyncState.PendingSync.id) {
            return AppResult.Success(data = Unit) // no update needed
        }

        remoteDataSource.update(updateCorretorDto = UpdateCorretorDto(creciNumber))
            .onError { remoteBackendError ->
                encryptedLocalStorage.savePreferences { prefs ->
                    prefs.copy(corretorSyncStateId = SyncState.PendingSync.id)
                }
                    .onError { return AppResult.Error(error = it) }

                return AppResult.Error(error = remoteBackendError)
            }
            .onSuccess {
                encryptedLocalStorage.savePreferences { prefs ->
                    prefs.copy(corretorSyncStateId = SyncState.Synced.id)
                }
                    .onError { return AppResult.Error(error = it) }
            }

        return AppResult.Success(data = Unit)
    }
}
