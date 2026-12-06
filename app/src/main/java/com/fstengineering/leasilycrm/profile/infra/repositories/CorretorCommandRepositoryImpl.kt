package com.fstengineering.leasilycrm.profile.infra.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.api.CorretorApi
import com.fstengineering.leasilycrm.core.infra.api.requestDtos.corretor.UpdateCorretorDto
import com.fstengineering.leasilycrm.core.infra.localStorage.encrypted.EncryptedPreferences
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import com.fstengineering.leasilycrm.core.infra.projections.SyncState
import com.fstengineering.leasilycrm.profile.application.repositories.CorretorCommandRepository
import com.fstengineering.leasilycrm.profile.domain.entities.Corretor

class CorretorCommandRepositoryImpl(
    private val remoteDataSource: CorretorApi,
    private val encryptedLocalStorage: LocalStorage<EncryptedPreferences>,
) : CorretorCommandRepository {
    override suspend fun update(corretor: Corretor): AppResult<Unit> {
        val creciNumber = corretor.creci?.value

        encryptedLocalStorage.savePreferences { prefs ->
            prefs.copy(creciNumber = creciNumber)
        }
            .onError { return AppResult.Error(error = it) }

        val dto = UpdateCorretorDto(creciNumber = creciNumber)

        remoteDataSource.update(updateCorretorDto = dto)
            .onError { e ->
                encryptedLocalStorage.savePreferences { prefs ->
                    prefs.copy(corretorSyncStateId = SyncState.PendingSync.id)
                }

                return AppResult.Error(error = e)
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
